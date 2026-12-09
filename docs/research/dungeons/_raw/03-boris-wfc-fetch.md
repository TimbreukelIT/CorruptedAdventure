# Fetch for r03 (relayed by main session 2026-12-09) — verified sources
- https://boristhebrave.com/2020/02/08/wave-function-collapse-tips-and-tricks
- https://www.boristhebrave.com/2021/10/26/model-synthesis-and-modifying-in-blocks/
1. Path constraint forces annotated tiles into one connected component (rooms linked, doors inserted) but not minimal; superfluous T-junctions → low weight/no T tiles, pin endpoints with fixed tiles.
2. Plain WFC restarts on contradiction (doesn't scale); backtracking (Tessera) can stall in "rabbit holes".
3. Modifying in Blocks: overlapping blocks solved one at a time; contradiction restarts only that block; borders fixed to a known-good tile set; fallback after too many restarts.
4. Scales in 3D: plain WFC/backtracking failed 30x30x10 Escheresque; blocks scaled much further.
5. Costs: redundant overlap work, many parameters, needs a known-good arrangement ("limits how general a technique it is").
6. WFC "doesn't have any global structure", only local likeness; large outputs look samey; fix (Caves of Qud): subdivide into regions with different tilesets/settings; fixed tiles + path constraint as global levers.
Conclusion consistent with 03: WFC only for bounded local fill (debris/decay), global structure from the authored graph.
