package nl.timtoys.corruptedadventure.worldgen.dungeon;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.plan.Port;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.temple.WardenSite;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * A dungeon's underground as the offline scan reads it ({@code tools/test/py/dungeonscan.py}): every element's shape in
 * world coordinates, the shell rule, the planned openings to the temple and the chunks to generate. Pure.
 */
public final class DungeonExport {
    /** An opening keeps this much room round it: the temple behind it is no cave. */
    static final int OPENING_ROOM = GuardVolumes.SHELL_DEEP;

    private DungeonExport() {
    }

    public static JsonObject json(DungeonPlan plan, Map<String, Port> ports) {
        WardenSite site = plan.site();
        JsonObject out = new JsonObject();
        out.addProperty("kind", plan.kind().getSerializedName());
        out.addProperty("version", plan.version());
        out.add("origin", pos(site.origin()));
        out.addProperty("facing", site.facing().getSerializedName());
        JsonObject shell = new JsonObject();
        shell.addProperty("thickness", GuardVolumes.SHELL);
        shell.addProperty("deep_thickness", GuardVolumes.SHELL_DEEP);
        shell.addProperty("deep_shell_below_local_y", GuardVolumes.DEEP_SHELL_BELOW);
        out.add("shell", shell);
        JsonArray elements = new JsonArray();
        for (Element element : plan.elements()) {
            JsonObject e = new JsonObject();
            e.addProperty("id", element.id());
            e.addProperty("node", element.node());
            e.addProperty("surface", element.surface());
            e.add("shape", shape(WorldShapes.world(element.shape(), site)));
            elements.add(e);
        }
        out.add("elements", elements);
        JsonArray openings = new JsonArray();
        new TreeMap<>(ports).forEach((name, port) -> {
            JsonObject o = new JsonObject();
            o.addProperty("name", name);
            o.add("box", box(site.world(opening(port))));
            openings.add(o);
        });
        out.add("openings", openings);
        List<BoundingBox> guard = GuardVolumes.of(plan);
        JsonArray boxes = new JsonArray();
        guard.forEach(b -> boxes.add(box(b)));
        out.add("guard", boxes);
        List<BoundingBox> grown = GuardVolumes.grown(guard, GuardVolumes.MARGIN, GuardVolumes.MARGIN_Y);
        JsonArray margin = new JsonArray();
        grown.forEach(b -> margin.add(box(b)));
        out.add("guard_margin", margin);
        if (!grown.isEmpty()) {
            BoundingBox all = grown.get(0);
            for (BoundingBox b : grown) {
                all = GuardVolumes.union(all, b);
            }
            JsonArray area = new JsonArray();
            area.add(all.minX() >> 4);
            area.add(all.minZ() >> 4);
            area.add(all.maxX() >> 4);
            area.add(all.maxZ() >> 4);
            out.add("area_chunks", area);
        }
        return out;
    }

    /**
     * The local box of an opening and its room: the port's face, {@link #OPENING_ROOM} wider, higher and lower all
     * round, from {@link #OPENING_ROOM} + 1 blocks back into the temple to one block into the dungeon. A port in a
     * floor faces down: its face then lies flat, width along local x and height along local z.
     */
    static BoundingBox opening(Port port) {
        BlockPos at = port.local();
        Direction out = port.facing();
        int room = OPENING_ROOM;
        if (out.getAxis().isVertical()) {
            int left = (port.width() - 1) / 2;
            BlockPos a = at.offset(-left - room, 0, -room).relative(out, -(room + 1));
            BlockPos b = at.offset(port.width() - 1 - left + room, 0, port.height() - 1 + room).relative(out, 1);
            return BoundingBox.fromCorners(a, b);
        }
        Direction right = out.getClockWise();
        int left = (port.width() - 1) / 2;
        BlockPos a = at.relative(right, -left - room).below(room).relative(out, -(room + 1));
        BlockPos b = at.relative(right, port.width() - 1 - left + room).above(port.height() - 1 + room).relative(out, 1);
        return BoundingBox.fromCorners(a, b);
    }

    static JsonObject shape(Shape shape) {
        JsonObject o = new JsonObject();
        switch (shape) {
            case Shape.Box b -> o.add("box", box(b.box()));
            case Shape.Cylinder c -> {
                JsonObject cyl = new JsonObject();
                cyl.addProperty("centre_x", c.centreX());
                cyl.addProperty("centre_z", c.centreZ());
                cyl.addProperty("radius", c.radius());
                cyl.addProperty("min_y", c.minY());
                cyl.addProperty("max_y", c.maxY());
                o.add("cylinder", cyl);
            }
            case Shape.Prism p -> {
                JsonObject prism = new JsonObject();
                prism.add("start", pos(p.start()));
                prism.addProperty("along", p.along().getSerializedName());
                prism.addProperty("length", p.length());
                prism.addProperty("width", p.width());
                prism.addProperty("height", p.height());
                prism.addProperty("rise", p.rise());
                o.add("prism", prism);
            }
            case Shape.Union u -> {
                JsonArray parts = new JsonArray();
                u.parts().forEach(part -> parts.add(shape(part)));
                o.add("union", parts);
            }
        }
        return o;
    }

    private static JsonArray pos(BlockPos p) {
        JsonArray a = new JsonArray();
        a.add(p.getX());
        a.add(p.getY());
        a.add(p.getZ());
        return a;
    }

    private static JsonArray box(BoundingBox b) {
        JsonArray a = new JsonArray();
        a.add(b.minX());
        a.add(b.minY());
        a.add(b.minZ());
        a.add(b.maxX());
        a.add(b.maxY());
        a.add(b.maxZ());
        return a;
    }
}
