# Voorlopige keuzes dungeons (bevestigen bij de teststop, D8)

Elke stroom zet hier onder zijn eigen kopje wat hij met de aanbevolen optie heeft gebouwd terwijl een VRAAG uit zijn planbestand
nog open stond, en kleine keuzes die het speelgevoel raken. Eén regel per punt: wat, waarom, waar in de code/config.
Na de teststop gaan de bevestigde punten naar `docs/design/fase-4-zegelwachters-concept.md` en `02-beslissingenlog.md`.

## Overzicht (main)

## D1 — engine-kern

## D2 — kijklus

## D3 — ondergrond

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

## D5c — textures

## D6 — sfeer

## D7 — encounters
