# 32 — Drie dungeonconcepten voor grens 2→3: De Zonnewachter (2026-12-09)

Concept-opdracht voor de sparring: geen besluiten, wel drie duidelijk verschillende opties en een aanbeveling. Gebaseerd op
`00-brief.md`, onderzoek 01–09, 20, 21 en `_raw/`, het zegelwachterconcept, de plaat
`docs/design/img/zegelwachter-grens2-3-de-zonnewachter.png`, de tempelcode in `wt/f4-wint` (`temple/sun/SunTempleShape.java`,
`SunTemple.java`, `entity/warden/sun/SunArenaChanges.java`, `SunDunes.java`), `wt/f4-wint/docs/plans/fase-4/W2.md`,
`voorlopig-zegelwachters.md` en de screenshots `sun_warden-*.png` in `wt/f4-wint/build/test/shots/wint-report/`.
`docs/research/boss-motion/m2-zonnewachter.md` bestond bij het schrijven nog niet; de motion-kant is niet meegenomen.
Labels: **[feit]** = staat in code, doc of screenshot (pad erbij); al het overige is eigen ontwerp of afleiding.

## Samenvatting

1. **A — De Onderwereld van het Zonnetheater** gaat *omlaag*: een slotkloof (Siq) naar een uitgehouwen buitengevel, vanaf de
   start zicht door het tralie op de slapende wachter, dan onder de arena door een hypogeum waar zon in stralen door
   roosters valt. Vier oude liften zetten de weggezakte sokkels terug. Gimmick: **zon en schaduw**.
2. **B — De Verzande Rivier** gaat *opzij*: een lange tocht door een ommuurde droge bedding om het massief, met een lus
   bovenlangs/onderdoor, naar een cisterne en het oude rivierbekken. Gimmick: **dauw bindt zand**. Sokkels blijven in de arena.
3. **C — De Vier Schildwachten** gaat *omhoog*: in de storm langs buitenwand en kam klimmen, vier holle kolossen met elk een
   zegelsokkel in de borst. Gimmick: **zandstorm en dekking**. Na de winst een balkon hoog boven ring 3.
4. Alle drie passen in **één structure-start (±112)** (omlaag, in de rok, of omhoog); geen tweede start nodig; alle drie halen
   **12–16 min** zonder boss. Elk maakt van de tempel een doorgang op de as ring 2 (−z) → ring 3 (+z): ingang aan de
   ring 2-kant, uitgang aan de ring 3-kant. Voorlopig punt 18 (twee ingangen, uitworp achter poort Z) vervalt in alle drie.
5. **Aanbeveling: A**, met de windvlagen van C in de Siq en één dauwbron van B in het hypogeum. A past in de bestaande box en
   hoogteregel, heeft de sterkste overgang smal → open, houdt besluit 4 heel en koppelt dungeon en arena causaal (de sokkels
   komen van onder). C is het spectaculairst maar het riskantst; B is het goedkoopst maar voelt het minst als dungeon.

---

## 0. Uitgangspunten (gedeeld door A, B en C)

**Assenstelsel** (zoals `SunTempleShape` [feit]): oorsprong = midden arena; y 0 = eerste luchtlaag boven de vechtvloer;
**−z = ring 2 / wereldmidden** ("N": gevel, hal, poort N); **+z = ring 3 / vulkanen** ("Z": poort Z, kloof). Op de plaat en
in de plattegronden hieronder staat N boven.

**Huidige maten [feit, `SunTempleShape.java`, `SunTemple.java`]**

| Onderdeel | Maat |
|---|---|
| Vechtvloer | r 23,4 (Ø 47); tribune 5 treden tot r 29,4; terras +14 tot r 37,4 |
| Sokkels / zuilen | 4 sokkels op (±6, ±6) (r 8,5); 8 zuilen op r 17 (4 storten in fase 2) |
| Kolossen | 4 reliëfs op terras +14 (top ~+33), op −148°, −32°, 38°, 142° (twee per kant) |
| Gevel en hal | gevel z −34, hal z −56…−35 (x ±9, y 0…12); poort N en poort Z op \|z\| = 31 |
| Massief | rand ~r 53 (achter de gevel ~62), plateau +36; kloof vanaf z 34, kronkelt ±8, 7–12 breed |
| Bereik | `EXTENT` 70 + rok 41 = **±111** (= `MAX_REACH`); y −40 … +90 |
| Hoogte | vloer = land − 18, geklemd op **Y 64–92**: land meestal +18 boven de vloer, laag +6, hoog +40 |
| Uitworp nu | `exit` = achter poort Z, in de kloof (ring 3-kant) |

**Terrein [feit, 21 §3]:** ring 2-helft (−z) heeft aquifers, noise-grotten en `loose_sand`-plafonds; in de ring 3-helft (+z)
is alles onder Y 63 dichte rots (`ring3Seal`). Boven Y 60 geen water in de zone. Vulkanen (rand Y 230–260, gloed, rookpluim)
zijn tot 512 blokken zichtbaar, behalve in de **zeekom**-regio. Op de grens slaat de lucht om naar asrood met vonken.
Beddingen: 20–30 breed, 5 diep, oevers met twee treden.

**Condities [feit, `CODEBASE.md`]:** *uitdroging* (ring 2) stijgt alleen in direct zonlicht; schaduw, water, oase en nacht
laten hem zakken (veldfles, cactussap). *Hitte* (ring 3) komt van zon of een bron ≤ 4 blokken (smeulsteen, lava, magma,
fumarole), ook ondergronds; dak, schaduw en water koelen. Zandstorm: fog tot 24, windduw via `SandstormWind` →
`WindGustPayload` (server beslist, client duwt).

**Gevecht nu [feit, `W2.md`]:** fase 1 glaivezwaai (boog vooraf), zandvuist, zandpieken (1 s vooraf). Fase 2: 4 zuilen
storten (2,5 s vooraf), duinen (`dune_sand`, ≥ 3 lagen vertraagt), stormoproep (hart bloot, windstoot + blindheid), sokkel
aanraken = dauwgolf (één keer per sokkel). Fase 3: stormmuur 97 % → 52 % van de vloerstraal in 45 s; buiten blind + schade.

**Doelen (opdracht, 08 §5):** 12–16 min zonder boss; leer-sectie met 1 mechaniek en 2 vijandsoorten; 3 variatieruimtes;
1–2 vechtkamers; miniboss + 1 hulpmob; 1 zegelhaard; 2–3 vallen of zijpaden.

**Gedeelde bouwstenen (alle drie, los van het concept):** *zegelhaard* (checkpointblok, zet per speler server-side het
respawnpunt; 02 §4.2, 08 §3.4); *encounter-nodes* (vaste plek, trigger bij betreden, schaling met spelers in de zone, reset
als de tempel leeg is; 08 §3.3; vrije spawns blijven uit, `spawn_overrides` [feit]); *uitworp en late binnenkomers* naar de
ring 2-kant; *parel- en chorusblokkade* (05 §4.5).

| | A | B | C |
|---|---|---|---|
| Richting | omlaag (onder de arena) | opzij (door de rok, om het massief) | omhoog (kam en kolossen) |
| Kern | zon en schaduw | dauw en zand | zandstorm en dekking |
| Sokkels | weggezakt; liften brengen ze terug | in de arena (zoals nu) | in de borst van de vier kolossen |
| Uitgang | kloof (bestaand) | uitlaat-bedding naar ring 3 | zonnebalkon en buitentrap |

---

## Concept A — "De Onderwereld van het Zonnetheater" (Siq + hypogeum)

### A1. Pitch
Je bereikt de tempel door een smalle, kronkelende slotkloof die pas in de laatste bocht de uitgehouwen buitengevel met twee
zittende kolossen toont. In de voorhal zie je door het tralie van poort N de slapende wachter al staan, maar de vier
zegelsokkels zijn in de vloer weggezakt; de weg erheen loopt onder het amfitheater door, door het hypogeum waar de zon alleen
in stralen door de roosters valt. Wie de vier oude liften omhoog krijgt, zet de sokkels terug en opent de poort; na de
overwinning loopt het zand uit de kloof weg en ligt ring 3 voor je.

*Gevoel:* benauwd en stil onder de grond, met het gewicht van de wachter boven je (je hoort hem door de roosters ademen).
Elke lichtstraal is een belofte; als de opgang uitkomt in de voorhal waar je begon, voelt dat als een echte Souls-shortcut.

### A2. Ruimte

```
 Bovengronds, 1 teken ≈ 4 blokken. Boven = ring 2 (−z), onder = ring 3 (+z).

          x: -72        -36          0          36         72
 z -108      .  .  .  .  .  .  .  .  S  .  .  .  .  .  .  .  .     S   Siq-mond op landhoogte
 z  -92      .  .  .  .  .  .  .  . ) \ .  .  .  .  .  .  .  .     Siq 4-6 breed, wanden 20-40,
 z  -80      .  .  .  .  .  .  .  .  / (  .  .  .  .  .  .  .      twee bochten van ±8
 z  -68      .  .  .  .  . ^^^^^^^^| |^^^^^^^^ .  .  .  .  .
 z  -62      .  .  .  . ^^^[K]=[BUITENGEVEL]=[K]^^^ .  .  .  .     K   zittende kolos, 16 hoog
 z  -50      .  .  . ^^^^   [ VOORHAL   H   ]   ^^^^ .  .  .       H   zegelhaard; hal 19 x 28, y 0..12
 z  -34      .  . ^^^^======[ poort N  tralie ]=====^^^^ .  .      vanaf de start zicht op het beeld
 z  -20      .  . ^^^^  (   tribune 5 treden    )   ^^^^ .  .
 z    0      .  . ^^^^  (  ARENA Ø47, 4 gaten   )   ^^^^ .  .      hypogeum eronder: zie hieronder
 z   20      .  . ^^^^  (   roosters op r 14    )   ^^^^ .  .
 z   31      .  .  . ^^^^======[ poort Z ]==========^^^^ .  .  .
 z   50      .  .  .  . ^^^^^^^^ \ kloof \ ^^^^^^^^^ .  .  .  .      ^   massief (tot +36)
 z   70      .  .  .  .  .  .  .  ) kloof ( .  .  .  .  .  .  .
 z  104      .  .  .  .  .  .  .  .  U  .  .  .  .  .  .  .  .     U   monding: uitzicht op ring 3

 Hypogeum, vloer y -14, plafond y -8; 1 teken ≈ 2 blokken

          x: -40        -20          0          20         40
 z  -40                        [ VOORHAL y 0 ]
 z  -36                          zt |   | op                       zt  zonnetrap omlaag (leerstraal)
 z  -28               +============ N =============+                op  opgang omhoog (shortcut)
 z  -22      [  NW   ]=+  ringgang r 24-27, 3 br.  +=[   NE   ]
             [valluik ]|                           |[spiegel ]
 z  -10                |    [K1]--+       +--[K2]  |                K1-K4  liftkamers 7x7 onder de
 z    0                |          [ WORTEL ]       |                       sokkels (±6, ±6), schacht 3x3
 z   10                |    [K4]--+       +--[K3]  |                WORTEL 9x9x7 onder het beeld
             [  SW   ]=+                           +=[   SE   ]
 z   22      [ wacht  ]|                           |[  gloed  ]     NW/NE/SE/SW: zalen ~13x13x8 op r ~32
 z   28               +============ Z =============+
```

```
 Doorsnede N-Z door x = 0 (hoogte t.o.v. de arenavloer; vloer = Y 64-92)

 +40  ‾‾‾‾‾\ land (hoog geval)
 +36        \  ____                                                          ____ plateau
 +18  land   \|    |_______                                          _______|    |___ land (typisch)
              \Siq |gevel   |  hal            tribune     tribune   |  kloof  |
   0           \___|K  H  K |___|N|=========== ARENA Ø47 ===========|Z|=========> ring 3
  -1                         zt  op   rooster    [beeld]    rooster
  -6                          \   \     (vloerplaat 5 dik)
 -14                           \___\==ringgang====[ WORTEL ]====ringgang==
 -16                                    liftschachten 3x3 tot de vloer
 -20  .......... schil 3 dik; −z-helft masker tegen aquifer en grotten; +z-helft dichte rots (Y < 63) ..........
```

**Maten:** *Siq* ~45 lang (z −108 → −64), 4–6 breed (één knijppunt van 3), wanden 20–40; de vloer daalt van landhoogte naar
y +2 (in hoog land een steile trap met bordessen). *Buitengevel* 30 breed × 30 hoog × 4 diep in de uitstulping van het
massief (rand r ~62), twee zittende kolossen van 16, zonneschijf van `raw_sunstone_block` boven de deur. *Voorhal* = de
bestaande hal, verlengd tot z −62 (19 × 28, y 0…12). *Zonnetrap* 3 breed, 14 omlaag; *opgang* 3 breed van de Wortel naar de
voorhal. *Hypogeum*: plafond y −8, dus een vloerplaat van 5; in de wereld Y 50–78. Alles horizontaal binnen r ≤ 62 en de
huidige box; verticaal tot y −20 (schil).

### A3. Omgeving
- **Slotcanyon:** de Siq is de aanloop: Petra-compressie met de gevel als onthulling (06 §2.4). In laag land gesneden in het
  opgebouwde massief (wanden tot +36), in hoog land in het land zelf (tot +40): werkt bij elke hoogte.
- **Kloof:** de bestaande kronkelkloof achter poort Z wordt alleen uitgang; een tweede, korte compressie die je blik als een
  vizier op de vulkanen richt.
- **Rivierbedding:** het tempelplan schuift de Siq-mond naar de dichtstbijzijnde bedding binnen bereik; anders tekent de rok
  een droge geul naar de mond. Ingewaaid zand in de Siq, sedimentlijn op de gevel.
- **Vulkanen:** vanuit de Siq niet zichtbaar; de onthulling is voor de uitgang bewaard.

### A4. Aanloop
- **Van ver zichtbaar:** de massiefkam met de koppen van de vier kolossen (+33, al gebouwd); de stormwervel boven het theater
  (grensmuur krult als stofzuil omhoog; regio-particles, client-side, staat gesynct); op het plateau boven de gevel een
  gebroken zonneschijf (Ø 13, `raw_sunstone_block`) die bij dag gloeit.
- **Compressie:** de Siq; in de laatste bocht (z ≈ −72) valt de gevel in beeld. Lening uit C: dungeon-eigen windvlagen fluiten
  door de Siq (venturi), 1,5 s waarschuwing (zandslierten, aanzwellend gehuil), stenen windschermen bij de knijppunten. Eerste
  aanraking met de storm, zonder valgevaar.
- **Drempel:** de deur tussen de zittende kolossen. Dan de voorhal met de haard, en meteen het tralie van poort N met zicht op
  het beeld en de vier lege gaten in de vloer (eerst zien, later bereiken; 02 §2.3).

### A5. Dungeon-graaf

```
 Siq --> Buitengevel --> (VOORHAL, haard H) ··zicht··> [poort N #4]
 VOORHAL --> Zonnetrap (leer: 1 lens, 1 spiegel, 1 slot) --> Ringgang (cyclisch, r 24-27)
 Ringgang --> NW Valluikzaal --#zon--> K1-lift --(binnendeur)--> Wortel
 Ringgang --> NE Spiegelgang --#zon--> K2-lift --> Wortel           NW, NE, SE in vrije volgorde (ster: coöp)
 Ringgang --> SE Gloedkelder --#zon--> K3-lift --> Wortel
 Wortel --#3 stralen (door de gaten van K1-K3)--> SW Wachterskamer (miniboss) --> K4-lift
 K4 ==> Opgang ==> VOORHAL                           (eenrichting, van onder te openen = de shortcut-lus)
 VOORHAL --> poort N (open als 4 sokkels boven staan) --> ARENA (4 dauwkristallen: ritueel) --> poort Z --> kloof --> ring 3
```

- **Sloten en sleutels:** intern zonnestralen (staat, geen items); bosssleutel = de vier sokkels boven; wekken = de vier
  dauwkristallen zoals nu (besluit 4 blijft).
- **Sokkels:** elke tak eindigt in een liftkamer (K1–K4) onder een sokkel. Een zwengel (kamerstaat) brengt de sokkel met
  display + blokwissel omhoog de arena in; spelers rijden niet mee (05 §4.2: geen dragende platforms). Het gat van een
  opgeheven sokkel laat een zonnestraal naar beneden vallen; drie stralen samen openen de Wachterskamer. De arena voedt
  letterlijk de dungeon.
- **Lus en shortcut:** de ringgang is een cyclus; elke liftkamer opent een binnendeur naar de Wortel (mini-lus per tak); de
  opgang van de Wortel naar de voorhal gaat alleen van onder open.
- **Checkpoint:** één zegelhaard in de voorhal = start, hub en bossdrempel, via de opgang ~40 s van de Wortel. De Wortel
  zelf is verstild maar dreigend: geen haard, je hoort de wachter boven je (08 §2, rust 7).
- **Pacing (min):**

  | Siq | Voorhal en Zonnetrap | NW | NE | SE | Wachterskamer en K4 | Opgang en drempel | Totaal |
  |---|---|---|---|---|---|---|---|
  | 1,5 | 1,5 | 2,5 | 2,5 | 2,5 | 2 | 1 | ≈ 13,5 |

### A6. Kern-gimmick: zon en schaduw
- **Bestaand:** `raw_sunstone_block` (gevel, schijf), `ochre_froglight` (lampen), `dew_crystal_block`; `loose_sand` met
  `LooseSandTrigger` (stof en geluid, val na 15 ticks [feit]); `dune_sand` (vertraagt vanaf 3 lagen [feit]); hitte bij
  smeulsteen in de ring 3-helft, ook ondergronds [feit]; het item `sunstone_flash` (`dazzled` in een kegel [feit]) om een
  zonneslot kort te activeren of een mob te verblinden; de bestaande "verdoofd"-stand van de wachter (hart zakt naar 2,4
  [feit, voorlopig 15]).
- **Nieuw:** `sun_grate` (beloopbaar zandsteenrooster; hemellicht valt bij worldgen gratis in de schacht); `sun_lens` (bron
  van een straal, onder een rooster); `sun_mirror` (draaibaar, 8 standen); `sun_lock` (ontvanger die een deur of lift
  vrijgeeft); een **straal-tracer** (server, raster, ≤ 64 cellen, alleen herrekend bij een wijziging; 07 §3). De client tekent
  gouden stofdeeltjes; een paar `minecraft:light`-blokken langs de straal geven echt licht.
- **Aanleren** (Zonnetrap): één lens, één spiegel, één slot vóór de ringgang. Een fout kost alleen tijd.
- **Variëren:** *NE Spiegelgang*: drie spiegels, de straal door twee ruimtes. *NW Valluikzaal*: zand valt in een ritme van 8 s
  door de roosters (2 s vooraf zandstraaltjes en gerommel) en breekt de straal; er groeit een hoop `dune_sand`. Lening uit B:
  een dauwbron (`dew_source`) vult hier de veldfles en een dauwlantaarn ruimt de hoop op, als voorbereiding op de dauwgolf
  van fase 2. *SE Gloedkelder* (ring 3-kant): de gebundelde straal brandt (2 schade/s; de lens gloeit 1 s vooraf); schaduw
  achter zuilen is dekking, smeulsteen geeft daarnaast hitte.
- **Combineren** (SW Wachterskamer): drie stralen samen op het slot, één tijdelijk op de Eerste Schildwacht (3 s verblind,
  hart laag).
- **Toetsen** (gevecht): elke opgeheven sokkel draagt een lenskroon. In fase 2 (stormoproep, hart bloot) en fase 3 draait een
  speler een lens op de wachter: verblind 3 s, hart op 2,4, één keer per lens per fase (zoals de dauwgolf). De lenzen staan
  op r 8,5 en blijven binnen de krimpende stormmuur (52 % = r 12,2).
- **Open punt:** moet de zon echt schijnen (dag/nacht)? Voorstel: nee, de lens houdt zonlicht vast; niemand wacht op de dag.

### A7. Vijanden en vallen
Monsters komen uit encounter-nodes en horen bij de mobs-scope; ringmonsters zijn nog niet ontworpen (21 §8.2).
- **Leer** (ringgang), twee soorten: *zandmummies* (traag, husk-achtig, uit sarcofaagnissen; deksel schuift met geluid en
  stof, 1,5 s) en *schorpioenen* (vallen uit plafondnissen, backlog; zandstraaltje en geklik, 1 s).
- **Variatie:** hinderlaag in de Spiegelgang (raakt de straal het slot, dan ontwaken twee mummies achter je: "het licht wekt
  ze"); schorpioennest in de Valluikzaal; geheime zijgang naar de kop van een buitenkolos met uitzicht over ring 2 en een
  reliëf als lore, geen loot (besluit 8).
- **Miniboss:** *De Eerste Schildwacht*, tweearmig, zandsteen, ~5 hoog, met 2 mummies. Leert het gevecht vooraf (glaivezwaai
  met dezelfde gloeiende boog 1 s vooraf, zandvuist) en is kwetsbaar als hij verblind is ("de boss leert het je", 09 §2.2).
- **Vallen:** zandval door de roosters (vast ritme); de brandende straal; instortend plafond van `loose_sand` (≤ 2 lagen,
  geen stikken); zandpieken op een drukplaat (vloer kookt 1 s, zoals fase 1). Alles herhaalbaar, niets doodt zonder
  waarschuwing (07 §2.3).

### A8. De poort
Na de overwinning zakt het zand achter het tralie van poort Z met 3 s gerommel weg in de roosters en gaat het tralie op. De
bestaande kloof (7–12 breed, kronkelend, wanden die naar boven terugwijken) loopt ~40 blokken naar buiten; in de laatste bocht
staat de vulkaanband precies in de kloofas. Aan de monding (z ≈ 70–104): een richel boven de rok, asrode lucht met opstijgende
vonken, geblakerde beddingen met verkoolde stronken, verder de vulkanen met gloed en rookpluim. Hier kan in fase 5 de
stormmuur voor jou letterlijk in de kloof wegwaaien.

### A9. Arena
- **Blijft:** Ø 47, tribune, 8 zuilen, terras, zuilengang, kolossen, beeld, poorten N en Z, het gevecht in drie fases.
- **Verandert:** sokkels zakken in rust weg (gat met rooster) en komen via de liften omhoog; 8–12 roosters op r ≈ 14 waar in
  fase 2 zichtbaar de duinen beginnen ("het zand komt van onder"; `SunDunes` slaat de roostervakken over); lenskroon en
  verblinding (A6); poort N wordt de enige ingang (westtrappen en galerij worden een afgesloten uitkijk); uitworp en late
  binnenkomers naar de voorhal.

### A10. Haalbaarheid

| Onderdeel | Complexiteit | Toelichting |
|---|---|---|
| Siq, buitengevel, zittende kolossen | M | nieuw stuk in `outside`/rok; gevel is een variant van de bestaande `facade`; blend aan de Siq-mond |
| Voorhal (verlengd) | S | bestaand |
| Hypogeum: ringgang, 4 zalen, Wortel, liftkamers, trappen | M | eerste ondergrondse kamers voor de engine (modules zaal, gang, trap) |
| Masker en schil ondergronds (−z-helft) | M | `RingAquifer`-masker plus 3 blokken schil (05 §3.2); +z-helft dichte rots |
| Roosters en licht | S | nieuw blok; hemellicht bij worldgen |
| Straal: lens, spiegel, slot, tracer | M | nieuw subsysteem, kamerstaat in SavedData |
| Liften (alleen sokkels) | M | blokwissel + display; sokkelstaat "omlaag/omhoog" in `TempleLayout`/arena |
| Zegelhaard, encounters | S–M / L | gedeeld met alle grenzen; mobs zijn de grootste post (mobs-scope) |
| Gevecht: lensverblinding | S–M | de stun bestaat; alleen de trigger is nieuw; moet aansluiten op m2 (motion) |
| Uitgang (zand weg, kloof) | S | grotendeels bestaand |
| Bescherming en reset | M | grotere `protect`/`restore`, uitzondering voor eigen mechanismen, parels |

- **Risico's:** het hypogeum in de −z-helft ligt rond Y 50–78, onder Y 63 met aquifers en grotten: masker en schil zijn
  verplicht. De vloerplaat met gaten moet stevig blijven (geen zwaartekrachtblokken in plafonds, 05 §3.2). Meer tempel per
  chunk, terwijl de Zon nu al 3,3–3,7 ms gemiddeld en 38 ms max kost [feit, 20 §1.5]: een plan-index per chunk is nodig.
  `SunTempleShapeTest` (BFS boven → hal → arena → kloof) moet om.
- **Raakt besluiten:** 4 blijft (met een voorstap); 13 (liften en sokkels in de restore, of blijven ze na de eerste winst
  omhoog?); 15 (bescherming groter); 17 blijft; 18 (Siq en gevel moeten opgaan in het land); voorlopig "kort voorhof, geen
  vallen of mobs" en punt 18 vervallen; `TempleLayout` "precies 4 sokkels op y 0" krijgt een omlaag-stand.

---

## Concept B — "De Verzande Rivier" (ommuurde bedding + cisterne)

### B1. Pitch
De rivier die ooit door het zonnetheater naar ring 3 stroomde, ligt er nog: een droge, half verzande bedding tussen oude
kademuren die in een grote bocht om het massief loopt. Je volgt het water dat er niet meer is, bovenlangs in de zon of
onderdoor door de donkere kwelkelder, en maakt met de laatste dauw het zand los tot de cisterne weer volloopt en de inlaat
naar het bekken opengaat. Het theater blijkt het oude rivierbekken; na de overwinning volg je de uitlaat stroomafwaarts tot
waar de bedding in ring 3 tot zwart glas is verbrand.

*Gevoel:* een echte tocht, open en heet, met de stormmuur boven de kademuren; dorst (uitdroging) en zand zijn de
tegenstanders. De cisterne is een koele, verstilde adempauze.

### B2. Ruimte

```
 1 teken ≈ 4 blokken. Boven = ring 2 (−z), onder = ring 3 (+z). De bedding ligt in de rok (r 62-105) van de ring 2-helft.

          x: -108      -72       -36        0        36        72       108
 z -104      .  .  .  .  .  .  .  .  .  .  .  .  .  .  .  .  .  .  .  .  .
 z  -96      .  .  . ______________ Bed I: open, zon, duinen ____________  .
 z  -88      . [D]=/  .  .  .  .  .  .  .  .  .  .  .  .  .  .  .  .  . \ .    D  Stuwdam + sluistunnel
 z  -80      .  .  .  .  .  .  .  . ___ ghats, S1 (boven, zon) _______   ) .    haarspeld aan de oostkant
 z  -72      .  .  .  .  .  .  .  .<=== kwelkelder, S2 (onder) =======/ .     boven of onder = de lus
 z  -64      .  .  .  .  .  . ^^^^^\__ Bed II ^^^^^^^^^^^^^^^^^ .  .  .  .
 z  -56      .  .  .  .  . ^^^^[ CISTERNE  H  S3 ]^^^^^^^^^^^^ .  .  .  .     onder de hal, y -10..-2
 z  -46      .  .  .  . ^^^^  [ sluiskamer -> inlaat ]  ^^^^ .  .  .  .  .
 z  -34      .  .  . ^^^^=======[ poort N = inlaat ]======^^^^ .  .  .  .
 z    0      .  .  . ^^^^  ( ARENA = rivierbekken Ø47 ) ^^^^ .  .  .  .
 z   31      .  .  .  . ^^^^=====[ poort Z = uitlaat ]===^^^^ .  .  .  .  .
 z   60      .  .  .  .  .  .  .  .  . \ uitlaat (kloof) \ .  .  .  .  .  .
 z  104      .  .  .  .  .  .  .  .  .  .  ) glazen bedding -> ring 3  .  .
```

```
 Afgerolde doorsnede langs de route (afstand langs de bedding ->); hoogte t.o.v. de arenavloer

 afstand:  0        40        80       120       160       200       240       270       320
 +40   ‾‾‾\  hoog land: 3-6 droge cascades van 2-4, trap ernaast
 +18   ‾‾‾‾[D]‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾   land (typisch); laag land: kademuren als dijken
  +8        \_sluistunnel_/ Bed I ‾‾‾‾\__ghats__/‾‾ Bed II ‾‾\
   0                                  \_kelder_/              \__    _inlaat_ ARENA _poort Z_ uitlaat ‾‾‾> ring 3
 -10                                                           \_CISTERNE_/                       (stijgt met de rok)
```

**Maten:** *bedding*: bodem 8–14 breed, twee oevertreden zoals de zone, kademuren 8–12 hoog; bodem op land − 10, nooit lager
dan y +4 (daarna zakt hij naar de inlaat op y 0); route ~230 blokken van dam tot cisterne, plus ~70 uitlaat. *Stuwdam*
40 breed × 24 hoog over de bedding, bovenop een vastgelopen zonneschijf-sluisdeur (Ø 13) tussen twee schildwachtbeelden;
*sluistunnel* 5 × 6 × 24. *Ghats* 30 lang, 6 treden; *kwelkelder* overdekt, 6 × 6 × 40, licht door spleten. *Cisterne*
21 × 21 × 9 (y −10…−2, z −62…−42) met 4 × 4 zuilen; *sluiskamer* 15 × 11; *inlaat* kanaal van 7 breed dat in treden van
y −10 naar poort N stijgt. Alles binnen ±108 en de huidige box; de bedding vervangt de rok waar hij loopt (`TempleBlend.open`
bestaat [feit]).

### B3. Omgeving
- **Rivierbedding:** dé ruggengraat. Het plan sluit de dam aan op een echte bedding van de zone als die in de buurt ligt; de
  eigen bedding spreekt dezelfde taal (gebarsten klei, `scorched_sandstone` op steile oevers, fossielen, botten, dode bomen
  [feit, 21 §3.1]), maar ommuurd en verzand.
- **Slotcanyon:** de sluistunnel door de dam en de kwelkelder zijn de nauwe stukken.
- **Kloof:** de bestaande kloof wordt de uitlaat, met kademuren, een oude meetpaal en waterlijnen.
- **Vulkanen:** vanaf de dam en uit Bed I boven het massief zichtbaar (de rivier wees er altijd naartoe); aan het eind van de
  uitlaat recht vooruit.

### B4. Aanloop
- **Van ver zichtbaar:** de stuwdam (24 boven de bedding) met schildwachtbeelden en de sluisschijf die in de zon glinstert;
  daarachter de massiefkam met de kolossen.
- **Compressie:** de sluistunnel (24 lang, 5 breed, donker, licht van Bed I aan het eind); later de kwelkelder.
- **Drempel:** de tunnelmond. Daar stroomt een dun spoor dauw (`dew_source` in een goot) dat je de hele route kunt volgen.

### B5. Dungeon-graaf

```
 Stuwdam (drempel) --> Sluistunnel --> Bed I (leer: dauwlantaarn) --> haarspeld
   --> boven: Ghats (zon, overhang) --> sluiswiel S1 --+
   --> onder: Kwelkelder (duinen, donker) --> S2 ------+--> Bed II          (twee parallelle wegen = de lus)
 Bed II --> CISTERNE (haard H; S3 in de galerij, alleen open als S1 + S2 open: dauw loopt binnen, bekken vult)
   --> Sluiskamer (miniboss Sluiswachter) --> Inlaat (bossdrempel) --> poort N --> ARENA --> poort Z = uitlaat --> ring 3
 CISTERNE ==> Stuwtrap (binnen in de dam) ==> Stuwdam                      (eenrichting, van binnen te openen)
```

- **Sloten en sleutels:** drie sluiswielen (kamerstaat). S1 en S2 in elke volgorde, S3 vraagt beide. Samen laten ze dauw in
  de cisterne lopen (blokwissel droog → `dew_source`); het zand in de inlaat spoelt weg en poort N wordt bereikbaar.
- **Sokkels:** ongewijzigd in de arena (besluit 4 blijft helemaal staan).
- **Lus en shortcut:** boven of onder (cyclus); de Stuwtrap van cisterne naar dam gaat alleen van binnen open.
- **Checkpoint:** de zegelhaard in de cisterne, ~1 min van de arena.
- **Pacing (min):**

  | Dam en tunnel | Bed I | Ghats of kelder | de andere tak | Bed II | Cisterne | Sluiskamer | Inlaat | Totaal |
  |---|---|---|---|---|---|---|---|---|
  | 1,5 | 2 | 2,5 | 2,5 | 1 | 1,5 | 2 | 1 | ≈ 14 |

### B6. Kern-gimmick: dauw bindt zand
- **Bestaand:** `dew_source` (veldfles vult er [feit]), `dew_crystal_block`; `dune_sand` met de logica van `SunDunes` (kammen
  schuiven, periode 15 [feit]); de dauwgolf uit `SunArenaChanges` (veegt duinzand weg, verdooft [feit]); `loose_sand`-overhang,
  `cracked_clay`; uitdroging, veldfles en cactussap; bij een echte zandstorm de windduw boven de kademuren.
- **Nieuw:** `dew_lantern` (gebruik = dauwgolf r 6; zand 12 s gebonden, dan 20 s herladen); `sluice_wheel` (open/dicht, zet
  de goten aan); goten als blokwissel naar `dew_source`; een klein "gebonden"-effect op `dune_sand` (weg of beloopbaar).
- **Aanleren** (Bed I, eerste bocht): een duinwal blokkeert een nis met een dauwbron; de lantaarn ernaast veegt hem weg.
  Veilig, en je vult er je veldfles.
- **Variëren:** *Kwelkelder*: glijdende kammen met lantaarns als eilanden; zandgeesten lossen op in dauw. *Ghats*: volle zon,
  dus de uitdroging stijgt; de `loose_sand`-overhang stort in als je eronder loopt (stof en geluid 0,75 s). Kies je moment,
  of neem de kelder.
- **Combineren** (Sluiskamer): de Sluiswachter is gepantserd met zand; een dauwgolf van de lantaarns rond de kamer verdooft hem
  3 s en legt zijn hart bloot, terwijl de duinen schuiven.
- **Toetsen** (gevecht): de bestaande fase 2 (duinen, "raak een sokkel: dauwgolf"), met één extra regel: de dauwgolf volgt de
  stralen van de zonnezegelvloer, want die zijn de droge goten van het bekken. Waar je staat ten opzichte van een straal telt.

### B7. Vijanden en vallen
- **Leer**, twee soorten: *zandgeesten* verstoppen zich in duinen (08 §2.1; het duin bolt op en sist 1,5 s; dauw verdrijft
  ze) en *husks* (vanilla, nu al in ring 2).
- **Variatie:** schorpioenen in de nissen van de ghats (geklik, zandstraaltje 1 s); hinderlaag van zandgeesten in de kelder.
- **Miniboss:** *De Sluiswachter*, half begraven schildwacht van ~6 hoog. Rijst op uit het zand (2 s gerommel, zandfontein),
  onkwetsbaar tot een dauwgolf hem raakt; 2 zandgeesten mee.
- **Vallen:** `loose_sand`-overhang; glijdende duinen; zon en uitdroging in open stukken; droge cascades (valhoogte ≤ 4, trap
  ernaast); bij echte zandstorm de windduw op de kademuren.
- **Zijpad:** *De Nilometer*, een wenteltrap in een schacht met waterstandstreepjes (lore: het laatste peil van de rivier);
  onderin een dauwbron.

### B8. De poort
Na de overwinning draait de vastgelopen sluisschijf van poort Z (display-animatie, 3 s); de laatste dauw loopt als een
glinsterend spoor (deeltjes) de uitlaat in en jij loopt mee stroomafwaarts. Waar de uitlaat het massief verlaat, is het zand
tot zwart glas verbrand (strepen `tinted_glass`/obsidiaan, verkoolde stronken, dampende scheuren) en wijst de bedding als een
pijl naar de vulkanen: je ziet wat ring 3 met het water deed. **Let op:** ring 3 kan hier hoger liggen dan ring 2 (hoogte
mengt over de zone [feit, 21 §3.1]); een "val" naar ring 3 is niet gegarandeerd, dus de uitlaat stijgt met de rok mee.

### B9. Arena
- **Blijft:** alles, ook de sokkels en het ritueel.
- **Verandert:** tribunetreden worden ghats met een waterlijnband (crème/dauwblauw); de stralen van de zonnezegel worden 1 diep
  uitgesneden goten; poort N wordt inlaatkanaal, poort Z uitlaatsluis; de dauwgolf volgt de goten; westtrappen dicht; uitworp
  naar de cisterne.

### B10. Haalbaarheid

| Onderdeel | Complexiteit | Toelichting |
|---|---|---|
| Bedding in de rok (kademuren, cascades, haarspeld) | M | eigen terrein zoals `VeilGully`; `open` in de blend bestaat; robuust bij elke landhoogte |
| Stuwdam, sluistunnel, sluisschijf | M | gebouw + display |
| Ghats, kwelkelder, cisterne, sluiskamer | M | weinig ondergronds; de cisterne vraagt masker en schil |
| Dauwlantaarn en dauwgolf | S | hergebruik van `SunArenaChanges` |
| Duinen buiten de arena | S–M | hergebruik `SunDunes`, als runtime-blokwissel per kamer (alleen met spelers in de buurt) |
| Sluiswielen en goten | S | blokwissel, kamerstaat |
| Encounters en mobs | L | mobs-scope (gedeeld) |
| Gevecht: golf langs de goten | S | |
| Uitlaat en glazen bedding | S–M | |

- **Risico's:** het **dungeon-gevoel is het zwakst** (vooral open bedding; alleen cisterne, kelder en sluiskamer zijn binnen).
  Langste wandeling (speed over ceremony); uitdroging in de zon kan zeuren. **Thematische overlap met 3→4** (De Gebroken Bron,
  het gestolen water): twee waterdungeons na elkaar, sterk als lore-haak ("hier droogde de rivier op, daar werd hij
  gestolen") of verwarrend. De bedding raakt de rand van het bereik (r tot ~105); de cisterne zit in de −z-helft rond Y 54–82.
- **Raakt besluiten:** 4, 6 en 17 blijven; 14 (extra eigen terrein); 15 (bescherming groeit met de bedding); 18; voorlopig
  "kort voorhof" en punt 18 vervallen; "dauwgolf één keer per sokkel" blijft.

---

## Concept C — "De Vier Schildwachten" (stormkam + holle kolossen)

### C1. Pitch
Boven het massief draait de zandstorm als een trechter, met daarin vier kolossale schildwachten met brandende ogen. Je klimt
in de storm langs de buitenwand en over de kam en betreedt ze één voor één: in de borst van elke kolos ligt een zegelsokkel, en
pas als alle vier de harten van dauw branden, gaat de stormkroon boven het theater open en daal je af. Na de overwinning klim
je naar het zonnebalkon tussen de twee zuidelijke wachters, hoog boven ring 3, en daal je over de buitentrap de nieuwe ring in.

*Gevoel:* blootgesteld, winderig, hoog; elk windscherm is een opluchting. In de kolossen is het ineens stil en donker en hoor
je de storm tegen het steen. De beloning is verticaal: na elke kolos zie je meer.

### C2. Ruimte

```
 1 teken ≈ 4 blokken. Boven = ring 2 (−z), onder = ring 3 (+z)

          x: -64       -32         0         32        64
 z  -76      .  .  .  .  .  . [W]  .  .  .  .  .  .  .  .      W   Windpoort: fluitkloof 30 x 3-5
 z  -64      .  .  .  . ^^^^//^^^^^^^^^^^^^^^^ .  .  .  .      //  richels op de buitenwand (land -> +36)
 z  -50      .  .  . ^^^^//^^^^^^^^^^^^^^^^^^^^ .  .  .  .
 z  -38      .  . ^^^^[H]====== weergang +36 =====^^^^ .  .     H   wachtkamer + zegelhaard, boven de hal
 z  -20      .  ^^[K1]^^^^^^^^^^^^^^^^^^^^^^^^^^[K2]^^ .        K1-K4  holle kolos, terras +14 -> kop +46
 z    0      .  ^^ ||      (  ARENA Ø47  )       || ^^ .        ||  weergang op het plateau (+36)
 z   23      .  ^^[K4]^^^^^^^^^^^^^^^^^^^^^^^^^^[K3]^^ .        +z-kam = brandrichel (ring 3: hitte)
 z   38      .  . ^^^^======[ stormbrug +36 ]======^^^^ .  .     brug over het begin van de kloof
 z   46      .  .  . ^^^^^^[ ZONNEBALKON ]^^^^^^^ .  .  .  .
 z   60      .  .  .  .  .  .  \\ stormtrap  \\ .  .  .  .  .      zigzag op de buitenwand naar ring 3
 z   90      .  .  .  .  .  .  .  .  .  .  \\ .  .  .  .  .
```

```
 Doorsnede W-O door twee kolossen (hoogte t.o.v. de vloer)

 +46             [ kop ] uitkijk, ogen = brandende lampen        [ kop ]
 +36   __richel_/| hals |\__ weergang ___          ___ weergang _/| hals |\___
 +28      //     | HART | <- sokkel                               | HART |
 +18 land //     |      |            stormkroon (regio)           |      |     land (typisch)
 +14 ____//      [ voet ]== terras ==~~~~~~~~~~~~~~~~~~ == terras=[ voet ]
   0                     \ tribune \_______ ARENA Ø47 _______/ tribune /
```

**Maten:** *kolossen* nu reliëfs van 17 breed, 7 diep, tot ~+33 [feit]; in C 17 breed, 11 diep, 32 hoog (terras +14 tot kop
+46) en hol: binnentrap van 2 breed in twee vluchten, hartkamer 7 × 5 × 5 op +26…+31 met de sokkel en een venster naar de
arena, kop-uitkijk op +40 met twee ooglampen. *Weergang* 3–5 breed over het plateau (+36), ~210 rond, kantelen als
windschermen. *Stormbrug* 16 × 3 over de kloofmond op +36; *zonnebalkon* 15 × 8 op +36 aan de +z-rand; *stormtrap* 3 breed,
zigzag op de buitenwand aan de ring 3-kant. *Richels* min. 3 breed met lage borstwering; *Windpoort* 30 × 3–5, wanden 15–25.
Horizontaal binnen r ≤ 70 en de huidige box; verticaal tot +46 (`CLEAR_TOP` is 90 [feit]).

### C3. Omgeving
- **Kloof:** het theater in de kloofwand is hier het massief zelf; de kronkelkloof wordt decor onder de stormbrug, de
  stormtrap vervangt hem als uitgang.
- **Slotcanyon:** de Windpoort, een fluitkloof aan de voet van de ring 2-kant waar de wind versnelt.
- **Rivierbedding:** de aanloop kruist een bedding waarvan alle duinen naar de tempel overhellen (de storm zuigt): een
  natuurlijke wegwijzer.
- **Vulkanen:** het hele verhaal is opwaarts; vanaf de kolosskoppen worden ze steeds groter, vanaf het zonnebalkon zie je ze
  vrij, met de kloof die naar ze toe kronkelt.

### C4. Aanloop
- **Van ver zichtbaar** (sterkst van de drie): de stormtrechter boven het massief (regio-particles en fog) en de vier koppen
  met halo's (`raw_sunstone_block`). Elk gevuld hart laat twee ogen branden die je van ver ziet: een voortgangsbaken.
- **Compressie:** de Windpoort, daarna de smalle richels.
- **Drempel:** de deur achter de nek van K1: uit de storm, het steen in.

### C5. Dungeon-graaf

```
 Windpoort --> Richels (leer: vlagen + windschermen) --> K1 (hart = sokkel 1, kopuitkijk: zicht op de arena)
 K1 --> WACHTKAMER (haard H) --> weergang oost --> K2 (sokkel 2)
 [K1 + K2 branden] --#--> Brandrichel (ring 3-kant: hitte, geisers) --> K3 (miniboss bij de voet; sokkel 3)
 K3 --> Stormbrug (over de kloof) --> K4 (sokkel 4) --> weergang west --> terug bij H        (de kam is één grote cyclus)
 [4 harten] --#--> stormkroon open --> westtrappen (bestaand) --> galerij --> hal --> poort N --> ARENA
 WACHTKAMER ==> binnentrap ==> Windpoort                       (eenrichting, van boven te openen)
 ARENA --> zonnetrap (poort Z-kant) --> ZONNEBALKON --> stormtrap --> ring 3
```

- **Sloten en sleutels:** de vier harten (dauwkristal) zijn tegelijk de bosssleutel. Intern blijft de Brandrichel in de storm
  tot K1 en K2 branden ("twee wachters bedaren hun kant"), zodat de leerboog eerst aan de ring 2-kant ligt.
- **Sokkels:** verspreid over de vier kolossen (01 §2.1). Dit **verandert besluit 4**: de vierde sokkel opent de stormkroon
  in plaats van te wekken; de wachter ontwaakt pas als een speler het dauwoog in het midden aanraakt (de groep kiest zelf
  wanneer); de arena krijgt vier echo-sokkels (dauwogen in de vloer), alleen voor de dauwgolf van fase 2.
- **Lus en shortcut:** de kam is één cyclus; de binnentrap van wachtkamer naar Windpoort gaat alleen van boven open.
- **Checkpoint:** de wachtkamer, ~1 min naar de arena via de bestaande westtrappen, galerij en hal [feit: die route bestaat].
- **Pacing (min):**

  | Windpoort en richels | K1 | wachtkamer en K2 | Brandrichel | K3 en miniboss | Stormbrug en K4 | afdaling | Totaal |
  |---|---|---|---|---|---|---|---|
  | 3,5 | 2 | 2 | 1,5 | 2,5 | 2 | 1 | ≈ 14,5–16 |

### C6. Kern-gimmick: zandstorm en dekking
- **Bestaand:** `WindGustPayload` en de logica van `SandstormWind` (server beslist, client voert uit [feit]);
  `SandstormRenderer` (fog, `sand_gust`) en de stormmuur-weergave van de wachter; uitdroging (ring 2-kant) en hitte
  (ring 3-kant) zakken allebei onder een dak of in schaduw, dus dekking telt dubbel; `smoldering_stone` (hittebron);
  `geyser` (ritme 80–200 ticks, 1 s waarschuwing, duw ~4,9 omhoog, geen valschade [feit]) als lift op de Brandrichel.
- **Nieuw:** *dungeon-eigen windvlagen* los van het weer (zone met richting en ritme); *windschermregel* (geen duw als binnen
  3 blokken bovenwinds een vast blok staat); *stormsegment* (bewegende blinde zone, regio-sync, binnen blind + 1 schade/s);
  *stormkroon* boven de arena (regio-fog + terugduw); *kolossenhart* (sokkelvariant, ooglicht als blokwissel); *valvangnet*
  (een val in de tempelzone = uitworp naar de haard, zonder schade).
- **Aanleren** (Windpoort, lage richels): vlagen met 1,5 s waarschuwing (zandslierten, gehuil), duidelijke windschermen,
  valhoogte ≤ 3.
- **Variëren:** *weergang*: vlagen en klimmende schorpioenen; *Brandrichel*: schaduw is dekking tegen wind én hitte, geisers
  als lift naar een hogere richel; *stormsegment* veegt met een ritme van 12 s langs de kam: schuil in nissen.
- **Combineren** (Stormbrug en miniboss): oversteken tussen de vlagen terwijl de Gevallen Schildwacht met zandvuisten
  terugwerpt.
- **Toetsen** (gevecht): fase 2 stormoproep: een zuil tussen jou en de wachter blokkeert windstoot en blindheid (nieuwe regel),
  maar in dezelfde fase storten 4 zuilen in, dus de dekking verdwijnt. Fase 3: de kruipende stormmuur is het stormsegment
  van de kam.

### C7. Vijanden en vallen
- **Leer**, twee soorten: *klimmende schorpioenen* op de richels (backlog; geklik en zand van boven, 1 s) en *husks* aan de voet.
- **Variatie:** *beeldwachters* in de kolossen (kleine zandstenen schildwachtbeelden, stil tot je dichtbij bent; ogen gloeien
  2 s); een schorpioennest op de weergang.
- **Miniboss:** *De Gevallen Schildwacht*, geblakerd, ~5 hoog, op de Brandrichel. Zandvuist met knockback op een smalle kam
  (daarom het valvangnet); 2 beeldwachters erbij.
- **Vallen:** windvlagen; het stormsegment; afbrokkelende randen (scheuren 3 s vooraf, teruggezet bij reset); geisers; hitte in
  de zon aan de ring 3-kant.
- **Zijpad:** de kopuitkijk van elke kolos: zicht op de arena en het voortgangsbaken.

### C8. De poort
Na de overwinning bedaart de storm en opent in de tribune aan de Z-kant een zonnetrap (blokwissel van poort Z naar een trap
omhoog door het terras naar het plateau). Op het **zonnebalkon** (+36, tussen K3 en K4 met hun brandende ogen links en rechts)
ligt ring 3 voor je: asrode lucht, de vulkaanband vrij in beeld, de kloof onder je die naar de vulkanen kronkelt, de
geblakerde beddingen. Over de **stormtrap** daal je de nieuwe ring in; het sterkste "kijk, daar ga je heen"-moment (21 §3.3).

### C9. Arena
- **Blijft:** Ø 47, zuilen, tribune, terras, beeld, poort N.
- **Verandert:** sokkels worden echo-dauwogen; wekken via het dauwoog; kolossen groter en hol; de stormkroon; de dekkingsregel
  in fase 2; poort Z en de kronkelkloof als uitgang worden vervangen door zonnetrap, balkon en buitentrap (wijkt af van de
  goedgekeurde plaat, "poort Z (kloof)"); westtrappen worden de enige toegang; uitworp naar de wachtkamer.

### C10. Haalbaarheid

| Onderdeel | Complexiteit | Toelichting |
|---|---|---|
| Holle kolossen (32 hoog, trap, hart, kop) | **L** | vrij 3D-beeldhouwen is de zwakke plek (20 §5); vier keer, tweezijdig palet |
| Richels, weergang, stormbrug, balkon, stormtrap | M–L | veel randen die bij elke landhoogte moeten kloppen |
| **Plekzoeker / hoogteregel** | M | zie risico's |
| Windvlagen, windschermregel | M | payload bestaat; nieuwe zone-logica |
| Stormsegment, stormkroon (regio-sync) | M–L | client-fog + server-zone |
| Valvangnet | M | nieuw; raakt ook de wachter-uitworp |
| Ritueel verspreid, echo-sokkels, wekken via dauwoog | M | `TempleLayout`/`WardenArena` gaan uit van 4 sokkels in de arena |
| Gevecht: dekkingsregel | S–M | |
| Encounters en mobs | L | gedeeld |

- **Risico's:** **landhoogte**: het massief staat op vloer + 36, terwijl het land +6 (laag), +18 (typisch) of +40 (hoog)
  boven de vloer ligt [feit, hoogteregel]. In hoog land is er geen buitenwand: dan is het massief een kuil met de koppen net
  boven het maaiveld. C werkt alleen goed met een **plekzoeker** die laag land op de grens kiest (land ≤ ~Y 85, zoals
  `VeilSiteFinder` vlak land zoekt) of met een andere hoogteregel (vloer = land − 6), die meer opbouw kost. **Vallen van +36**
  met windduw en knockback: zonder vangnet dood en itemverlies (07 §2.3). Elytra en parels op de kam (05 §4.5). Fog en wind
  kunnen tells verbergen (09 §6.3: tells blijven leesbaar). Langst en zwaarst om te testen.
- **Raakt besluiten:** 4 (anders), 6 (wekmoment), 13 (vier harten in de restore of permanent), 14 (eigen terrein anders,
  kloof wordt decor), 15, 17 (blijft), 18; de plaat (poort Z/kloof); de plekkeuze (nu een seed-punt op de grenslijn);
  voorlopig "kort voorhof", punt 18 en "dauwgolf per sokkel" (nu per echo-sokkel).

---

## Vergelijking

| | **A Onderwereld** | **B Verzande Rivier** | **C Vier Schildwachten** |
|---|---|---|---|
| Ruimtelijke strategie | omlaag, onder de arena | opzij, door de rok | omhoog, kam en kolossen |
| Binnen één start (±112) | ja (r ≤ 62, y tot −20) | ja, maar krap (r tot ~105) | ja (r ≤ 70, y tot +46) |
| Robuust voor landhoogte | ja (Siq wint bij hoog land) | ja (cascades of dijken) | **nee**: plekzoeker of nieuwe hoogteregel nodig |
| Dungeon-gevoel | **sterk** (ondergronds, hub, ster, lus) | zwak tot middel (vooral open bedding) | middel (buiten, kamers in de kolossen) |
| Poort ring 2 → ring 3 | rechte as: Siq → arena → kloof | rivier stroomafwaarts naar ring 3 | omhoog over de kam, uitzicht, omlaag |
| Compressie → onthulling | **Siq → gevel** (Petra); kloof → vulkanen | sluistunnel → bedding | fluitkloof; onthulling via hoogte |
| Eerst zien, later bereiken | **ja**: tralie met het beeld vanaf de start | nee | ja: vanuit de kolosskoppen |
| Kern-gimmick | zon en schaduw | dauw bindt zand | zandstorm en dekking |
| Sokkels / besluit 4 | blijft, met een liftvoorstap | blijft ongewijzigd | **verandert** (verspreid, ander wekken) |
| Gevechtsaanpassing | lensverblinding (S–M) | dauwgolf langs de goten (S) | dekkingsregel bij stormoproep (S–M) |
| Hergebruik | gevel, hal, kloof, stun | `SunDunes`, dauwgolf, uitdroging, veldfles | windpayload, geisers, westtrappen |
| Nieuwe systemen | straal-tracer, liften, roosters | lantaarn, sluiswielen | windzones, stormsegment, valvangnet, holle kolossen |
| Speeltijd zonder boss | ≈ 13,5 min | ≈ 14 min | ≈ 14,5–16 min |
| Grootste risico | ondergronds in de −z-helft (aquifer) | weinig "dungeon", overlap met 3→4 | landhoogte, vallen, beeldhouwen |
| Totale complexiteit | **M+** (mobs L, gedeeld) | **M** | **L** |

## Aanbeveling: A, met twee leningen

**Kies A ("De Onderwereld van het Zonnetheater")**, met **uit C** de windvlagen en windschermen in de Siq (eerste, valveilige
aanraking met de storm op een bestaande payload, S) en **uit B** één dauwbron en een dauwlantaarn in de Valluikzaal (veldfles
vullen, de dauwgolf leren die fase 2 toetst, S).

**Onderbouwing:**
1. **Past zonder nieuwe ruggengraat:** huidige box (r ≤ 62) en hoogteregel; geen plekzoeker, tweede start of andere klem. De
   diepte zit onder de arena, waar 21 §3.3 de ruimte aanwijst.
2. **Echte poort:** ingang aan de ring 2-kant (Siq), uitgang aan de ring 3-kant (kloof), op één as; alleen langs het zegel door.
3. **Sterkste dungeon-gevoel:** ondergronds en donker, met hub, drie takken in vrije volgorde (coöp), een gegate vierde tak
   met miniboss, een Souls-shortcut naar de voorhal en één haard die start en bossdrempel tegelijk is.
4. **Dungeon en arena causaal gekoppeld:** liften brengen de sokkels letterlijk de arena in, de gaten laten zon terug naar
   beneden vallen. Besluit 4 blijft heel en de plaat blijft herkenbaar (gevel, kolossen, kloof).
5. **De gimmick is van de wachter zelf** (zonnesteen, zonneschijf, dauwhart); de zonnelens in fase 2 en 3 is een kleine,
   leesbare toevoeging op een stun die al bestaat.
6. **Risico bekend en beheersbaar:** ondergronds in de −z-helft vraagt masker en schil (05 §3.2), die elke ondergrondse
   dungeon van de engine toch nodig heeft; A bouwt het fundament dat 1→2 en 3→4 ook gebruiken.

**Waarom niet B of C:** **B** is goedkoop en robuust, maar voelt als een wandeling door een open geul (precies "geen
dungeon") en het waterthema overlapt met 3→4. **C** is het spectaculairst, maar hangt af van de landhoogte, maakt vallen van
+36 tot het grootste spelersrisico, vraagt vier holle kolossen (de moeilijkste vorm) en verandert besluit 4. C is een goede
reserve als de gebruiker verticaliteit boven alles wil; dan is een plekzoeker voor laag land een harde eis.

**Voorgestelde bouwvolgorde voor A** (elk een eigen teststop): (1) Siq, buitengevel en voorhal met zicht door het tralie;
(2) hypogeum met liften en haard, zonder vijanden; (3) zonnemechaniek en lensverblinding in het gevecht; (4) encounters,
zodra mobs gespard zijn.

---

## Open vragen voor de sparring

1. Welk concept of welke combinatie? Mag de dungeon onder de arena (A), om het massief heen (B) of erop (C)?
2. Mag het gevecht een nieuwe reactie krijgen (lensverblinding A, golf langs de goten B, dekkingsregel C), of blijft het
   zoals gebouwd, met alleen de motion-verbeteringen uit m2?
3. Moet de zon echt schijnen (dag/nacht), of houdt de lens het licht vast? Voorstel: vasthouden.
4. Blijven liften, sluizen of harten na de eerste winst open voor de hele wereld (helpers hoeven de dungeon niet opnieuw,
   09 §7), of resetten ze met de arena?
5. Valregel: wordt een val in de tempelzone een uitworp naar de haard (nodig voor C, prettig voor A)?
6. Worden de dungeonvijanden (mummies, schorpioenen, zandgeesten, miniboss-schildwacht) nu in fase 4 meeontworpen (mobs-scope),
   of bouwen we eerst een dungeon zonder mobs?
7. Moet de tempel de zeekom-regio mijden, zodat de vulkanen bij de uitgang altijd zichtbaar zijn?
8. Mag de westelijke tweede ingang (trappen en galerij) verdwijnen, zodat de dungeon de enige weg naar binnen is?

## Bronnen (repo)
- Onderzoek: `docs/research/dungeons/00-brief.md`, `01`…`09`, `20-codebase-tempel-engine.md`, `21-omgeving-per-grens.md`,
  `_raw/02,03,04,08,11-*.md`.
- Ontwerp: `docs/design/fase-4-zegelwachters-concept.md`, plaat `docs/design/img/zegelwachter-grens2-3-de-zonnewachter.png`.
- Code (alleen gelezen, `P:/Projecten/Java/wt/f4-wint`): `temple/sun/SunTempleShape.java`, `temple/sun/SunTemple.java`,
  `entity/warden/sun/SunArenaChanges.java`, `entity/warden/sun/SunDunes.java`; `docs/plans/fase-4/W2.md`,
  `voorlopig-zegelwachters.md`; screenshots `build/test/shots/wint-report/sun_warden-*.png`.
- `CODEBASE.md` (gegrept): `loose_sand`/`LooseSandTrigger`, `dew_source`, `sunstone_flash`, `geyser`, `SandstormWind`,
  `SandstormRenderer`, `DehydrationRule`, `HeatRule`.
