# Voorlopige keuzes dungeons (bevestigen bij de teststop, D8)

Elke stroom zet hier onder zijn eigen kopje wat hij met de aanbevolen optie heeft gebouwd terwijl een VRAAG uit zijn planbestand
nog open stond, en kleine keuzes die het speelgevoel raken. Eén regel per punt: wat, waarom, waar in de code/config.
Na de teststop gaan de bevestigde punten naar `docs/design/fase-4-zegelwachters-concept.md` en `02-beslissingenlog.md`.

## Overzicht (main)

## D1 — engine-kern

## D2 — kijklus
- Kaart toont een verdieping op voethoogte (laag boven de `node.<id>`-vloer): muren/zuilen zoals ze staan, open vloer als
  lichte tint van zijn rol, lucht onder lucht zwart; ×4 bij export, lokaal +Z omlaag. `dungeon/dev/PlanMap`.
- Kleurlegenda per rol (muur grijs, zuil wit, trap blauw, mechanisme rood, haard oranje, encounter magenta, regio cyaan):
  gekozen voor leesbaarheid, niet voor de blokken. `PlanMap` static-blok.
- Studio-doel bouwt tot INT-E met een debugpalet (stone/deepslate bricks, vloeistof = blauw glas) en zonder D1's
  shell/connect-passes; na INT-E via `DungeonBuilder` met de echte stijl. `dungeon/dev/PreviewBuild`.
- Tekenen met een stub-sample (`dungeon/dev/StubSample`) zolang D1's `SampleBlueprint` niet gemerged is (akkoord main
  2026-12-09). **Wissel bij INT-E:** `DevPlans.sampleBlueprint()` → `SampleBlueprint` (1 regel), `PlanRaster.fill` →
  `ChunkIndex` + de echte passes, studio → `DungeonBuilder`; daarna `StubSample` en `PreviewBuild` weg en de pixeltests
  van `PlanMapTest`/`GraphMapTest` op de sample-geometrie zetten.
- Kaarten en `/ca dungeon map … <y>` werken in LOKALE y (zoals het plan); alleen de studio rekent om naar wereld-y
  (`PlanMap.worldFloors`). De melding van het commando noemt beide.

## D3 — ondergrond
- **Geen geplande inbraak in de proef** (VRAAG D3 §6, optie a): alles rond de ondergrond is dicht; de scan telt elke lucht
  of vloeistof in de schil als fout (alleen de poortopeningen naar de tempel tellen niet). Inbraken (grot als sfeer) zijn
  per grens een keuze bij D9–D11: daar bewust geen schil en een uitzondering in de export. Code: `dungeonscan.py`
  (`cave`), `DungeonExport.opening`.
- **De guard weert álle features behalve bomen**, dus ook ertsen, grind-/kleischijven en begroeiingsplekken, binnen
  16 blokken opzij en 8 op/neer van de ondergrondse elementen + schil. Gevolg: rond de ondergrond een ertsvrije schil;
  boven een ondiep element (bovenkant < ~12 onder het maaiveld) kan een plek zonder gras en bloemen ontstaan. Waarom:
  eenvoudig en volledig (elke feature van een buurchunk kan in de dungeon schrijven: meren, bronnen, geodes, druipsteen,
  monsterkamers, fossielen, lush/sculk). Alternatief bij bezwaar: alleen een lijst schadelijke features weren (meer
  onderhoud) of de verticale marge boven de elementen kleiner. Code: `DungeonFeatureGuard.blocks`,
  `GuardVolumes.MARGIN`/`MARGIN_Y`.
- **Open voor INT-E: wereldscan op 3 seeds** (D3 §4/§5). Draait zodra D1 gemerged is:
  `bash tools/test/dungeon-scan.sh d3scan the_veil_warden --seeds 20260930,<s2>,<s3> --dev-sample`. Kies één seed met
  de sluier laag (oorsprong Y ≈ 40) via `/ca dungeon sweep`. Doel: 0 `fluid`, 0 `cave`, 0 `missing`; rapporten in
  `build/test/d3-report/`. Vindt de scan iets wat de schil niet oplost, dan komt er een backlog-regel "D3b aquifer-masker".

## D4 — runtime
- Zegelhaard activeert **automatisch** bij betreden van zijn activatiebox (geluid `respawn_anchor.set_spawn`, zielvlammen, actiebalk
  "De zegelhaard zal je onthouden"); rechtsklik op het haardblok (signaal `hearth`, D5b) doet hetzelfde en toont de melding altijd
  (VRAAG D4-1 a). `Hearths`.
- Checkpoint vervalt na **30 s** buiten tempel + dungeon + 32 blokken (`[dungeons] checkpointLeaveSeconds`) en na de eigen zege
  (deelnemer, niet dood, bij `VICTORY`); niet bij uitloggen (VRAAG D4-2 a). Een speler in een andere dimensie telt als weg.
- Reset na **5 min** leeg (`[dungeons] emptyResetSeconds` = 300), alleen als er niemand binnen de bounds is én iemand dichtbij
  (bounds + 32; dan zijn de chunks geladen): de reset gebeurt dus pas bij nadering, nooit in onbezochte chunks (VRAAG D4-3 a).
- Lichtregel alleen in tempels **met** eigen dungeon (dungeon + arena van die tempel); de drie andere tempels houden besluit 15
  zonder uitzondering (VRAAG D4-4 a). Creative-geplaatste lichten worden niet onthouden (blijven na de reset).
- Items bij dood in dungeon of arena: **vanilla** (VRAAG D4-5 a); backlog: items in een gesloten arena kunnen bij een gevecht
  > 5 min despawnen.
- Uitworp (vangvolume): schade `min(4, hp − 1)` (`catchDamage` 4 = 2 harten), geluid `respawn_anchor.deplete`, actiebalk "De haard
  trekt je terug uit de diepte"; doel: eigen haard → mark `entry` → eerste haard. Creative/spectator worden niet gevangen.
- Teleportverbod (parel/chorus/enderman-sprong) geldt voor tempel **en** dungeon, ook binnen één ruimte; melding "Het zegel houdt
  de lucht stil". Creative mag.
- Instortende vloer: 40 ticks (`crumbleDelayTicks`) barsten + stof + geluid vóór de val; de blokken vallen als vallende blokken
  die niets achterlaten.
- Hendel: één keer overhalen, niet terug te zetten; de vlag bepaalt de stand.

## D4b — displays

## D5 — De Onderkerk

## D5b — dungeonblokken
- Creative tab (D5b §6 → a): eigen tab `corruptedadventure:dungeon` "Corrupted Adventure: dungeonblokken" na ring 5; in survival niet te krijgen (onbreekbaar, geen drop, geen recept). `ModCreativeTabs.DUNGEON`.
- Zijloot `chests/veil_ossuary` (D5 §6 → a): gewone kist, 2–4 trekkingen uit fakkels 3–8, brood 1–3, pijlen 4–12; eenmalig zolang de sectie-reset de kist niet terugzet (D5). `datagen/DungeonChestLoot`.
- Sluierlamp: opnieuw klikken (ook tijdens het flakkeren) herstart de 30 s; met een item in de hand steekt de klik de lamp aan (geen fakkel geplaatst); `fixed` reageert niet op klikken. `VeilLampBlock`.
- Sluierlamp: flakkeren = 6 stappen van 0,5 s, eerst gedimd (licht 6/12 om en om); uit = licht 2. Config `[dungeons.blocks]`.
- Sluierlamp: hangende variant (`hanging`) als je hem tegen een plafond zet, voor D5c's "hangend en staand". `VeilLampBlock.HANGING`.
- Geluid: aansteken `soul_escape` (toonhoogte 1,2), doven `candle_extinguish`; de haard zelf maakt geen geluid en toont geen melding (feedback bij D4). `VeilLampBlock`, `SealHearthBlock`.
- Sluiermist: `waterfall_mist`-deeltjes stromen uit de open zijkanten; glasachtig (geen vlakken tussen twee mistblokken). `MistBarrierBlock`.
- De drie blokken in `#wither_immune` en `#dragon_immune` (onbreekbaar zoals bedrock). `ModBlockTagsProvider.dungeonBlocks()`.

## D5c — textures

## D6 — sfeer

## D7 — encounters
