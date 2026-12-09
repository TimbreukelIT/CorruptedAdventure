# 33 — Drie dungeonconcepten voor grens 3→4: De Asgezworene (2026-12-09)

Concept-opdracht voor de sparring: **geen besluiten**, wel drie duidelijk verschillende opties met een aanbeveling. Bronnen
staan onderaan; "besluit N" verwijst naar `docs/design/fase-4-zegelwachters-concept.md`.
Labels: **[feit]** staat in code, doc of screenshot (met pad). Al het andere is eigen ontwerp of afleiding.

## Samenvatting

1. **A — De Gebroken Leidingen** gaat *de kloofwand in*. Je daalt af door de droge bron in het voorhof en loopt via de
   sluiskamer onder de waterpoort naar buiten op het richelpad *achter* de vallen. Een lus door de wand voert je langs de
   voeten van de vallen en terug omhoog.
   - Je opent vier waterleidingen. Hun water vult het stuwbekken, en dat bekken breekt in fase 3 op de koning.
   - Gimmick: **water op lava wordt koudlava**. Dat bereidt fase 2 voor.
2. **B — Het Ketelhart** gaat *recht omlaag*. Onder het voorhof ligt een koninklijke stoomketel in dichte rots.
   - Gimmick: **stoomdruk**. Kleppen sturen druk naar geisers, liften (`updraft`) en ventrijen.
   - De centrale stoomkolom wordt de shortcut. Dat bereidt fase 3 voor (stoomstoten).
3. **C — Het Koninklijk Aquaduct** gaat *over de kloof*. Een geruïneerde boogbrug overspant de kom, in een lokale aswolk.
   - Gimmick: **as en zicht**. Vuurschalen maken schone bellen, en daarbuiten valt vonkenregen. Dat bereidt fase 1 voor.
   - Aan het eind stroomt het water weer over het aquaduct.
4. Alle drie passen binnen **één structure-start (±112)** en halen **17–20 min** zonder boss. De voetrivier (Y 63) ligt in
   alle gevallen buiten bereik. "De voet van de val" is daarom de voet van een val in de kom; zie §0.4 over de ringgrens.
5. **Aanbeveling: A, met twee leningen.**
   - Uit B: de zware zalen in dichte rots en een stoomkolom als shortcut.
   - Uit C: één vuurschaal-strook in de aanloop als les voor fase 1.
   - Waarom: A gebruikt wat deze grens uniek maakt (de vallen, het richelpad, de nissen), maakt van "het gestolen water
     terugbrengen" letterlijk de sleutel, en sluit causaal aan op twee van de drie bossfasen.
   - Kosten: het hoogste waterrisico van de drie. Dat is beheersbaar met een harde afstandsregel (§A10).

---

## 0. Uitgangspunten (gedeeld door A, B en C)

### 0.1 Assenstelsel en huidige maten

Het **assenstelsel** volgt `AshswornArenaPlan` [feit]:
- oorsprong = midden van de arena; y 0 = de vechtvloer;
- **+w = naar de kloof** (waterpoort; ring 4 ligt verderop), **−w = ring 3** (hoofdpoort, voorhof);
- u = dwars. "West" = −u, "oost" = +u. Dat is tempel-lokaal, geen kompasrichting.

De tempelvloer ligt op de mediaan van zeven oppervlaktepunten (`AshswornTemple.originY` [feit]), aan de rand meestal rond
**Y 96**. In de tekeningen staat daarom y 0 ≈ Y 96.

| Onderdeel [feit, `AshswornArenaPlan.java`, `W3.md`] | Maat |
|---|---|
| Vechtvloer | r 27,5 (Ø 55); podium tot r 29,5 (5 hoog); tribunes tot r 35,5; buitenmuur r 37,5, arcade 20 hoog, luifel tot 40 |
| Sokkels / zuilen | 4 sokkels op (±13, ±13), dus r ~18,4; 8 zuilen 3×3 op r ~23 |
| Lava (fase 2) | ring 2 breed op r ~18,4 (door de sokkels), kruis 1 breed; koudlavabruggen bij de sokkels (`COLD_LAVA`, vaste plekken) |
| Poorten | hoofdpoort 7 breed (−w); waterpoort 11 breed (+w) |
| Stuwbekken | 15 breed, van de waterpoort tot w 41. Het **staat vol water**, met overloopvallen om de 4 blokken tot 28 diep over de kloof (`AshswornTempleShape.basin`) |
| Voorhof | tot w −48, weg tot w −74; hete bron en droge bron aan weerszijden (u ±18, w −42) |
| Bereik nu | u ±63, w −74 … +63; plek 36 blokken achter de kloofrand, voorkant van de kloof af (`AshswornGorge`) |
| Uitworp nu | het voorhof (`exit` = w −44) |

### 0.2 Kloof en terrein

**[feit, `verdant-falls.md`, 21 §4.1]** De zone loopt over u 0…256: `steam_fens` (ring 3) op u 0–60, de afdaling
`verdant_falls` op u 60–216, de voetrivier op u 216–236 (Y 63, bed 57, 12–18 breed).
- **Hoefijzerkloof:** halve ellips met R 45–75; achterwand 25–40 na de rand; kom ≥ 0,65 R diep, sluit met een hals naar een
  uitloopgeul van 20–30 (rotsboog in 38–50 %). Kloofmeer typisch Y 72, 4–6 diep; wanden 20–40 (meestal 24, anders 32).
- **Vallen:** 12–20 langs de boog, om de 10–14, gevoed door een **randmeer** 5 achter de rand (5–7 breed).
  **Richelpad achter de vallen** op halve wandhoogte (3 breed, 3 diep, 4 hoog); **nissen** achter 1 op 3 vallen (3 × 4 × 5–8).

**In het tempelframe (afleiding):** achterwand op w 36; meer op y −24, bodem y −29…−30; richelpad y −12 (wand 32: meer −32,
richel −16); Y 63 = y −33; de kom loopt tot w ≈ 65–110; de voetrivier ligt op w ≈ 150+, **buiten ±112**.

### 0.3 Water- en hitteregels

Dit zijn feiten uit fase-1 ring 3, 21 §4.1, `verdant-falls.md` en de engine-regels in 30:
- **Water mag nooit aan lucht grenzen.** Alleen vallen uit de codelijst stromen.
- `TempleCanvas` zet blokken zonder updates en ticks. Water dat de tempel plaatst, ligt dus bevroren tot er een buurupdate
  komt. Zo zijn ook de overloopvallen van het bekken gezet.
- In de ring 3-helft (u < 128) is alles onder Y 63 dichte rots (`ring3Seal`), en er zijn geen ring 4-tunnels in de zone.
- Geplaatst water verdampt onder open hemel in ring 3, behalve op het ring 3-deel van `verdant_falls` (afkoelplek).
- Hitte: zon, of lava/magma/smeulsteen/fumarole/kookmodder binnen 4 blokken, ook ondergronds. Een dak geeft −0,5, water −2.
- **Spelers kunnen geen water plaatsen:** de bescherming weigert emmers. Elk watermechanisme in de dungeon is dus door de
  engine gestuurd (staat in `SavedData`, blokwissel).

### 0.4 De ringgrens

Dit is afleiding, met een open vraag.
- `ringAt` wisselt op de middellijn **u = 128** [feit, `verdant-falls.md` r. 80, 133].
- De achterwand (u ≈ 85–100) en de voet van haar vallen zijn dus formeel nog **ring 3**. Wel is het biome het ring
  4-overgangsbiome `verdant_falls` [feit, fase-1 r. 863], en het is een afkoelplek.
- Formeel ring 4 begint ongeveer op w 64–79, midden in de kom.
- Elk concept zet de uitgang aan de voet van een val. Optioneel loopt een oeverpad tot voorbij die lijn.

### 0.5 Het gevecht nu

Feit uit `W3.md`:
- **Aanvallen:** zwaardzwaai (vonkenboog vooraf), grondslag (vuurcirkel vooraf, springen ontwijkt, daarna zegelhart open)
  en asgreep (rooklijn, trekt naar hem toe).
- **Fase 1:** aswolk (zicht ~42); vonken schroeien buiten de **bellen (r 4,5) rond de sokkels**.
- **Fase 2:** lavakruis en -ring; koudlavabruggen bij de sokkels.
- **Fase 3:** waterpoort breekt, het bekken stroomt in, `wet_basalt` maakt de vloer glad, stoomstoten met aankondiging.

Motion-voorstellen uit m3 die de telegraftaal raken (nog te sparren): sweep als voortschrijdende boog (P2), slam als lopende
schokgolf (P13), `wet_basalt` die de wachter niet laat glijden (P7).
- **Regel voor alle drie de concepten:** een dungeon-telegraaf gebruikt hetzelfde beeld en geluid als de bossversie, zodat
  de les klopt.

### 0.6 Doelen voor grens 3→4

Uit de opdracht en 08 §5: 16–20 min; leer-sectie met 2 mechanieken; 3–4 variatieruimtes en 2 vechtkamers; miniboss met
een fase; 1 + 1 verborgen zegelhaard; 3–4 vallen of zijkamers. Vijandsvoorstellen uit 08: ontbrandende bronzen beelden of
skeletten, magmawezens. De mobs zijn nog niet gespard (V5 in 30), dus overal gelden **placeholders**.

### 0.7 Gedeelde bouwstenen (in alle drie nodig)

Uit 30 §3: zegelhaard met respawn per speler (`PlayerRespawnPositionEvent`, het bed blijft bewaard); encounter-nodes volgens
het trial-spawnerpatroon; schil van 2–3 plus feature-guard; parel- en chorusblokkade; blokwissel + display voor bewegende
delen (geen dragende platforms); regio-sfeer via payload; herstel uit de snapshot (besluit 13).

**Alle drie maken het voorlopige punt "kort voorhof, geen vallen of mobs" ongedaan.** Dat moet expliciet in de sparring.

### 0.8 Waarin ze verschillen

| | A | B | C |
|---|---|---|---|
| Richting | in de kloofwand, achter de vallen | recht omlaag onder het voorhof | over de kloof, in de aswolk |
| Gimmick | water op lava = koudlava | stoomdruk (kleppen, geisers, liften) | as en zicht (vuurschalen, bellen) |
| Bereidt voor | fase 2 (+ fase 3 via het bekken) | fase 3 | fase 1 |
| Arena-ingang | waterpoort (via het droge bekken) | hoofdpoort (zoals nu) | hoofdpoort (zoals nu) |
| Uitgang | Koningstrap buitenlangs naar de voet van de hoofdval | afvoerschacht binnendoor, door het valgordijn | pijlertrap naar de voet van de herstelde val |

---

## Concept A — "De Gebroken Leidingen" (achter de vallen)

### A1. Pitch

In het voorhof is de droge bron geen versiering maar een put. Je daalt erin af naar de koninklijke waterwerken die de koning
liet droogvallen. Door een sluiskamer onder het stuwbekken stap je door een val heen op het richelpad. Daar loop je achter
twintig vallende watergordijnen langs, omlaag naar de voeten van de vallen en door de rots terug.

Elke leiding die je opent, stuurt water op de lava (koudlava om over te lopen) en dan naar de sluiskamer. Als alle vier
lopen, vult het stuwbekken zich. Dat water is wat de koning in fase 3 breekt.

*Gevoel:*
- Koel en nat na de hitte boven. Het water koelt je letterlijk, want de hittewaarde zakt in water.
- Je ziet de kom alleen vertekend door het water: belofte zonder bereik.
- Je hebt het water zelf teruggebracht, en dat is het wapen.

### A2. Ruimte

```
 Bovenaanzicht, 1 teken ≈ 5 blokken. Boven = ring 3 (−w), onder = kloof (+w). Kom getekend met R 55.

            u: -75      -50      -25       0       25       50       75
 w  -74                               |weg|
 w  -48                 [HB]====== VOORHOF ======[D]          D  droge bron = put, wenteltrap 14 omlaag
 w  -37                        ==== hoofdpoort (dicht) ====    HB hete bron
 w    0                     (       ARENA Ø55        )
 w   18                     (   [ SLUISKAMER H1 ]    )         onder de waterpoort, y -12
 w   29                        ==waterpoort/BEKKEN==           bekken droog tot 4/4 aders lopen
 w   36   rand ~~~~~~~~~~~~~~\  ~ ~ val ~ val ~ ~  /~~~~~~~~~~~~~ rand (achterwand)
 w   45         arm W  W2 ::::\  richelpad y -12  /:::: O3     arm O
 w   55         [W3 Pomphuis]  \   KLOOFMEER y-24 /  [O2 Gietzaal]  (in de armrots, ≥ 4 van de wand)
 w   70              W4 valtrap |  M1 voetgalerij | O1 lavabuis
 w   85                         \__ hals → geul __/             (hals en geul: buiten de route)
 Onder de arena, y -40…-28:  [ M3 BEKKEN VAN DE SCHENKER ]  (w 0…28, u ±14; dichte rots onder y -33)
```

```
 Doorsnede over u = 0 (hoogte t.o.v. de vechtvloer, wand H 24)

  +20        arcade                                          rand
    0  voorhof─D │hoofdpoort│══════ ARENA ══════│waterpoort│bekken┐▔▔▔╲  randmeer (≥ 3 rots erboven)
  -12        D ╰═ LEIDINGGANG ════[SLUISKAMER H1]══venster══╡val│ richelpad ─── W/O
  -23                                         valtrap ╲     ╞val│ M1 voetgalerij (vloer 1 boven het meer)
  -24  ................................................ ~~~~~~~~ KLOOFMEER ~~~~~~~~
  -33  Y 63 ── dichte rots (ring3Seal) ───────────────────────────────────────────
  -40         [ M3 BEKKEN VAN DE SCHENKER 28 × 24 × 12 ]   ≥ 8 rots tot elke meerbodem
```

**Maten:**
- *Droge bron:* schacht Ø 5, wenteltrap 14 omlaag.
- *Leidinggang:* 3 breed × 4 hoog, ~60 lang, met 8 rots onder de vechtvloer.
- *Sluiskamer:* 21 × 15 × 9 (y −12…−3). Een venster van 3 breed achter de dichtstbijzijnde val van de achterwand; het plan
  kiest die val uit `IslandField`.
- *Richelpad:* het bestaande pad, 3 breed. Plekken zonder pad worden in de wand doorgetrokken.
- *Pomphuis W en Gietzaal O:* elk ~17 × 17 × 9, in de armrots met ≥ 4 rots naar de wand.
- *Valtrap:* 3 breed, 1:2, van y −12 naar −23.
- *Voetgalerij:* ~3 breed, de achterkant van 5–7 valvoeten, met de vloer op meerhoogte + 1.
- *Lavabuis:* 5–7 breed (zoals de ring 3-buizen), stijgt van y −30 naar −12.
- *Reikwijdte:* alles binnen r ≤ 85 (bij R 75 blijft de route in de binnenste ~120° van de boog).

### A3. Omgeving

- **Vallen:** het hart van het concept. Een val is een gordijn: drempel, schuilplek (vuur ziet je er niet doorheen) en
  venster. De nissen achter 1 op 3 vallen worden kamertjes: haard, uitzicht, zijkamer.
- **Kloof en richels:** het bestaande richelpad is de ruggengraat; de dungeon groeit eraan vast de rots in. De rotsboog
  bij de hals, als die er is, is het verre uitzicht vanuit de voetgalerij.
- **Stoom:** waar een geopende leiding op lava valt, ontstaat een stoomwolk van 3 s. Die verbergt je voor de beelden en
  verbrandt wie erin blijft staan (> 1 s).
- **Lava:** lavanissen en de lavabuis zijn in de dungeon gezette lava (stilstaande bronnen in een kom, nooit tegen een
  wand met lucht ernaast). Lava is de hittebron die je onder het dak toch verhit, zodat de koele valkant en de hete rotskant
  tegen elkaar inspelen.
- **Water als sleutel (ja, letterlijk):**
  - Vier **aders** (leidingen) liepen ooit van de vallen naar de bron van de tempel; de koning sneed ze af.
  - Elke ader heeft een sluiswiel in de dungeon.
  - Open = een straal uit een bronzen spuier in de sluiskamer, zichtbare voortgang (0/4 … 4/4).
  - Bij 4/4 loopt de sluiskamer over in de sluisschacht en vult het **stuwbekken**.

### A4. Aanloop

- **Van ver:**
  - de kroontorens en de luifel (bestaand);
  - nieuw: een **omgevallen stenen bronkruik** van ~20 lang op de rand naast de waterpoort, met de tuit naar de kloof;
  - eronder, tussen de levende vallen, **één droge val**: een donkere kalkstreep in de wand waar geen water meer loopt
    (afleiding: blokpatroon, geen vloeistof).
  - Vanaf de overkant van de kom en vanuit ring 4 lees je het verhaal zonder één woord.
- **Les fase 1 (lening uit C):** het laatste stuk van de weg ligt in een zwaardere lokale aswolk met drie vuurschalen. Je
  loopt van bel naar bel en de vonken branden ertussen. Dat is kort (~1 min) en zonder vijanden.
- **Compressie:** het tralie van de hoofdpoort toont de slapende koning en vier droge goten bij de sokkels. Daarna komt de
  put: Ø 5, donker, en het geluid van de vallen zwelt aan door de rots.
- **Drempel:** in de sluiskamer stap je door het venster dwars door de val het richelpad op. Licht, geluid en temperatuur
  draaien om, en je ziet de kom voor het eerst, vervormd door het water.

### A5. Dungeon-graaf

```
 VOORHOF --> DROGE BRON --> LEIDINGGANG --> SLUISKAMER (H1, hub, spuiers 0/4) ··zicht door de val··
 SLUISKAMER --> W1 Lekkende Nis (leer 1: wiel → water op lava → koudlava 15 s)
            --> W2 Richelpad (leer 2: gordijn = dekking tegen vuur; vonkenvensters; brokkelrichel)
            --> W3 POMPHUIS WEST (vechtkamer 1 + twee wielen tegelijk)  ==> ader 1
            --> W4 Valtrap --> M1 VOETGALERIJ (variatie: stoom achter de valvoeten; zijnis = verborgen haard H2,
                                               uitzichtnis door de hoofdval)  ==> ader 2 (Stuwnis)
            --> M3 BEKKEN VAN DE SCHENKER (miniboss, 1 fasewissel)  ==> ader 3 (zijn kruik)
            --> O1 LAVABUIS (variatie: koudlava-stapstenen op ritme, magmawezens) 
            --> O2 GIETZAAL (vechtkamer 2: ontbrandende beelden, vloer met lavagoten)  ==> ader 4
            --> O3 Kraaggang (as-korst plafond)  --#binnendeur#--> SLUISKAMER        (lus dicht = shortcut)
 SLUISKAMER (4/4) --> sluisschacht --> STUWBEKKEN (loopt vol achter je) --> waterpoort --> ARENA
 ARENA (zege) --> bekkenlip breekt open --> KONINGSTRAP --> VOET VAN DE HOOFDVAL (uitgang)
```

- **Sloten en sleutels:**
  - *intern:* aderstaat, geen items. Het sluiswiel is het mechanisme.
  - *lus:* de binnendeur van O3 naar de sluiskamer gaat alleen van binnen open.
  - *bosssleutel:* 4/4 aders vult het bekken en opent de sluisschacht.
  - *wekken:* de vier oerijssokkels in de arena (besluit 4 blijft).
- **Sokkels:** blijven in de arena. Elke ader eindigt als dun kanaal bij één sokkel. Door het tralie van de hoofdpoort zie
  je aan het begin vier droge goten; elke geopende ader vult de zijne, dus bij binnenkomst lopen ze alle vier. *Optie M:* de
  koudlavabruggen van fase 2 ontstaan precies waar die kanalen de lava raken.
- **Cyclus:** sluiskamer → west → omlaag → onder de arena → oost → sluiskamer (één grote lus, 01 §2). Zijlus: de voetgalerij
  heeft een korte doorsteek door de hoofdval terug naar W2.
- **Checkpoints:**
  - H1 in de sluiskamer: start van de lus én bossdrempel. Van H1 naar de arena is ~25 s.
  - H2 verborgen in een nis achter een val in de voetgalerij. Je moet door een gordijn dat dicht lijkt; er zit een tweede
    venster achter.
- **Pacing (min):**

  | Aanloop + put | W1 | W2 | W3 | W4 + M1 | M3 | O1 | O2 | O3 + lus | Totaal |
  |---|---|---|---|---|---|---|---|---|---|
  | 2 | 1,5 | 2,5 | 2,5 | 2 | 3 | 2 | 2,5 | 1 | ≈ 19 |

### A6. Kern-gimmick: water op lava

- **Bestaand:** `cold_lava`-familie (fase 2 zet al `COLD_LAVA` [feit]), `ash_crust` (valt als een speler eronder loopt,
  keten ≤ 64 [feit]), `smoldering_stone`, `glowing_fissure`, `pumice_raft` (drijft op lava), `tidestone`/`mossy_tidestone`
  en `aquamarine` voor de waterwerken, de bestaande kloofvallen, en `wet_basalt` (fase 3) als natte vloer bij de spuiers.
- **Nieuw:**
  - `sluice_wheel`: brons, rechtsklik; de server zet de staat; de display draait mee.
  - `bronze_spout`: decor; de engine zet er water onder.
  - Een korstregel: lava onder een open straal wordt `cold_lava` voor 15 s. 3 s voor het eind gloeit de korst oranje en
    knispert hij; daarna wordt het weer lava (blokwissel, ≤ 60 blokken per keer).
  - Leidingwater: bronblokken in gesloten goten (stenen randen, geen lucht ernaast of eronder). Water verspreidt zich
    daardoor alleen binnen de goot.
- **Leren:**
  1. W1: één wiel, één lavaplas van 5 breed. Draai, wacht op de stoom, loop over de korst. Het gaat fout pas als je blijft
     staan.
  2. W2: een val is dekking. De beelden aan de overkant (in de wand) spuwen vonken naar wie op een open stuk staat. Achter
     een gordijn zien ze je niet.
- **Variëren:**
  - W3: twee wielen die elk een halve brug maken. Solo: het tweede wiel heeft een contragewicht van 20 s; met meer spelers
    houdt één de brug.
  - M1: stoom achter de valvoeten als zicht- en tijdsvenster.
  - O1: koudlava-stapstenen die op ritme korsten. De straal pendelt tussen drie spuiers, telegraaf = het geluid in de buis.
  - O2: vecht op een vloer met lavagoten. Een wiel in de hoek zet alle goten 15 s dicht.
- **Toetsen in het bossgevecht:**
  - Fase 2: de koudlavabruggen bij de sokkels zijn nu iets wat je kent. Je weet dat korst draagt en wanneer hij breekt.
    *Optie M:* de bruggen krijgen dezelfde 15 s-cyclus en hetzelfde gloeien.
  - Fase 3: het water dat je terugbracht, breekt door de waterpoort (verhaal, geen nieuwe mechaniek).

### A7. Vijanden en vallen

Alle vijanden zijn placeholders (V5).
- **Bronzen beeldwachters** (W2, W3, O2):
  - Telegraaf: de ogen gloeien 20 ticks, daarna komt een vonkenstraal in een rechte lijn (de grond kleurt 10 ticks
    vooraf langs de lijn).
  - Ze lopen niet. Achter een valgordijn of in stoom verliezen ze je.
- **As-afgietsels** (M1, O3), naar de ring 3-horror: as-gestalten die openbarsten. Telegraaf: as sijpelt 20 ticks
  uit de barsten, daarna komt er een husk-achtige mob uit.
- **Magmawezens** (O1): springen uit de lava. Telegraaf: bellen en oranje gloed in de plas, 30 ticks.
- **Miniboss "De Schenker"** (M3):
  - Een bronzen schenker van ~5 hoog met een tweede kruik aan een ketting.
  - Fase 1: zwaaien met de kruik (boog vooraf).
  - Op 50 % slaat hij de kruik stuk. De vloer van de zaal loopt onder (`wet_basalt`), stoom stijgt op uit de lavaranden,
    en hij wordt sneller. Dat is een voorproef van fase 3.
  - Zijn kruik is ader 3.
- **Vallen:** *brokkelrichel* (W2, display + blokwissel, 40 ticks kraken); *as-korst plafond* (O3, bestaand gedrag, stof
  als telegraaf); *vonkenvenster* (W2, gloeiende stip op de vloer 20 ticks vooraf); *zijkamer* met de onthoofde
  koningskroon als lore (M1).

### A8. De poort

Na de zege breekt de lip van het nu lege bekken open. De **Koningstrap** loopt buitenlangs de steunberen naar beneden,
24 treden in de wand, en eindigt op een stenen terras aan de voet van de grootste val.

Wat je ziet: voor het eerst de kom van onder en zonder water ertussen, met twaalf tot twintig vallen rondom, het turquoise
meer, nevel (`waterfall_mist`), tropische bomen en papegaaien. Door de hals, onder de rotsboog als die er is, ligt het groene
land van ring 4; achter en boven je hangt de zwarte aswolk boven de rand. De droge val naast je loopt weer: een dunne straal
uit de tuit van de stenen kruik, door de engine gezet.

Een oeverpad over de droge oever van een arm brengt je voorbij u 128, formeel ring 4.

### A9. Arena

- **Blijft:** Ø 55, alle maten, alle drie de fasen, de sokkels en het ritueel.
- **Verandert:**
  - De ingang wordt de **waterpoort**. De hoofdpoort blijft het tralie-venster van de aanloop.
  - Het bekken is **droog tot 4/4** (nu vol [feit]). Het vult zich achter de spelers zodra de arena sluit (besluit 6), en
    het herstel zet het weer droog.
  - Vier dunne goten bij de sokkels (cosmetisch, of optie M met de bruggen).
  - Na de zege gaat de bekkenlip open.
  - De uitworp verschuift naar H1 of de voet van de val.
- **Gevolg:** de overloopvallen van het bekken bestaan pas na 4/4. De tempel ziet er bij aankomst droger uit, wat bij het
  verhaal past.

### A10. Haalbaarheid

| Onderdeel | Omvang | Toelichting |
|---|---|---|
| Embedding langs achterwand, richelpad, vallen (`IslandField`) | L | generate-and-test op H 24/32 en R 45–75; de val-posities moeten exact |
| Zalen en gangen in rots | M | engine-modules (30 L3) |
| Valgordijn-drempels | M | hergebruik van de bestaande richel en nissen; nieuwe nissen alleen waar het plan ze vraagt |
| Sluiswiel, aders, spuiers, bekken vullen | M | staat, blokwissel, gesloten goten; raakt de goedgekeurde tempelcode (bekken) |
| Koudlava-cyclus | S–M | hergebruik van `COLD_LAVA`; ≤ 60 blokken per wissel |
| Beeldwachters, afgietsels, magmawezens | M per mob | `mobs`, nog niet gespard |
| Miniboss Schenker | L | `mobs` |
| Koningstrap, kruikmonument, droge val | S | `structures` |

**Risico's:**
1. **Water (hoog).**
   - Vallen zijn bevroren stromend water; één buurupdate en ze lopen de dungeon in.
   - *Harde regel:* geen enkele runtime-blokwissel binnen 2 blokken van valwater of meerwater. Drempels gebruiken alleen
     de bestaande richel/nis-openingen, die de waterscan al accepteert.
   - Het **randmeer** (5 achter de rand) ligt boven de sluiskamer en de valtrappen: ≥ 3 rots eronder.
   - De waterscan krijgt een dungeon-variant.
2. **Embedding (hoog).** Kloven variëren sterk. De fallback is "alleen achterwand": geen armzalen, wel de lus via de
   lavabuis onder de rand.
3. **Perf (laag–middel).**
   - De dungeon ligt grotendeels in de kloof- en randchunks. De kloof meet 1,0–1,1× ring 4; de dure chunks zijn de
     `steam_fens`-rand [21 §4.4].
   - Geen noise- of aquiferwijziging; alleen het piece per chunk (doel ≤ 5 ms mediaan).
   - Runtime: stoomparticles alleen in regio's met spelers.
4. **Sequence-break (laag):** alles is binnen en in rots; parel/chorus zijn geblokkeerd.

**Raakt:** besluit 4 (blijft); 6 (bekken vult na het sluiten); 13 (herstel zet het bekken droog); 14 (de kloof wordt
essentieel); 15 (bescherming over de wand); 18 (openingen in de kloofwand); het voorlopige "geen vallen of mobs"; de uitworp
in `AshswornTemple`.

---

## Concept B — "Het Ketelhart" (de koninklijke stoomketel)

### B1. Pitch

De koning stal het water om het te koken: onder zijn tempel staat een ketel zo groot als een kathedraal, gestookt door een
magmakamer. De hete bron in het voorhof is maar zijn uitlaat. Je laat de bron leeglopen en daalt via de schacht af, langs
pijpgalerijen en drukkamers. Vier kleppen zetten de ketel weer op druk, en de centrale stoomkolom tilt je in één adem terug
naar het voorhof, waar de hoofdpoort openblaast.

*Gevoel:* een levende machine die ademt en sist. Ritme lezen (geisers, venten) is overleven. Industrieel-edel, als Iron Keep
in brons en koper. Het contrast met de groene kloof komt pas bij de uitgang.

### B2. Ruimte

```
 Bovenaanzicht, 1 teken ≈ 4 blokken.

            u: -48      -24        0       24       48
 w  -74                        |weg|
 w  -60            [V3 Overdruk]          [V2 Kolenbunker H2]
 w  -44         [HB]==== KETELSCHACHT Ø13 ====[D]       schacht onder het voorhof, y -46…0
 w  -37              ==== hoofdpoort = drukpoort ====
 w  -20          ((   PIJPENGALERIJ (ring r 20-24, y -30)  ))
 w    0          ((  [V1 Mistketel]   ARENA erboven   ))
 w   10               [ KETELHART 30 × 30, y -46…-34 ]    lavaput midden, dichte rots
 w   29                ==== waterpoort/bekken ====
 w   34                          ║ afvoerschacht (alleen na de zege)
 w   36   rand ~~~~~~~~~~~~~~~ \ val ║ val / ~~~~~~~~~~~~~~
```

```
 Doorsnede over u = 0

    0  weg ─ voorhof [stoomrooster]─│hoofdpoort│══ ARENA ══│waterpoort│bekken ┐
  -16       HB-trap╲ [DRUKZAAL H1]                                    afvoer ║ (in de wand)
  -24              ║ schacht         P1 geiserbordessen                      ║
  -30              ║ updraft-kolom ══ PIJPENGALERIJ (ring) ══                ║
  -33  Y 63 ───────║────────────────────────────────────────────────── ╞val ╡ nis, y -23
  -46              ╚══════ [ KETELHART: lavaput, ketel 13 hoog ] ══    ║
  -50  ................ schil 3; alles boven Y −50 en ≥ 8 rots tot de kloofwand ......
```

**Maten:**
- *Ketelschacht:* Ø 13, 46 diep. Een wandpad van 3 breed met bordessen; in het midden een updraftkolom van 3 × 3.
- *Drukzaal:* 15 × 21 × 8 op y −16.
- *Pijpengalerij:* ring van 4 breed × 6 hoog op r 20–24 onder de arena (≥ 20 rots onder de vloer).
- *Kamers V1–V3:* ~15 × 15 × 10.
- *Ketelhart:* 30 × 30 × 13, vloer Y ~50.
- *Afvoerschacht:* wenteltrap Ø 5 in de wand, 23 omlaag.
- *Reikwijdte:* alles binnen r ≤ 60 en y ≥ −50.

### B3. Omgeving

- **Stoom en geisers:** het thema zelf. De hete bron (bestaand, met geiser) is de uitlaat. `steam_fens` boven (stoomkolommen,
  kookpoelen) vertelt aan de oppervlakte al wat er onder zit.
- **Lava:** de magmakamer onder de ketel. Ring 3 heeft echte magmakamers (30–60 breed, Y −40…10 [feit, fase-1]); de
  ketelput is er een kleine, gebouwde versie van.
- **Water:** het gestolen water staat in de ketel (dicht, niet zichtbaar). Je ziet het alleen als stoom, tot de uitgang.
- **Kloof, richels en vallen:** pas bij de uitgang. Dat is een bewuste spaarzaamheid, maar ook de zwakte van dit concept.

### B4. Aanloop

- **Van ver:** een **dikke witte stoompluim** boven het voorhof, die op het ritme van de ketel pulseert, en 's nachts een
  rode gloed uit de roosters in de weg. De pluim is particles via de regio (client); de staat komt van de server.
- **Compressie:** in het voorhof sluit een klep de hete bron. De bron zakt leeg (blokwissel in 3 stappen), en onder het
  water ligt een smalle stoomtrap: nat, heet, 2 breed.
- **Drempel:** de ronde **drukdeur** (brons, 5 Ø) die met een sis opengaat. Daarachter ligt de schacht: 46 diep, gerommel van
  onder, en de ketel gloeit rood in de diepte.

### B5. Dungeon-graaf

```
 VOORHOF --klep 0--> STOOMTRAP --> DRUKDEUR --> DRUKZAAL (H1, drukmeter 0/4)
 DRUKZAAL --> P1 Geiserbordessen (leer 1: geiser als lift op ritme) --> P2 Ventgang (leer 2: ventrij, sis = 1 s)
          --> PIJPENGALERIJ (ring, cyclisch) --+--> V1 MISTKETEL (variatie: stoomzaal, zicht ↔ dekking)  ==> klep 1
                                               +--> V2 KOLENBUNKER (vechtkamer 1, as-korst; geiser naar H2)  ==> klep 2
                                               +--> V3 OVERDRUKKAMER (variatie: drukmeter loopt op)  ==> klep 3
                                               (vrije volgorde; met meer spelers splitsen)
 3 kleppen --> valluik --> KETELHART (vechtkamer 2 + miniboss Ketelwachter)  ==> klep 4
 KETELHART (4/4) --> updraft-kolom ==> VOORHOF (shortcut, 46 omhoog in ~6 s) --> hoofdpoort --> ARENA
 ARENA (zege) --> afvoerschacht in de bekkenvoet --> nis achter de hoofdval --> VOET VAN DE VAL
```

- **Sloten en sleutels:**
  - *intern:* drukstaat per klep.
  - *bosssleutel:* drukmeter 4/4, dan blaast de hoofdpoort open (het is al de bosspoort).
  - *wekken:* oerijs op de sokkels (besluit 4).
- **Sokkels:** in de arena. Vier koperen drukleidingen lopen onder de vloer naar de sokkels. Per klep gaat één koperen
  inleg van het zegelmotief (bestaat [feit, `W3.md`]) gloeien en stomen. Je ziet het door het tralie en vanuit de updraft.
- **Cyclus:** de pijpengalerij is een ring. De updraft is de shortcut van de bodem naar boven, en hij werkt pas na het
  Ketelhart.
- **Checkpoints:** H1 in de drukzaal. H2 verborgen in een nis hoog in de kolenbunker, alleen bereikbaar door op het juiste
  moment op een geiser te staan.
- **Pacing (min):**

  | Aanloop | P1 | P2 | Galerij | V1 | V2 | V3 | Ketelhart + miniboss | Updraft + poort | Totaal |
  |---|---|---|---|---|---|---|---|---|---|
  | 2 | 1,5 | 1,5 | 1 | 2,5 | 3 | 2,5 | 4 | 0,5 | ≈ 18,5 |

### B6. Kern-gimmick: stoomdruk

- **Bestaand:**
  - `geyser`: ritme 80–200 t, 1 s waarschuwing, ~5 omhoog, geen valschade, een afgedekte opening blokkeert hem [feit];
  - `updraft`: tilt spelers ~8 blok/s, werkt in de lucht, code op beide kanten zonder client-class [feit, `UpdraftBlock`];
  - `fumarole` (hittebron), `boiling_mud` (vertraging + hitte), `bubble_spring`, `smoldering_stone`.
- **Nieuw:**
  - `steam_valve`: wiel; de staat leeft op de server.
  - `steam_vent`: een richtingsblok dat op staat vuurt. Telegraaf: sis + witte pluim 20 ticks vooraf. Schade 3 + duw.
  - Een drukmeter: block display met een naald.
  - Een updraft-variant met stoombeeld (zelfde code, eigen textuur).
  - Een geisergrens: de engine zet een rooster op of af.
- **Leren:**
  1. P1: de geiser als lift. Drie bordessen, je wacht op de waarschuwing.
  2. P2: een ventrij in een gang. Je leert de sis lezen en loopt in de pauzes.
- **Variëren:**
  - V1: een zaal vol stoom (regio-mist). De beelden zien je niet, maar jij ziet ook weinig.
  - V2: een gevecht tussen geisers die vijanden én jou lanceren.
  - V3: de meter loopt op; bij vol vuren alle venten (3 s crescendo). De klep zit aan de overkant.
  - Ketelhart: alles samen.
- **Toetsen in het bossgevecht:**
  - Fase 3: de stoomstoten met aankondiging krijgen **precies** de sis en pluim van `steam_vent` (S, alleen beeld en geluid).
  - *Optie M:* in fase 3 worden de sokkels updraft-ontsnappingen van 4 hoog boven de gladde vloer. Dat raakt het
    goedgekeurde gevecht.

### B7. Vijanden en vallen

- **Stokers** (galerij, V2): met as bedekte skeletten die gloeiende kolen gooien. Telegraaf: een boogspoor van vonken,
  20 ticks.
- **Bronzen beeldwachters** (V1): als in A, maar blind in stoom.
- **Magmawezens** (Ketelhart): splitsen zich, en springen uit de put met 30 ticks gloed.
- **Miniboss "De Ketelwachter"** (Ketelhart):
  - Een bronzen golem met een ketel als buik.
  - Fase 1: slagen en ventstoten uit de buik (pluim 20 ticks vooraf).
  - Op 50 % scheurt de buik. Kookwater stroomt eruit en vormt `boiling_mud`-plassen die vertragen, en hij wordt sneller.
  - Klep 4 zit in zijn rug.
- **Vallen:** ventrijen (P2, V3); as-korst in de kolenbunker; een kookmodderbodem in de galerij; zijkamer: het
  stokersverblijf met lore over het koken van de bron.

### B8. De poort

Na de zege opent een luik in de bekkenvoet. De **afvoerschacht** draait 23 blokken omlaag door de wand, en het geluid van
water wordt steeds luider. Je komt uit in een nis **achter** de hoofdval: een muur van vallend wit water met licht erdoor.

Je stapt door het gordijn heen op een rotsblok aan de voet. Wat je ziet: de hele kom ineens, groen en nat; ring 4 door de
hals; boven je de aswolk; de stoompluim boven de tempel wordt dunner en stopt.

### B9. Arena

- **Blijft:** alles. De ingang blijft de hoofdpoort.
- **Verandert:** de hoofdpoort krijgt een staatsslot (drukmeter); een stoomrooster in het voorhof; vier gloeiende koperen
  inleggen; een luik in de bekkenvoet na de zege; de telegraaf van de stoomstoten (alleen audiovisueel).
- **Het minst invasieve concept voor de goedgekeurde tempel.**

### B10. Haalbaarheid

| Onderdeel | Omvang | Toelichting |
|---|---|---|
| Schacht, galerijen, kamers in rots | M | eenvoudige vormen; embedding bijna onafhankelijk van de kloof |
| Kleppen, venten, meter, roosters | M | nieuwe blokken + staat; `blocks`/`infra` |
| Geiser- en updraft-hergebruik | S | bestaand gedrag |
| Stoom-regio's (mist) | M | `atmosphere`, via de engine-regio's |
| Miniboss Ketelwachter | L | `mobs` |
| Afvoerschacht naar de nis | M | het eindpunt hangt wel van de valpositie af |

**Risico's:**
1. **Water (laag):** de dungeon ligt ≥ 8 van de kloofwand en grotendeels onder Y 63. Alleen de afvoerschacht raakt de
   valnis.
2. **Perf (laagst):** het grootste deel is lucht in dichte rots. Er zijn geen vloeistoffen behalve de ketelput, die onder
   Y 63 ligt en nergens water raakt.
3. **Ontwerp (middel–hoog):** het lijkt op de ondergrondse concepten van 1→2 en 2→3 (krypte, hypogeum). De unieke kloof
   wordt pas in de laatste minuut gebruikt, en "water terugbrengen" blijft abstract.

**Raakt:** besluit 4 en 17 blijven heel; besluit 13 (meter en kleppen terugzetten); de hete bron in het voorhof wordt een
mechanisme; het voorlopige "geen vallen of mobs".

---

## Concept C — "Het Koninklijk Aquaduct" (over de kloof, in de aswolk)

### C1. Pitch

Over de kom staat het aquaduct dat ooit het water van de vallen naar de tempel droeg, nu zwart en gebroken in een eigen
aswolk. Je loopt bovenlangs, door de breuk omlaag en onderlangs naar de pijler midden in het meer, en weer omhoog naar het
waterhoofd op de andere arm. Vuurschalen zijn de enige plekken waar je kunt ademen en zien. Als het waterhoofd opengaat,
loopt het water weer over de bogen naar het stuwbekken van de tempel.

*Gevoel:* hoogte, wind en blindheid. De kom ligt 24 blokken onder je, maar je ziet hem alleen als de as even breekt.
Monumentaal: de Pont du Gard in Lothric-stijl. Het meest "Elden Ring-landschap" van de drie.

### C2. Ruimte

```
 Bovenaanzicht, 1 teken ≈ 5 blokken. Kom met R 60.

            u: -80      -50      -25       0       25       50       80
 w  -48                 [HB]==== VOORHOF H1 ====[D]
 w  -37                   ╔═ westzuilengang      ==hoofdpoort==   oostzuilengang ═╗
 w    0                   ║  (rand, aswolk)  (   ARENA Ø55   )   (rand)           ║
 w   29                   ║                   ==waterpoort/BEKKEN==               ║
 w   36   rand ~~~~~~~~~~ ╫ ~~~~~~~~~~ \ val val val val / ~~~~~~~~~~~~~~~~~~~~~~ ╫ ~
 w   41                   ║              ╲ spoor-aquaduct ║ (u 0, w 41→62)       ║
 w   55           [WESTTOREN]═══DEK═══╳breuk═══[MIDDENPIJLER H2]═══DEK═══[WATERHOOFD]  (op de armranden)
 w   62                    ║   ║   ║   ║   ║   ║  KLOOFMEER  ║   ║   ║   ║          pijlers in het meer
 w   90                              \__ hals → geul __/
```

```
 Doorsnede over w = 58 (dwars over de kom)

   +6  ▓WESTTOREN▓ ══bovendek (droge goot = pad, borstwering 1)══ ╳ ══▓MIDDEN▓══ bovendek ══ ▓WATERHOOFD▓
    0  rand  ▓    ║ ╲╱ ║ ╲╱ ║   breuk  ║ ╲╱ ║ PIJLER  ║ ╲╱ ║ ╲╱ ║                 ▓  rand
  -12        ▓    ═══ onderdek (arcade) ═════════════ H2 ════════════                ▓
  -24  ~~~~~~~~~~ ║ ~~~~~ ║ ~~~~~ ║ ~~~~~ ║ ~ cisterne ~ ║ ~~~~~ ║ ~~~~~ KLOOFMEER ~~~~~~~
  -29             ▀  pijlervoeten in de meerbodem (steen vervangt water: geen stroming)
```

**Maten:**
- *Overspanning:* rand tot rand (2R + 10 = 100–160). Het plan kiest de doorsnede waar de kom ≤ 140 breed is, zodat de
  torens binnen r ≤ 105 blijven.
- *Bovendek:* y +6, goot 3 breed. *Onderdek:* y −12, op de hoogte van het richelpad.
- *Bogen:* 9–11 breed; pijlers 5 × 5.
- *Middenpijler:* 15 × 15, in het meer, met daarin een cisterne (vechtkamer) en H2.
- *Spoor-aquaduct:* van de middenpijler naar de bekkenlip (w 41).
- *Torens:* 11 × 11 × 20 op de armranden.
- *Zuilengangen:* 5 breed langs de buitenkant van de arenamuur.

### C3. Omgeving

- **Kloof:** wordt overspannen. De bogen kaderen de vallen; ze staan **tussen** de valkolommen, die het plan uit
  `IslandField` leest. De pijlervoeten staan in het meer: steen vervangt meerwater zonder dat er water aan lucht komt.
- **Richels:** het onderdek sluit op richelhoogte aan op het bestaande richelpad (zijlus via een arm).
- **As:** een lokale, dikke aswolk boven de kom (zicht ~10), met de grensmuur als verklaring: "de mantel van de koning".
  Vonkenregen buiten de bellen.
- **Water als sleutel:**
  - Het aquaduct is droog. Het waterhoofd (miniboss) heeft de bronsluis.
  - Opent die, dan stroomt water over het bovendek terug naar de middenpijler en via het spoor naar het bekken.
  - Het is zichtbaar, luid en spectaculair, maar het is runtime-water over ~150 blokken goot.
- **Stoom en lava:** alleen in de torens (vuurschalen, smeulsteen). Dit concept is het minst "heet".

### C4. Aanloop

- **Van ver:** de bogen over de kloof, zwart tegen de as, met brandende schalen bovenop. Je ziet ze van de `steam_fens`-kant
  en vanuit ring 4 (terug omhoog kijkend). Het sterkste landmark van de drie.
- **Compressie:** de westzuilengang langs de arenamuur. De aswolk wordt dikker (zicht 42 → 10), en de zuilen staan steeds
  dichter tot één doorgang van 3.
- **Drempel:** de poort van de westtoren. Je stapt het bovendek op en een windstoot opent de as 3 s lang (scripted,
  regio-payload). Dan zie je de kom, de vallen en de breuk in het dek.

### C5. Dungeon-graaf

```
 VOORHOF (H1) --> WESTZUILENGANG (leer 1: vuurschaal = bel; vonkenregen) --> WESTTOREN (vuur 1)
 WESTTOREN --> BOVENDEK W (leer 2: as-korst boven het onderdek; vuurketting met timers)
          --> BREUK --> pijlertrap omlaag --> ONDERDEK --> MIDDENPIJLER (vechtkamer 1 in de cisterne; H2 verborgen; vuur 2)
 MIDDENPIJLER --> pijlertrap omhoog --> BOVENDEK O (variatie: asadem-golven, zicht 3, om de 30 s)
          --> WATERHOOFD (miniboss "De Bronhoeder", vuur 3, bronsluis)  ==> water stroomt terug
 WATERHOOFD --> OOSTZUILENGANG (variatie + vechtkamer 2: as-afgietsels, vuur 4) --#poort van binnen#--> VOORHOF (lus)
 VOORHOF (4 vuren) --> hoofdpoort --> ARENA
 ARENA (zege) --> bekken leeg, spoor-aquaduct stroomt --> pijlertrap van het spoor --> VOET VAN DE HERSTELDE VAL
```

- **Sloten en sleutels:** vuurstaat (vier vuurschalen), de breuk (eenrichting omlaag) en de oostpoort (van binnen).
  Bosssleutel = 4 vuren.
- **Sokkels:** in de arena. Elk vuur dat je in de dungeon ontsteekt, ontsteekt een schaal bij één sokkel; dat zijn de
  bellen van fase 1 [feit, `W3.md`].
- **Cyclus:** de rand + het aquaduct maken één grote ring om de arena. Kleine lus: boven- en onderdek bij de middenpijler.
- **Checkpoints:** H1 in het voorhof. H2 verborgen in de middenpijler, achter de cisterne, bereikbaar via de onderste boog.
- **Pacing (min):**

  | Zuilengang W | Westtoren + dek W | Breuk + onderdek | Middenpijler | Dek O | Waterhoofd | Zuilengang O + lus | Totaal |
  |---|---|---|---|---|---|---|---|
  | 2 | 2,5 | 2 | 3 | 2 | 3,5 | 2,5 | ≈ 17,5 |

### C6. Kern-gimmick: as en zicht

- **Bestaand:** de fase 1-aswolk en bellen r 4,5 (gevechtscode [feit]); `ash_crust` (stort als je eronder loopt) [feit];
  `ash_layer`, `ash_block`, `smoldering_stone`; de aswolk als weer (fog ~16).
- **Nieuw:**
  - `ash_brazier`: aan/uit-staat. De server houdt de bellen bij, de client toont de bel als een gat in de regio-mist.
  - Vonkenregen: serverschade buiten de bellen in vonkregio's. Telegraaf: zwevende gloeistippen 20 ticks vooraf.
  - Asadem: de dichtheid pulseert per regio (staat + payload).
  - Het aquaductpalet: zwartgeblakerde steen en koperen goot.
- **Leren:**
  1. Zuilengang W: één schaal, één bel; buiten de bel vonken. Je loopt van bel naar bel.
  2. Bovendek W: de korst boven het onderdek. Wat je bovenop ziet, valt later op je.
- **Variëren:**
  - een vuurketting: schalen die 20 s branden, en je ontsteekt ze één voor één;
  - asadem-golven op het oostdek: zicht 3, om de 30 s, 2 s vooraf een aanzwellend geruis;
  - afgietsels die alleen in de mist bewegen (horror).
- **Toetsen in het bossgevecht:** fase 1 is letterlijk dezelfde situatie: aswolk, bellen rond de sokkels, vonken ertussen.
  Je kent de regel al en kunt je op de koning richten.

### C7. Vijanden en vallen

- **As-afgietsels** (zuilengangen, dek): verschijnen aan de rand van het zicht. Telegraaf: een as-sliert en een knarsend
  geluid, 20 ticks.
- **Asvogels / zwermen** (placeholder): duiken op wie buiten een bel staat. Telegraaf: een kras 30 ticks vooraf.
- **Miniboss "De Bronhoeder"** (waterhoofd):
  - Een gepantserde sluiswachter met een speer.
  - Op 50 % trapt hij de sluis half open. Het dek loopt onder en hij duwt je met waterstoten richting de borstwering
    (geen val in de kloof: de borstwering is hoog genoeg).
- **Vallen:** instortende dekdelen bij de breuk (display, 40 ticks kraken); as-korst; vonkenregen; zijkamer in de
  westtoren met uitzicht op de droge goot over de kom, en lore.

### C8. De poort

Na de zege is het bekken leeg en loopt het spoor-aquaduct vol. Over de lip valt een nieuwe, brede val 24 blokken het meer
in: de **herstelde Koningsval**. Een trap in de laatste spoorpijler brengt je naar de voet.

Wat je ziet: het aquaduct boven je, nu met water in de goot; de aswolk boven de kom die dunner wordt en oplost (regio uit);
de kom in volle kleur; door de hals ring 4. Vanaf de pijlervoet loopt een stapsteenpad van puimsteen naar de droge oever
van een arm.

### C9. Arena

- **Blijft:** alle maten, de fasen en de hoofdpoort als ingang.
- **Verandert:** vier vuurschalen bij de sokkels (cosmetisch; ze branden al in fase 1); het bekken droog tot het
  waterhoofd open is; de spoorpijler raakt de bekkenlip; de uitworp verhuist.

### C10. Haalbaarheid

| Onderdeel | Omvang | Toelichting |
|---|---|---|
| Aquaduct inbedden over variabele kommen, tussen valkolommen en rotsboog | L | grootste embedding-probleem van de drie |
| Pijlers in het meer | M | waterveilig; vraagt een eigen controle in de waterscan |
| Aswolk-regio's, bellen, vonkenregen, asadem | L | `atmosphere` + server-schade; veel particles boven een groot gebied |
| Runtime-water over ~150 blokken goot + nieuwe val | L | fluid ticks, herstel, lek bij de breuk |
| Zuilengangen en torens | M | bovengronds; blend moet passen (besluit 18) |
| Miniboss Bronhoeder | L | `mobs` |

**Risico's:**
1. **Perf (hoog):** meer chunks bovengronds en meer licht-herberekening; de client draagt mist en vonken boven de hele
   kom; de zone zit al boven het budget, al zijn de kloofchunks zelf goedkoop.
2. **Landschap (hoog):** de kom is het mooiste beeld van ring 4. Een brug erover verandert het (besluit 18, en de
   gebruikersfeedback van 2026-12-07 over verweven met het terrein [feit, `W3.md`]).
3. **Sequence-break (middel):** buiten kun je om de arena lopen; alleen staatsloten houden stand. Met eigen blokken
   bouwen buiten de beschermde box kan.
4. **Overlap met fase 5:** een lokale "asmantel" lijkt op de grensmuur, en die bouwen we nu niet (30, risico 14).
5. **Water (middel):** de pijlers zijn veilig, het runtime-water over het aquaduct niet vanzelf.

**Raakt:** besluit 4 (blijft); 13 (bekken en goot terugzetten); 14 (de kloof moet breed genoeg zijn); 15 (bescherming over de
brug); 18 (landschap); het voorlopige "geen vallen of mobs"; mogelijk de fase-5-muur.

---

## Vergelijking

| Criterium | A Gebroken Leidingen | B Ketelhart | C Koninklijk Aquaduct |
|---|---|---|---|
| Uniek voor deze grens | **hoog**: vallen, richels, nissen | laag–middel: ondergronds zoals 1→2, 2→3 | hoog: brug over de kom |
| Water als sleutel | **letterlijk** (aders → bekken → fase 3) | abstract (stoom) | letterlijk en zichtbaar (goot) |
| Bereidt voor | fase 2 + fase 3 | fase 3 | fase 1 |
| Landmark | kruikmonument + droge val | stoompluim | bogen over de kloof (sterkst) |
| Drempel | door de val het richelpad op | drukdeur boven de schacht | windstoot op het dek |
| Uitgang / onthulling | buitentrap, kom van onder | door het gordijn | voet van de herstelde val |
| Arena-ingreep | middel (waterpoort-ingang, bekken droog) | **laag** | middel (bekken droog) |
| Waterrisico | **hoog** (naast de vallen) | **laag** | middel (runtime-goot) |
| Perf-risico (zone boven budget) | laag–middel | **laag** | hoog |
| Embedding-risico | hoog | **laag** | hoog |
| Sequence-break | laag | laag | middel |
| Bouwomvang (excl. gedeelde engine) | M–L | M | L |
| Speeltijd zonder boss | ≈ 19 min | ≈ 18,5 min | ≈ 17,5 min |
| Sfeer (oud, edel, half aangetast) | edel waterwerk, nat, stil | industrieel, heet, luid | monumentaal, blind, winderig |

## Aanbeveling: A, met twee leningen

**Waarom A:**
1. **Het gebruikt wat er al is.** De kloof met richelpad en nissen is de sterkste natuurlijke dungeon van de vier grenzen
   (21 §4.3). A bouwt daaraan vast in plaats van eroverheen (C) of eronder (B).
2. **Het verhaal wordt mechaniek.** "De koning stal het water" wordt: jij brengt het terug, en jouw water breekt hem in
   fase 3. Dat is de causale koppeling tussen dungeon en arena die 30 en 02 zoeken.
3. **Teach → test klopt** voor fase 2 (koudlava) en, via het bekken, voor fase 3. De onthulling van de kom bij de uitgang is
   verdiend: je zag hem de hele dungeon door het water.
4. **Perf is beheersbaar.** Het meeste volume ligt in rots naast goedkope kloofchunks, zonder noise- of aquiferwijziging.

**De twee leningen:**
- **Uit B:**
  - Leg de zware volumes (Schenker-zaal, Gietzaal) in rots **≥ 4 van de wand** en de miniboss onder Y 63. Daar is geen
    water.
  - Maak de shortcut van de bodem naar de sluiskamer een **stoomkolom** (updraft-variant) in plaats van een binnendeur.
    Dat is spectaculairder, het werkt in multiplayer zonder dragende platforms, en de stoom ontstaat waar ader 3 op de
    lavaput valt.
- **Uit C:** één korte **vuurschaal-strook** in de aanloop (~1 min, zonder vijanden) als les voor fase 1. Dan zijn alle
  drie de fasen aangeleerd. De rest van C (het aquaduct) gaat niet mee: te duur en te ingrijpend voor het landschap.

**Voorwaarden voor A** (de grootste risico's vroeg afvangen):
1. Een **afstandsregel** in de engine: geen runtime-blokwissel binnen 2 van valwater of meerwater. Drempels alleen op de
   bestaande richel- en nis-openingen.
2. **Embedding-sweep** over 200 seeds en beide wandhoogtes (24/32) vóór de eerste bouwdag, met de fallback "alleen
   achterwand".
3. Een **dungeon-waterscan** naast de bestaande.
4. Een **perf-meting** van zone 3→4 met dungeon, tegen de eindstand van de hermeting die nog openstaat [21 §4.4].

Als dit te riskant blijkt (punt 2 faalt), is **B de terugvalroute**. Diezelfde graaf (sluiskamer, vier aders, Schenker)
kan onder de tempel blijven en alleen voor de drempel en de uitgang door de val naar buiten komen. Dan verlies je het
richelpad als ruggengraat, maar het verhaal blijft.

## Open vragen voor de sparring

**Ronde 1 — vorm**
1. Welk concept of welke mix: A + leningen *(aanbevolen)*, B (veiligst), C (spectaculairst, duurst)?
2. Arena-ingang: de waterpoort via het droge bekken *(A)*, of de hoofdpoort zoals nu *(B/C)*?
3. Mag het goedgekeurde bekken **droog beginnen** en pas door de dungeon vollopen? Dat vergt een herstelregel en een
   voor/na-shot.
4. Uitgang: de voet van de achterwandval (gevoel ring 4, formeel ring 3), plus een oeverpad tot voorbij u 128?

**Ronde 2 — inhoud**
1. Koudlava 15 s met 3 s gloei-telegraaf: goed, en dezelfde cyclus voor de fase 2-bruggen (raakt het gevecht)?
2. Het monument (omgevallen bronkruik) en de "droge val" als landmark: ja of nee?
3. Miniboss en mobs (Schenker, beeldwachters, afgietsels, magmawezens) als placeholders tot de `mobs`-sparring?
4. Runtime-water in gesloten goten (engine-gestuurd), in principe toegestaan?

**Ronde 3 — samenhang met 30**
1. Telegraftaal gelijk aan de herziene bossaanvallen (P2, P13)?
2. Uitworp en late binnenkomers: naar H1 of naar het voorhof?

## Bronnen (repo)

- `docs/research/dungeons/00-brief.md`, `01`–`09`, `20`, `21` (§4), `30-engine-voorstel.md` (§3, §5, §6), `_raw/*`
- `docs/design/fase-4-zegelwachters-concept.md`; plaat `docs/design/img/zegelwachter-grens3-4-de-asgezworene.png`
- `docs/research/boss-motion/m3-asgezworene.md` (P2, P7, P13)
- `docs/design/fase-1-wereld.md` (ring 3: verdamping, hitte, geisers, `steam_fens`, magmakamers; r. 863 overgangsbiomes)
- `docs/plans/ring-4/verdant-falls.md` (kloofgeometrie, randmeer, middellijn u 128, `ring3Seal`)
- `wt/f4-wint/docs/plans/fase-4/W3.md`; `wt/f4-wint/src/main/java/nl/timtoys/corruptedadventure/temple/ashsworn/`
  (`AshswornArenaPlan`, `AshswornTempleShape.basin`, `AshswornTemple`, `AshswornGorge`),
  `entity/warden/ashsworn/AshswornArenaChanges.java`, `block/UpdraftBlock.java`, `registry/ModBlocks.java`
- Screenshots `wt/f4-wint/build/test/shots/wint-report/ashsworn-*.png`
