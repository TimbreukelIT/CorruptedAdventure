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

## D4 — runtime

## D4b — displays

## D5 — De Onderkerk

## D5b — dungeonblokken

## D5c — textures

## D6 — sfeer

## D7 — encounters
