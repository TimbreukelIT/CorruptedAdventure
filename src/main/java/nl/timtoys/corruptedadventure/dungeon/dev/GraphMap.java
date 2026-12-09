package nl.timtoys.corruptedadventure.dungeon.dev;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Edge;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.plan.MissionGraph;
import nl.timtoys.corruptedadventure.dungeon.plan.Node;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The mission graph over the plan's footprint (seen from above, local +Z down): every node at its standing place
 * ({@code node.<id>} mark; a row along the bottom for a node without one), coloured by floor, and every edge as a line:
 * red when locked, dashed with an arrow when one way (a shortcut, a drop). The elements' boxes are drawn faintly
 * behind, so the graph reads against the rooms.
 */
public final class GraphMap {
    static final int MARGIN = 24;
    /** Room right of the footprint for the labels of the nodes along its east side. */
    static final int LABEL_ROOM = 240;
    static final int HEADER = 28;
    /** About the width of a character of the 11 pt monospaced label font. */
    private static final int LABEL_CHAR = 7;
    /** Pixels between the middles of two edges of the same pair. */
    static final int BEND = 18;
    static final int UNPLACED_ROW = 40;
    static final int NODE_RADIUS = 7;
    static final int BACKGROUND = 0x15151A;
    static final int FOOTPRINT = 0x3A3A46;
    static final int EDGE = 0xC8C8C8;
    static final int LOCKED = 0xFF3C3C;
    private static final int[] FLOOR_COLOURS = {0xE8C060, 0x60A8E8, 0xB070E0, 0x60D090, 0xE07070, 0xD0D0D0};

    private GraphMap() {
    }

    /** The colour of the nodes of a floor: 0 (the temple's level) gold, -1 blue, -2 violet, and so on. */
    public static int floorColour(int floor) {
        return FLOOR_COLOURS[Math.min(Math.abs(floor), FLOOR_COLOURS.length - 1)];
    }

    /** Where each node's centre lands in the image, by id, in the graph's order. */
    public static Map<String, Point> layout(MissionGraph graph, DungeonPlan plan, int scale) {
        BoundingBox bounds = plan.bounds();
        Map<String, Point> points = new LinkedHashMap<>();
        int unplaced = 0;
        for (Node node : graph.nodes()) {
            BlockPos mark = plan.marks().get("node." + node.id());
            if (mark != null) {
                points.put(node.id(), new Point(MARGIN + PlanMap.px(bounds, mark.getX(), scale) + scale / 2,
                        HEADER + MARGIN + PlanMap.pz(bounds, mark.getZ(), scale) + scale / 2));
            } else {
                points.put(node.id(), new Point(MARGIN + NODE_RADIUS + unplaced++ * 4 * NODE_RADIUS,
                        HEADER + MARGIN * 2 + bounds.getZSpan() * scale + UNPLACED_ROW / 2));
            }
        }
        return points;
    }

    public static BufferedImage render(MissionGraph graph, DungeonPlan plan, int scale) {
        BoundingBox bounds = plan.bounds();
        Map<String, Point> points = layout(graph, plan, scale);
        boolean anyUnplaced = graph.nodes().stream().anyMatch(node -> !plan.marks().containsKey("node." + node.id()));
        BufferedImage image = new BufferedImage(bounds.getXSpan() * scale + 2 * MARGIN + LABEL_ROOM,
                HEADER + bounds.getZSpan() * scale + 2 * MARGIN + (anyUnplaced ? UNPLACED_ROW + MARGIN : 0), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(BACKGROUND));
            g.fillRect(0, 0, image.getWidth(), image.getHeight());
            g.setColor(new Color(FOOTPRINT));
            for (Element element : plan.elements()) {
                BoundingBox box = element.shape().bounds();
                g.fillRect(MARGIN + PlanMap.px(bounds, box.minX(), scale), HEADER + MARGIN + PlanMap.pz(bounds, box.minZ(), scale),
                        box.getXSpan() * scale, box.getZSpan() * scale);
            }
            int[] bends = bends(graph);
            for (int i = 0; i < graph.edges().size(); i++) {
                Edge edge = graph.edges().get(i);
                edge(g, edge, points.get(edge.from()), points.get(edge.to()), bends[i]);
            }
            for (Node node : graph.nodes()) {
                Point at = points.get(node.id());
                g.setColor(new Color(floorColour(node.floor())));
                g.fillOval(at.x - NODE_RADIUS, at.y - NODE_RADIUS, 2 * NODE_RADIUS, 2 * NODE_RADIUS);
                g.setColor(Color.BLACK);
                g.setStroke(new BasicStroke(1.5F));
                g.drawOval(at.x - NODE_RADIUS, at.y - NODE_RADIUS, 2 * NODE_RADIUS, 2 * NODE_RADIUS);
                PlanMap.text(g, node.id() + " " + node.role().name().toLowerCase(Locale.ROOT) + " f" + node.floor(),
                        at.x + NODE_RADIUS + 3, at.y - NODE_RADIUS, PlanMap.TEXT);
            }
            PlanMap.text(g, plan.kind().getSerializedName() + " mission graph, plan v" + plan.version(), 8, 14, PlanMap.TEXT);
            PlanMap.text(g, "red = locked, dashed = one way, colour = floor", 8, 28, PlanMap.TEXT);
        } finally {
            g.dispose();
        }
        return image;
    }

    /**
     * How far each edge bends away from the straight line, in pixels, by its place among the edges between the same
     * pair of nodes (either way): the first straight, then alternately to one side and the other, so twins (a loop
     * back, two ways in) never cover each other. Signed in the from-to direction of each edge.
     */
    static int[] bends(MissionGraph graph) {
        Map<String, Integer> seen = new HashMap<>();
        int[] bends = new int[graph.edges().size()];
        for (int i = 0; i < bends.length; i++) {
            Edge edge = graph.edges().get(i);
            boolean forward = edge.from().compareTo(edge.to()) <= 0;
            String pair = forward ? edge.from() + "|" + edge.to() : edge.to() + "|" + edge.from();
            int k = seen.merge(pair, 1, Integer::sum) - 1;
            int side = k == 0 ? 0 : (k % 2 == 1 ? 1 : -1) * ((k + 1) / 2) * BEND;
            // The perpendicular turns round with the direction: keep every twin on its side of the pair.
            bends[i] = forward ? side : -side;
        }
        return bends;
    }

    private static void edge(Graphics2D g, Edge edge, Point from, Point to, int bend) {
        if (from == null || to == null) {
            return;
        }
        g.setColor(new Color(edge.lock() != null ? LOCKED : EDGE));
        g.setStroke(edge.oneWay()
                ? new BasicStroke(2.0F, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10.0F, new float[]{6.0F, 5.0F}, 0.0F)
                : new BasicStroke(2.0F));
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double length = Math.max(1.0, Math.hypot(dx, dy));
        int mx = (int) Math.round((from.x + to.x) / 2.0 - dy / length * bend);
        int my = (int) Math.round((from.y + to.y) / 2.0 + dx / length * bend);
        g.drawLine(from.x, from.y, mx, my);
        g.drawLine(mx, my, to.x, to.y);
        if (edge.oneWay()) {
            arrow(g, mx, my, to);
        }
        String label = edge.kind().name().toLowerCase(Locale.ROOT) + (edge.lock() != null ? " [" + edge.lock() + "]" : "");
        // A bent edge is labelled on the outside of its bend (left: right-aligned) and a line lower, so it does not
        // cover the label of a straight twin; a straight one right of its middle.
        boolean bendsLeft = bend != 0 && -dy / length * bend < 0;
        int lx = bendsLeft ? Math.max(2, mx - LABEL_CHAR * label.length() - 6) : mx + 6;
        PlanMap.text(g, label, lx, my + (bend != 0 ? 16 : 4), edge.lock() != null ? LOCKED : EDGE);
    }

    private static void arrow(Graphics2D g, int fromX, int fromY, Point to) {
        double angle = Math.atan2(to.y - fromY, to.x - fromX);
        double tipX = to.x - Math.cos(angle) * NODE_RADIUS;
        double tipY = to.y - Math.sin(angle) * NODE_RADIUS;
        g.setStroke(new BasicStroke(2.0F));
        for (double side : List.of(-0.5, 0.5)) {
            g.drawLine((int) tipX, (int) tipY, (int) (tipX - Math.cos(angle + side) * 9), (int) (tipY - Math.sin(angle + side) * 9));
        }
    }
}
