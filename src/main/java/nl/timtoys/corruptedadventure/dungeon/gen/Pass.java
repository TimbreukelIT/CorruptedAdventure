package nl.timtoys.corruptedadventure.dungeon.gen;

/** One step from plan to blocks over a chunk's role buffer; the order is fixed ({@link DungeonBuilder}). */
interface Pass {
    void run(RoleBuffer b, PassContext ctx);
}
