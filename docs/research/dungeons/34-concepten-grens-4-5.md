# 34 — Drie dungeonconcepten voor grens 4→5: De Ontbonden Wachter, De Geketende Put (2026-12-09)

Conceptnotitie voor de sparring. **Geen besluiten**: drie verschillende richtingen (A/B/C), een vergelijking en een aanbeveling.
Bronnen: `00-brief.md`, `fase-4-zegelwachters-concept.md` + plaat, onderzoek 01–09, 20, 21, `boss-motion/m4-ontbonden.md`,
de huidige tempel in `wt/f4-wint` (`temple/unbound/`, `docs/plans/fase-4/W4.md`, screenshots `wint-report/unbound_warden-*`).
Wat uit code of design-docs komt, noem ik **feit**. Alle maten van de nieuwe ruimtes zijn **voorstellen**.

## Samenvatting

1. De huidige Geketende Put is een sterk decor (put tot de void, vier masten, kettingen, arena Ø 63), maar van de poort
   loop je meteen de arena in. Er is geen tocht, geen sleutel en geen uitgang naar ring 5.
2. **A — De Afdaling:** de put zelf wordt de kerker. Je daalt in een spiraal langs de putwand naar de void. Onderweg
   ontsteek je drie ankers die de arena-sokkels van onderaf vullen. Daarna brengt een opwaartse ketting je terug naar
   de poort. Verticaal, past ruim binnen ±112, gebruikt het meeste van wat er al staat.
3. **B — De Ommegang:** een cyclische route ín de breuk rond de put. Hij steekt de grenslijn twee keer over: gif aan de
   ring 4-kant, void-meter aan de ring 5-kant. Elke arm laat de kettingbrug naar één sokkelplatform zakken. Horizontaal,
   vult het hele budget van ±112 en hangt het sterkst af van het seed-terrein.
4. **C — Het Gespiegelde Huis:** onder de poort ligt het oude zegelhuis, twee keer gebouwd: aan de ring 4-kant zoals het
   was, aan de ring 5-kant gespiegeld, gekopieerd en onbetrouwbaar. Eén ketting over de void verbindt de twee vleugels.
   Licht laat zien wat echt is. Na de overwinning spring je de void in, en de void zet je af in ring 5.
5. Alle drie houden de arena Ø 63 en het gevecht van de plaat. Ze verschillen in waar de 4 sokkels staan:
   A 3 in de diepte + 1 in de arena, B alle 4 in de arena maar elk via een eigen arm, C ongewijzigd.
6. Alle drie vervangen het voorlopige punt "kort voorhof, geen vallen of mobs". "Vallen = geen dood" blijft, maar de
   uitworp gaat naar de laatste **zegelhaard** en niet meer altijd naar het voorhof.
7. **Aanbeveling:** A als ruggengraat, met de uitgang van C. Daarbij uit B de grenslijn als zichtbare naad, en uit C
   "licht houdt de void weg" in de diepte. Reden: de dungeon leert de hele tijd "de void vangt je en zet je terug"; de
   poort draait dat om in "de void vangt je en zet je vooruit". A heeft het laagste terreinrisico en de meeste hergebruik.

---

## 0. Gemeenschappelijk kader (geldt voor A, B en C)

### 0.1 Coördinaten en wat er nu staat (feit)
- **Lokaal stelsel** (`ChainedPitLayout`): oorsprong = midden van het middenplatform, y = 0 = eerste lucht boven de
  arenavloer, rand en voorhof op y +4 (`RIM_Y`). **+z = zuid = poortkant = ring 4 / wereldmidden; −z = noord = ring 5.**
  De grenslijn loopt (lokaal vrijwel recht) langs de x-as door het midden. De conditie wisselt hard op die lijn: zuid gif
  (gifregen, gifpoel, moerasgas), noord void-meter (licht ≥ 12 laat zakken) [21 §5.1].
- Arena: straal 31,5 (Ø 63); midden Ø 21; sokkelplatforms Ø 12 op afstand 25 (N/O/Z/W); tussenplatforms Ø 7 op (±18, ±18);
  bruggen 5 breed; put 40,5 + 7 rafel; 9 scheuren tot 74,5; poort z 42; voorhof z 48–62 (9 breed naar elke kant);
  uitworp naar z 55; masten op de diagonalen (±33, ±33), top +24; galerijen in de putwand op y −7, −19, −31; gebouwd tot
  y −58, put open tot y −400. Tempelbox nu ±85 (x) × −85…+99 (z), 132 chunks, 5–6 ms per chunk [20 §1.5].
- Wereldhoogte: rand ≈ Y 64–100. Voorbeeld in dit document: rand op Y 76, dus lokaal −72 ≈ Y 0 (deepslate-overgang
  Y 0–8) en de void begint onder lokaal ≈ −140.
- Ondergrond (feit, 21): droog, geen aquifers, geen tunnels in de zone. Natuurlijke spleten 2–8 breed en 30–60 diep
  snijden van boven; onder Y ~0–30 is het ongestoord.
- **Budget:** ±112 van het midden per structure-start, verticaal vrij [20 §1.4]. Ruimte over: ~27 blokken rondom, en
  alles onder de grond. De echte ring 5-biomen beginnen pas ~128 voorbij de grenslijn, dus buiten het budget. Wat je
  binnen ±112 aan de noordkant ziet, is de buitenste, al gecorrumpeerde helft van `sundered_reach`, met ring 5 erachter
  in de fog.

### 0.2 Eerlijke void (voorstel, alle concepten)
- **Vangdamp:** wie onder de *vanglijn* van zijn sectie valt (laagste looppad − 6), valt in groene damp. Daarna volgen
  1 s duisternis en glitchruis, en de speler wordt neergezet bij de **laatst aangeraakte zegelhaard**. Kosten: −4 harten
  (nooit onder 1 HP) en 3 s misselijkheid. Geen itemverlies, geen dood. Dit is het voorlopige "uitworp naar het voorhof",
  uitgebreid van alleen de arena naar de hele dungeon. In het gevecht blijft de bestaande regel gelden: uitworp = uit het
  gevecht, credit blijft.
- **Leesbaarheidsregels:**
  - Elk breekbaar looppad krijgt 3 s waarschuwing: witte scheuren en kettinggeluid, dezelfde taal als de tussenplatforms
    in fase 2.
  - Geen terugslag richting een open rand zonder leuning.
  - Sprongen zijn ≤ 3 blokken bij gewone zwaartekracht en ≤ 6 bij lage zwaartekracht.
  - Een lager looppad ligt nooit recht onder een hoger: wie valt, valt in de open keel en niet op steen (geen valschade
    als verborgen straf).
- **Zegelhaard** (voorstel uit 02/08): een eigen blok dat per speler het respawnpunt in de tempel zet (attachment,
  server-side). Twee per dungeon: één bij de ingang (hub) en één halverwege, na de miniboss of vlak ervoor.
- **Staat:** gedeeld per wereld. Een geopende deur, brug of shortcut blijft open. Encounters resetten als de tempel
  N minuten leeg is (hybride model uit 08 §3.5).
- **Mobs:** de gewone ring 4- en ring 5-monsters zijn nog niet ontworpen [21 §8.2]. De namen hieronder zijn werktitels
  voor `mobs`. Elk concept heeft één echte miniboss met 2 fases (08 §5).
- **Duur:** doel 20–25 min zonder boss (brief). Per knoop staat een schatting voor een voorbereide solospeler bij de
  eerste keer.

### 0.3 Bestaande bouwstenen die alle concepten gebruiken (feit)
`toxic_pool` (gif +3/s), `swamp_gas` (kettingontploffing via scheduled ticks), `sucking_mud`, `updraft` (lift zoals een
bubble column), `glitch_block`, `voidstone`, `glitch_shard_block`, `sky_glass` (hemelglas als zegel),
`corrupted_*`-blokken, tidestone-familie. Verder: `SealPedestalBlock` + lichtbundel (`DATA_BEAM`), het
`gravity`-attribuut (×0,55 in fase 2), `UnboundArenaScript` (platforms breken na waarschuwing), `ArenaSnapshot`
(restore), `TempleProtection`, de uitworp, de put-fog `UnboundPitAtmosphere`, de void-meter met de regel "licht ≥ 12
van eigen bronnen laat zakken", en `ringAt`.

---
## Concept A — De Afdaling (de put is de kerker)

### A1. Pitch en gevoel
De poort van de Geketende Put zit op het zegel van de wachter dicht; de enige weg loopt **omlaag**, in een spiraal langs
de putwand, onder de hangende arena door, tot waar de wereld ophoudt. Daar, bij de void, ontsteek je de ankers van de
kettingen, en hun licht klimt langs de kettingen naar de arena boven je. Een opwaartse ketting brengt je terug naar de
poort, en die opent zich.
*Gevoel:* duizeligheid en ontzag. De arena hangt de hele tocht boven je als een donkere schijf aan kettingen ("eerst
zien, later bereiken"). Hoe dieper je komt, hoe stiller, donkerder en lichter van zwaarte het wordt. De void is geen
straf maar een bodemloze aanwezigheid die je steeds terugzet.

### A2. Ruimte

**Bovenaanzicht** (1 teken ≈ 8 blokken; spiraal met de klok mee gezien van boven: Z → W → N → O → Z):
```
                         N (−z)  ring 5
 z −112 +-------------------------------------------------+
        |                    [U] uitzichtschots (+24)      |
        |                      |  (alleen na de zege)      |
 z −48  |   M . . . . . . . .[K2]. . . . . . . . M         |   M = mast (±33,±33)
        |     .   G2 "Brug der Brokken"      .             |   K = anker-sokkel
        |    .   +--------------------+       .            |   G = galerij in de putwand
 x −112 |  [K1]  |   ARENA  O 63      |   Schacht O        | x +112
        |  kapel |   (hangt aan       |   (lage zwaarte)   |
        |    .   |    kettingen)      |       .            |
        |     .  +--------------------+     .              |
 z +42  |   M . . G1 . . [poortgebouw] . . M               |
        |               [voorhof H1]  [opwaartse ketting]  |
 z +62  |                    |                             |
        |          Ketenspleet (4 breed, 14-20 diep)       |
 z +112 +---------------- ingang -------------------------+
                         Z (+z)  ring 4, wereldmidden
      Ankerhal (H2, miniboss, K3): onder het voorhof, y −80 ... −92, z +50 ... +76
```

**Doorsnede noord-zuid** (y lokaal; voorbeeld: rand Y 76 → lokaal −72 ≈ Y 0):
```
 y +24   [U]                                                    poortgebouw
 y  +4   ==rand==\                                      /==[poort]==voorhof(H1)==spleet==
 y   0             [N-sok]===[midden]===[Z-sok]==ophaalbrug==|            ^
 y  −7   ---G1 (loopt Z->W, 3 breed, 4 de wand in)----------|            |
 y −19   K1 kapel W            (keel = open put)                         | opwaartse
 y −24   ---G2 "Brug der Brokken" W->N, losse brokken aan kettingen      | ketting
 y −40   K2 ankerkamer N (ring 5-kant, donker)                           | (updraft,
 y −50 ..−80  Schacht O: kettingladders, losse brokken, LAGE ZWAARTE     |  73 hoog)
 y −80 ..−92        ANKERHAL Ø 27 (deepslate)  H2 + miniboss + K3  ------+
 y −100  voidbalkon (optioneel uitzicht op de sterren van de void)
 y −110  vanglijn: groene vangdamp ---------------------------------------
 y −140  void
```
- Alles ligt binnen straal ~80 van het midden, ruim binnen ±112. Diepte −110 is ≈ Y −34 bij een rand op Y 76; bij een
  rand op Y 64 nog boven de bodem van de wereld.
- Galerijen: 3 breed, minstens 4 blokken de wand in, met een leuning aan de keelkant behalve op gemarkeerde plekken.
  Kamers liggen in de rots achter de putwand (straal 48–75).

### A3. Gebruik van de omgeving
- **De put en de void:** de spiraal maakt ~1,25 omwenteling en zakt ~90 blokken. De keel blijft altijd zichtbaar; je
  kijkt steeds op naar de onderkant van de arena, met hangende wortels en de vier **lenskettingen** onder de
  sokkelplatforms (nieuw: zware kettingen die van elk sokkelplatform recht de diepte in hangen).
- **Kettingen:** in G2 zijn de looppaden weggeslagen. Je steekt over op losse **brokken** (5 × 5) die aan kettingen in de
  keel hangen. Dat is de taal van de tussenplatforms uit het gevecht.
- **De grenslijn:** de spiraal kruist de x-as twee keer. Zuidelijk (G1, Ankerhal) lekt gif uit gifpoelen en ventielen.
  Noordelijk (G2, K2, Schacht O) stijgt de void-meter, en alleen zegellampen (licht ≥ 12) houden hem laag. Op beide
  kruisingen ligt een **naad** in de vloer: een strook voidsteen met hemelglasrunen. Dat is de grens die je voelt
  voordat je hem ziet.
- **De wereld die uit elkaar valt:** onder −50 liggen losgeslagen brokken van ring 4 (veen, wortels, een omgekeerd stuk
  moerasbos) en van ring 5 (corrupted stone) door elkaar in de keel, vastgehouden door kettingen die nergens aan vastzitten.
- **Schotsen en spleten:** de aanloop is een eigen spleet (de Ketenspleet). De uitgang eindigt op een opgeheven schots.

### A4. Aanloop
- **Landmark van ver (150–300):** de vier masten (+24 boven de rand) met hun doorhangende kettingen, plus een trage zuil
  van groene damp die uit de put opstijgt en bovenin uiteenvalt in glitchruis (client-particles, zichtbaar boven de
  breukzone). Om de ~650 blokken staat al een gespleten rots in de zone [21 §5.1]. Een kleine kettingmast op de
  dichtstbijzijnde blikvanger wijst de richting (optioneel, kan een tweede structure vragen).
- **Compressie:** de laatste ~50 blokken lopen door de **Ketenspleet**: 4 breed, wanden 14–20 hoog, dalend met 1 op 6,
  met oude kettingen over de spleet gespannen. De masten verdwijnen uit beeld en komen in de laatste bocht terug.
- **Drempel:** het voorhof (bestaat) met zegelhaard H1. Het poortgebouw is dicht: de opgehaalde ophaalbrug is zichtbaar
  verzegeld met de wachter-rune. Door de poortkieren zie je de geknielde wachter.
  Een **zijdeur in de oosttoren** leidt naar een wenteltrap omlaag. Dat is de "achterroute" van Stormveil [02 §2.6].

### A5. Dungeon-graaf
```
 Ingang -> Ketenspleet -> Voorhof [H1] -> Poortgebouw (#poort: K1+K2+K3)
                                   \-> wenteltrap -> G1 Galerij der Wachters -> Kapel W [K1]
   -> G2 Brug der Brokken -> Ankerkamer N [K2] (donker: zegellampen)
   -> Schacht O (lage zwaarte) -> Ankerhal [H2] -> miniboss -> [K3]
   -> opwaartse ketting  => Poortgebouw   (shortcut: rooster gaat alleen van onderaf open)
 Poort open (K1+K2+K3) -> ophaalbrug -> ARENA, Z-sokkel = 4e (wekt hem)
 Na de zege: zie A8
 Optioneel: Voidbalkon (onder de Ankerhal), Mastvoet NW (de geknapte mast: lore en uitzicht)
```
| Knoop | y | Inhoud | Min. |
|---|---|---|---|
| Ketenspleet + voorhof (H1) | +4 | aanloop, haard, de dichte poort | 2 |
| G1 Galerij der Wachters | −7 | leerkamer: instortende richel (3 s), gifventiel, slapende kettingbeelden | 3 |
| Kapel W (K1) | −19 | eerste anker: sokkel vullen → bundel klimt langs de lensketting naar het W-sokkelplatform | 2 |
| G2 Brug der Brokken | −24 | brokken aan kettingen, breken na 3 s, komen na 20 s terug; eerste hinderlaag | 4 |
| Ankerkamer N (K2) | −40 | ring 5-kant, donker; drie zegellampen ontsteken om de void-meter laag te houden en het anker te bereiken | 3 |
| Schacht O | −50…−80 | lage zwaarte (×0,55); sprongen over brokken, kettingladders, tweede hinderlaag | 4 |
| Ankerhal (H2, miniboss, K3) | −80…−92 | arena-kamer Ø 27; na de miniboss het derde anker | 5 |
| Opwaartse ketting | −80 → −7 | updraft-schacht naar het poortgebouw; shortcut | 1 |
| Poort → arena | +4 → 0 | ophaalbrug zakt; 4e sokkel | 1 |
| **Totaal zonder boss** | | | **~25** |

- **Sloten en sleutels:** het grote slot is de poort (K1 + K2 + K3 gevuld). Interne sloten zijn het rooster van de
  opwaartse ketting (alleen van onderaf) en de lampen van K2 (een staat, geen item). Geen sleutel is een item dat je kwijt
  kunt raken.
- **Shortcut-lus:** Ankerhal → opwaartse ketting → poortgebouw. Daarna is H1 de boss-haard: van H1 naar de arena is
  30 s lopen. Een helper die later komt, vindt de lus open (gedeelde staat) en doet alleen het ritueel.
- **Checkpoints:** H1 (voorhof, ook voor de boss), H2 (Ankerhal, vlak vóór de miniboss).
- **Sokkels:** K1–K3 zijn **ankersokkels** in de dungeon. Ze zijn op afstand gekoppeld aan de lenzen van de
  sokkelplatforms W, N en O. De Z-sokkel blijft een echte sokkel in de arena, en bij die vierde ontwaakt hij (besluit 4).
  Gevulde ankers blijven gevuld tot de arena terugzet. Zodra een anker één keer gevuld is geweest ("ontwaakt", per
  wereld), neemt de lens op het bijbehorende arenaplatform voortaan zelf hemelglas aan. Herbevechten of helpen = 4
  hemelglazen in de arena, zonder opnieuw af te dalen. Zonder die regel kost elke herkansing weer 25 min.

### A6. Kern-gimmick: zwaarte en void ("wat valt, wordt teruggezet")
| Stap | Waar | Wat de speler leert |
|---|---|---|
| Aanleren | G1 | Een richel in de galerij scheurt wit, de ketting rammelt, 3 s later valt hij weg. Eén keer zie je hem vallen zonder er zelf op te staan. Een tweede richel neemt je mee: de vangdamp zet je bij H1 terug (−4 harten). Les: wit = weg, vallen = terug, niet dood. |
| Variëren 1 | G2 | Brokken aan kettingen breken na betreden (3 s) en komen na 20 s terug. Je moet in een ritme oversteken. In coöp kan één speler een brok "vasthouden" (een hendel spant de ketting 10 s) terwijl de ander oversteekt. |
| Variëren 2 | K2 | Licht tegen void: in het donker stijgt de void-meter snel. Drie zegellampen (eigen blok, aan via gebruik, 60 s brandtijd, opnieuw aan te zetten) geven licht 13 en houden hem laag. Wie te lang in het donker blijft, krijgt glitch-visuals en dan korte teleports (de bestaande drempels). |
| Variëren 3 | Schacht O | Lage zwaarte (×0,55, zoals fase 2): langere sprongen (≤ 6), trager vallen. Breekbare brokken en lage zwaarte samen. |
| Combineren | Ankerhal | Miniboss op een vloer die per kwart wegvalt (3 s), met lage zwaarte in fase 2 van de miniboss. |
| **Toetsen** | gevecht | F1: sokkellicht = kieren zichtbaar, dubbele schade (licht, uit K2). F2: tussenplatforms breken met 3 s waarschuwing, lage zwaarte, damp stijgt (G2 + Schacht O). F3: midden krimpt, sokkelplatforms vallen (Ankerhal). Vallen = uitworp, die regel ken je. |

**Bestaand vs. nieuw**
| Bestaand (hergebruik) | Nieuw |
|---|---|
| platform breken na waarschuwing (`UnboundArenaScript`), `gravity`-attribuut, uitworp, `updraft`, void-meter + lichtregel, `DATA_BEAM`-bundel, `SealPedestalBlock`, put-fog | vangdamp over de hele put met uitworp naar de haard; zegelhaard; zegellamp (licht aan met timer); ankersokkel met lens op afstand; brokken die terugkomen; lage-zwaarte-zones buiten het gevecht; rooster dat alleen van één kant opengaat |

### A7. Vijanden en vallen
| Wat | Waar | Telegraph | Eerlijkheid |
|---|---|---|---|
| **Kettingknechten** (werktitel): geketende skeletridders die aan de wand hangen | G1 (slapend, als decor), G2 en Schacht O (actief) | kettinggerammel 1,5 s, ogen gaan wit open, dan pas los | ze vallen óp de galerij, nooit in je rug bij een open rand; slaan met terugslag alleen evenwijdig aan de wand |
| **Gifwaders** (werktitel, ring 4): drenkelingen uit gifpoelen | G1, Ankerhal-rand (zuid, ring 4-kant) | borrelen van de poel 1 s | gifpoel zelf is zichtbaar (`toxic_pool`), niet dodelijk |
| **Glitch-echo's** (werktitel, ring 5) | K2, Schacht O (noord) | je ziet eerst hun "echo" (doorzichtige kopie) de beweging maken, 1 s later volgt het lijf | alleen in het donker; in licht ≥ 12 worden ze traag en zichtbaar |
| **Miniboss: De Ankerknecht** (~5 hoog, half ontbonden, één ketting nog aan het anker) | Ankerhal | F1: kettingzwaai (lijn op de grond, 1,5 s), grondslag (cirkel 2 s). F2 (ketting breekt, 50 %): lage zwaarte in de hal, hij springt, de vloer valt per kwart weg | deuren dicht tijdens het gevecht; vallen = terug naar H2 (een eerlijke herkansing), de miniboss geneest dan niet |
| Instortende richels / brokken | G1, G2, Schacht O | wit + kettinggeluid 3 s | herhaalbaar, komen terug |
| Gifventielen | G1 | sissen 1 s, groene nevel | schade klein, ritme vast (4 s aan / 4 s uit) |
| Slingerende ketting (display, geen botsing; schade via zone) | Schacht O | schaduw en geruis 1 s vooraf | duwt **naar de wand**, nooit naar de keel |

### A8. De poort: na de overwinning naar ring 5
- Als de wachter valt, breekt het zegel in de arenavloer (het verlichte oog in het midden). De lensketting onder het
  **noordelijke** sokkelplatform knapt omhoog en trekt een **Noordbrug** uit: 3 breed, met leuning, van het N-platform
  (z −25) naar een bres in de noordwand (z −45).
- Daarachter klimt de **Noordtrap** door de rots (1 op 2, 3 breed, ~45 lang) naar de **Uitzichtschots** [U]: een
  opgeheven, gekantelde schots op z −95…−110, top +24 boven de rand, Ø 16.
- **Eerste blik op Herobrines domein:**
  - Achter je de put, met de damp die nu stil hangt.
  - Voor je de buitenste helft van de breukzone: corrupted gras, losse brokken die steeds verder uit elkaar liggen.
  - Daarachter, ~30 blokken voorbij de schots, het golvende, grijsviolette dode land van ring 5, half in kleurloze fog.
  - Geen muziek ("een stille muziek", V98-5). De echo-voetstappen beginnen.
  - Voorstel voor fase 5 (`atmosphere`/`corruption`, nu alleen backlog): bij de eerste keer per speler een
    "stilstand"-moment. De wind valt weg, de fog trekt 10 s terug, en op een verre schots staat even een gestalte met
    witte ogen.
- Per speler: wie meevocht heeft de vlag "zegel 4 gebroken". Voor hem is de muur weg (fase 5 leest de vlag). De Noordbrug
  staat voor iedereen open. Wie zonder vlag de schots op loopt, staat buiten de tempel tegen de muur (fase 5).
- Variant (zie aanbeveling): in plaats van de brug de **vertrouwensval** uit C8.

### A9. Arena: wat blijft, wat verandert
- **Blijft:** Ø 63, alle platforms en bruggen, de drie fases, de damp, de uitworp tijdens het gevecht, de ophaalbrug als
  enige toegang, het beeld, de restore.
- **Verandert:**
  - Drie sokkelplatforms krijgen een **lens** in plaats van een sokkel, met daaronder een lensketting tot de diepte.
  - De Z-sokkel blijft een sokkel en wekt hem.
  - De bundel in fase 1 komt van de lenzen; de mechaniek is gelijk.
  - Nieuw: de Noordbrug (alleen na de zege, in de restore-box), de bres en de trap.
  - De galerijen op −7/−19/−31 worden looppaden in plaats van decor.
  - Let op: de damp van het gevecht ligt nu 10 onder de vloer (−10), en G1 loopt op −7. Tijdens het gevecht moet de
    uitworp-zone dus alleen binnen de arenastraal gelden (`insideArena` doet dat al met straal 40,5), en G1 ligt in de
    wand daarbuiten.

### A10. Haalbaarheid
| Onderdeel | Omv. | Opmerking |
|---|---|---|
| Spiraalplan (handgelegd skelet, `DungeonPlan` voor de put) | M | L2-optie a (20 §4); hetzelfde plan voedt de bouw, de vangdamp en de tests |
| Galerijen, kamers en schacht in de putwand | M | `ChainedPitTerrain` snijdt de wand al; galerijen bestaan als decor |
| Ankerhal + voidbalkon (ondergronds, droog) | M | geen aquifer of tunnels [21 §5.3]; dieper bouwen kost licht en heightmaps, niet `postProcess` |
| Vangdamp + uitworp naar haard | S | uitbreiding van de bestaande uitworp |
| Zegelhaard (respawn per speler) | M | gedeeld met alle grenzen (infra/progression) |
| Brokken die breken en terugkomen | M | `UnboundArenaScript` + `ArenaSnapshot` |
| Lage-zwaarte-zones buiten het gevecht | S | risico: attribuut moet weg bij verlaten, uitloggen en dood [07 §7] |
| Ankersokkel met lens op afstand | S–M | variant van sokkel + `DATA_BEAM` |
| Zegellamp met brandtijd | S | eigen blok, staat gedeeld |
| Opwaartse ketting (updraft + rooster) | S | `updraft` bestaat |
| Noordbrug, trap, uitzichtschots | S–M | binnen ±112 |
| Gewone mobs (3 soorten) | L | `mobs`-scope, nog niet ontworpen |
| Miniboss De Ankerknecht | L | model en animaties; kan op het rig van de wachter leunen (kleiner, één ketting) |
- **Budget:** blijft binnen ±85…95 horizontaal; verticaal tot −110. Chunks ~132 (gelijk). Risico: de diepere snede kost
  meer licht, en de eerste generatie duurt langer.
- **Risico's:** valtijd van 100 blokken in de keel. Vang al op de vanglijn van je sectie, niet pas bij de void, anders
  duurt een val 5 s. Lage zwaarte die blijft hangen. Oriëntatie in het donker. Een verticale lus is minder "dungeon-achtig"
  dan een netwerk; dat vangen de zijtakken (voidbalkon, mastvoet NW) en de shortcut op.
- **Raakt besluiten:** 4 (3 van de 4 sokkels verhuizen naar ankers; wekken bij de 4e blijft), voorlopig "uitworp naar het
  voorhof" (wordt "naar de haard"), voorlopig "lage zwaartekracht in fase 2" (ook buiten het gevecht), voorlopig "kort
  voorhof, geen vallen of mobs" (vervalt). Besluiten 6, 13, 15 en 17 blijven zoals ze zijn.

---
## Concept B — De Ommegang (een lus door de breuk, over de grenslijn)

### B1. Pitch en gevoel
De put is het hart, maar je komt er pas bij na een **rondgang door de breuk eromheen**: door spleten onder open lucht en
onder gekantelde schotsen door. De route steekt de grenslijn twee keer over: aan de ring 4-kant hangt gif in moerasgas
en gifpoelen, aan de ring 5-kant valt het licht weg en kruipt de void naar je toe. Elke arm eindigt op een bastion aan de
putrand en laat één kettingbrug naar een sokkelplatform zakken, tot de put zich bij de vierde sokkel als een vuist
samentrekt.
*Gevoel:* een pelgrimstocht rond iets dat slaapt. Je ziet de geknielde wachter vanuit elk bastion opnieuw, steeds van een
andere kant. Het bord wordt telkens anders: eerst gif, dan stilte, dan beeldruis. De grens is iets wat je met je lijf voelt.

### B2. Ruimte

**Bovenaanzicht** (1 teken ≈ 8 blokken; de lus loopt Z → W → N → O → Z, op diepte −4…−45):
```
                          N (−z)  ring 5
 z −112 +------------- [uitgang: 3x3-gang -> schots] -------------+
        |        .  .  N-ARM "Het Stille Halfrond"  .  .           |
        |     .   [Stille Kapel H2]   [Grenspoort]     .           |
 z −40  |   .               [bastion N]                  .         |
        |  NW-spleet   +----------------------+   NO-spleet         |
 z   0 =|= [Grenszaal W]=|=  ARENA O 63 / put  |=[Grenszaal O] ====|= grenslijn
        |  [bastion W]   |  (eilanden tot het  |   [bastion O]      |   (naad in de vloer)
        |   .            |   ritueel)          |   miniboss         |
        |  W-ARM "Gifgang"+----------------------+  O-ARM "Spiegelzalen"
 z +42  |     .  ZW-spleet      [poort + Z-sokkel]   ZO-spleet .    |
        |        .   . .  [voorhof H1 = hub]  . . .  (shortcut =>)   |
 z +112 +--------------------- ingang ----------------------------+
 x:  −112                         0                           +112
```

**Doorsnede west-oost** (over de grenslijn, z ≈ 0):
```
 y  +4   schots +12..+30                rand               rand          schots
 y   0   \__ spleet open __/  [bastion W]~~brug~~[W-sok]..[midden]..[O-sok]~~brug~~[bastion O]
 y −12        Grenszaal W (Ø 17, onder een schots)              Grenszaal O (Ø 21, miniboss)
 y −30..−45   tunnels onder natuurlijke spleten door (kruising = brug met uitzicht omhoog)
 y −110  vangdamp in de put; in de armen: spleetbodems met vangdamp op −6 onder het looppad
```
- De armen lopen op straal 55–105 en vullen het budget van ±112 vrijwel helemaal. Ze volgen de 9 scheuren die de tempel
  al zelf snijdt (W: hoeken 2,20 / 2,75 / −2,80 / −2,15; N: −1,57 / −0,95; O: −0,30 / 0,42 / 1,02).
- Afwisseling: **in een spleet** (2–5 breed, open lucht, wanden 15–40) ↔ **onder een schots** (tunnel 3 × 4,
  kamers tot Ø 21). Waar een natuurlijke spleet (`ZoneFracture`) de route kruist, bouwt de generator een
  **spleetkruising**: een brug of richel met uitzicht omhoog en vangdamp eronder.
- **Bastions** W, N en O aan de putrand (straal ~42): elk met een opgehaalde kettingbrug van 5 breed naar zijn
  sokkelplatform (gat ~10–16 blokken).

### B3. Gebruik van de omgeving
- **De breuk zelf is de gang.** Schotsen zijn plafonds, spleten zijn zalen onder open hemel, losse brokken zijn trappen.
  Niets hiervan is "gebouw op terrein": het terrein wordt gebouw.
- **De grenslijn** is een fysieke **naad**: een strook voidsteen met hemelglasrunen die door de vloer van de grenszalen,
  door de arena en door het zegel in het midden loopt. Ten zuiden gelden gif en moerasgas, ten noorden void en duisternis.
  *Nieuwe regel (`conditions`):* op de naad zelf stijgt geen van beide.
- **De void:** in de N-arm vallen stukken vloer naar de void weg (zoals de weggevallen chunk van de corrupte plekken in
  ring 5). Je kijkt door gaten naar sterren onder je.
- **Kettingen:** de opgehaalde bruggen hangen zichtbaar aan de masten. Bij het ritueel spannen alle kettingen tegelijk.
- **De wereld valt uit elkaar:** in de O-arm verschuiven hele kolommen (16 × 16-blokken ±8, de taal van ring 5) als het
  licht uitgaat.

### B4. Aanloop
- **Landmark:** de masten en kettingen (zoals A), plus aan elke kant een bastion als silhouet op de putrand. Van ver zie
  je dat de put "vier deuren" heeft.
- **Compressie:** de laatste 40 blokken naar het voorhof lopen door de ZW-spleet (3–5 breed, 20 diep). Je ziet het
  voorhof pas als je eruit stapt.
- **Drempel:** het voorhof (H1) is de hub. Daar staan de poort met een **open** ophaalbrug naar het Z-platform en een
  gesloten oostdeur (de shortcut, opent van binnen). Op het Z-platform staat de eerste sokkel: de leersokkel.
  Je ziet de wachter het dichtst, maar het midden is onbereikbaar: de brug van Z naar het midden hangt omhoog.

### B5. Dungeon-graaf
```
 Voorhof [H1] -> ophaalbrug -> Z-platform [sokkel Z: leren wat een bundel is]
 Voorhof -> ZW-spleet -> W-ARM "Gifgang" -> Grenszaal W (1e oversteek, ring 4 -> 5)
        -> bastion W (hendel laat brug W zakken) -> [sokkel W]
        -> N-ARM "Het Stille Halfrond" (donker, void) -> Stille Kapel [H2]
        -> bastion N (brug N) -> [sokkel N]          (Grenspoort: dicht tot na de zege)
        -> O-ARM "Spiegelzalen" -> Grenszaal O (2e oversteek, 5 -> 4) [miniboss]
        -> bastion O (brug O) -> [sokkel O]
        -> ZO-spleet => oostdeur voorhof  (lus sluit; shortcut, opent alleen van binnen)
 4e gevulde sokkel (welke dan ook) = ritueel: buitenbruggen op, binnenbruggen neer -> gevecht
 Optioneel: Gifkelder (W, loot/lore), Spleetuitzicht (N, de void onder je)
```
| Knoop | Inhoud | Min. |
|---|---|---|
| Spleet + voorhof (H1) + Z-sokkel | hub; je ziet de arena-eilanden | 3 |
| W-arm "Gifgang" (2 spleten, 1 schotstunnel) | leren: gifpoel, moerasgas, filternissen | 5 |
| Grenszaal W | de naad; gif stopt, void begint | 1 |
| N-arm "Het Stille Halfrond" + H2 | donker; zegellampen, schaduwen, weggevallen vloer | 6 |
| O-arm "Spiegelzalen" + Grenszaal O | kolommen verschuiven in het donker; miniboss op de lijn | 7 |
| Lus terug + ritueel | shortcut, 4e sokkel | 2 |
| **Totaal zonder boss** | | **~24** |

- **Sloten en sleutels:** de drie brughendels (staat, geen item). Elke arm opent de volgende (W → N → O). In coöp kan een
  groep zich na de Z-sokkel splitsen: de N-arm heeft ook een tweede ingang vanaf de NW-spleet, die opent vanuit W.
- **Shortcut-lus:** O-arm → oostdeur van het voorhof (de cyclus van Unexplored [01 §1.2]). Daarna loopt een helper van
  H1 via vier bruggen in 3 min langs alle sokkels.
- **Checkpoints:** H1 (voorhof, hub en boss), H2 (Stille Kapel, vóór de miniboss).
- **Sokkels:** alle vier blijven op hun arenaplatform (besluit 4 ongewijzigd). De dungeon is **de weg naar elke sokkel**:
  vóór het ritueel zijn de sokkelplatforms eilanden die je alleen over hun eigen buitenbrug bereikt.

### B6. Kern-gimmick: van gif naar glitch, en de lijn ertussen
| Stap | Waar | Wat de speler leert |
|---|---|---|
| Aanleren | W-arm | Gif heeft bronnen die je ziet: `toxic_pool`, en `swamp_gas` dat in een ketting ontploft. Een **moeraslicht** (werktitel) zweeft 2 s gloeiend naar een gaszak en ontsteekt hem. Wie dat ziet, gaat achter een schots staan. **Filternissen** (nissen met een hemelglaslens) laten de gifmeter zakken. |
| Variëren 1 | Grenszaal W | De naad: een stap naar het noorden en de gifmeter stopt, maar de void-meter begint. Op de naad stijgt geen van beide. Les: de lijn is een plek, geen streep. |
| Variëren 2 | N-arm | Donker en void: zegellampen (60 s, licht 13) houden de void-meter laag. **Schaduwen** (werktitel, uit de backlog: "bewegen alleen als je niet kijkt") staan in het licht stil. Stukken vloer vallen weg naar de void (3 s waarschuwing). |
| Variëren 3 | O-arm | Glitch: in een donkere zaal verschuiven hele kolommen ±8 (dreun 3 s vooraf). Een lamp aan = de zaal ligt stil. Daarna gaat de route terug over de lijn: void wordt weer gif. |
| Combineren | Grenszaal O | De miniboss vecht óp de lijn en wisselt van aanvalsset per kant. Jij kiest je kant. |
| **Toetsen** | gevecht | De arena ligt zelf op de lijn: zuidhelft gif, noordhelft void. F1: mantelgolf = gifdamp, sokkelbundel = licht (dubbele schade). F2: damp stijgt, tussenplatforms breken. F3: hij hangt aan de **noordrand**, aan de void-kant: je vecht in het donker met licht als wapen. |

**Bestaand vs. nieuw**
| Bestaand | Nieuw |
|---|---|
| gifconditie + bronnen (`toxic_pool`, `swamp_gas`), void-meter + lichtregel, hard wisselen op de grenslijn (`ringAt`), `glitch_block`, `voidstone`, de corrupte kolommen als taal (ring 5), uitworp | filternis (zone die gif laat zakken); neutrale naad; zegellamp; schaduw-AI; kolommen die runtime verschuiven (`ArenaSnapshot`-reset); buitenbruggen + omschakelen van de binnenbruggen bij het ritueel; spleetkruising-regel bij de generatie |

### B7. Vijanden en vallen
| Wat | Waar | Telegraph | Eerlijkheid |
|---|---|---|---|
| **Gifwaders** (ring 4) | W-arm, gifpoelen | gebubbel 1 s | traag; komen alleen uit poelen die je ziet |
| **Moeraslichten** | W-arm | gloeien 2 s, zweven zichtbaar naar de gaszak | de ontploffing raakt geen tempelblokken; schade ~4 harten, dekking altijd binnen 4 blokken |
| **Schaduwen** | N-arm | altijd zichtbaar als silhouet; bewegen alleen als je wegkijkt; in licht ≥ 12 staan ze stil | doen weinig schade, vooral vrees; nooit bij een open rand |
| **Glitch-echo's** | O-arm | doorzichtige kopie doet de beweging 1 s vooraf | alleen in het donker |
| **Miniboss: De Gespleten Ridder** (~5 hoog; de ene helft verrot van gif, de andere helft beeldruis) | Grenszaal O (Ø 21, de naad door het midden) | gifkant: gasadem in een kegel (2 s vooraf, groene vloer); voidkant: "knipperstap" (wit flikkeren 1 s, dan teleport naar zijn schaduwplek); bij 50 % splijt de zaal en schuiven de helften ±3 (3 s gedreun) | deuren dicht; vallen kan hier niet (dichte zaal) |
| Wegvallende vloer | N-arm | wit + geluid 3 s | vangdamp op −6, terug naar H2 |
| Gaszakken | W-arm | zichtbaar groen, ontsteken alleen door moeraslicht of vuur | — |

### B8. De poort: na de overwinning naar ring 5
- Na de zege blijft de **N-brug** omlaag, en de **Grenspoort** in bastion N gaat open: een zware deur met het zegel van de
  wachter. Je zag hem in de N-arm al dicht ("eerst zien, later bereiken").
- Erachter loopt een **te perfecte gang** van 3 × 3 (de taal van de onmogelijke gangen van ring 5): kaarsrecht, 45 lang,
  stijgend 1 op 4, zonder één verval-blok. Het eerste stuk architectuur van Herobrines wereld is dus *te goed*.
- De gang komt uit in een **vierkante opening** in de flank van een schots op z −105, op maaiveldhoogte. Compressie →
  release: na de gang sta je ineens buiten, en de stilte valt op.
- **Eerste blik:** corrupted gras, dan grijs dood land dat golvend in kleurloze fog verdwijnt. Eén "net fout" ding staat
  dichtbij, bewust gebouwd binnen ±112: een **gespiegelde kopie van bastion N**, zonder kettingen en zonder put eronder.
  Achter je de echte, met de put. Daarmee is ring 5 (dubbelgangers) aangekondigd.
- Per speler: de vlag opent de muur. De gang staat voor iedereen open, maar zonder vlag houdt de muur (fase 5) je bij de
  opening tegen.

### B9. Arena: wat blijft, wat verandert
- **Blijft:** Ø 63, platformmaten, fases, de damp, de uitworp, de restore.
- **Verandert:**
  - Drie nieuwe **buitenbruggen** (W, N, O) naast de ophaalbrug Z. Ze zijn opgehaald tot hun arm is opgelost.
  - Vóór het ritueel hangen de **binnenbruggen** (spaken en ringbruggen) omhoog, behalve een spaak Z → midden voor het
    zicht, maar half gebroken.
  - Bij het ritueel draait dat om: alle buitenbruggen gaan op en de binnenbruggen zakken. Dat is precies het beeld van de
    plaat ("de kettingbruggen gaan op").
  - De naad loopt zichtbaar door de vloer.
  - De restore-box groeit met de vier bruggen.
- Let op (gevecht): de bestaande "overal bruggen, nergens springen" blijft tijdens het gevecht gelden. Alleen vóór het
  ritueel zijn de platforms eilanden.

### B10. Haalbaarheid
| Onderdeel | Omv. | Opmerking |
|---|---|---|
| Armen door de breuk, met `ZoneFracture` gelezen | **L** | per seed anders; spleetkruisingen; alleen het eigen chunk lezen, generator op raster [20 §1.5] |
| Schotstunnels en zalen (ondiep, −4…−45) | M | ondiep ligt in het snijbereik van de natuurlijke spleten |
| Bastions + 3 buitenbruggen + omschakelen van de binnenbruggen | M | uitbreiding van `UnboundArenaScript` en de restore |
| Neutrale naad en filternissen | M | `conditions`-scope; de lijn zelf geeft `ringAt` gratis |
| Zegellamp, wegvallende vloer | S | als in A |
| Verschuivende kolommen in het donker | M | blokwissel + reset; licht- en netwerkkosten bij 16 × 16 × 10 |
| Schaduw-AI (kijkrichting) | M | server-side kijkhoek per speler; `mobs` |
| Gewone mobs (4 soorten) + miniboss | L | `mobs` |
| Uitgang (3 × 3-gang, opening, gespiegeld bastion) | S | binnen ±112 |
- **Budget:** ±112 vol, ~196 chunks (+50 % ten opzichte van nu), meer rok en blend. Generatiekosten per chunk stijgen
  door de terreinlezing.
- **Risico's:**
  - Seed-afhankelijkheid: een natuurlijke spleet kan precies door een zaal lopen.
  - Twee condities in één dungeon kunnen verwarren [21 §5.4]; de naad moet dat leesbaar maken.
  - Void-teleports (drempel 2) kunnen een speler door een puzzel zetten. Voorstel: geen void-teleport binnen de
    `protect`-box.
  - De oriëntatie rond een cirkel lijkt overal op elkaar. Dat vangen de drie armthema's op.
  - Simulatieafstand: een groep die zich over drie armen verspreidt, laat delen bevriezen.
- **Raakt besluiten:** 4 en 6 blijven (sokkels in de arena; bij het ritueel gaan de bruggen op). 17 (arena gelijk, maar
  vóór het gevecht eilanden). 18 (veel meer rok). Plekkeuze: de plek moet misschien `ZoneFracture` leren lezen (W4 meldt
  al een ravijn vlak voor het voorhof). Voorlopig "kort voorhof" vervalt; voorlopig "uitworp" wordt "naar de haard".

---
## Concept C — Het Gespiegelde Huis (onbetrouwbare ruimte; licht laat zien wat echt is)

### C1. Pitch en gevoel
Onder de poort ligt het oude zegelhuis waar de wachter werd geketend, en het staat er **twee keer**: aan de ring 4-kant
zoals het was, aan de ring 5-kant gekopieerd door de corruptie (gespiegeld, herhaald, net niet goed). Eén ketting over
de void, recht onder de slapende wachter, verbindt de twee. In het gespiegelde huis kun je niet vertrouwen op wat je
ziet, alleen op wat verlicht is.
*Gevoel:* P.T.-achtige onrust. Je hebt een kamer net geleerd en staat er opnieuw in, maar het beeld wijst de andere kant
op en jouw lamp brandt niet meer. Horror zonder jumpscares: je eigen geheugen wordt het slot. Op de ketting over de void
komt het ontzag terug, als je onder de wachter door loopt.

### C2. Ruimte

**Bovenaanzicht** (1 teken ≈ 8 blokken):
```
                           N (−z)  ring 5
 z −112 +-----------------------------------------------------+
        |              [Herinnering]  (alleen na de zege)     |
 z −108 |   +----------- NOORDVLEUGEL (gespiegeld) ---------+ |
        |   | raster 3x3 kopiehallen (16x16, op −32)        | |
        |   | Echte Kapel (H2)       Hal van het Afgietsel  | |
 z −48  |   +----------------------+------------------------+ |
        |                 [Omgekeerde Toren] (hangt in de put) |
        |              +------------------------+              |
        |              |  ARENA O 63            |              |
 z   0 =|=============  | De Draad op y −60      | ==============|= grenslijn
        |              |  loopt N-Z eronder     |              |
        |              +------------------------+              |
 z +42  |                    [poortgebouw]                     |
 z +48  |   +------------ ZUIDVLEUGEL (zoals het was) -------+ |
        |   | Voorportaal  Bovenhal (−16)  Benedenhal (−32)  | |
 z +108 |   +------------------------------------------------+ |
        |              (voorhof H1 ligt erboven, op +4)        |
 z +112 +-----------------------------------------------------+
```

**Doorsnede noord-zuid:**
```
 y +14  [Herinnering] (brok ring 1-weide aan 3 kettingen)
 y  +4  ==rand==\                                     /==[poort]==voorhof (H1)
 y   0  [Torentop]~brug~[N-sok]==[midden]==[Z-sok]==ophaalbrug
 y −16  NOORDVLEUGEL boven  |                      |  ZUIDVLEUGEL boven
 y −32  kopie-raster        |   (keel)             |  ZUIDVLEUGEL beneden
 y −34  [Torenspits] (ingang van de Omgekeerde Toren)
 y −60  ===================== DE DRAAD (88 lang, 2 breed) ======================
 y −110 vanglijn: vangdamp
```
- Vleugels: elk ~72 × 60 (x ±36, |z| 48–108), twee verdiepingen (−16 en −32), in droge rots onder het voorhof en onder de
  noordrand. Beide binnen ±112. De zuidvleugel ligt ring 4-kant (gif), de noordvleugel ring 5-kant (void-meter).
- **De Draad:** een kettingbrug van 2 breed zonder leuning, van de zuidwand (z +44) naar de noordwand (z −44), 46 onder de
  onderkant van de arena. In het midden de **Draadknoop**, een hangend platformpje van Ø 7 recht onder het zegel.
- **Omgekeerde Toren:** een toren die ondersteboven aan de noordrand in de put hangt (de taal van `inverted_hills`).
  Zijn spits wijst naar de void (y −34). Zijn voet zit in de rand vergroeid en heeft geen uitgang naar boven.

### C3. Gebruik van de omgeving
- **De void als verbinding:** de enige weg van het ene huis naar het andere loopt over het niets. Op de Draadknoop kijk je
  recht omhoog door de kieren van de arena naar de geknielde wachter. Zijn hoofd is een paar graden gedraaid ten opzichte
  van daarnet (een klein, eenmalig horrormoment).
- **De grenslijn als spiegelvlak:** de noordvleugel is het spiegelbeeld van de zuidvleugel in de lijn z = 0. De lijn
  ís dus het verhaal: aan de andere kant wordt alles gekopieerd en fout.
- **Kettingen:** de Draad zwaait in vlagen (kettinggeluid + particles 1,5 s vooraf). De Omgekeerde Toren hangt aan drie
  kettingen aan de masten.
- **De wereld valt uit elkaar:** in het kopie-raster zijn sommige hallen half weggevallen naar de void. De noordvleugel
  zelf hangt deels open boven de put; door gaten in de vloer zie je sterren.
- **Ring 5-taal binnen ±112:** gekopieerde en gespiegelde kamers, rasters om de 16 zoals de onmogelijke gangen, en een
  "herinnering" (brok van ring 1) als uitgang.

### C4. Aanloop
- **Landmark:** masten en kettingen (bestaat), plus de **Omgekeerde Toren** die boven de noordrand uitsteekt als een
  omgekeerde, onmogelijke spits. Die zie je van ver, en hij is fout.
- **Compressie:** de ZO-spleet naar het voorhof (3–5 breed, dalend). Daarna, in het voorhof, een smalle trap van 2 breed
  in de vloer van het voorhof: het **Voorportaal**, 20 treden omlaag, steeds donkerder.
- **Drempel:** de poort is aan de buitenkant verzegeld. Het Voorportaal eindigt in de **Bovenhal** van de zuidvleugel:
  een stille, edele hal (tidestone, jade, vier fresco's van de vier wachters) waar alles nog klopt. H1 staat in het
  voorhof.

### C5. Dungeon-graaf
```
 Voorhof [H1] -> Voorportaal -> ZUIDVLEUGEL: Bovenhal -> Beeldenzaal -> Bronkamer -> Benedenhal
     (leren: 5 kamers met elk één sterk kenmerk; zegellampen aan)
 -> trap omlaag -> DE DRAAD (Draadknoop halverwege) -> noordwand
 -> NOORDVLEUGEL: kopie-raster 3x3 (#: alleen het verlichte pad is echt)
     -> Echte Kapel [H2] (de enige kamer zonder kopie)
     -> Hal van het Afgietsel [miniboss]
 -> Torenspits -> Omgekeerde Toren (klim van −34 naar 0) -> torenbrug -> N-sokkelplatform -> ARENA
 Arena: hendel op het Z-platform laat de ophaalbrug zakken  => voorhof (shortcut)
 4 sokkels in de arena, de 4e wekt hem (ongewijzigd)
 Optioneel: Draadknoop-uitkijk, de "foute" Bronkamer (lore: wat de corruptie wil)
```
| Knoop | Inhoud | Min. |
|---|---|---|
| Spleet + voorhof (H1) + Voorportaal | aanloop, haard, afdaling | 2 |
| Zuidvleugel (4 kamers) | leren: zegellampen, kenmerken onthouden, gifkelder | 5 |
| Afdaling + De Draad | void, zwaaien, Draadknoop | 3 |
| Kopie-raster (9 hallen) | variëren: licht onthult de echte deur | 5 |
| Echte Kapel (H2) + Afgietsel | combineren: miniboss die alleen in licht bestaat | 5 |
| Omgekeerde Toren + torenbrug | klim, uitzicht op de arena van dichtbij | 2 |
| Ophaalbrug neerlaten | shortcut | 1 |
| **Totaal zonder boss** | | **~23** |

- **Sloten en sleutels:** het kopie-raster is het slot. De sleutel is **licht**: een staat per hal. De torenbrug opent
  pas als het Afgietsel valt. De ophaalbrug is een shortcut die alleen van binnenuit opent.
- **Shortcut-lus:** arena → ophaalbrug → voorhof. Na één keer staat de ophaalbrug voor iedereen open (gedeelde staat).
  Een helper loopt dan in 30 s van H1 naar de arena.
- **Checkpoints:** H1 (voorhof, later ook voor de boss), H2 (Echte Kapel).
- **Sokkels:** ongewijzigd, alle vier in de arena (besluit 4 en 6 helemaal intact).

### C6. Kern-gimmick: onbetrouwbare ruimte, en licht dat de void weghoudt
| Stap | Waar | Wat de speler leert |
|---|---|---|
| Aanleren | Zuidvleugel | Vier kamers met elk één groot, verlicht kenmerk: een beeld met geheven arm, een omgevallen kroonluchter, een droge bron, een tafel met vier bekers. In elke kamer staat een **zegellamp** die je aanzet (licht 13, 60 s; gaat weer aan). Gif lekt uit een kelder: je leert dat de lamp niet tegen gif helpt, de filternis wel. |
| Variëren 1 | De Draad | Vertrouwen: de enige weg is smal en over het niets. Hij zwaait (1,5 s vooraf). Vallen = vangdamp → terug naar H1 (of H2 zodra je die hebt). |
| Variëren 2 | Kopie-raster | Elke hal heeft 4 deuren. In het donker staan ze allemaal open en leiden naar kopieën (gebouwde hallen, statisch). De lamp die jij aanzette, brandt in een kopie niet: zo weet je dat je niet bent waar je dacht. **Zet je de lamp van een hal aan, dan vullen de valse deuren zich met glitchblokken; alleen de echte blijft open.** Het kenmerk uit de zuidvleugel wijst gespiegeld de richting (het beeld wijst nu naar links). De void-meter stijgt in het donker: dralen kost. |
| Variëren 3 | Raster, laatste rij | Twee hallen zijn half naar de void weggevallen. De echte deur ligt aan de overkant van een gat (sprong ≤ 3). |
| Combineren | Hal van het Afgietsel | De miniboss bestaat alleen in licht. In het donker is hij ontastbaar en verspringt hij. Spelers houden samen 4 lampen aan terwijl ze vechten. |
| **Toetsen** | gevecht | F1: in het sokkellicht worden zijn kieren zichtbaar en doen dubbele schade (licht = waarheid). F2: platen cirkelen, tussenplatforms breken (de Draad leerde vallen en vertrouwen). F3: hij hangt aan de noordrand, naast de Omgekeerde Toren die je net beklom. |

**Bestaand vs. nieuw**
| Bestaand | Nieuw |
|---|---|
| void-meter + "licht ≥ 12 laat zakken", gekopieerde en gespiegelde grotten als ring 5-taal, `glitch_block`/`voidstone`, uitworp, model en animaties van de wachter (voor het Afgietsel), `ArenaSnapshot` | spiegelen in het canvas (nu alleen draaien [20 §1.2]); zegellamp met staat per hal; deuren die met die staat dichtglitchen; filternis; schaduw-/afgietsel-gedrag "alleen in licht"; Draad met zwaaivlagen; uitworp-vooruit (C8) |

### C7. Vijanden en vallen
| Wat | Waar | Telegraph | Eerlijkheid |
|---|---|---|---|
| **Gifwaders** (ring 4) | gifkelder zuidvleugel | gebubbel 1 s | optionele kamer |
| **Afgietsels van avonturiers** (werktitel): beelden van eerdere zegelzoekers, uitgehold, met witte ogen | kopie-raster | bewegen alleen in het donker en als je niet kijkt; schrapend steengeluid 1 s voordat ze stappen | in licht ≥ 12 staan ze stil en zijn ze breekbaar; hun klap is zwak (vooral vrees) |
| **Glitch-echo's** | kopie-raster | doorzichtige kopie 1 s vooraf | alleen in het donker |
| **Miniboss: Het Afgietsel** (een kopie van de Ontbonden Wachter, ~5 hoog, gespiegeld: zwaard links, van glitch en voidsteen) | Hal van het Afgietsel (Ø 25, 4 lampen) | zwaardboog en kettingworp als de echte (1,4 s / 1 s vooraf, kleiner); F2 (50 %): dooft om de 20 s twee lampen (kettinggeluid 3 s vooraf) en verspringt in het donker | deuren dicht; geen open rand; het is de "trailer" van het echte gevecht met dezelfde tells |
| Zwaaiende Draad | De Draad | kettingklank + windparticles 1,5 s | duw alleen langs de Draad, nooit dwars; wie valt, landt in de vangdamp |
| Weggevallen hallen | raster | zichtbaar gat, sterren eronder | sprongen ≤ 3 |

### C8. De poort: de vertrouwensval
- Als de wachter valt, opent het zegel in het midden van de arena: het verlichte oog wordt een **gat van Ø 3** met witte
  gloed die omhoog stroomt (het gebroken zegel, letterlijk).
- Wie de vlag "zegel 4 gebroken" heeft en erin springt, valt. Na ~25 blokken vangt de void hem op: 1 s zwart, de
  sterren van de void, een diep geluid. Daarna wordt hij neergezet op de **Herinnering**: een zwevend brok van Ø 14 op
  z −100, y +14, aan drie kettingen die nergens aan vastzitten.
- Op dat brok ligt een stukje **ring 1**: gras, een eik, een klaproos, een stuk hek. De helft is gecorrumpeerd, en de eik
  is gespiegeld. Een puinhelling loopt naar de grond van de breukzone.
- **Eerste blik op Herobrines domein:** je staat op een stuk van thuis, midden in de dode, grijsviolette stilte. Achter je
  de put, voor je ring 5 in de fog. Het is de "herinnering" uit het ringontwerp (vervormde brokken van ring 1–4), hier
  als drempel.
- De les van de hele dungeon ("de void vangt je en zet je terug") draait om: nu zet de void je **vooruit**. Dat is de
  wending: wie het zegel brak, wordt door de void doorgelaten.
- Zonder vlag: de gewone uitworp naar het voorhof. Het gat sluit bij de restore. Technisch is dit de bestaande uitworp
  met een ander doel (S). Multiplayer: per speler, iedereen met de vlag kan springen.

### C9. Arena: wat blijft, wat verandert
- **Blijft:** Ø 63, alle platforms, bruggen, fases, sokkels, het ritueel, de damp, de restore. De ophaalbrug blijft,
  maar opent van binnenuit.
- **Verandert:**
  - Nieuwe toegang: de **torenbrug** (3 breed, leuning, ~9 lang) van de Omgekeerde Toren naar het N-sokkelplatform.
    Die gaat bij het ritueel op, net als de poort nu.
  - Na de zege: het zegelgat in het midden (in de restore-box).
  - Onder de arena hangt de Draad, buiten de uitworp-zone van het gevecht.

### C10. Haalbaarheid
| Onderdeel | Omv. | Opmerking |
|---|---|---|
| Twee vleugels ondergronds (droog, ±112) | M | ondiep (−16/−32) onder het voorhof: spleten in de zone kunnen er net in snijden; een schil is nodig |
| Spiegelen in het canvas / per-kamer-transform | S–M | ontbreekt nu [20 §3], is in het algemeen nuttig |
| Kopie-raster (9 statische hallen) | M | bouwen is simpel; het verschil moet leesbaar zijn, geen pixel-jacht [07 §2.4] |
| Zegellamp + deuren per hal (staat, gedeeld) | M | `DungeonInstance`; het licht komt uit de lampstaat, niet uit de lichtengine |
| De Draad + zwaaivlagen | S | blokken; het zwaaien is een duwzone met telegraph, geen bewegende brug |
| Omgekeerde Toren | M | bouwer; sterk silhouet |
| Afgietsel (miniboss) | M–L | hergebruik van rig en animaties van de wachter, geschaald en gespiegeld; gedrag "ontastbaar in het donker" |
| Afgietsels van avonturiers, echo's, gifwaders | L | `mobs` |
| Vertrouwensval + Herinnering | S | uitworp-doel per vlag; brok binnen ±112 |
| (optioneel) naadloze teleport-lussen | L | **afgeraden**: oriëntatie en multiplayer [01 §3, 4B] |
- **Budget:** ±110 (z), ±40 (x); chunks ~140. Ondergrond ondiep: vaker een schil nodig dan in A.
- **Risico's:**
  - "Kopie" kan als luiheid lezen in plaats van als horror. Het vraagt sterke kenmerken en een paar bewuste verschillen.
  - De multiplayerstaat is gedeeld: wie de lamp aanzet, opent de waarheid voor iedereen. Dat is coöp-vriendelijk, maar
    een tweede groep die later komt, vindt het raster "opgelost" totdat de reset het weer donker maakt.
  - Void-teleports in de noordvleugel: uitzetten binnen de tempel (zoals B).
- **Raakt besluiten:** 4, 6 en 15 blijven (alleen zegellampen van de tempel, geen fakkels van spelers). Optioneel: fakkels
  toestaan als uitzondering op 15, dan worden ze bij de reset weggehaald. Voorlopig "uitworp" wordt "naar de haard", met
  daarnaast "vooruit" na de zege. Voorlopig "kort voorhof" vervalt. Arena 17 blijft.

---
## Vergelijking

| | **A — De Afdaling** | **B — De Ommegang** | **C — Het Gespiegelde Huis** |
|---|---|---|---|
| Ruimtelijk principe | verticaal: spiraal omlaag langs de putwand en terug omhoog | horizontaal: lus door de breuk rond de put | twee gespiegelde vleugels, verbonden over de void |
| Speelt met | put, void, kettingen, lage zwaarte | spleten, schotsen, de grenslijn, twee condities | void, spiegeling, kopieën, licht |
| Kern-gimmick | "wat valt, wordt teruggezet"; brokken, lage zwaarte, licht in de diepte | gif → naad → void, licht tegen schaduwen en glitch | licht onthult wat echt is; onthouden en herkennen |
| Toets in het gevecht | F2 en F3 (vallen, breken, lage zwaarte) het sterkst | F1 en F3 (gif-mantel, licht, noordrand) | F1 (licht = dubbele schade) het sterkst |
| Dungeon-gevoel (graaf) | keten met één grote lus; 2 zijtakken | echte cyclus met drie armen; coöp-splitsing | keten; het raster is een doolhof-knoop |
| Poortmoment | Noordbrug + trap naar de uitzichtschots (of de val uit C) | te perfecte gang → opening → gespiegeld bastion | vertrouwensval → Herinnering (stuk ring 1) |
| Sokkels | 3 ankers in de diepte + 1 in de arena | 4 in de arena, elk via een eigen arm | 4 in de arena, ongewijzigd |
| Duur (zonder boss) | ~25 min | ~24 min | ~23 min |
| Budget ±112 | ruim (±95), verticaal tot −110 | vol (±105–112), ~196 chunks | ±110 in z, smal in x |
| Terreinrisico (seed) | **laag** (eigen put, diep in droge rots) | **hoog** (natuurlijke spleten snijden de armen) | middel (ondiepe vleugels: schil nodig) |
| Hergebruik van wat er staat | **hoog** (put, galerijen, uitworp, breken, `updraft`) | middel (arena, condities) | middel (arena, rig van de wachter) |
| Nieuwe techniek | vangdamp, haard, ankerlens, zwaartezones | armen in terrein, naad/filter, kolomverschuiving, brugomschakeling | spiegelen, lampstaat + glitchdeuren, "bestaat alleen in licht" |
| Bouwomvang (zonder mobs) | M | L | M |
| Raakt besluiten | 4 (gedeeltelijk), voorlopige punten | 17/18 (eilanden, meer rok), plekkeuze | geen vaste; optioneel 15 (fakkels) |
| Multiplayer-risico | laag (één route, gedeelde lus) | middel (verspreiding, simulatieafstand) | laag–middel (gedeelde lampen = gedeelde oplossing) |
| Horror | duizeling, diepte, stilte | pelgrimstocht, schaduwen | onrust, geheugen, het meest "horror" |

## Aanbeveling

**Neem A als ruggengraat. Gebruik de uitgang van C, en leen uit B en C elk één element.**

1. **Waarom A:**
   - De Geketende Put ís al een dungeon in aanleg: een verticaal volume tot de void, met galerijen, masten en kettingen
     die nu alleen decor zijn. A maakt van dat decor de route.
   - A blijft ruim binnen ±112 zonder nieuwe ruggengraat (L3-optie A uit 20 §4 volstaat).
   - A leunt op de droogste en meest voorspelbare ondergrond van alle vier de grenzen [21 §5.3].
   - De gimmick (breken na 3 s, vallen = terugzetten, lage zwaarte) is precies wat fase 2 en 3 van het gevecht toetsen.
     De dungeon wordt zo de leerschool voor de zwaarste wachter.
2. **Waarom de vertrouwensval (C8) als poort:**
   - De hele dungeon leert "de void vangt je en zet je terug". Na de zege draait dat om: de void zet je **vooruit**.
     Dat is de wending (aanleren → variëren → *omkeren*) en de poort betekent daardoor iets.
   - Het is technisch klein: de bestaande uitworp met een ander doel per vlag.
   - De landing op de Herinnering geeft het eerste beeld van ring 5 een eigen gezicht (thuis, maar fout). De
     Uitzichtschots van A kan dezelfde plek zijn: zet de Herinnering op de schots.
3. **Uit B:** de grenslijn als zichtbare **naad** in de vloer van de spiraal en de arena. Gif zuid, void noord, neutraal
   op de naad. Dit is goedkoop (de lijn komt gratis uit `ringAt`) en maakt de wissel leesbaar.
4. **Uit C:** "licht houdt de void weg" als het slot van Ankerkamer N (de zegellampen), en eventueel het Afgietsel als
   miniboss in de Ankerhal in plaats van een nieuwe Ankerknecht. Dat bespaart een model, en het Afgietsel is een
   "trailer" van het echte gevecht.
5. **Bewust niet:** de armen van B door seed-terrein (de duurste en meest risicovolle bouw, terwijl de poort-as van deze
   grens omlaag loopt en niet opzij [21 §5.3]), en echte teleport-lussen.

Volgorde bij akkoord (voorstel): de put-dungeon als vaste graaf (20 L1-a) en een handgelegd skelet (L2-a). Eerst de
gedeelde stukken die alle grenzen nodig hebben: zegelhaard, vangdamp/uitworp naar de haard, zegellamp. Daarna de
spiraal, en pas dan mobs en miniboss (`mobs`-scope).

## Open vragen voor de sparring

1. **Richting:** A (omlaag), B (rond), C (twee huizen), of de aanbevolen mix A + C-uitgang?
2. **Sokkels:** mogen er 3 naar ankers in de diepte (A, met "lens neemt daarna zelf hemelglas aan" voor herkansingen), of
   blijven ze alle 4 in de arena (B, C)?
3. **Poort:** vertrouwensval (springen in het gebroken zegel) of een begaanbare weg naar buiten (Noordbrug/trap, of de
   te perfecte gang)? Is "springen in de void" voor spelers te eng of juist het hoogtepunt?
4. **Vangdamp-kosten:** −4 harten en terug naar de laatste haard, of zonder schade? Telt dat ook als de speler in het
   gevecht valt (nu: uitworp naar het voorhof)?
5. **Lage zwaarte buiten het gevecht** (Schacht O): akkoord, of alleen in fase 2 van de wachter houden?
6. **Licht:** alleen tempel-zegellampen (besluit 15 blijft), of mogen spelers in de dungeon eigen fakkels zetten die bij
   de reset verdwijnen?
7. **Mobs:** kettingknechten, gifwaders, glitch-echo's, schaduwen. Komen die in deze fase (samen met de dungeon) of
   later? En wordt de miniboss een nieuw wezen of het Afgietsel (hergebruik)?
8. **Duur:** ~25 min voor de laatste dungeon. Klopt dat met "speed over ceremony", of korter (bv. G2 en Schacht O samen)?
9. **Eerste blik op ring 5:** willen we een gescript moment per speler (fog trekt terug, gestalte met witte ogen)? Dat is
   `atmosphere`/`corruption` (fase 5) en gaat nu alleen naar de backlog.
