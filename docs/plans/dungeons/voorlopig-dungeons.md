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

## D4 — runtime

## D4b — displays

## D5 — De Onderkerk

## D5b — dungeonblokken

## D5c — textures

## D6 — sfeer

## D7 — encounters
