# INT-E — integratie golf 1 dungeon-engine (2026-12-09)

Branch `f4/dungeon-int` (worktree `P:/Projecten/Java/wt/f4-dint`, stroom `dint`, n = 146), basis main `8ff327a2`
(D1·0 + MB-S/MB-T); op 2026-12-10 main `83d96145` erin gemerged. Gepusht naar `origin/f4/dungeon-int`, niet naar main gemerged.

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

## Afronding (2026-12-10)
1. **Main gemerged:** `83d96145` (M3 Asgezworene, M2 Zon, MB-C) → `ea22522c`. Conflicten alleen in `CODEBASE.md` en
   `docs/backlog.md` (union per kopje). `PROTOCOL_VERSION` blijft 16. Na de merge: `runData` zonder diff; de dungeon-
   unit-tests + `ClientIsolationTest`, `CommonMixinsTest`, `NoDirectYawTest`, `AnimationContactTest`: groen (22 klassen,
   66 tests). Geen volle `build` opnieuw (die draaide op `6f3fe6c7`; de merge raakte geen code van beide kanten).
2. **GameTests** (`runGameTestServer`, 181 tests, ~2 min per run; run 1–2 vóór, 3–4 na de review-fixes):
   - run 1: 3 rood: de bekende Lost Keeper-water-flakes `nexttobigwateritrisesoutofit`,
     `itswispslieonthewaterandstaybounded`, plus `acrumblingfloorwarnsfallsandisbackafterthereset` (`it falls`, time-out);
   - run 2: alleen de twee Lost Keeper-flakes. De crumble-test is dus flaky → backlog (dungeons (D4)).
   - run 3 (na de fixes): ook `thesamplekeepsthewateroutandbuildsthesametwice` rood → test aangepast (zie 6);
     run 4: alleen de twee Lost Keeper-flakes.
3. **Server-smoke:** `server.sh start int-e-studio --fresh --studio --client` + `client.sh start`: server `Done` in 39 s,
   Dev joint, geen `ERROR`/exception in het serverlog (ook niet tijdens de studiosessie); het clientlog meldt alleen dat
   log4j `run/logs/latest.log` niet kon roteren (gedeelde `run/`, bekend). Smoke en studio in één sessie (wereld met het
   studio-datapack).
4. **Sweep + D3-wereldscan:**
   - `/ca dungeon sweep the_veil_warden 8` (devSample, wereld 20260930): 0 met gebroken regels, 1 fallback, plan
     gem. 1237 ms / max 1447 ms; oorsprong-Y 52 (20260936) … 121 (20260935). **Maar** de sweep klopt alleen voor het zaad
     van de draaiende wereld: elke seed kreeg dezelfde plek [1174, *, −991], want `SpotContext` leest hoogtes en
     `RingLayout` van de draaiende wereld (backlog). De echte wereld van 20260936 heeft [1295, 74, 781].
   - Daarom de lage sluier met echte werelden gezocht: `dungeon-scan.sh … --dev-sample` op **8 seeds**
     (`d3scan`: 20260930, 20260936, 20260935; `d3scan2`: 20260931–34, 20260937). Resultaat per seed (oorsprong, y-bereik
     van de dungeon): 20260930 [1174, 77, −991] y 31..86 · 20260931 [−128, 55, 1500] y 10..65 (laagste) ·
     20260932 [−777, 106, 1286] y 62..117 · 20260933 [−492, 96, 1359] y 54..109 · 20260934 [−966, 75, 1209] y 32..87 ·
     20260935 [−125, 62, 1468] y 10..65 · 20260936 [1295, 74, 781] y 16..71 · 20260937 [−734, 58, −1329] y 14..69.
     **Alle 8: fluid 0, cave 0, missing 0**; `open` 1 (info, trapmond) bij 20260933; lava eronder 0. De schil van D1 +
     de guard van D3 houden dus water en grotten buiten, ook bij de laagste sluier. Geen "D3b aquifer-masker" nodig.
     Rapporten: `build/test/d3-report/`.
5. **Studio-contactvel:** `studio.sh dungeon sample` → `build/studio/dungeon-sample/sheet.png` (16 shots; PrintWindow
   leeg want het scherm stond uit → F2-terugval). Selectie in `build/test/shots/int-e-report/` (sheet + iso NE/SE + de
   drie doorsneden y 79/94/118). Gemaakt vóór de review-fix van `DungeonBuilder` (blend per chunk); in de leegte van de
   studio verandert die niets zichtbaars aan de onderbouw.
6. **Review** (`git diff 83d96145...f4/dungeon-int`, ~600 KB code, in 10 delen door reviewer-agents; rapporten in
   `build/test/review/`). Opgelost (gecommit na de review):
   - `DungeonBuilder.build`: bij een canvas over meer chunks (commando's, studio, GameTest) draaide de blend per chunk
     met een surface-element opnieuw over het **hele** canvas (niet idempotent → over-geblend, anders dan worldgen).
     Nu krijgt elke chunk `canvas.within(chunk)` (nieuw in `TempleCanvas`); worldgen ongewijzigd. De GameTest
     `theSampleKeepsTheWaterOutAndBuildsTheSameTwice` bouwt de tweede keer vanaf dezelfde begintoestand (een bouw óp een
     bouw blendt nogmaals; D1.md §4 "tweede bouw = dezelfde hash" geldt nu vanaf gelijke start).
   - `SpiralStair` met put: de putkolommen kregen geen plafond → een 3×3-gat van 1 blok in het plafond (rots zichtbaar).
   - `DungeonInstance`: de lege klok begon na `resetAll` niet opnieuw → een lamp die iemand vanuit de arena plaatste
     verdween bij de volgende aanwezigheidscheck, en een herstel > 20 ticks werd elke check opnieuw gereset. Nu
     `emptySince = now` na de reset en bij `recordLight` terwijl niemand binnen is.
   - `LightPlacing.allows` keek alleen naar wat geplaatst werd: een lantaarn in een waterbron (of fakkel op gras/sneeuw)
     verving beschermde blokken, en de reset zette er lucht. Nu alleen in lucht (`TempleProtection.onPlace` geeft de
     vervangen staat mee).
   - `SwapMechanism.pushOut`: de beloofde stap omhoog bestond niet (en bij facing UP/DOWN gebeurde niets) → nu eerst
     opzij, dan tot 4 omhoog.
   - `LeverMechanism`: een toeschouwer kon een hendel overhalen (RightClickBlock komt vóór vanilla's spectator-check).
   - `Hearths.checkAway`: een dode speler op het doodsscherm ver onder de dungeon verloor na 30 s zijn haard → dood telt
     als "in de buurt".
   - `tools/test/py/dungeonscan.py`: trap-tunnels (prisma) op de verkeerde hoogte (`// length` i.p.v. `floorDiv(…,
     length − 1)`); selftest toetst nu elke sectiebodem. De 8 werelden opnieuw gescand: ongewijzigd 0 fouten (de enige
     prisma is de surface-trap). `dungeon-scan.sh` weigert als er al een server van de stroom draait (de trap stopte die).
   - Na de fixes: `compileJava` + dungeon-/isolatie-/mixin-tests groen (66), GameTests 181: alleen de twee Lost
     Keeper-flakes.
   Naar de backlog (kopje "dungeons (INT-E-review)"): `DungeonContext.markDirty` ontbreekt (contract), lantaarnpilaar
   (ontwerpvraag), guard-opwarming na `prepareLevels`, `WardenSites`-cache zonder zaad, `ChunkIndex.LAST`, `PlanChecks`
   negeert sloten, latente validatie (`bay`, gewicht), crumble-vloer met hangende blokken. Al in de backlog: ankerlading
   bij de haard-respawn.

## Nagekomen (2026-12-10, opdracht main)
- `DungeonContext.markDirty()` (default no-op; `ContextImpl` → `DungeonInstance.markDirty()` → `dirty.run()`), gedocumenteerd
  bij `DungeonSystem.save`. Default zodat de anonieme context in D7's GameTests blijft compileren. Gemeld aan d5 en d7.
- `[dungeons] syncRange` standaard 128 (was 32; besluit gebruiker, beslissingenlog + concept besluit 37). Werkt ook op
  `near`: de dungeon blijft wakker tot 128 blokken. Bestaande werelden houden hun `serverconfig`-waarde.
- D5's engine-wijzigingen ongewijzigd ge-cherry-pickt (D5 houdt ze op zijn branch; dezelfde patch, geen conflict):
  `b88dfa8b` → `e91913b9` (V1 `DungeonBlueprint.furnish(plan, canvas)` na de bouw in `DungeonPiece`; V2 mechanisme-arg
  `sets=<vlag>` is een producer in `PlanChecks`), `ea0d1455` → `387cf35d` (V3 expliciete `KEEP` = schild in `ShellPass`).
  `furnish` draait alleen in worldgen, niet in `/ca dungeon build`/studio (gemeld aan d5).
- Daarna: `compileJava` + dungeon-/isolatie-/mixin-tests groen (61), GameTests 181: alleen de twee Lost Keeper-flakes.
- Lantaarnpilaar beslist (gebruiker): alleen **hangende lantaarns**. Tag `dungeon_light_sources` = lantaarn + zielenlantaarn
  (geen fakkels meer), `LightPlacing.allows` eist `hanging=true`. GameTest `onlyAHangingLanternMayBePlacedAndItGoesAtTheReset`
  (steen, fakkel, staande lantaarn geweigerd; hangende toegestaan en weg bij de reset) + tagcheck in `DungeonBlockGameTests`.

## Open
- Een echte `/ca dungeon sweep` voor andere zaden (zie backlog); tot dan `dungeon-scan.sh` per zaad.
- Bekende flakes: Lost Keeper-water (2) en `aCrumblingFloorWarnsFallsAndIsBackAfterTheReset` (1 van 4 runs).
- Aandachtspunt (dev only): studio-plaatsingen vragen hoogtes via `WardenSites.sampled`, dat per x/z cachet zonder
  dimensie; een studiobouw zou de hoogtecache van de overworld voor dezelfde kolommen kunnen vullen. Dat geldt al voor
  tempels in de studio; de studio ligt bij de oorsprong, ver van de tempels.
