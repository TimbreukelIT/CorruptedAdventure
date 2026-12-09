# Voorlopige keuzes dungeons (bevestigen bij de teststop, D8)

Elke stroom zet hier onder zijn eigen kopje wat hij met de aanbevolen optie heeft gebouwd terwijl een VRAAG uit zijn planbestand
nog open stond, en kleine keuzes die het speelgevoel raken. Eén regel per punt: wat, waarom, waar in de code/config.
Na de teststop gaan de bevestigde punten naar `docs/design/fase-4-zegelwachters-concept.md` en `02-beslissingenlog.md`.

## Overzicht (main)

## D1 — engine-kern
- **Variatie per seed (VRAAG V4) → a:** vaste missiegraaf per grens; alleen de inbedding past zich aan het terrein aan
  (`Embedder.firstFit`, ≤ 16 pogingen in vaste volgorde, dan een vaste fallback, geteld in `Embedder.fallbacks()`).
- **Verval (VRAAG §2.6) → a:** vast per lokale positie: `WritePass` zaait per voxel met `Mth.getSeed(x, y, z)` (lokaal) en de
  `weather`-/`towardsExit`-velden van `DungeonStyle` hangen niet van de seed af.
- **Passvolgorde** wijkt af van D1.md §2: Carve → Structure → **Shell** → Light → Connect → **Blend → Write**. De schil komt ná de
  modules, zodat hij om hun muren heen ligt (prioriteit 0, overschrijft nooit); de blend vóór het schrijven, zodat de trapmond over
  de helling komt en niet eronder verdwijnt.
- **Schil:** Chebyshev-afstand vanaf elke gezette voxel; 2 dik, 3 onder lokale y −9; alleen geschreven onder de natuurlijke grond
  en waar de wereld geen eigen vaste grond heeft (dan blijft het eigen gesteente, anders `Strata`). Rollenbuffer-marge 4 (niet 1),
  zodat schil en verbindingen aan beide kanten van een chunkrand gelijk uitvallen.
- **Sample-ligging:** het Sluierklooster heeft nog geen `entry`-poort, dus de sample hangt **vóór** de tempel (12 voorbij de
  verste `protect`-box, zijwaarts naar lokaal −X), niet onder het klooster (daar ligt het bed van `VeilCollapse`). Met een
  `entry`-poort hangt hij aan die poort.
- **Sample-diepte:** de toegangstrap daalt 24 (1 per tree, 26 lang), zodat er op vlak land ≥ 6 rots boven elke ruimte ligt.
- **Spawns:** `spawn_overrides` van de tempelstructuren hebben `"bounding_box": "full"`; met het dungeon-piece in dezelfde start
  krijgt het hele dungeongebied dus geen natuurlijke monster-/dierspawns. Gewenst voor D7 (eigen encounters); ter bevestiging.
- **Contracttoevoegingen** (gemeld aan main): `Shape.Prism` stijgt over `length − 1` (de laatste sectie ligt precies `rise` hoger,
  gelijk aan de treden); `Element.extent()`; `DungeonBlueprint.style()` (default `DungeonStyle.standard()`); `Voxel.with(..)`,
  `isFullSolid()`; `Role.solid()`/`open()`; `Form` ongewijzigd; `RoleBuffer` implementeert `Sink` niet zelf (Java verbiedt een eigen
  member-interface) maar geeft `sink()`.
- **devSample:** `[dungeons] devSample` in de common config (leeg of een wachternaam); alleen voor ontwikkeling, standaard leeg.

## D2 — kijklus

## D3 — ondergrond

## D4 — runtime

## D4b — displays

## D5 — De Onderkerk

## D5b — dungeonblokken

## D5c — textures

## D6 — sfeer

## D7 — encounters
