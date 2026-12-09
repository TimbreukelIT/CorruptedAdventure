# 31 — Drie dungeonconcepten voor grens 1→2: De Sluierwachter (2026-12-09)

Concept-opdracht voor de sparring. Dit document bevat geen besluiten, wel drie duidelijk verschillende opties en een
aanbeveling.

Gebaseerd op:
- `00-brief.md`, onderzoek 01–09, 20, 21, 30 en `_raw/`;
- `docs/design/fase-4-zegelwachters-concept.md` (hieronder "besluit N") en de plaat
  `docs/design/img/zegelwachter-grens1-2-de-sluierwachter.png`;
- `docs/research/boss-motion/m1-sluierwachter.md`;
- de tempelcode in `wt/f4-wint` (`temple/veil/*`, `entity/warden/veil/*`), alleen gelezen;
- `wt/f4-wint/docs/plans/fase-4/W1.md` en `voorlopig-zegelwachters.md` ([VZ]);
- de screenshots in `wt/f4-w1/build/test/shots/w1-report/`.

Labels: **[feit]** staat in code, doc of screenshot (met pad). Al het overige is eigen ontwerp of afleiding.

## Samenvatting

1. **A — De Onderkerk** gaat *omlaag*.
   - De voorpoort is dicht en er stroomt mist onder het valhek uit.
   - Je komt binnen via een oude duiker in de geulbodem en loopt onder het hof door: onderkerk, kapittelzaal, mistbron.
   - Via de voet van de klokkentoren klim je naar het poorthuis en opent daar de voorpoort van binnenuit.
   - Gimmick: **licht maakt vast**. Vaste lampen; mistwezens zijn alleen raakbaar in hun lichtcirkel.
2. **B — De Sluiergeul** gaat *langs*. De geul zelf wordt een ommuurde processieweg van ~80 blokken met vier staties,
   cellen en een brug. Een klok laat de mist stijgen als een getij. De zegelsokkels liggen verspreid over de staties.
3. **C — Het Hoogklooster** gaat *omhoog*. De ring 2-oever wordt een rotsrug (tafelberg) met een uitgehouwen klooster. Je
   draagt licht door mistsluiers, steekt over een gebroken brug hoog boven de mistrivier naar de klokkentoren en verlaat
   de tempel boven op de rand, met zicht op ring 2.
4. Alle drie passen in **één structure-start (±112)**: A en B binnen de huidige bereikbox, C vult de −x-kant tot −78.
   Alle drie halen **9–11,5 min** zonder boss.
5. Elk concept krijgt wat nu ontbreekt: een **doorloop-uitgang naar de ring 2-kant (−x)**, een zegelhaard en een
   shortcut-lus.
6. **Aanbeveling: A**, met twee leningen: van B de klok als waarschuwingstaal, en van C een lage rug onder de
   uitzichtboog, zodat de onthulling op elke seed boven de mist uitkomt. A past in de box, houdt de arena en besluit 4
   heel, leert beide bossfases en legt het fundament (schil, dieptefog) dat de andere grenzen ook nodig hebben.

---

## 0. Uitgangspunten (gedeeld door A, B en C)

**Assenstelsel** (afleiding uit `VeilCloisterLayout`, `VeilCloisterDesign` en `SpotContext.inward`, nagerekend):
- De oorsprong is het midden van het hof. y 0 is de eerste luchtlaag boven de hofvloer; de vloerblokken liggen op y −1.
- **+z = voorkant** (klokkentoren boven de voorpoort) en −z = achterkant (apsis). De geul loopt langs z, dus langs de grens.
- Het klooster draait met `inward(...).getClockWise()`. Daardoor is **+x de ring 1-oever (naar het wereldmidden) en −x de
  ring 2-oever**.
- In alle plattegronden: links = −x (ring 2), rechts = +x (ring 1), boven = +z.

**Huidige tempel [feit, `temple/veil/*`, `W1.md`]:**

| Onderdeel | Maat |
|---|---|
| Hof | 39 × 39 (`COURT` 19), zuilen op ±20, buitenmuur ±23 (47 × 47); tribune y +6, dak y +12 |
| Sokkels | op (±11, ±11); in fase 2 lichtcirkels met straal `sightCircleRadius` (5) (`VeilFight.java:268`) |
| Poorten | voor z +23 en achter z −23; 5 breed × 6 hoog, tralies |
| Klokkentoren | x ±5, z +23…+28, top y +33; vensters op y 9–10, 15–16 en 20–21 |
| Instortstrook | 9 × 31 (x ±4, z ±15); valt 6 diep naar de oude bedding (y −7) |
| Geul | bodem y 0 tot \|z\| 33, daarna helling 0,3 tot het land (+14) bij \|z\| ≈ 79 (`VeilGully.height`). Rond de tempel ~50 breed; daarbuiten een kloof van ~8–17 breed die tot ±18 slingert |
| Aardverschuiving | tegen de −x-muur (ring 2-kant), tot 9 hoog; je kunt het hof in springen, maar niet terug |
| Bijgebouwen (`VeilOutworks`) | lantaarnkapel x +24…+32, z −15…−5; ingestorte vleugel x +24…+34, z +3…+19; dakloze kapel x −29…−24, z +5…+13; apsis x +7…+17, z −30…−24; torenstomp x +13…+20, z +24…+30 |
| Hoogte | oorsprong = mediaan van 9 oeverpunten − 14, minimaal Y 40; in de praktijk ~Y 65+ (21 §2.3) |
| Bereik en bescherming | bereik ±78 (x) × ±111 (z), hard maximum ±112 (`TempleLayout.MAX_REACH`); beschermd ±35 × ±33, y −24…+42; uitworp op (0, 0, +31) |
| Plekzoeker | zoekt de vlakste droge plek binnen ±32 van de grenslijn (`VeilSiteFinder`, 21 §2.2) |

**Terrein [feit, 21 §2]:**
- Onder de tempel: vanilla-grotten, carvers en aquifers, met ~105–140 blokken rots.
- Ring 2 begint met vlaktes (Y 66–74) of het plateau (Y 125–139); de overgang is steil, tot ~75 hoog. De hoodoovloer
  (Y 85–91) heeft een steilrand van ~45. Tafelbergen en hoodoos van 15–45 hoog horen bij ring 2.
- Op de overzichtsshot staan aan de ene kant al ring 2-hoodoos op oranje zand en aan de andere kant een meer
  (`w1-report/4_overview.png`).
- *Afleiding:* ring 2 ligt aan de −x-kant op ~30–100 blokken. Of er binnen ±78 een echte steilrand staat, verschilt per seed.

**Mist [feit, `00-brief.md`, plaat]:**
- De grensmuur 1→2 (fase 5) wordt witte mist.
- De plaat laat de bron bij het klooster zien: een poort in de oude bedding waar de mist als een rivier uitstroomt, en een
  klokkentoren die boven de mist uitsteekt.
- Bestaande techniek: `VeilMistFog` (client-fog met serverstaat) en lage mist die afhangt van de camerahoogte
  (`client/weather/Ring4SkyState`, `MISTS`; [feit, `CODEBASE.md`]).

**Het gevecht nu [feit, VZ, `m1-sluierwachter.md`], HP 400:**
- **Fase 1:** zwaai, steek en lantaarnflits. De flits verblindt alleen bij zichtlijn, dus achter een zuil ben je veilig.
- **Fase 2 (60 %):** mist vult het hof (zicht ~3). Hij is alleen raakbaar in de lichtcirkels van de sokkels, en zijn
  lantaarn licht op vóór een slag.
- **Fase 3 (30 %):** het borstzegel breekt, de strook stort in en 5 zuilen breken.
- m1 stelt een gloed 12 ticks vóór het verschijnen voor.

**Doelen** (opdracht; 08 §5): 8–12 min zonder boss; 1 mechaniek en 1 vijandsoort; een zwakke miniboss met 1 mechaniek;
1 zegelhaard; 1–2 optionele vallen of zijkamers. 30 V3a stelt voor 1→2 korter voor (5–8 min); per concept staat wat er
dan wegvalt.

**Gedeelde bouwstenen** (uit 30, in alle drie nodig):
- *zegelhaard* per speler (respawn via `PlayerRespawnPositionEvent`; het bed blijft behouden);
- *encounter-nodes*: trigger bij betreden, schaal per speler in de zone, reset als de tempel leeg is; vrije spawns blijven
  uit;
- *regiofog* via een gesynct regiopakket, en *mechanismen* als blokwissel + display;
- een *rotsschil* van 2–3 blokken plus feature-guard, en een *verbod op parel en chorus*;
- de *valregel*: een diepe val geeft uitworp naar de laatste haard, zonder dood of itemverlies;
- *hybride staat*: shortcuts gedeeld en blijvend; encounters resetten.

Vijanden zijn `mobs`-werk dat nog niet gespard is. Tot dan zijn het placeholders, bijvoorbeeld een vanilla zombie met
onzichtbaarheid buiten het licht.

**Beeld** (geldt voor alle drie): oud, voornaam, half bedorven, nooit speelgoed.
- Gewelven ≥ 7 hoog en zuilen van 2 × 2 of 3 × 3.
- Steenbrokken, andesiet, tufsteen en diepsteen in de diepte, dood hout, spinrag, beenblokken.
- Licht alleen van zielkristal (koel wit-blauw) en kaarsen.
- De corruptie-ader (zwarte scheur met wit licht, `VeilCloisterBlocks.java:163`) komt per ruimte één keer terug en wordt
  breder naarmate je dieper of hoger komt.
- Per ruimte één verhaalscène, zonder tekst (30 V24a).

| | A Onderkerk | B Sluiergeul | C Hoogklooster |
|---|---|---|---|
| Richting | omlaag, onder het hof | langs, de geul zelf | omhoog, de ring 2-oever in |
| Kern | licht maakt vast (vaste lampen) | het getij van de mist (klok) | gedragen licht (zien en gezien worden) |
| Sokkels (30 V7) | a: blijven in de arena | b: verspreid over 4 staties | c: arena + binnenslot met lampen |
| Uitgang naar ring 2 | Sluierpoort in de −x-muur, oevertrap | achterpoort, achtergeul buigt naar −x | abtstrap naar de bovenpoort op de rug |

---

## Concept A — "De Onderkerk" (de mistbron onder het klooster)

### A1. Pitch

Het klooster is een deksel op de plek waar de mist geboren wordt. De voorpoort is dicht en braakt mist. Je gaat via een
oude duiker in de geulbodem onder het hof door, langs onderkerk en kapittelzaal naar de mistbron, en klimt door de voet
van de klokkentoren naar het poorthuis, waar je de voorpoort van binnenuit opent. Na de overwinning opent in de
ring 2-muur de Sluierpoort, en een trap over de aardverschuiving brengt je naar een boog met zicht op ring 2.

**Gevoel:** afdalen in stilte, en licht is veiligheid die opbrandt. Het Souls-moment is de hendel in het poorthuis: het
valhek gaat op en je staat weer bij de poort waar je begon.

**Beeld:** een lage, zware romaanse onderkerk vol zuilen; de bron als een rond doopvont van 17 breed waar mist uit
opwelt; botten van monniken die zich lieten inmetselen.

### A2. Ruimte

```
 A — bovenaanzicht, schematisch (~1 teken = 4 blokken). Links -x = ring 2, rechts +x = ring 1, boven +z.

   z +111    .    .    .    .    .    .    \  /    .    .    .    .    .     geul begint (bodem = land +14)
   z  +79    .    .    .    .    .    .    |~~|    .    .    .    .    .     kloof 8-17 breed, mistrivier ~
   z  +44    .    .    .    .    .   ___[D]~~~\___ .    .    .    .    .     D  duikermond, bodem y +3
   z  +28    .    .    .    .    .   |   [TT]s    |    .    .    .    .     TT toren (valhek dicht), s stomp
   z  +23    .    .    .    .    .   ##### P #####     .    .    .    .     P  binnenpoort
   z   +9    .    .    .    .    .  K#            #VV  .    .    .    .     K dakloze kapel, VV vleugel
   z    0   [U]<====== oevertrap ===S#  HOF 39x39 #    .    .    .    .     S  Sluierpoort (nieuw)
   z   -9    .    .    .    .    .   #            #LK  .    .    .    .     LK lantaarnkapel
   z  -23    .    .    .    .    .   ##### A #####     .    .    .    .     A  achterpoort (blijft dicht)
   z  -79    .    .    .    .    .    .    |  |    .    .    .    .    .     achtergeul (ongewijzigd)
            x -76      -52       -28  -23   0   +23  +41          +76

 A — ondergronds, schematisch (~1 teken = 2 blokken); y = vloer t.o.v. de hofvloer

   z +44                          [D]                       duikermond y +3
   z +34                           \\   duiker 5 -> 3 breed, 6 -> 4 hoog, daalt naar y -20
   z +25                   [TV]     \\  (loopt ~12 boven de bron: een rooster geeft de eerste blik)
   z +21              ((  MISTBRON y -35  ))                Ø 17, 11 hoog
   z +12                    \\ wenteltrap
   z +11      +======+=========[M]====[d]=+                 M  mistpoort (L3), d  binnenkomst duiker
   z   0      |  KH  |   ONDERKERK y -20  |==L2==[ KAPITTEL y -20 ]   onder de lantaarnkapel
   z -11      +======+====================+      [ 15x15, 9 hoog ]
              x -33   -25   -15       0   +15   +24 ...... +38
              KH = knekelhuis (optioneel) · TV = torenvoet, wenteltrap y -24 -> 0
```

```
 A — lengtedoorsnede langs de geul (x ~ 0); y t.o.v. de hofvloer

  +33                               /\ klokkentoren
  +14  land ‾‾‾‾\___                ||                                          ___/‾‾ land
   +3               \__[D]____      ||                                 ______/  achtergeul
    0                   \\    ‾‾‾‾[TT]P|_______________ HOF ______________|A
   -8                    \\     ‖      |______[ stortstrook: bedding ]_____|
  -12                     \\    ‖      +======= plaat >= 4 blokken ========+
  -20                      \\___‖__[M][============ ONDERKERK (7 hoog) ============]
  -24                         (TV‖)
  -35                   [___ MISTBRON ___]
  -38  ..... schil 3 dik om alles onder y -9 ..............................................
        z: +111      +44     +28 +23               0                     -23       -79

 A — dwarsdoorsnede bij z ~ 0 (uitgang)
         ring 2 (-x)                                                    ring 1 (+x)
  +20   [U]  uitzichtboog op een lage rug
  +14  __\____ oevertrap ____                                     _________ land
   +6               \___     \==gal==|                |==gal==|__/
    0                    \____S______|_____ HOF ______|_______[LK]
  -20       [KH]====================[====== ONDERKERK ======]====[KAPITTEL]
         x: -60    -45     -33  -23            0             +23  +24..+38
```

**Maten:**
- *Duiker:* mond 5 breed × 6 hoog in de geulbodem bij z +44 (bodem y +3); na 10 blokken 3 × 4. ~40 lang, met trappen en
  bordessen van y +3 naar y −20; komt bij (x −10, z +11) in de onderkerk uit.
- *Onderkerk:* 31 × 23 (x ±15, z ±11), vloer y −20, 7 hoog, drie beuken met 2 × 6 zuilen van 2 × 2 en een middenzuil
  onder het beeld. Het plafond (y −12…−9) laat minstens 4 blokken rots onder de stortstrook (y −8).
- *Kapittelzaal:* 15 × 15 × 9, x +24…+38, z −15…−1, onder de lantaarnkapel; 6 zuilen.
- *Knekelhuis (optioneel):* 9 × 21, x −33…−25, z −10…+10, onder de aardverschuiving; valkuil 4 diep.
- *Mistbron:* rond, Ø 17, middelpunt (0, +21), vloer y −35, 11 hoog; wenteltrap van de mistpoort (y −20) omlaag.
- *Torenvoet:* wenteltrap van 7 × 7 om een mistschacht van 3 × 3, van y −24 tot y 0, onder de toren (z +23…+28).
- *Poorthuis:* de torenvoet tussen valhek (z +28) en binnenpoort (z +23), plus twee zijkamers van 5 × 5 in de
  tribunevleugels.
- *Uitgang:* Sluierpoort in de −x-muur (z −2…+2, 5 breed, 7 hoog); oevertrap 3 breed, y 0 → +14 over x −23 → −45; een
  lage rug van +6 met de uitzichtboog (7 breed, 10 hoog) bij x ≈ −60.
- *Grootte:* x −64…+41, z −79…+111, y −38…+42, dus binnen ±112. De beschermde box groeit tot x −64…+41, z −33…+48,
  y −41…+42.

### A3. Omgeving

- **Geul:** de bestaande geul is de aanloop. De duikermond ligt waar de smalle kloof overgaat in de brede bedding: je
  stapt zichtbaar van buiten de grond in.
- **Mist:** de rivier van de plaat. Ze stroomt onder het valhek uit en ligt als een laag tot de knie in de geul
  (deeltjes + lage fog). Binnen wordt ze dichter met de diepte: zicht 16 in de duiker, 10 in de onderkerk, 4 in de
  mistbron. De bron is de wortel van de witte muur van fase 5; dat vertelt het verhaal zonder tekst.
- **Steilrand:** speelt in de dungeon geen rol. De uitzichtboog staat op een lage, eigen rug van ring 2-kloofsteenlagen
  (rood, oranje, crème) die opgaat in het terrein (besluit 14 en 18). Ligt er binnen ~70 blokken een echte steilrand, dan
  staat de boog aan de voet ervan en kijk je er langs omhoog.
- **Zicht op ring 2:** bewust alleen aan het eind, als beloning. Binnen geldt eerst zien, later bereiken: het beeld door
  het valhek.

### A4. Aanloop

- **Landmark:** de klokkentoren (top +33) steekt boven de vlakte uit (`w1-report/2_arrival_side.png` [feit]). 's Nachts brandt
  zielkristallicht in de klokkenkamer, en een witte mistpluim stijgt uit de geul (deeltjeskolom, ~150 ver te zien).
- **Compressie:** de kloof van z +79 → +44 (8–17 breed, wanden tot 14, de mistrivier tegen je in), daarna de duiker
  (5 → 3 breed, plafond 6 → 4, steeds donkerder).
- **Drempelreeks:**
  1. Het gesloten valhek: door de tralies zie je het slapende beeld en de donkere sokkels (Stormveil: hoofdpoort dicht,
     zijroute).
  2. De duikermond: van daglicht naar donker.
  3. De binnenpoort van het poorthuis naar het hof, met de haard er vlak voor.

### A5. Dungeon-graaf

```
 [1 Geul] --> [2 Voorpoort: valhek dicht, zicht op het beeld]
    |                ^
    v                | L1 hendel (alleen van binnen) = shortcut
 [3 Duiker: leer]    |
    v                |
 [4 Onderkerk: hub] --(optioneel)--> [5 Knekelhuis: val, verhaalscene]
    |  \
    |   +--L2: 2 lampen tegelijk--> [6 Kapittelzaal: miniboss]
    |                                   | sleutel: zijn lantaarn terug op de middenzuil
    |                                   v  -> de lampen van de onderkerk branden blijvend, M lost op
    +--L3 mistpoort ------------> [7 Mistbron] --> [8 Torenvoet] --> [9 Poorthuis: HAARD + hendel L1]
                                                                          v  binnenpoort (drempel)
                                                                   [ARENA: 4 sokkels, als nu]
                                                                          v  eerste winst
                                                      [10 Sluierpoort -> oevertrap -> uitzichtboog]
```

- **Sloten en sleutels:** L1, het valhek, opent met een hendel in het poorthuis (Souls-shortcut). L2, de kapitteldeur,
  opent als 2 lampen tegelijk branden. L3, de mistpoort, lost op als de miniboss verslagen is. Alles is gedeelde
  dungeonstaat; er zijn geen items (besluit 8).
- **Lus:** poorthuis → valhek → geul → duiker. Daarna loopt iedereen, ook helpers, in 30 s van de geul naar de haard.
- **Checkpoint:** de zegelhaard in het poorthuis. Wie in de arena sterft, respawnt bij de haard en staat dus buiten
  (besluit 6 blijft).
- **Sokkels:** blijven in de arena (besluit 4 ongewijzigd).
- **Tijd:** geul 1:00, voorpoort 0:30, duiker 1:00, onderkerk 2:00, kapittelzaal 2:00, mistbron 1:30, torenvoet en
  poorthuis 1:00. Samen **9:00**; met het knekelhuis +1:30. Voor 5–8 min (30 V3a) valt het knekelhuis weg en vecht je de
  miniboss in de onderkerk.

### A6. Kern-gimmick: "licht maakt vast"

- **Leren (duiker):** één sluierlamp in een bocht. Een broeder zweeft doorschijnend in de mist; wapens gaan erdoorheen. Je
  steekt de lamp aan (rechtsklik, gratis): een cirkel met straal 5, en de broeder wordt raakbaar zodra hij erin komt. Eén
  vijand, traag, zonder tijdsdruk.
- **Variëren:**
  - *Onderkerk:* lampen branden 30 s en flakkeren 3 s voordat ze doven. De kapitteldeur opent alleen als 2 lampen
    tegelijk branden (12 uit elkaar: met twee spelers, of solo snel). Broeders komen in paren.
  - *Kapittelzaal:* de miniboss voegt de flits toe (zie A7).
  - *Mistbron:* de bron ademt (val), en je vecht op verhogingen.
- **Toetsen in het gevecht:** fase 1 (flits, zuil als dekking) is geleerd in de kapittelzaal. Fase 2 (alleen raakbaar in
  cirkels met straal 5, lantaarn licht op vóór de slag) is geleerd in duiker en onderkerk. Dezelfde regel, dezelfde
  straal, dezelfde gloedtaal.
- **Bestaand:**
  - de cirkelregel uit het gevecht (`VeilStrikes.near(..., sightCircleRadius)`, `VeilFight.java:268` [feit]), te tillen
    naar een gedeelde helper;
  - `VeilMistFog`;
  - `soul_crystal_block` en `soul_crystal_ore` als licht en materiaal;
  - verborgen `minecraft:light`, de tralies van de poort, en het herstelpatroon van `ArenaSnapshot`.
- **Nieuw:** `veil_lamp` (staat `lit` met timer, licht 12); een tag "mistgeboren" (buiten een lichtcirkel onzichtbaar en
  onkwetsbaar); regiofog per diepte; de mistpoort (barrière ↔ lucht + deeltjes); de ademhazard.

### A7. Vijanden en vallen

- **Gesluierde broeders** (één soort): traag (×0,8), ~20 HP. In de mist doorschijnend en onraakbaar, in een lichtcirkel
  raakbaar. **Waarschuwing:** de kap gloeit 12 ticks wit vóór een slag, die 0,6 s later valt (dezelfde gloedtaal als de
  boss, m1); hersteltijd 1,5 s. Plaatsen: duiker 1, onderkerk 2 + 2 (twee golven), mistbron 2, torenvoet 1 (een beeld
  in een nis dat ontwaakt). Schaal: +1 per extra speler in de zone.
- **Miniboss "De Eerste Lantaarndrager"** (kapittelzaal), ~80 HP. Eén mechaniek: hij heft zijn lantaarn 20 ticks (gloed
  en stijgende toon), daarna verblindt een flits iedereen met zichtlijn binnen 16 blokken 3 s. Zes zuilen geven dekking.
  Hij is mistgeboren, dus alleen raakbaar in de 2 lampcirkels van de zaal. Na elke flits 1,5 s herstel.
- **Val "Adem van de bron"** (mistbron), elke ~20 s. Waarschuwing van 3 s: mist wordt naar de bron gezogen, een laag
  gerommel, en de torenklok slaat één keer. Daarna rolt een witte golf van 2 hoog over de vloer: blindheid 3 s en
  traagheid 2 s, geen schade. Veilig op sokkels van 2 hoog en op de trap.
- **Val "Knekelvloer"** (knekelhuis, optioneel): gebarsten tegels breken 40 ticks na betreden (geluid + deeltjes). Je
  valt 4 diep in de knekelput, met een trap terug. Herstel na N minuten leeg. Er is geen val dieper dan 4.

### A8. De poort

- Bij de eerste winst gaat de **Sluierpoort** open voor de hele wereld (30 V2a). De muur van fase 5 blijft het slot per
  speler.
- De **oevertrap** is een holle weg door de aardverschuiving. De keermuren gaan van kloostermetselwerk over in de
  zandsteenlagen van ring 2 (tweezijdig palet, 30 V19a). Boven op de oever (+14) volgen zes treden naar de
  **uitzichtboog** op de lage rug (+20).
- **Wat je ziet:** vóór je ring 2, met oranje en rode lagen, hoodoos en zandvlekken, en op gunstige seeds de steilrand
  van het plateau. Achter je ligt de mist als een witte rivier in de geul, met de toren erboven; de lucht kleurt van
  grijs (40 %) naar de ring 2-lucht.
- Voor wie het zegel gebroken heeft, wordt de mist in de geul dunner. Dat is client-fog die de bestaande vlag "zegel N
  gebroken" leest (S).

### A9. De arena

- **Blijft:** hof 39 × 39, tribune, zuilen, sokkels, het hele gevecht, de stortstrook en het herstel. De voorpoort blijft
  de ingang, de achterpoort blijft dicht.
- **Verandert:** (1) de Sluierpoort in de −x-galerij en buitenmuur, met een snede door de aardverschuiving, dicht tot de
  eerste winst; (2) optioneel (S) drie roosters in de vloer van de stortstrook met zicht op de onderkerk, zodat fase 3
  laat zien dat de oude bedding dieper doorloopt; (3) de haard in het poorthuis; (4) lening uit B: de torenklok slaat bij
  het begin van fase 2 (S). De vechtvloer en de timing veranderen niet.

### A10. Haalbaarheid

| Onderdeel | Omvang | Opmerking |
|---|---|---|
| Ruimtes (duiker, onderkerk, kapittel, knekelhuis, bron, torenvoet, poorthuis) | M | rechthoekig of rond, goede eerste set engine-modules |
| Schil + feature-guard tot y −38 | M | bij oorsprong Y 65 ligt dit onder zeeniveau (aquifers): dé toets van 30 V20a |
| Regiofog per diepte | M | gedeeld engine-werk (L7) |
| Sluierlamp + cirkelregel | S–M | de regel bestaat in het gevecht |
| Mistpoort, valhek, knekelvloer, adem | S elk | blokwissel + display, hazard met waarschuwing |
| Broeders + miniboss | L | `mobs`/`textures`; tot dan placeholders |
| Sluierpoort, oevertrap, rug + boog | S–M | snede door de aardverschuiving; moet opgaan in het terrein |
| **Totaal** | **M+** | |

**Risico's:** water of grotten achter de schil bij y −20…−38; duisternis moet leesbaar blijven (zijn lampen van 30 s
solo haalbaar?); de adem gaat irriteren als hij te vaak komt.

**Raakt:** besluit 4 (blijft); besluit 6 (haard; blijft "buiten"); besluit 8 (geen loot); besluit 13 (herstel nu ook voor
dungeonsecties); besluit 15 (beschermde box groeit omlaag en naar −x); besluit 18 (de boog moet opgaan in het terrein);
het voorlopige "kort voorhof, geen vallen of mobs" (vervalt); [VZ] "voorpoort met toren" (is nu eerst dicht).

---

## Concept B — "De Sluiergeul" (processieweg met mistgetij)

### B1. Pitch

De geul zelf is het klooster: een ommuurde processieweg van ~80 blokken door de oude bedding, met vier staties, cellen in
de wanden en een brug, tot aan de voorpoort. Een klok laat de mist in de geul stijgen als een getij. Wie laag staat is
blind en wordt gegrepen; wie hoog staat is veilig maar komt niet vooruit. In elke statie zet je een zielkristal, en bij de
vierde gaat de voorpoort open.

**Gevoel:** een pelgrimstocht onder grijze lucht, op het ritme van een klok. Je ziet de vlakte boven de muren, en de toren
aan het eind komt telkens dichterbij.

**Beeld:** een half ingestorte kloostergang die de geul volgt; bogen zonder dak; cellen met slapende pelgrims onder
sluiers; een houten klokstoel die scheef in de bedding staat.

### B2. Ruimte

```
 B — bovenaanzicht, schematisch (~1 teken = 4 blokken)

   z +100    .    .    .    .    .   [=PG=]   .    .    .    .    .     PG  pelgrimspoort op landhoogte
   z  +88    .    .    .    .    .   |S1 |=====================+     S1  bekken + dam, sokkel 1
   z  +70    .    .    .    .    .   |c~c|    .    .    .     ‖       c   cellen in beide wanden
   z  +62    .    .    .    .    .   |S2c|  overwelfd 15      ‖       S2  cellengang, sokkel 2
   z  +50    .    .    .    .    .  c|=S3|c brug op bed+7     ‖       S3  brugstatie, sokkel 3
   z  +36    .    .    .    .   ( [S4 klokstoel] )<=========+  ‖ oeverpad (shortcut, +x-oever)
   z  +28    .    .    .    .    |   [TT]s    |    .    .            S4  peilkamer: miniboss, sokkel 4, HAARD
   z  +23    .    .    .    .    ##### P #####     .    .            P   voorpoort: opent na 4 sokkels
   z    0    .    .    .    .    # HOF (arena)#    .    .                sokkels = echo's
   z  -23    .    .    .    .    ##### A #####     .    .            A   achterpoort = uitgang
   z  -60    .    .    .  /~~~~~/   .    .    .    .    .            achtergeul buigt naar -x
   z  -92    .   [LB]~~~/    .    .    .    .    .    .    .        LB  laatste boog (x ~ -55)
            x -76      -52       -28  -23   0   +23            +76
```

```
 B — lengtedoorsnede (midden van de bedding); y t.o.v. de hofvloer
     mistpeil: rust = bed+1 (enkels), getij = bed+6 (boven je hoofd)

  +33                                                        /\ toren
  +22  muren tot bed+10                          klokstoel   ||
  +14  [PG]‾‾\__S1__                                         ||
  +10           ‾‾\__S2 (gewelf)__                           ||
   +6                             ‾\__S3 = brug__            ||
   +1                                            ‾\__S4____[TT]P|__ HOF __|A\__ achtergeul ___/[LB]
       ~~~~~~~~ getij bed+6 ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~                y 0 -> +14
       z: +103    +92      +70         +50         +36    +28 +23    0     -23           -92

 B — dwarsdoorsnede bij S2 (z ~ +66, bed y +7)
        ring 2 (-x)                                       ring 1 (+x)
  +17   ___|‾ borstwering                         borstwering ‾|___  land +14, muur erboven
  +16      |====== gewelf (bed+9) ================================|
  +13  [cel]|gal. 2 br|  < getij bed+6 >       |       [cel]       |   vloer cel/galerij = bed+6
   +7      |_____________ bedding 9 breed _____|___________________|
          x: -10      -4             0          +4               +10
```

**Maten:**
- *Geul aan de voorkant verlengd:* helling 0,2 in plaats van 0,3 (alleen +z), dus bodem y 0 bij z +33 tot y +14 bij
  z +103.
- *Processieweg:* bedding 7–11 breed, wanden opgemetseld tot bed + 10. Waar de geul ondiep is, steken ze 0–8 boven het
  land uit.
- *PG:* boog van 7 breed × 11 hoog bij z +100, half ingestort.
- *S1 (z +92…+84):* bekken 9 × 9, 2 diep; dam 2 breed op bed + 6, met sokkel 1.
- *S2 (z +80…+60):* gewelf over 15 blokken (op bed + 9); 6 cellen van 4 × 5 met vloer bed + 6; galerij 2 breed langs −x.
  Sokkel 2 staat in de laatste cel.
- *S3 (z +56…+46):* dwarsbrug 3 breed × 11 lang op bed + 7; sokkel 3 op de +x-brugkop. Optionele zijcel "Verdronken
  kapel" (7 × 9) in de bedding onder de brug.
- *S4 (z +42…+30):* het begin van de brede bedding (~40 breed). Klokstoel van 5 × 5 × 12 in het midden, vier bordessen op
  bed + 6, sokkel 4 op het bordes voor de toren, de haard, en een hek naar het oeverpad.
- *Oeverpad:* trap van S4 naar de +x-oever (+14), dan ~70 blokken langs de rand terug naar PG.
- *Achtergeul:* de middellijn buigt vanaf z −45 naar −x (z −60 → x −20, z −80 → x −45) en eindigt bij de laatste boog
  (x ≈ −55, z ≈ −92, land +14).
- *Grootte:* x −64…+35, z −100…+104, y −3…+42. Bescherming: bedding + wanden + 4 blokken over de hele lengte.

### B3. Omgeving

- **Geul:** de geul is de hele dungeon. Bochten en vernauwingen zijn de kamers; de bestaande slinger (±18) geeft elke
  statie een andere hoek.
- **Mist:** het getij. In rust ligt er een laag tot de enkels (de rivier van de plaat); bij het getij stijgt die tot
  bed + 6. Aan het eind slaat de mist als een muur tegen de laatste boog: de wortel van de grensmuur.
- **Steilrand:** alleen bij de uitgang. De achtergeul klimt aan de ring 2-kant uit. Staat er binnen bereik een echte
  steilrand, dan omlijst de boog die; anders staan er hoodoos achter.
- **Zicht op ring 2:** vanaf de galerij van S2 en S3 (vloer ≈ land) zie je over de −x-borstwering het oranje van ring 2
  in de verte. Eerst zien, aan het eind bereiken.

### B4. Aanloop

- **Landmark:** de rij muren van de processieweg steekt boven de vlakte uit, als een omgevallen kloostergang die naar de
  toren wijst. De PG-boog staat op landhoogte.
- **Compressie:** de geul wordt dieper en smaller (11 → 7); het gewelf van S2 is het nauwst en donkerst (7 breed,
  9 hoog).
- **Drempel:** S4 gaat wijd open (~40 breed, de klokstoel in het midden). Daarna de voorpoort, die pas na vier sokkels
  opengaat, en dan het hof.

### B5. Dungeon-graaf

```
 [PG] --> [S1 leerstatie: K1] --> [S2 cellengang: K2] --> [S3 brug: K3] --(optioneel)--> [Verdronken kapel]
                                                               v
                                   [S4 peilkamer: miniboss, K4, HAARD] --hek--> [oeverpad] --> [PG]  (lus)
                                                               v  slot: voorpoort opent als K1..K4 branden
                                        [ARENA: sokkels = echo's; wekken door de zegelvloer te betreden]
                                                               v  eerste winst: achterpoort open
                                                    [achtergeul --> laatste boog]
```

- **Sleutels:** de 4 sokkels, met 1 zielkristal per statie (het aantal uit besluit 4 blijft 4). Elke sokkel verlicht zijn
  statie (het getij komt daar niet meer, dus de statie wordt een veilige plek) en opent het hek naar de volgende. Het
  **echte slot** is de voorpoort, die de sokkels telt. Wie van de oever langs een hek springt, slaat dus niets over.
- **Lus:** het oeverpad van S4 naar PG, met het hek van binnenuit geopend. **Checkpoint:** de haard in S4.
- **Wekken:** de arenasokkels lichten op als echo. Hij wekt pas als iemand de zegelvloer betreedt (straal 6 om het
  beeld): eerst slaat de klok, na 5 s gaan de poorten dicht (besluit 6). Bij herbevechten blijven de staties branden
  (gedeelde staat) en nemen de arenasokkels direct 4 kristallen aan, dus de kosten blijven 4.
- **Tijd:** PG 0:30, S1 1:30, S2 2:00, S3 1:30, S4 2:30, voorpoort 0:15, lopen ~1:00. Samen **~9:15**; met de kapel
  +1:00. Voor 5–8 min worden S2 en S3 één statie.

### B6. Kern-gimmick: "het getij van de mist"

- **Staat:** de server houdt per sectie een peil bij en synct dat (`DungeonStatePayload`). De client krijgt een
  hoogtetabel van de bedding (z → bed-y) in het regiopakket en geeft fog 3 als de camera onder bed + peil zit.
- **Cyclus:** de klok slaat, met 3 s waarschuwing (geluid, de klok slingert als display, het mistoppervlak trilt). Het
  peil stijgt in 4 s van bed + 1 naar bed + 6, blijft 12 s staan, zakt in 6 s, en daarna is er ~20 s rust. S1 is traag,
  S3 sneller.
- **Leren (S1):** bekken + dam. De klok slaat en je stapt op de dam. Nog geen pelgrims; de sokkel staat op de dam.
- **Variëren:** in S2 zijn cellen op bed + 6 schuilplekken; je rent van cel naar cel tussen de getijden, en pelgrims
  rijzen op in het getij. In S3 breekt de brug, dus kies je oversteek op het ritme.
- **Combineren (S4):** de miniboss luidt zelf.
- **Toetsen in het gevecht:** in fase 2 vult de mist het hof [feit] en zijn de sokkelcirkels de "dammen". De lantaarn
  licht op vóór de slag (geleerd bij de Peilmeester). B voegt toe dat de klok slaat bij het begin van fase 2. Fase 1
  (flits, zichtlijn) wordt **niet** geleerd.
- **Bestaand:** lage mist met camerahoogte (`Ring4SkyState`, `MISTS` [feit]), `VeilMistFog`, het vanilla klokgeluid.
- **Nieuw:** peilstaat per sectie; fog met hoogtetabel; klok-display; encounters die aan het getij hangen.

### B7. Vijanden en vallen

- **Verdronken pelgrims** (één soort): bestaan alleen in het getij. **Waarschuwing:** 1 s handen en bellen aan het
  mistoppervlak. Ze grijpen (traagheid en een trek naar beneden, weinig schade) en zakken weg bij eb. Aantallen: S2 3–4
  per getij, S3 2, S4 2 naast de miniboss. Schaal per speler in de zone.
- **Miniboss "De Peilmeester"** (S4), ~90 HP. Eén mechaniek: hij luidt de getijdeklok. Tijdens hoog getij loopt hij
  gesluierd door de mist (onraakbaar) en slaat eruit toe; zijn lantaarn licht 12 ticks vóór elke slag op. Bij eb moet hij
  de klokstoel weer op: dan heeft hij 6 s waarin hij raakbaar is op de trap. Drie cycli.
- **Val "Gebroken brug"** (S3): tegels breken 30 ticks na betreden. Je valt 7 diep in de bedding (2 harten), midden in
  het getij, met een trap terug.
- **Optioneel, "Verdronken kapel":** een lage ruimte die bij getij helemaal volloopt, met alleen een altaartrede als
  schuilplaats. Moedproef; de beloning is een verhaalscène (de pelgrims die verdronken toen de sluier kwam).

### B8. De poort

- Bij de eerste winst gaat de achterpoort open. De achtergeul (bestaand, 0 → +14) buigt naar −x en eindigt bij de
  **laatste boog**, een gebroken processieboog van 9 × 14 op de ring 2-oever.
- **Wat je ziet:** de mist houdt tegen de boog op als een muur, met ring 2 erachter. Met de zegelvlag dunt de mist voor
  jou uit (client-fog), terwijl anderen nog de muur zien.
- **Zwakte:** je loopt eerst langs de grens (−z) en draait pas aan het eind naar ring 2. De draai is de onthulling, maar
  de as van de tempel blijft "langs".

### B9. De arena

- **Blijft:** hof, tribune, zuilen, het gevecht en het herstel.
- **Verandert:** (1) de sokkels worden echo-sokkels: ze lichten op als de staties branden en nemen bij herbevechten
  kristallen aan; (2) wekken gebeurt op de zegelvloer, niet meer bij de vierde sokkel, wat het geteste wekverloop in
  `WardenArena` raakt; (3) de voorpoort opent op dungeonstaat; (4) de achterpoort wordt de uitgang; (5) de klok slaat bij
  fase 2 (S).

### B10. Haalbaarheid

| Onderdeel | Omvang | Opmerking |
|---|---|---|
| Geul verlengen; muren, gewelf, cellen en brug langs een slingerende bedding | M–L | embedding op onregelmatige oevers |
| Getij: staat, fog met hoogtetabel, klok | M | de lage-misthook bestaat |
| Staties met sokkels + wekken op de zegelvloer | M | raakt `WardenArena` en het geteste verloop |
| Pelgrims + Peilmeester | L | `mobs` |
| Achtergeul ombuigen + laatste boog | S–M | `VeilGully.middle` voor −z |
| Bescherming van een open geul van ~200 lang | M | borstweringen, beschermde wanden |
| **Totaal** | **M+** | |

**Risico's:** weinig dungeongevoel door de open lucht (hetzelfde risico als B in 32); wachten op het getij gaat vervelen;
het mistoppervlak moet leesbaar zijn; muren boven de vlakte moeten opgaan in het terrein.

**Raakt:** besluit 4 (waar de sokkels staan), besluit 6 (de wektrigger), besluit 14 (geul verlengd), besluit 15 (lange
beschermde box), besluit 18.

---

## Concept C — "Het Hoogklooster" (rotsklooster in de ring 2-oever)

### C1. Pitch

Het oudste deel van het klooster is uitgehouwen in de ring 2-oever, die hier opstijgt tot een rotsrug: daar werden de
sluiers geweven. Je haalt licht aan een lantaarnhaak en draagt het omhoog door mistsluiers en cellen langs de rotswand,
steekt over een gebroken brug hoog boven de mistrivier naar de klokkentoren, en daalt af in het hof. Na de overwinning
klim je door de rug naar de bovenpoort en stap je uit op ring 2.

**Gevoel:** verticaal, uitzicht en duizeling. Licht dragen betekent zien én gezien worden.

**Beeld:** een rotsgevel met celvensters als een bijenraat in kloofsteenlagen; een weverszaal met hangende witte sluiers
van 12 hoog; een brug met gebroken leuningen boven een witte zee.

### C2. Ruimte

```
 C — bovenaanzicht, schematisch (~1 teken = 4 blokken)

   z  +79    .    .    .    .    .    .    |~~|    .    .    .    .
   z  +64   ^^^^^^^^^^^^^^^^^^^^^^^^     /~~~|    .    .    .    .     ^  rotsrug (tafelberg) op de ring 2-oever
   z  +44   ^^^^^[LH]^^^^^^^^^^^^^[R]___/~~~~\___ .    .    .    .     R  rotspoort aan de voet (y +3)
   z  +34   ^^^^^^^^^^^^^^^^^^^[CT]  ~~~~~~~~~~  |    .    .    .     LH lantaarnhal, CT begin cellentrap
   z  +26   ^^^^[ABT]^^^^^^^^^^[BK]====brug y+24===[TT]   .    .      BK brugkop, TT toren + klokkenkamer
   z  +23   ^^^^^^^^^^^^^^^^^^^^^^^^ ##### P #####     .    .
   z    0   [BP]^^^[WEVERSZAAL]^^^^^^# HOF (arena)#LK  .    .         BP bovenpoort op de rand (+36)
   z  -23   ^^^^^^^^^^^^^^^^^^^^^^^^ ##### A #####     .    .
   z  -44   ^^^^^^^^^^^^^^^^^^^^^^^^   .   [ap]   .    .    .
            x -78      -52       -28  -23   0   +23            +76
            rug x -28..-78, z -44..+64; treden +14 / +24 / +36 naar de geul, aflopend naar ring 2
```

```
 C — dwarsdoorsnede bij z ~ +26 (brug); de stippels zijn de abtstrap bij z ~ 0
         ring 2 (-x)                                                   ring 1 (+x)
  +40    [BP]
  +36  __/  \_______ rand (land +22) _____
  +30  :abtstrap:                         |\                        || klokkenkamer
  +24  :  [WEVERSZAAL]  [ABT]         [BK]=== brug 3 br, 22 lang ===[TT]
  +14  :  [cellentrap ]                   |  \                       ||        _______ land
   +6  :........ deur in de -x-tribune ....................          ||    |
    0       [LH]--------[R]_______________|~~~~~~ mistrivier ~~~~~~~ P|_ HOF _
         x: -70  -56    -44     -28       -20            -10     -6   0       +23
```

**Maten:**
- *Rotsrug:* x −28…−78, z −44…+64, top +36 (land + 22). Aan de geulkant treden op +14, +24 en +36; naar ring 2 loopt hij
  in kloofsteenlagen af naar het land, of sluit hij aan op echt reliëf.
- *Rotspoort:* een spleet van 3 breed × 5 hoog, 16 lang, aan de voet bij z +44 (geulbodem y +3).
- *Lantaarnhal:* 15 × 15 × 8, vloer y +3, met 4 lantaarnhaken.
- *Cellentrap:* 3 breed, ~45 lang, van y +3 naar +24 langs de rotsgevel richting −z. 6 cellen van 4 × 5 met vensters van
  1 × 2 op de geul en het hof.
- *Weverszaal:* 21 × 21 × 12 (y +24…+36), drie galerijen, 3 sluierlampen. Vensters kijken neer op het hof en het beeld.
- *Donkere put (optioneel):* een schacht van 7 × 7 van +24 naar +8 met richels, alleen te zien met licht.
- *Abtskapel:* 15 × 13 × 10, 4 zuilen, 3 haken, op y +24 (z +12…+26).
- *Brug:* 3 × 22 op y +24, van de brugkop (x −28, z +26) naar de toren (x −6), met drie gaten van 1–2.
- *Klokkenkamer:* het torenbinnenwerk van 9 × 4, y +24…+30; een trap in de toren gaat naar het poorthuis (y 0).
- *Abtstrap (uitgang):* nieuwe deur in de −x-tribune (y +6, z −4…0), 3 breed, ~60 lang in zigzag naar +36. De dakloze
  kapel wordt de voet ervan.
- *Bovenpoort:* boog van 7 × 10 bij x ≈ −70 op de rand.
- *Grootte:* x −78…+35, z −44…+79, y −3…+46. De rug past nét binnen ±78, de grens van de huidige `REACH_X`.

### C3. Omgeving

- **Geul:** de voet en de diepte. De mistrivier ligt onder de brug als een witte zee; de rotspoort ligt in de geulwand.
- **Mist:** buiten de rivier, met een **mistval** die uit een grotmond op +24 in de rug de geul in stort (de bron ligt hier
  hoog). Binnen zijn het sluiers die deuren dichthouden tot er licht komt.
- **Steilrand:** de kern van het concept. De rug ís de ring 2-steilrand: echt als de seed hem geeft, anders als eigen
  tafelberg (precedent: het eigen massief van de Zonnewachter tot +36 [feit, 32 §0]). Tafelbergen horen bij ring 2.
- **Zicht op ring 2:** half door de celvensters, naar binnen op het hof vanuit de weverszaal, en voluit bij de bovenpoort.

### C4. Aanloop

- **Landmark:** de mistval van de rug, de toren, en 's nachts een verlicht venster hoog in de weverszaal. Samen zijn ze
  van ver te zien als één silhouet van rots en toren.
- **Compressie:** de rotspoort (3 breed, 16 lang, donker), en daarna de lantaarnhal zonder licht.
- **Drempel:** de brug, open en smal, met gaten. Daarna de klokkenkamer met de haard, de torentrap en de binnenpoort.

### C5. Dungeon-graaf

```
 [1 Geul] -> [2 Rotspoort] -> [3 Lantaarnhal: Sluierlicht] -> [4 Cellentrap] -> [5 Weverszaal]
                                                                                   |   \-> [5b Donkere put] (optioneel)
                                                                    L2: 3 sluierlampen aan (binnenslot)
                                                                                   v
                                                                 [6 Abtskapel: miniboss]
                                                                                   v
                                         [7 Gebroken brug y +24] --> [8 Klokkenkamer: HAARD + hendel L1]
                                                                                   v  torentrap, binnenpoort
                                                                              [ARENA]
                                                                                   v  eerste winst: deur -x-tribune
                                                               [9 Abtstrap --> Bovenpoort (+36) --> ring 2]
 L1: het valhek opent -> shortcut geul -> poorthuis -> torentrap -> haard
```

- **Sloten en sleutels:** L1 is het valhek (de hendel in de klokkenkamer). L2 is de deur van de weverszaal naar de
  abtskapel; die gaat open als de 3 lampen met gedragen licht zijn aangestoken. De brugkop gaat open met de winst op de
  abt.
- **Sokkels:** blijven in de arena (besluit 4), plus het binnenslot L2 (30 V7c). **Checkpoint:** de klokkenkamer.
- **Tijd:** geul 1:00, rotspoort 0:30, lantaarnhal 1:00, cellentrap 2:00, weverszaal 2:00, abtskapel 2:00, brug 1:00,
  klokkenkamer 0:30. Samen **10:00**; met de donkere put +1:30.

### C6. Kern-gimmick: "gedragen licht"

- **Sluierlicht:** een status per speler (attachment, 60 s), op te halen en achter te laten aan lantaarnhaken. De server
  doet de staat en de regels. De client toont gloeideeltjes rond de drager en dunnere fog voor de drager (zicht 3 → 8).
- **Effecten:**
  - mistsluiers binnen 3 blokken van een drager gaan open (barrière → lucht + deeltjes) en sluiten 5 s nadat het licht
    weg is;
  - mistgeboren wezens binnen 5 blokken zijn te zien en te raken;
  - gaten in vloer en brug zijn echte gaten, die je zonder licht door de fog niet ziet. Waarschuwing: een tochtfluitje en
    stofdeeltjes.
- **Leren (lantaarnhal):** haal licht, en de sluier voor de cellentrap opent. Er is geen vijand.
- **Variëren:** op de cellentrap jagen klokwachters op licht: licht dragen is zien én gezien worden, aan een haak hangen
  is blind sluipen. In de weverszaal steek je 3 lampen aan op galerijen boven elkaar.
- **Toetsen in het gevecht:** fase 2 (lichtcirkels, de lantaarn die hem verraadt) sterk, fase 1 (zichtlijn) zwak.
  Optioneel (M): in fase 2 kun je je licht aan een zuilhaak hangen voor een extra cirkel met straal 3. Dat verandert het
  geteste gevecht.
- **Bestaand:** `VeilMistFog`, de cirkelregel, de tralies van de poort, `minecraft:light`.
- **Nieuw:** de status Sluierlicht met hooks en sync; een lantaarnhaak-blok; sluiers; fog die per drager afhangt; een
  valvangnet met uitworp.
- Vanilla heeft geen dynamisch licht. Echt licht dat de drager volgt kan met `minecraft:light`-blokken per tick, maar dat
  kost lichtupdates en wordt afgeraden.

### C7. Vijanden en vallen

- **Blinde klokwachters** (één soort): ze zien niets, maar voelen een lichtdrager binnen 8 blokken en horen sprinten of
  springen binnen 6 (sluipen niet). **Waarschuwing:** de handbel ratelt 1,5 s, dan volgt een rechte charge van 6 blokken.
  Wie ontwijkt, laat ze tegen de muur lopen: 1,5 s verdoofd. Aantallen: cellentrap 2, weverszaal 3, brugkop 1.
- **Miniboss "De Blinde Abt"** (abtskapel), ~100 HP. Eén mechaniek: hij chargeert de felste lichtbron in de zaal (een
  drager of een haak). Hang je licht aan een haak voor een zuil, dan ramt hij de zuil en is hij 3 s verdoofd.
- **Vallen:** donkere gaten (cellentrap, brug, donkere put); een val dieper dan 4 geeft uitworp naar de laatste haak of
  haard. Sluiers sluiten achter je als je licht opraakt: niet dodelijk, wel donker tot de volgende haak.

### C8. De poort

- Bij de eerste winst gaat de deur in de −x-tribune open. De **abtstrap** klimt door de rug (de dakloze kapel is de voet)
  naar de **bovenpoort** op +36.
- **Wat je ziet:** ring 2 van bovenaf (lagen, hoodoos, tafelbergen, en op gunstige seeds het plateau). Achter je ligt de
  geul vol witte mist als een muur, met de toren onder je. Dit is de sterkste onthulling van de drie: hoog, en echt aan
  de ring 2-kant.

### C9. De arena

- **Blijft:** hof, gevecht, sokkels, en de voorpoort als ingang vanuit het poorthuis.
- **Verandert:** (1) de deur in de −x-tribune (uitgang), en de aardverschuiving maakt plaats voor de rug; (2) optioneel de
  zuilhaken (M; raakt het geteste gevecht); (3) het silhouet van de goedgekeurde plaat: er staat een rotsrug naast het
  klooster.

### C10. Haalbaarheid

| Onderdeel | Omvang | Opmerking |
|---|---|---|
| Rotsrug (tafelberg) die opgaat in het terrein of aansluit op echt reliëf | L | 3D-componeren; besluit 18 |
| Plekzoeker: reliëf aan de −x-kant verkiezen, eigen rug als terugval | M | botst met "vlakste droge plek" (21 §2.4) |
| Uitgehouwen ruimtes (hal, trap, zaal, kapel) in de rug | M | in eigen rots, dus weinig grot- en waterrisico |
| Sluierlicht: status, haken, sluiers, fog per drager | M–L | het meest nieuwe systeem |
| Brug met gaten + valvangnet | M | uitworp bestaat als regel (4→5) |
| Klokwachters + Blinde Abt | L | `mobs` |
| **Totaal** | **L** | |

**Risico's:** valhoogtes tot 24–36; op een vlakke seed ziet de rug eruit als een los blok; `loose_sand`-plafonds waar de
rug echt ring 2-terrein raakt (21 §2.4); C wijkt het verst af van de plaat.

**Raakt:** besluit 14 en 18; de plaat; de plekzoeker (W1); besluit 4 (blijft, plus een binnenslot); [VZ]
aardverschuiving.

---

## Vergelijking

| | **A Onderkerk** | **B Sluiergeul** | **C Hoogklooster** |
|---|---|---|---|
| Ruimtelijke strategie | omlaag, onder het hof | langs, de geul zelf | omhoog, de ring 2-oever in |
| Binnen één start | ja, ruim (x −64…+41) | ja (z −100…+104) | ja, krap (x tot −78) |
| Plekzoeker aanpassen | nee | nee (geul verlengen) | **ja**, of altijd een eigen rug |
| Dungeongevoel | **sterk**: ondergronds, hub, lus | zwak tot middel: open processie | middel tot sterk: binnen en buiten, verticaal |
| Kern-gimmick | licht maakt vast (vaste lampen) | getij van de mist (klok) | gedragen licht (zien en gezien worden) |
| Toetst fase 1 / fase 2 | **ja / ja** | nee / ja | zwak / ja |
| Sokkels (besluit 4) | ongewijzigd | **verspreid**, wekken verandert | ongewijzigd + binnenslot |
| Compressie → onthulling | kloof → duiker → bron; Sluierpoort → boog | gewelf S2 → peilkamer; boog aan het eind | rotspoort → brug; **bovenpoort** |
| Eerst zien | beeld door het valhek | ring 2 over de borstwering | hof vanuit de weverszaal |
| Poort naar ring 2 | dwars, via de −x-muur | langs, en draait aan het eind | dwars en omhoog |
| Arena-aanpassing | 1 poort, optioneel roosters | wekken, sokkels, poorten | 1 deur, optioneel haken; silhouet |
| Nieuwe systemen | lamp, mistpoort, dieptefog | getij + hoogtefog, staties | Sluierlicht, sluiers, valvangnet, rug |
| Speeltijd zonder boss | ≈ 9–10,5 min | ≈ 9–10 min | ≈ 10–11,5 min |
| Grootste risico | water achter de schil | "geen dungeon", wachten | rug op vlakke seed, vallen, afwijken van de plaat |
| Totale complexiteit | **M+** | **M+** | **L** |

## Aanbeveling: A, met twee leningen

**Kies A ("De Onderkerk")**, met:
- **uit B:** de klok als waarschuwingstaal. De torenklok slaat vóór de adem van de bron en bij het begin van fase 2 (S).
  Zo heeft de hele tempel één geluid voor "let op".
- **uit C:** een lage eigen rug (+6) van ring 2-kloofsteenlagen onder de uitzichtboog. Daarmee komt de onthulling op elke
  seed boven de mist uit, ook zonder echte steilrand in de buurt (S–M).

**Onderbouwing:**
1. **Het past zonder nieuwe ruggengraat.** A blijft binnen de huidige box en hoogteregel. Er is geen plekzoeker, geen
   tweede start en geen nieuwe klem nodig; de diepte zit waar 21 §2.3 en 30 §3.2 de ruimte aanwijzen.
2. **Het is de plaat.** Een poort in de oude bedding met mist die eruit stroomt, een toren boven de mist, en de bron van
   de muur bij het klooster. A maakt dat letterlijk: de voorpoort ís die poort en de bron ligt eronder.
3. **Het sterkste dungeongevoel bij de laagste kosten:** ondergronds en donker, een hub met een optionele tak, een
   gegate miniboss, een Souls-shortcut terug naar de eerste poort, en één haard die tegelijk de bossdrempel is.
4. **Het leert beide fases.** De kapittelzaal leert de flits met zichtlijn (fase 1); duiker en onderkerk leren de
   lichtcirkels en de gloedtaal (fase 2), met dezelfde straal 5 als in het gevecht.
5. **De arena en besluit 4 blijven heel.** Er komt één poort bij; het geteste gevecht en het wekritueel veranderen niet.
6. **Het bouwt het fundament.** De schil onder zeeniveau en de regiofog per diepte zijn precies wat de engine-proef
   (30 V20a) moet aantonen, en wat 2→3 (32 A) en 3→4 ook gebruiken.

**Waarom niet B of C als hoofdconcept:**
- **B** is buiten en ritmisch, maar voelt als een tocht en niet als een dungeon. Het verandert het wekverloop (besluit 4
  en 6), en wachten op het getij slijt.
- **C** heeft de mooiste onthulling, maar vraagt een rug die op vlakke seeds als een los blok kan staan, een andere
  plekzoeker, valhoogtes tot 36 en het meest nieuwe systeem (gedragen licht). C is de reserve als de gebruiker
  verticaliteit boven alles zet.

**Bouwvolgorde voor A** (elk met een eigen teststop):
1. Duiker, onderkerk en mistbron, met schil en dieptefog, zonder vijanden.
2. Sluierlamp, mistpoort en valhek-shortcut, plus de haard.
3. Sluierpoort, oevertrap en de rug met de boog.
4. Encounters en de miniboss, zodra de mobs gespard zijn.

## Open vragen voor de sparring

1. Welk concept, of welke combinatie?
2. Mag de voorpoort aan het begin dicht zijn (Stormveil), zodat de duiker de enige weg naar binnen is? Dat vervangt het
   voorlopige "kort voorhof met de poort".
3. Krijgt 1→2 een miniboss (`mobs` en `textures`), of alleen broeders?
4. Lengte: 8–12 min (deze opdracht) of 5–8 min (30 V3a)?
5. De uitzichtboog: altijd op een eigen lage rug, of alleen waar echt reliëf ligt?
6. Moet de mist in de geul dunner worden voor wie het zegel gebroken heeft (per speler), of blijft hij voor iedereen
   gelijk tot fase 5?

## Bronnen (repo)

- **Onderzoek:** `docs/research/dungeons/00-brief.md`, `01`…`09`, `20-codebase-tempel-engine.md`,
  `21-omgeving-per-grens.md` (§2), `30-engine-voorstel.md` (§3, §7), `32-concepten-grens-2-3.md` (§0, het massief als
  precedent), `_raw/`; `docs/research/boss-motion/m1-sluierwachter.md`.
- **Ontwerp:** `docs/design/fase-4-zegelwachters-concept.md` (besluit 4, 6, 8, 13–15, 17, 18 en "Voorlopig"); de plaat
  `docs/design/img/zegelwachter-grens1-2-de-sluierwachter.png`; `docs/design/fase-1-wereld.md` (ring 2-terrein, via
  grep); `CODEBASE.md` (grep: `soul_crystal*`, `VeilMistFog`, `Ring4SkyState`).
- **Code** (alleen gelezen, `P:/Projecten/Java/wt/f4-wint`): `temple/veil/VeilCloisterLayout.java`,
  `VeilCloisterDesign.java`, `VeilGully.java`, `VeilOutworks.java`, `VeilSiteFinder.java`; `temple/SpotContext.java`;
  `entity/warden/veil/VeilFight.java`, `TheVeilWarden.java`; `docs/plans/fase-4/W1.md` en `voorlopig-zegelwachters.md`.
- **Screenshots:** `P:/Projecten/Java/wt/f4-w1/build/test/shots/w1-report/` (aankomst, toren boven de vlakte, overzicht,
  hof, aardverschuiving).
