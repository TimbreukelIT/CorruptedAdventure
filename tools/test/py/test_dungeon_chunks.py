"""DungeonChunksParserTest: python -m unittest discover -s tools/test/py -p "test_dungeon_chunks.py" """
import unittest

import dungeon_chunks

LOG = """\
[18:00:01] [Worker-Main-3/DEBUG] [nl.timtoys.corruptedadventure.temple.structure.WardenTemplePiece/]: the_veil_warden temple, chunk [3, -4]: 2000 us
[18:00:01] [Worker-Main-3/DEBUG] [nl.timtoys.corruptedadventure.dungeon.gen.DungeonPiece/]: the_veil_warden dungeon, chunk [3, -4]: 1000 us
[18:00:01] [Worker-Main-2/DEBUG] [nl.timtoys.corruptedadventure.dungeon.gen.DungeonPiece/]: the_veil_warden dungeon, chunk [4, -4]: 2000 us
[18:00:01] [Worker-Main-2/DEBUG] [nl.timtoys.corruptedadventure.dungeon.gen.DungeonPiece/]: the_veil_warden dungeon, chunk [5, -4]: 3000 us
[18:00:02] [Worker-Main-1/DEBUG] [nl.timtoys.corruptedadventure.dungeon.gen.DungeonPiece/]: the_veil_warden dungeon, chunk [6, -4]: 4000 us
[18:00:02] [Worker-Main-1/INFO] [minecraft/MinecraftServer]: something else, chunk [1, 1]: 5 us later
[18:00:03] [Worker-Main-4/DEBUG] [nl.timtoys.corruptedadventure.dungeon.gen.DungeonPiece/]: sun_warden dungeon, chunk [-10, 7]: 25000 us
"""


class DungeonChunksParserTest(unittest.TestCase):
    def setUp(self):
        self.rows = {(kind, piece): (row, warnings)
                     for kind, piece, row, warnings in dungeon_chunks.table(dungeon_chunks.parse(LOG.splitlines()))}

    def test_percentiles_of_the_dungeon(self):
        row, warnings = self.rows[("the_veil_warden", "dungeon")]
        self.assertEqual(4, row["chunks"])
        self.assertAlmostEqual(10.0, row["total"])
        self.assertAlmostEqual(2.5, row["mean"])
        self.assertAlmostEqual(2.0, row["p50"])  # nearest rank: ceil(0.5 * 4) = 2nd of 1, 2, 3, 4
        self.assertAlmostEqual(4.0, row["p99"])
        self.assertAlmostEqual(4.0, row["max"])
        self.assertEqual([], warnings)

    def test_temple_and_dungeon_add_up_per_chunk(self):
        row, warnings = self.rows[("the_veil_warden", "temple+dungeon")]
        self.assertEqual(4, row["chunks"])  # [3,-4] 2 + 1, the other three dungeon only
        self.assertAlmostEqual(12.0, row["total"])
        self.assertAlmostEqual(3.0, row["mean"])
        self.assertAlmostEqual(3.0, row["p50"])  # 2nd of 2, 3, 3, 4
        self.assertAlmostEqual(4.0, row["max"])
        self.assertEqual([], warnings)

    def test_over_budget_is_marked(self):
        row, warnings = self.rows[("sun_warden", "dungeon")]
        self.assertEqual(["p50 > 5 ms", "max > 20 ms"], warnings)
        self.assertNotIn(("sun_warden", "temple"), self.rows)
        self.assertIn("OVER: p50 > 5 ms, max > 20 ms", dungeon_chunks.render(dungeon_chunks.table(
            dungeon_chunks.parse(LOG.splitlines()))))

    def test_nearest_rank(self):
        values = list(range(1, 101))
        self.assertEqual(50, dungeon_chunks.percentile(values, 50))
        self.assertEqual(99, dungeon_chunks.percentile(values, 99))
        self.assertEqual(7, dungeon_chunks.percentile([7], 99))


if __name__ == "__main__":
    unittest.main()
