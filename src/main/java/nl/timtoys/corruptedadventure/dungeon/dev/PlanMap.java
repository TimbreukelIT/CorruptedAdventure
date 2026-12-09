package nl.timtoys.corruptedadventure.dungeon.dev;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.EncounterSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.HearthSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.MissionGraph;
import nl.timtoys.corruptedadventure.dungeon.plan.RegionSpec;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * The plan of a dungeon per floor, straight from a {@link DungeonPlan} without a world (D2): a PNG (1 pixel a block,
 * ×{@link #EXPORT_SCALE} when written) and the same as text. A floor is drawn at the layer a player's feet are in:
 * walls, pillars and doors as they stand, open floor as a light tint of what it is made of, a drop as {@link #VOID}.
 * Local +X runs right and local +Z (the way the temple faces) down. Pure {@code java.awt.image}: no client class.
 */
public final class PlanMap {
    public static final int EXPORT_SCALE = 4;
    /** Untouched rock round the dungeon. */
    public static final int ROCK = 0x1B1B1F;
    /** Air over air: a shaft or a drop. */
    public static final int VOID = 0x05050F;
    /** Open floor over untouched rock, and every open floor without role colours. */
    public static final int WALKABLE = 0xD8D4C8;
    /** Anything solid without role colours. */
    public static final int SOLID = 0x6A6A70;
    static final int REGION = 0x40C8E8;
    static final int MECHANISM = 0xFF3030;
    static final int HEARTH = 0xFF9020;
    static final int ENCOUNTER = 0xE040E0;
    static final int NODE = 0xFFFFFF;
    static final int TEXT = 0xE6E6E6;
    private static final int LEGEND_WIDTH = 230;
    private static final int LINE = 14;
    private static final int MARGIN = 6;
    /** Specs reach this many layers above the floor into a floor's map (feet, head and the layer over it). */
    private static final int SPEC_REACH = 3;
    private static final Map<Role, Integer> COLOURS = new EnumMap<>(Role.class);
    private static final Map<Role, Character> GLYPHS = new EnumMap<>(Role.class);
    private static volatile boolean fonts = true;

    static {
        role(Role.SHELL, 0x34343C, '%');
        role(Role.WALL, 0x8C8C8C, '#');
        role(Role.WALL_TRIM, 0xB4AA8C, '=');
        role(Role.FLOOR, 0xA89C80, '_');
        role(Role.FLOOR_ACCENT, 0xC8A050, ',');
        role(Role.CEILING, 0x5C5C6C, '^');
        role(Role.PILLAR, 0xF4F4F4, 'O');
        role(Role.ARCH, 0xA07850, 'n');
        role(Role.STAIR, 0x4A9AD8, '/');
        role(Role.RAIL, 0x9070B0, '|');
        role(Role.LIGHT, 0xFFD040, '*');
        role(Role.LIGHT_HIDDEN, 0xB08820, '+');
        role(Role.RUBBLE, 0x786858, ':');
        role(Role.SEDIMENT, 0x5E4E38, ';');
        role(Role.GROWTH, 0x4A8A3A, '"');
        role(Role.CORRUPTION, 0x8A2A8A, 'x');
        role(Role.STRATA, 0x4C5660, '-');
        role(Role.FLUID, 0x2A5AB0, '~');
        role(Role.MECHANISM, MECHANISM, 'M');
        role(Role.PORT, 0x40E0A0, 'P');
        role(Role.AIR, WALKABLE, '.');
        role(Role.KEEP, ROCK, ' ');
    }

    /** Which overlays go on top of the floor: the roles' colours, the nodes of the graph, and the specs (outlined). */
    public record Style(boolean roles, boolean graph, boolean specs) {
        public static final Style PLAIN = new Style(true, false, false);
        public static final Style FULL = new Style(true, true, true);
    }

    private PlanMap() {
    }

    private static void role(Role role, int rgb, char glyph) {
        COLOURS.put(role, rgb);
        GLYPHS.put(role, glyph);
    }

    public static int colour(Role role) {
        return COLOURS.get(role);
    }

    /** The colour of open floor made of {@code ground}. */
    public static int walkable(Role ground) {
        return ground == Role.KEEP ? WALKABLE : mix(colour(ground), 0xFFFFFF, 0.55);
    }

    public static char glyph(Role role) {
        return GLYPHS.get(role);
    }

    /**
     * The walking surfaces of the plan, bottom up: the layer under each node's standing place ({@code node.<id>} marks).
     * The temple's own floor (-1) when no node is marked.
     */
    public static List<Integer> floors(DungeonPlan plan) {
        Set<Integer> floors = new TreeSet<>();
        nodeMarks(plan).values().forEach(feet -> floors.add(feet.getY() - 1));
        return floors.isEmpty() ? List.of(-1) : List.copyOf(floors);
    }

    /**
     * {@link #floors} in the world: a plan is local to its site (D-overzicht §4), whose turn leaves y alone, so a floor
     * is the site's origin y higher. The studio's cut-aways need these; the maps stay local.
     */
    public static List<Integer> worldFloors(DungeonPlan plan) {
        return floors(plan).stream().map(y -> plan.site().world(0, y, 0).getY()).toList();
    }

    /** The map of the floor whose LOCAL walking surface is {@code floorY}, one pixel a block. */
    public static BufferedImage floor(DungeonPlan plan, int floorY, Style style) {
        return render(plan, floorY, style, 1);
    }

    static BufferedImage render(DungeonPlan plan, int floorY, Style style, int scale) {
        BoundingBox bounds = plan.bounds();
        RoleBuffer.View feet = PlanRaster.slice(plan, floorY + 1);
        RoleBuffer.View ground = PlanRaster.slice(plan, floorY);
        BufferedImage image = new BufferedImage(bounds.getXSpan() * scale, bounds.getZSpan() * scale, BufferedImage.TYPE_INT_RGB);
        for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
            for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
                int rgb = cell(feet.get(x, floorY + 1, z), ground.get(x, floorY, z), style.roles());
                int px = (x - bounds.minX()) * scale;
                int py = (z - bounds.minZ()) * scale;
                for (int dy = 0; dy < scale; dy++) {
                    for (int dx = 0; dx < scale; dx++) {
                        image.setRGB(px + dx, py + dy, rgb);
                    }
                }
            }
        }
        if (style.specs() || style.graph()) {
            Graphics2D g = image.createGraphics();
            try {
                if (style.specs()) {
                    specs(g, plan, floorY, scale);
                }
                if (style.graph()) {
                    nodes(g, plan, floorY, scale);
                }
            } finally {
                g.dispose();
            }
        }
        return image;
    }

    private static int cell(Voxel feet, Voxel ground, boolean roles) {
        if (feet.role() == Role.AIR) {
            if (ground.role() == Role.AIR) {
                return VOID;
            }
            return roles ? walkable(ground.role()) : WALKABLE;
        }
        if (!roles) {
            return feet.role() == Role.KEEP ? ROCK : SOLID;
        }
        return colour(feet.role());
    }

    private static boolean reaches(BoundingBox box, int floorY) {
        return box.minY() <= floorY + SPEC_REACH && box.maxY() >= floorY;
    }

    private static void specs(Graphics2D g, DungeonPlan plan, int floorY, int scale) {
        BoundingBox bounds = plan.bounds();
        Stroke dashed = new BasicStroke(Math.max(1, scale / 2), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0F,
                new float[]{2.0F * scale, 2.0F * scale}, 0.0F);
        Stroke solid = new BasicStroke(Math.max(1, scale / 2));
        for (RegionSpec region : plan.regions()) {
            if (reaches(region.box(), floorY)) {
                outline(g, bounds, region.box(), scale, REGION, dashed);
            }
        }
        for (EncounterSpec encounter : plan.encounters()) {
            if (reaches(encounter.trigger(), floorY)) {
                outline(g, bounds, encounter.trigger(), scale, ENCOUNTER, dashed);
            }
            for (BlockPos spawn : encounter.spawns()) {
                if (spawn.getY() - 1 == floorY) {
                    cross(g, bounds, spawn, scale, ENCOUNTER);
                }
            }
        }
        for (HearthSpec hearth : plan.hearths()) {
            if (reaches(hearth.activate(), floorY)) {
                outline(g, bounds, hearth.activate(), scale, HEARTH, dashed);
            }
            if (reaches(new BoundingBox(hearth.block()), floorY)) {
                outline(g, bounds, new BoundingBox(hearth.block()), scale, HEARTH, solid);
                g.fillRect(px(bounds, hearth.block().getX(), scale), pz(bounds, hearth.block().getZ(), scale), scale, scale);
            }
        }
        for (MechanismSpec mechanism : plan.mechanisms()) {
            if (reaches(mechanism.box(), floorY)) {
                outline(g, bounds, mechanism.box(), scale, MECHANISM, solid);
            }
        }
    }

    private static void nodes(Graphics2D g, DungeonPlan plan, int floorY, int scale) {
        BoundingBox bounds = plan.bounds();
        int radius = Math.max(1, scale + scale / 2);
        for (Map.Entry<String, BlockPos> node : nodeMarks(plan).entrySet()) {
            BlockPos feet = node.getValue();
            if (feet.getY() - 1 != floorY) {
                continue;
            }
            int cx = px(bounds, feet.getX(), scale) + scale / 2;
            int cy = pz(bounds, feet.getZ(), scale) + scale / 2;
            g.setColor(new Color(NODE));
            g.fillOval(cx - radius, cy - radius, 2 * radius, 2 * radius);
            g.setColor(Color.BLACK);
            g.drawOval(cx - radius, cy - radius, 2 * radius, 2 * radius);
            if (scale >= EXPORT_SCALE) {
                text(g, node.getKey(), cx + radius + 2, cy + 4, NODE);
            }
        }
    }

    /** {@code node.<id>} marks by id, sorted. */
    static Map<String, BlockPos> nodeMarks(DungeonPlan plan) {
        Map<String, BlockPos> nodes = new TreeMap<>();
        plan.marks().forEach((key, pos) -> {
            if (key.startsWith("node.")) {
                nodes.put(key.substring("node.".length()), pos);
            }
        });
        return nodes;
    }

    private static void outline(Graphics2D g, BoundingBox bounds, BoundingBox box, int scale, int rgb, Stroke stroke) {
        g.setColor(new Color(rgb));
        g.setStroke(stroke);
        int inset = Math.max(1, scale / 2) / 2;
        g.drawRect(px(bounds, box.minX(), scale) + inset, pz(bounds, box.minZ(), scale) + inset,
                box.getXSpan() * scale - 1 - 2 * inset, box.getZSpan() * scale - 1 - 2 * inset);
    }

    private static void cross(Graphics2D g, BoundingBox bounds, BlockPos pos, int scale, int rgb) {
        g.setColor(new Color(rgb));
        g.setStroke(new BasicStroke(1));
        int x = px(bounds, pos.getX(), scale);
        int y = pz(bounds, pos.getZ(), scale);
        g.drawLine(x, y, x + scale - 1, y + scale - 1);
        g.drawLine(x + scale - 1, y, x, y + scale - 1);
    }

    static int px(BoundingBox bounds, int x, int scale) {
        return (x - bounds.minX()) * scale;
    }

    static int pz(BoundingBox bounds, int z, int scale) {
        return (z - bounds.minZ()) * scale;
    }

    // --- text -----------------------------------------------------------------------------------------------------

    /**
     * The floor as text, one line per z (local +Z down), one character per x, then an empty line and the legend.
     * Open floor is {@code .} (or {@code /} on a stair, {@code ~} on fluid), a drop {@code v}; node marks are digits.
     */
    public static String ascii(DungeonPlan plan, int floorY) {
        BoundingBox bounds = plan.bounds();
        RoleBuffer.View feet = PlanRaster.slice(plan, floorY + 1);
        RoleBuffer.View ground = PlanRaster.slice(plan, floorY);
        Map<Long, Character> marks = new TreeMap<>();
        List<String> markLegend = new ArrayList<>();
        int digit = 1;
        for (Map.Entry<String, BlockPos> node : nodeMarks(plan).entrySet()) {
            BlockPos pos = node.getValue();
            if (pos.getY() - 1 == floorY && digit <= 9) {
                char c = (char) ('0' + digit++);
                marks.put(BlockPos.asLong(pos.getX(), 0, pos.getZ()), c);
                markLegend.add(c + "  node " + node.getKey());
            }
        }
        Set<Character> used = new TreeSet<>();
        StringBuilder text = new StringBuilder();
        for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
            for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
                Character mark = marks.get(BlockPos.asLong(x, 0, z));
                char c = mark != null ? mark : glyph(feet.get(x, floorY + 1, z).role(), ground.get(x, floorY, z).role());
                if (mark == null) {
                    used.add(c);
                }
                text.append(c);
            }
            text.append('\n');
        }
        text.append('\n').append(String.format(Locale.ROOT, "%s floor y %d (feet %d), x %d..%d right, z %d..%d down%n",
                plan.kind().getSerializedName(), floorY, floorY + 1, bounds.minX(), bounds.maxX(), bounds.minZ(), bounds.maxZ()));
        Map<Character, String> names = new TreeMap<>();
        for (Role role : Role.values()) {
            names.put(glyph(role), role == Role.AIR ? "open floor" : role == Role.KEEP ? "rock" : role.name().toLowerCase(Locale.ROOT));
        }
        names.put('v', "drop (air under air)");
        for (char c : used) {
            text.append(c).append("  ").append(names.getOrDefault(c, "?")).append('\n');
        }
        markLegend.forEach(line -> text.append(line).append('\n'));
        return text.toString();
    }

    private static char glyph(Role feet, Role ground) {
        if (feet != Role.AIR) {
            return glyph(feet);
        }
        return switch (ground) {
            case AIR -> 'v';
            case STAIR, FLUID -> glyph(ground);
            default -> '.';
        };
    }

    // --- export ---------------------------------------------------------------------------------------------------

    /**
     * Writes {@code <name>-y<y>.png} and {@code .txt} for every floor and {@code <name>-graph.png} into {@code dir}.
     *
     * @return the files written
     */
    public static List<Path> writeAll(DungeonPlan plan, MissionGraph graph, String name, Path dir) throws IOException {
        List<Path> written = new ArrayList<>();
        for (int floorY : floors(plan)) {
            written.addAll(writeFloor(plan, name, floorY, dir));
        }
        Files.createDirectories(dir);
        Path graphFile = dir.resolve(name + "-graph.png");
        png(GraphMap.render(graph, plan, EXPORT_SCALE), graphFile);
        written.add(graphFile);
        return written;
    }

    /** The PNG (with legend) and the text of one floor. */
    public static List<Path> writeFloor(DungeonPlan plan, String name, int floorY, Path dir) throws IOException {
        Files.createDirectories(dir);
        Path image = dir.resolve(name + "-y" + floorY + ".png");
        Path text = dir.resolve(name + "-y" + floorY + ".txt");
        png(legend(render(plan, floorY, Style.FULL, EXPORT_SCALE), plan, name, floorY), image);
        Files.writeString(text, ascii(plan, floorY), StandardCharsets.UTF_8);
        return List.of(image, text);
    }

    static void png(BufferedImage image, Path file) throws IOException {
        if (!ImageIO.write(image, "png", file.toFile())) {
            throw new IOException("No PNG writer available");
        }
    }

    /** The map with a column on the right: what it shows, then a swatch per role on this floor and per overlay. */
    private static BufferedImage legend(BufferedImage map, DungeonPlan plan, String name, int floorY) {
        BoundingBox bounds = plan.bounds();
        RoleBuffer.View feet = PlanRaster.slice(plan, floorY + 1);
        Set<Role> shown = EnumSet.noneOf(Role.class);
        for (int z = bounds.minZ(); z <= bounds.maxZ(); z++) {
            for (int x = bounds.minX(); x <= bounds.maxX(); x++) {
                shown.add(feet.get(x, floorY + 1, z).role());
            }
        }
        shown.remove(Role.AIR);
        List<String> header = List.of(name, "floor y " + floorY + " (feet " + (floorY + 1) + ")",
                String.format(Locale.ROOT, "x %d..%d, z %d..%d", bounds.minX(), bounds.maxX(), bounds.minZ(), bounds.maxZ()),
                "1 block = " + EXPORT_SCALE + " px, +Z (facing) down");
        List<Map.Entry<Integer, String>> entries = new ArrayList<>();
        entries.add(Map.entry(WALKABLE, "open floor (tint of its role)"));
        entries.add(Map.entry(VOID, "drop / shaft"));
        for (Role role : shown) {
            entries.add(Map.entry(colour(role), role == Role.KEEP ? "rock (untouched)" : role.name().toLowerCase(Locale.ROOT)));
        }
        entries.add(Map.entry(NODE, "node (mark)"));
        entries.add(Map.entry(MECHANISM, "mechanism"));
        entries.add(Map.entry(HEARTH, "hearth / its trigger"));
        entries.add(Map.entry(ENCOUNTER, "encounter trigger / spawn"));
        entries.add(Map.entry(REGION, "region (fog)"));
        int height = Math.max(map.getHeight(), 2 * MARGIN + (header.size() + entries.size() + 1) * LINE);
        BufferedImage image = new BufferedImage(map.getWidth() + LEGEND_WIDTH, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(new Color(ROCK));
            g.fillRect(0, 0, image.getWidth(), height);
            g.drawImage(map, 0, 0, null);
            int left = map.getWidth() + MARGIN;
            int y = MARGIN;
            for (String line : header) {
                text(g, line, left, y + LINE - 3, TEXT);
                y += LINE;
            }
            y += LINE;
            for (Map.Entry<Integer, String> entry : entries) {
                g.setColor(new Color(entry.getKey()));
                g.fillRect(left, y + 2, 10, 10);
                g.setColor(new Color(TEXT));
                g.drawRect(left, y + 2, 10, 10);
                text(g, entry.getValue(), left + 16, y + LINE - 3, TEXT);
                y += LINE;
            }
        } finally {
            g.dispose();
        }
        return image;
    }

    /** Draws text if this machine can (a headless server may have no fonts: then maps come without labels). */
    static void text(Graphics2D g, String text, int x, int y, int rgb) {
        if (!fonts) {
            return;
        }
        try {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
            g.setColor(new Color(rgb));
            g.drawString(text, x, y);
        } catch (Throwable error) {
            if (error instanceof VirtualMachineError fatal) {
                throw fatal;
            }
            fonts = false;
        }
    }

    static int mix(int a, int b, double t) {
        int r = (int) Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = (int) Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = (int) Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return (r << 16) | (g << 8) | bl;
    }
}
