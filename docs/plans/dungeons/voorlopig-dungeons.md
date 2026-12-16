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
  Volgens D1 ligt de sample op seed 20260930 bij de toegang (1144, 88, −1035), poortkamer (1214, 49, −1055), ~40
  dungeonchunks (x 1104–1247, z −1072…−1009); `open` (lucht onder open hemel bij de trapmond) is daar te verwachten.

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
- (Deeltjes bij `dissolve` en de bewegingscurve: bevestigd 2026-12-10, zie D4b.md §9 en de beslissingenlog.)
- (Door een sluitende poort glippen tot de echte blokken er zijn: bevestigd 2026-12-10, zie D4b.md §9; nog voelen in de
  teststop, 6.5.)
- Geen eigen geluid: het startgeluid van de swap (zuiger of `args.sound`) blijft; geen klap aan het eind van het sluiten.

## D5 — De Onderkerk
- Alle VRAAG-punten in D5 §6 → a (glimp via torenvenster, lantaarn zweeft terug, achterpoort tralies + puin, uitworp bij de haard,
  geen roosters in de stortstrook, zijloot eenmalig per wereld). Details: `D5.md` "Voorlopig".
- Engine-haakjes V1–V3 (`DungeonBlueprint.furnish`, `sets`-producer in `PlanChecks`, expliciete `KEEP` schermt tegen de schil in
  `ShellPass`); geen "entry"-port op het klooster.
- Torenvoet = vrije wenteltrap (r 6) door de mistbron naar het poorthuis; poorthuis x ±4, hendel + haard bij het valhek (west).
- Glimp: smalle wenteltrap vanuit het poorthuis naar een getralied venster op y +21 in de westgevel (`TowerClimb`).
- Uitgang: boog 7 × 10 op een rug van +6 (`ViewArch`, eerste van 16 plekken, anders vlak achter de oevertrap); geen steilrandlogica.
- `fog.<regio>` = 0,75 × aandeel brandende lampen in die regio: alle lampen dunnen de mist tot een kwart, nooit helemaal weg (D6: dichtheid × (1 − waarde)).
- Mistregio's op D6's schaal: duiker/poorthuis 0,2, onderkerk/kapittel/knekelhuis 0,5, torenvoet 0,6, bron 0,8, geul `veil_low` 0,5; plus `valhek` (`veil_seep`, box = valhek) en `pluim` (`veil_plume`, 3 × 3 × 33 boven de duikermond).
- Adem van de bron: elke 20 s, 3 s waarschuwing, golf 2 hoog, blindheid 3 s + traagheid II 2 s (`[dungeons.veil]`).
- Lantaarn van de miniboss: deeltjesspoor kapittel → middenzuil (3 s), dan een vaste lamp; na een reset meteen terug.
- **Leerlamp in de duiker (2026-12-16, `f4/culvert-lamp`):** de lamp uit A6 staat in de achterwand van het bordes; hij dooft na
  30 s zoals de andere (A6: "zonder tijdsdruk"), dunt geen mist en zet geen vlag. Open vraag: lampen bij mistbron en
  torenvoet. Details: `D5.md` "Teststop: de les in de duiker".
- **Looprichting (vflip, teststop 2026-12-10), besloten (gebruiker, optie 1):** de plekzoeker neemt alleen plekken waar de
  duikermond aan de ring 1-kant ligt en de boog in ring 2 (beslissingenlog). Details: `D5.md` "Teststop: looprichting".

- **Trappen (teststop 2026-12-10, `f4/dungeon-stairs`):** besloten door de gebruiker (beslissingenlog 2026-12-10): slabspiralen
  16 per omwenteling, muurtjes op een stoeprand. Niets meer voorlopig; zie `D5.md` "Teststop: trappen".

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
**Besloten (gebruiker 2026-12-10, niet meer voorlopig; in `02-beslissingenlog.md`):** geluid (lage wind + druppels), mistkleur
gedimd met het licht, pluim dag en nacht met gloed, `syncRange` 128. Details in `D6.md` §8.
- **Geluid → vanilla:** loop `ambient.soul_sand_valley.loop` (volume 0,35, toonhoogte 0,7: "lage wind") in `veil_mist`, plus verre
  druppels (`pointed_dripstone.drip_water`, elke 3–8 s op 6–14 blokken); de vanilla grot-mood speelt gewoon mee. Een regio met een
  eigen `ambient` speelt die (0,5, toonhoogte 1). `FogProfiles`, `DungeonAmbience`. *(besloten)*
- **Mistkleur:** wit-grijs (0,80/0,82/0,85), gedimd door het licht bij de camera: donker 0,30, bij vol licht 0,85; in de mist
  `veil_mist` gaat de fogkleur 90 % die kant op, in `veil_low` 50 %. `DungeonFog`, `FogMath.DARK/BRIGHT`. *(besloten)*
- **Pluim:** dag en nacht, met een minimaal bloklicht 8 (baken in het donker; overdag zwak tegen de lichte lucht);
  `veil_plume`-regio = de kolom. *(besloten)*
- **Pluim op ~150 en `syncRange`:** default `[dungeons] syncRange` 128 (bouwt dint-finish op `f4/dungeon-int`). *(besloten)*

Nog voorlopig:
- **Geulmist voor wie het zegel brak (VRAAG §6) → a:** gelijk voor iedereen tot fase 5; geen extra sync.
- **Dichtheid → zicht:** zicht = 20 × (1 − density), minimaal 2 (0,2 → 16, 0,5 → 10, 0,6 → 8, 0,8 → 4); far = 2,3 × zicht
  (conventie van de arenamist); de lampen dunnen met de waarde `fog.<regio-id>` (0–1): density × (1 − waarde). `FogMath`.
- **`veil_low`:** geen muur maar een waas: far 3 × die van dezelfde density, near op 45 % daarvan, plus kniemist die van de
  dichtstbijzijnde seep af stroomt.
- **Mistsluiers in `veil_mist`:** een paar vage plukken rond je, ook net binnen een mistregio vóór je (de camerafog begint pas als
  je erin staat). Mistdeeltjes met eigen zachte sprites `dungeon_mist_0..3` (16 px).

## D7 — encounters
Besloten door de gebruiker (2026-12-10, niet meer voorlopig; zie D7.md "Besluiten" en de beslissingenlog):
- **Lantaarndrager: flits + broeders oproepen (b).** Geen slag van hem: zijn aanval is de flits; als die iemand verblindt, roept
  hij 2 broeders op. Die tellen mee voor de caps en worden bij reset en sweep weggehaald. Ze komen niet terug als hij dood is (once).
- **Mistgeboren lantaarn blijft zichtbaar (a).** In de mist zie je van de Lantaarndrager alleen zijn zwevende zielslantaarn;
  de broeders dragen niets.
- **Geen patstelling achter een zuil (main, review D7).** Raakt een mob van een lopend gevecht zijn doelwit kwijt (de
  vanilla-doelkeuze laat een onzichtbare speler na ~3 s los), dan geeft de encounter hem in `poll` de dichtstbijzijnde
  speler van zijn sectie terug. Dat geldt voor de Lantaarndrager en ook voor de broeders.

Voorlopig (bevestigen bij de teststop):
- **Uitwerking van het oproepen:** alleen na een flits die minstens één speler verblindde (wie achter een zuil staat, ziet
  niets en er komt niets). Opgeroepen worden er `summonCount` (2), zoveel als de caps toelaten: 4 tegelijk solo, en ze tellen
  ook voor de 40 per run. Ze verschijnen twee à drie blokken van hem af, op vrije vloer (ook een plaat of tapijt) die hij ziet, met wolk, zielvlammen
  en een zucht. Ze vallen meteen de dichtstbijzijnde speler aan. Valt hij, dan vergaan zijn broeders in mist
  (`EncounterEffects.faded`), zodat de vlag `miniboss.lanternbearer.dead` direct komt. `EncounterSystem.summon`,
  `SummonSpots`, `DungeonMob.requestSummons`.
- **Zonder slag loopt hij alleen:** hij loopt tot hij zijn doelwit binnen `keepRange` (10) ziet en blijft dan staan.
  `KeepInSightGoal`. Zijn schade komt dus van zijn broeders en de blindheid.
- **Ook de mistgeboren broeders gloeien zichtbaar:** hun gloed vóór een slag (zielvlamdeeltjes) is ook in de mist te zien.
  `Mistborn`.
- **Lichtcirkel:** horizontaal binnen `sightCircleRadius` (5) van de lamp en even ver omhoog/omlaag; ook een flakkerende lamp
  houdt vast. Een slag in de mist geeft een wolkje en een zacht geflapper (vanilla speelt zijn "geen schade"-geluid).
  Omgevingsschade (val, lava, `/kill`) gaat wel door. `Mistborn.inLight`, `Mistborn.onIncomingDamage`.
- **Slag van de broeder:** 12 ticks gloed (kap: zielvlammen, lage zucht van `soul_escape`, armen omhoog) met de richting
  vastgezet bij de start, dan een slag in een boog van 120° tot 2,5 blokken (zijwaarts of achteruit stappen ontwijkt hem),
  5 schade, 1,5 s stil, op z'n vroegst 3 s na de vorige start. `TelegraphedMeleeGoal`, `[dungeons.encounters.brother]`.
- **Flits:** 20 ticks heffen (zielvlammen en `end_rod` bij de lantaarn, vijf stijgende `chime`-tonen), dan flits (`flash` +
  klok + knal): blindheid 3 s voor wie binnen 16 de lantaarn ziet, geen schade; 1,5 s stil; op z'n vroegst 12 s na de vorige.
  `LanternFlashGoal`.
- **Omen vóór elke spawn:** 20 ticks wolk en zielen die op het spawnpunt aanzwellen, één zucht en het trial-spawnergeluid aan
  het begin; bij de start een lage "detect"-roep. `EncounterEffects`.
- **Beeld (torenvoet, `veil_brother_statue`):** staat al vóór het betreden roerloos, zichtbaar en onkwetsbaar in zijn nis
  (geen mistregel); bij ACTIVE 20 ticks steengruis + slijpgeluid, dan wakker en mistgeboren. Het beeld is de eerste golf.
- **Golven:** 3 s rust tussen twee golven (`waveDelayTicks` 60); een golf komt in stoten zolang de cap ruimte laat.
  Basisgrootte = aantal spawnpunten. Broeders +1 per extra speler; generiek (`sample`) +30 % mobs (naar boven) en +20 % HP
  per extra speler; de Lantaarndrager altijd één, +20 % HP per extra speler. Caps: 4 tegelijk solo, +2 per extra speler,
  nooit meer dan 10; 40 per run.
- **Leiband:** een dungeonmob die > 3 blokken buiten de dungeon komt, verdwijnt in mist en staat weer op zijn spawnpunt.
  Wie de dungeon uit vlucht, wordt dus niet achtervolgd.
- **Wie telt:** creative- en spectatorspelers starten geen encounter en worden niet aangevallen; de piek van de sectie (D4)
  telt wel elke aanwezige speler, dus een creative-toeschouwer vergroot de golf (alleen dev).
- **Vrede (peaceful):** vanilla haalt monsters meteen weg, dus gewone encounters ruimen zichzelf op en hun poorten gaan open
  zonder gevecht. De eenmalige miniboss niet meer: zie het besluit bij D8 hieronder.
- **Miniboss-balk:** wit, titel "De Eerste Lantaarndrager", voor de spelers in zijn sectie en iedereen binnen 24 blokken.


## D8 — integratie (koppeling)
- (Besluiten van de gebruiker na D8, 2026-12-10, zie D8-uitkomst.md §4b en de beslissingenlog: de eenmalige miniboss telt
  op Vredig niet als verslagen en wacht tot de moeilijkheid hoger is; eerst mergen, het determinisme rond het Sluierklooster
  apart uitzoeken (bleek vanilla-gedrag, geen modfout); vóór D9–D11 vooraf plannen buiten de serverthread.)
- Onderkerk 2 + 2: D7 maakt per golf zoveel broeders als er spawnpunten zijn (+1 per extra speler). De spec heeft daarom 2
  punten (was 4, dat gaf solo 4 + 4): de hoeken (−11, −9) en (11, 9), weg van de voet van de duikertrap (−10, +11). Beide
  golven komen uit dezelfde twee hoeken. `VeilDungeonBlueprint.encounters`.
- Sluierpoort beweegt (D4b): `slide:0,6,0:50`, de tralies schuiven in 2,5 s helemaal omhoog de muur in. Valhek (ook 6
  hoog) na de D8-review `slide:0,6,0:40` in plaats van D5's `0,5,0`: anders bleef de onderste rij tralies in de opening
  staan en verdween die aan het eind in één keer. `VeilDungeonBlueprint.mechanisms`.
- **Trappen, kopruimte en opstap (`f4/stair-headroom`, 2026-12-16):** de duiker volgt de geulbodem (op laag land staat het
  portaal vrij in de geul met één trede omlaag ervoor, op hoog land neemt een vijfde open trede de eerstvolgende bodemtrede);
  de borstwering bij de torenvoet loopt door tot aan de poorthuis-trap; de brondeur is 4 hoog. Open keuze: de brondeur loopt
  door de NO-verhoging van de mistbron. Details: `D5.md` "Teststop: trappen", vervolg.
