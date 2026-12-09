# Voorlopige keuzes dungeons (bevestigen bij de teststop, D8)

Elke stroom zet hier onder zijn eigen kopje wat hij met de aanbevolen optie heeft gebouwd terwijl een VRAAG uit zijn planbestand
nog open stond, en kleine keuzes die het speelgevoel raken. Eén regel per punt: wat, waarom, waar in de code/config.
Na de teststop gaan de bevestigde punten naar `docs/design/fase-4-zegelwachters-concept.md` en `02-beslissingenlog.md`.

## Overzicht (main)

## D1 — engine-kern

## D2 — kijklus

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
  Volgens D1 ligt de sample op seed 20260930 bij de toegang (1144, 88, −1035), poortkamer (1214, 49, −1055), ~40
  dungeonchunks (x 1104–1247, z −1072…−1009); `open` (lucht onder open hemel bij de trapmond) is daar te verwachten.

## D4 — runtime

## D4b — displays

## D5 — De Onderkerk

## D5b — dungeonblokken

## D5c — textures

## D6 — sfeer

## D7 — encounters
