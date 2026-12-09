# Voorlopige keuzes dungeons (bevestigen bij de teststop, D8)

Elke stroom zet hier onder zijn eigen kopje wat hij met de aanbevolen optie heeft gebouwd terwijl een VRAAG uit zijn planbestand
nog open stond, en kleine keuzes die het speelgevoel raken. Eén regel per punt: wat, waarom, waar in de code/config.
Na de teststop gaan de bevestigde punten naar `docs/design/fase-4-zegelwachters-concept.md` en `02-beslissingenlog.md`.

## Overzicht (main)

## D1 — engine-kern

## D2 — kijklus

## D3 — ondergrond

## D4 — runtime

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
