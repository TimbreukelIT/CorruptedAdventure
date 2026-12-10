# D5c — textures en modellen van de dungeonblokken

Scope: `textures`. Worktree `P:/Projecten/Java/wt/f4-d5c`, branch `f4/dungeon-textures`, vanaf `f4/dungeon-int` met D5b.
Bron: besluit 3 (art direction: oud en edel, half aangetast, nooit speelgoedachtig), `31-concepten-grens-1-2.md` §0 "Beeld"
(licht alleen van zielkristal, koel wit-blauw, en kaarsen), plaat `docs/design/img/zegelwachter-grens1-2-de-sluierwachter.png`.

## 1. Doel en scope
De vanilla-placeholders van D5b vervangen door eigen modellen en textures, in de stijl van het Sluierklooster en de lantaarn van
de Sluierwachter:
- **`seal_hearth`**: lage stenen komfoor (12 × 8 × 12 px-model) met zegelrunen rond de rand en een zielkristalvlam (geanimeerde
  texture, 4–8 frames); een fijne witte corruptiescheur in de voet.
- **`veil_lamp`**: smeedijzeren kooi met zielkristal; drie toestanden: uit (doffe kooi, lege kristal), aan (wit-blauwe gloed),
  flakkeren (animatie met 2–3 helderheden). Hangend en staand model (nis en sokkel).
- **`veil_mist_barrier`**: doorschijnende, langzaam bewegende witte mist (geanimeerde texture, 16–32 frames, lage alpha),
  leesbaar als "dicht" maar niet als glas.

## 2. Bestanden en classes
- `tools/textures/dungeon_blocks.py`: genereert de PNG's (en `.mcmeta` voor animaties) reproduceerbaar uit code, zoals de
  bestaande generatoren in `tools/textures/`; paletten afgeleid van `soul_crystal_block` en de kloostersteen.
- `src/main/resources/assets/corruptedadventure/textures/block/{seal_hearth,seal_hearth_flame,veil_lamp_off,veil_lamp_on,
  veil_lamp_flicker,veil_mist_barrier}.png` (+ `.mcmeta`).
- Modellen: eigen elementen-modellen (komfoor, kooi) als handgeschreven of gegenereerde JSON onder `assets/.../models/block/`;
  de datagen-blockstates van D5b wijzen ernaar (alleen de modelverwijzing in de provider wijzigt; eigen blok in de provider).
- Blockbench MCP alleen als hij bereikbaar is (memory: localhost:3000); anders scripts.

## 3. Client/server-impact
Alleen assets. Geen code-pad op de server, geen payloads.

## 4. Tests
- `runData` schoon (texturepaden bestaan, ExistingFileHelper tevreden), output gecommit.
- Studio (`studio.sh template`-achtig of een kleine testopstelling): de drie blokken dag en nacht, lamp in drie toestanden, mist
  tegen een donkere gang; ≤ 6 shots in `build/test/shots/d5c-report/`, reviewer-agent kijkt naar "nooit speelgoed".

## 5. Definition of done
- [x] Zes (zeven) textures + animaties + modellen; generator reproduceerbaar (twee runs → zelfde bytes).
- [ ] Shots door main bekeken; `CODEBASE.md`-regel (generator, paden); `/code-review` (low); commits `textures: …`.

## 6. Open ontwerpvragen
- **VRAAG:** Vorm van de zegelhaard?
  - a. *(aanbevolen)* Lage komfoor (± ¾ blok hoog) met zielkristalvlam: leest als "site of grace" maar in kloostersteen.
  - b. Een zegelsteen in de vloer met een opstijgende lichtzuil (display), plat en subtiel.
  - c. Een kandelaar met kaarsen (huiselijker, minder herkenbaar als checkpoint).

## 7. Afhankelijkheden en omvang
Na D5b (blocknamen en states vast). Parallel met D5/D6/D7. Omvang **S**.

## Uitvoering (D5c, 2026-12-09)
- Eén generator `tools/textures/dungeon_blocks.py` schrijft de PNG's, de `.mcmeta`'s **en** de elementmodellen (zelfde
  constanten voor texture-indeling en uv's). `DungeonBlockModels` wijst met `getExistingFile` naar de modellen; alleen de
  mist blijft een datagen-`cube_all`. De oude gegenereerde haard- en lampmodellen zijn uit `src/generated` gehaald (anders
  dubbel in `processResources`). Blockbench niet gebruikt: de modellen zijn klein en zo reproduceerbaar.
- **Acht** textures in plaats van zes: `seal_hearth_top.png` (bovenaanzicht van rand, voet en asbed, zodat alles 16 × 16
  met 1 texel per modelpixel blijft) en `seal_hearth_glow.png` (het licht in de runengroeven en de ader, als emissive
  overlay: dezelfde vlakken nog eens, zoals de vanilla grasoverlay, uitgesneden behalve waar een groef of de ader licht).
- **Zegelhaard** (keuze a), na de feedback van main op de eerste shots: donker, verweerd steen in de tonen van de deepslate-
  en tufsteenwanden (geen zanderige kloostersteen meer); zwaarder silhouet: brede onderrand 14 × 1 × 14, voet 12 × 2,
  hals 10 × 1, kom 12 × 4 (massieve bodem met het asbed als bovenvlak, wanden 2 dik en 2 hoog); runen als fijne,
  onderbroken groeven met staven, licht oplichtend wit-blauw (emissive overlay), één groef loopt rond de hele kom; witte
  corruptie-ader (1 px, zwarte lippen, emissive) door onderrand, voet en hals aan noord- en zuidkant (gespiegeld) en op de
  onderrand; klein zielkristal (45°) in het asbed; vlam ongewijzigd (twee gekruiste vlakken tot de bovenkant van het blok,
  8 frames, 2 ticks, losse vonken).
- **Sluierlamp:** eigen model binnen de D5b-vorm: voetplaat, kooi 6 × 6 × 6 met spitsboogvensters (binnenpanelen
  zodat je de achterkant door het venster ziet), 45° gedraaid kristal met punt, dak, knop, ring (staand) of ketting
  (hangend, tot het plafond). `off`: doffe kooi, leeg grijs kristal met een wit haarscheurtje, niet lichtgevend; `on`:
  wit-blauw kristal, kooiranden vangen het licht; `flicker` (alleen de doffe stappen): 3 helderheden (0,18/0,38/0,6) in
  onregelmatige frametijden van samen ~11 ticks, zodat de 0,5 s-stap zelf ook stottert.
- **Mist:** koud wit-blauw palet (het warme sluierpalet werd 's nachts paars-grijs onder het warme bloklicht); golvende
  slierten breder dan hoog die langzaam stijgen en schuiven (naadloos per blok en per lus van 6,4 s), met meer contrast
  (alpha 148–232), dus de gang erachter blijft vaag; geen rand of glans (geen glas). "Dichter naar onder, lichter boven"
  geprobeerd als verloop per blok: in een poort van drie hoog gaf dat strepen, dus weer weg. Een verloop over de hele poort
  vraagt een blockstate (`docs/backlog.md`).

## Voorlopig (bevestigen bij de teststop)
- Zegelhaard: vorm a (lage komfoor), zoals aanbevolen. De corruptie-ader zit vast aan de **noord- en zuidkant** (het blok
  heeft geen richting). De brede onderrand steekt 1 px buiten de omlijning (`SealHearthBlock.SHAPE` 12 × 8 × 12; aanpassen
  is `blocks`, `docs/backlog.md`).
- Vlamhoogte: tot de bovenkant van het blok (8 px boven de rand), boven de vorm van 8 px uit; de D5b-deeltjes blijven erbij.
- Lamp `flicker`: de texture stottert ook binnen een doffe stap (3 helderheden); `on`/`fixed` zijn stil.
- Lamp `off`: kristal niet lichtgevend (de D5b-lichtwaarde 2 blijft de "gloed van de lege kooi"), met een wit haarscheurtje.
- Mist: dichtheid (alpha 148–232) en lus van 6,4 s; dikker of dunner is één getal in het script. Geen verloop over de
  poorthoogte (zie Uitvoering).

## Testresultaat (2026-12-09)
- Generator twee keer gedraaid: zelfde bytes (sha1 over alle 18 bestanden), ook na de feedbackronde.
- `runData` schoon (eerste poging faalde in `processResources` op de dubbele oude modellen in `src/generated`; die zijn
  weg, daarna groen). `compileJava` + `ClientIsolationTest` (2) groen.
- Eén clientsessie (studio-dimensies, eigen opstelling met `tick freeze`): `build/test/shots/d5c-report/`
  `1-night-overview.png`, `2-day-overview.png`, `3-night-lamps-hearth.png` (lamp flicker/aan/uit + haard),
  `4-night-mist-gate.png` (mistpoort voor een gang met een brandende lamp). Tussendoor: haard te bleek en te schoon (nu
  ouder en beroet), mist te doorzichtig en paarsig (nu dichter en koeler).
- Feedbackronde main (haard donker en zwaarder, runen als groeven, ader zichtbaar; mist kouder en minder egaal): tweede
  clientsessie, `build/test/shots/d5c-report/5-night-hearth-mist.png` (haard vóór de mistpoort, 's nachts). Clientlog
  zonder model- of texturefouten. De modellen staan in `src/main/resources`, dus geen nieuwe `runData` nodig
  (`DungeonBlockModels` ongewijzigd); eigen controle in plaats van een tweede review (afspraak met main).
