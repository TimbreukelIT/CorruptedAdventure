# INT-E — integratie golf 1 dungeon-engine (2026-12-09)

Branch `f4/dungeon-int` (worktree `P:/Projecten/Java/wt/f4-dint`, stroom `dint`, n = 146), basis main `8ff327a2`
(D1·0 + MB-S/MB-T). Niet gepusht, niet naar main gemerged.

## Gedaan
- **Merges** (volgorde D4 → D3 → D5b → D2 → D1, D1 als laatste omdat hij nog bezig was; de andere vier bouwen alleen op
  het contract). Na elke merge `compileJava` + de eigen tests van die stap, steeds groen:
  - D4 `f8bbff18` → `24e45257`; D3 `3a26e27b` → `9ae2f6b7`; D5b `d384d95a` → `3c5f4461`; D2 `49547f81` → `0b5f9942`;
  - D1 `b3f2260a` → `0445859a`, D3-aanvulling `5f49e30e` (schilregel = ShellPass) → `3f84297e`,
    D1-aanvulling `9a95f065` (sweep meldt laagste/hoogste origin-Y + logregel per seed) → `a17e00d9`.
  - Conflicten alleen in tekst (CODEBASE, backlog: union per kopje) en in de regels per stroom in `CorruptedAdventure`
    en `ServerConfig` (union, één blok "dungeons"). Geen codeconflict.
- **Eigen integratiecommits:**
  - `fe1acbd6` `LightPlacing.LIGHT_SOURCES = ModTags.Blocks.DUNGEON_LIGHT_SOURCES` (één plek voor de tag-key).
  - `703890f2` D2-wissels (D2.md §6b): `PlanRaster` leest `DungeonBuilder.roles` per wereldchunk (ChunkIndex + rol-passes,
    chunks van het laatste plan bewaard), studio bouwt met `DungeonBuilder.build` + `style()` van de blueprint,
    `DevPlans` gebruikt `SampleBlueprint` met de poorten van de tempel en voor een soort `DungeonPlans.blueprint`
    (dus ook `devSample`); `StubSample` en `PreviewBuild` weg; `PlanMapTest` op de echte sample (vloeren −40/−25/−1,
    schil, valhek, put). De vergelijking met een verplaatste site bevestigt dat de passes over chunkranden gelijk zijn.
  - `e6e93057`, `b76fa9ed`, `6f3fe6c7`: studio.sh-tekst, D2.md-notitie, CODEBASE (subcommando's per stroom).
- **Controles:**
  - `CommonMixinsTest` blijft 7 (D1 voegt geen mixin toe). `PROTOCOL_VERSION` = 16 (D4).
  - D3-guard tegen D1: `DungeonFeatureGuard.blocks` haalt `DungeonPlans.guardVolumes(seed)` bij **elke** aanroep op en
    bouwt de index opnieuw bij een andere lijst (identiteit); geen cache per seed. `GuardVolumes.ROUND` 4 = D1's `SHELL` 4;
    diepe schil onder lokaal y −6 = `ShellPass` (−9 + 3). Nog niet door de wereldscan bevestigd (zie open).
- **Testresultaten:**
  - Alle dungeon-unit-tests (61, incl. D1/D3/D2/D4) + `ClientIsolationTest` + `CommonMixinsTest` groen.
  - `runData`: geen diff.
  - Volle `build` één keer op `6f3fe6c7`: groen, 298 testklassen, 1669 tests, 0 rood, 2 overgeslagen.

## Open (niet gedraaid: afgerond op verzoek van main, geen nieuwe lange runs)
- GameTest-suite één keer (`runGameTestServer`; bekend flaky: `nexttobigwateritrisesoutofit`). `dungeon_d4_tag` draait
  nu echt, want D5b vult de tag.
- `runServer`-smoke met client-join.
- D3-wereldscan op 3 seeds: `bash tools/test/dungeon-scan.sh d3scan the_veil_warden --seeds 20260930,<s2>,<s3> --dev-sample`.
  Eerst de lage sluier zoeken met `/ca dungeon sweep the_veil_warden 8` (server met `[dungeons] devSample =
  "the_veil_warden"`; ~27 s per seed op de serverthread, dus geen client verbonden; watchdog staat uit). Een oorsprong
  van precies Y 40 is de ondergrens van het klooster (in de praktijk ~65+), dus neem de laagste die de sweep vindt.
  Een vondst die de schil niet oplost → backlog "D3b aquifer-masker".
- Studio-contactsheet van de echte sample → `build/test/shots/dint-report/`
  (`server.sh start <level> --studio --client`, `studio.sh prepare`, `client.sh start`, `studio.sh dungeon sample`).
- `/code-review low` over de eigen integratiecommits (`fe1acbd6`, `703890f2`, `e6e93057`, `b76fa9ed`, `6f3fe6c7`).
- Aandachtspunt (dev only): studio-plaatsingen vragen hoogtes via `WardenSites.sampled`, dat per x/z cachet zonder
  dimensie; een studiobouw zou de hoogtecache van de overworld voor dezelfde kolommen kunnen vullen. Dat geldt al voor
  tempels in de studio; de studio ligt bij de oorsprong, ver van de tempels.
