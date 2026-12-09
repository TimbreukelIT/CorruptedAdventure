# Research 06 — Omgeving, landschap en de drempel (2026-12-09)

Onderzoeksnotitie voor de dungeon-engine van de zegelwachter-tempels. Geen besluiten; onderbouwde opties voor de sparring.

**Bronnenstatus (bijgewerkt na WebSearch-controle):** het document is geschreven uit eigen kennis; daarna zijn alleen de punten hieronder via WebSearch (zoekresultaten, pagina's niet volledig geopend) bevestigd. Al het overige met **[feit]** is uit geheugen en **niet geverifieerd**. **[afleiding]** is eigen vertaling naar dit project.

Bevestigd via zoekresultaten:
- Smith & Worch, GDC 2010 "What Happened Here? Environmental Storytelling": bestaat; kernidee is dat de speler het verhaal zelf opbouwt uit aanwijzingen in de ruimte, met props, licht, compositie en systemen als middelen (https://www.gdcvault.com/play/1012696, https://niemanstoryboard.org/2011/01/14/harvey-smith-on-environmental-storytelling-and-embedding-narrative/). Mijn drieledige indeling "wie / wat gebeurd / wat nog" in 2.1 is NIET bevestigd; zie die als eigen afleiding.
- Petra: UNESCO-werelderfgoed (1985, id 326); Treasury ~45 m hoog (https://whc.unesco.org/en/list/326, https://doa.gov.jo/EN/ListDetails/World_Heritage_Sites_in_Jordan/1158/2). De Siq-afmetingen (lengte ~1,2 km, breedte 3-12 m, wanden tot 80 m) zijn niet bevestigd.
- Abu Simbel: uit de rots gehouwen in opdracht van Ramses II, onderdeel van "Nubian Monuments from Abu Simbel to Philae" (1979, id 88) (https://whc.unesco.org/en/list/88). De zonnestand-uitlijning twee keer per jaar is niet bevestigd.
- Derinkuyu: minstens 8 niveaus, tot ~85 m diep; ligt in Göreme National Park and Rock Sites of Cappadocia (UNESCO 1985, id 357) (https://www.worldheritagesite.org/list/id/357). In 2.5 staat "60-85 m"; lees 85 m. De rolsteendeuren zijn niet bevestigd.

---

## 1. Samenvatting

1. Een poort voelt als poort als er een **volgorde** is: zichtbaar doel op afstand (landmark), **compressie** (smalle, donkere, dalende aanloop), **drempelmoment** (duidelijke grens met een bewaker/teken), **release** (de arena opent plotseling groot). Zonder compressie is de arena alleen een grote kamer.
2. De dungeon moet het **terrein zelf zijn**: de geul, de kloof, de waterval, de breuk. De tempel is dan geen gebouw op het landschap, maar het landschap dat gebouw wordt (Petra, Abu Simbel, Mesa Verde, Derinkuyu).
3. **Environmental storytelling**: laat zien wat er gebeurd is (verval, sporen, opstelling van dingen) in plaats van het te vertellen. Elke ruimte krijgt één leesbaar "wat is hier gebeurd".
4. **Landmark/weenie**: een silhouet dat je van ver ziet en waar je naartoe wilt; de weg erheen is bewust niet recht, zodat je het meerdere keren ziet en weer kwijtraakt.
5. **Prospect-refuge**: spelers willen overzicht (prospect) én dekking (refuge). Een bosarena met galerijen/tribunes levert beide; de aanloop moet refuge zonder prospect zijn (kloof), de arena prospect met gevaar.
6. **Verval is geordend**: eerst valt weg wat dun, hoog en hout is; waar water stroomt groeit en erodeert het eerst; sediment vult laaggelegen ruimtes. Dit is te vertalen naar een deterministische "verval-pass" met regels, niet willekeurige gaten.
7. Elden Ring, Shadow of the Colossus, BotW/TotK en Journey gebruiken allemaal dezelfde truc: **één groot leesbaar silhouet + terrein dat je er vanzelf heen stuurt + een late onthulling**.
8. De "mythische drempel" (Campbell: threshold guardian) past exact bij het concept: de wachter is geen vijand van de wereld maar de **test van je bereidheid**; de nasleep (uitgang aan de overkant, andere atmosfeer) moet voelen als een wedergeboorte/overgang.
9. Per grens zijn er 2–3 ruimtelijke concepten uitgewerkt (sectie 5). Aanbeveling: **één gedeeld sjabloon** (landmark → aanloop → drempel → dungeon → arena → uitgang) met per grens een eigen terreinrol.
10. Grootste technische risico: terrein-afhankelijke plaatsing (kloof/waterval/breuk) deterministisch en snel in MC 1.21.1 vinden, en de uitgang aan de "andere kant" laten kloppen met `ringAt`.

---

## 2. Bevindingen

### 2.1 Environmental storytelling

- **[feit]** Harvey Smith & Matthias Worch, GDC 2010 "What Happened Here? Environmental Storytelling": een omgeving vertelt via **sporen van gebeurtenissen** (een omgevallen stoel, een verbrande tafel, lijken in een bepaalde houding). De speler reconstrueert zelf het verhaal. Hun categorieën (uit de lezing, uit geheugen): wie was hier, wat is er gebeurd, wat gebeurt hier nog. Bron: GDC Vault, "What Happened Here? Environmental Storytelling" (gdcvault.com, zoek op titel).
- **[feit]** Henry Jenkins, "Game Design as Narrative Architecture" (2004): spelruimtes als *evoked narratives*, *enacted narratives*, *embedded narratives*. Relevant: een dungeon is vooral embedded + evoked narrative.
- **[afleiding]** Voor ons: elke ruimte in de dungeon krijgt één "scène" van drie elementen: **een oorzaak** (de wachter, de corruptie), **een slachtoffer/spoor** (skeletten, gebroken zegels, kettingen) en **een uitkomst** (wat nu anders is dan voorheen). Voorbeelden in sectie 5. In Minecraft zijn dit blokpatronen + enkele armor stands/items-op-sokkel, server-side geplaatst, deterministisch.
- **Spaarzaamheid:** tell-don't-show gebeurt bij ons al via lore/compas; de tempel zelf mag dus visueel zijn en tekst vermijden (borden/boeken breken sfeer; één of twee zegelrunen volstaan).

### 2.2 Weenie / landmark / "wayfinding"

- **[feit]** "Weenie" is Walt Disney's term voor een aantrekkelijk herkenningspunt op afstand (Sleeping Beauty Castle, Cinderella Castle) dat bezoekers door het park trekt. Kevin Lynch, *The Image of the City* (1960), noemt vijf elementen: paths, edges, districts, nodes, **landmarks**. Een landmark werkt als oriëntatiepunt, niet als bestemming alleen.
- **[feit]** Game-level design: "visual language of the weenie" wordt veelgebruikt (o.a. Valve's Half-Life-ontwerpers over het Citadel-silhouet; Elden Ring's Erdtree; BotW's Hyrule Castle; SotC's tempel/brug). Het doel is dat de speler zelf kiest erheen te gaan.
- **[afleiding]** De wachter (11 blok hoog) is zelf het weenie: een kolossaal beeld dat uit de tempel steekt of een silhouet in de mist. Vanaf ~150–300 blok moet iets zichtbaar zijn dat bij de grens hoort (rookpluim, standbeeld op de rand, ketting die in de breuk hangt). Compas wijst de richting; het landmark doet de laatste kilometer.
- **Regel:** het landmark is **niet** de ingang. Aanloop kronkelt (3–4 keer uit beeld en weer terug), wat spanning opbouwt en elke speler een eigen route geeft.

### 2.3 Prospect-refuge

- **[feit]** Jay Appleton, *The Experience of Landscape* (1975): mensen waarderen plekken met overzicht (prospect) en schuilmogelijkheid (refuge); combinatie voelt veilig-nieuwsgierig. Hildebrand en Alexander bouwen hierop voort.
- **[afleiding]** In een bosgevecht: zonder refuge is er geen dekking (pilaren, nissen); zonder prospect is er geen leesbaarheid van aanvallen. Arena's met een **middenvlak (prospect) en rand (refuge via zuilen/galerijen)** zijn leesbaar en spannend. In de aanloop kiezen we de omgekeerde pairing: refuge zonder prospect (kloof) = bedreiging door onzichtbaarheid; de release in de arena = prospect plotseling.
- Tevens: **refuge-ruimte vlak voor de arena** (een kleine nis met ritueelsokkels, geen mobs) laat de speler zich voorbereiden — dit is geen "veilige zone" in game-mechanische zin, maar visuele rust.

### 2.4 Compress-and-release

- **[feit]** Bekend level-designprincipe (o.a. Half-Life, God of War, Dark Souls): afwisselen van nauwe passages (compressie) en open ruimtes (release) stuurt tempo en emotie; de release voelt groter naarmate de compressie nauwer was.
- **[feit]** Architectuur: Petra's **Siq** (ca. 1,2 km smalle kloof, 3–12 m breed, wanden tot 80 m) eindigt in het plotselinge zicht op de Treasury (Al-Khazneh). Het is het schoolvoorbeeld van compress → reveal. Bronnen: UNESCO World Heritage Petra (whc.unesco.org/en/list/326), algemene archeologische literatuur.
- **[feit]** Abu Simbel: tempel uit de rotswand gehouwen, façade met vier kolossale zittende figuren; binnen volgt een steeds kleiner/donkerder binnenste heiligdom, waar twee keer per jaar de zon de achterste ruimte bereikt (bron: UNESCO, "Nubian Monuments from Abu Simbel to Philae", whc.unesco.org/en/list/88). Compressie in de diepte, licht als beloning.
- **[afleiding]** De arena (39–63 Ø) is al een groot release-volume. De **aanloop moet daarom bewust ≤5–7 blok breed zijn** over 40–80 blok lengte, met dalend hoogteverloop en afnemend licht, vóór de release.

### 2.5 Drempels in architectuur

- **[feit]** Christopher Alexander, *A Pattern Language* (1977): "Entrance Transition" (pattern 112) en "Main Entrance" (110): een drempel is een **overgang in meerdere stappen** (verandering van licht, geluid, hoogte, materiaal), geen lijn. "Gradient of Intimacy" (127) en "Light on Two Sides" zijn ook bruikbaar.
- **[feit]** Torii (Japan): vrijstaande poort die het heilige domein markeert; je loopt er doorheen **voordat** er een gebouw is. De drempel is een teken, geen muur. Shinto-heiligdommen gebruiken ook een lange aanloop (sandō) met meerdere poorten, die ruimte steeds "heiliger" maken.
- **[feit]** Klooster-/stadspoorten: dubbele poorten met tussenhof (barbican, gatehouse met valhek en "murder holes") dwingen een stop; dit is letterlijk een rite de passage-ruimte. Kloosters hebben vaak een "gatehouse" en daarna een binnenhof (cloister) als release.
- **[feit]** Mesa Verde (Colorado, ca. 1190–1300): cliff dwellings in alcoven van zandsteen, bereikt via klimroutes langs de rotswand; gebouwen volgen de alcoof en gebruiken de overhangende rots als dak (nps.gov/meve). Derinkuyu (Cappadocië): ondergrondse stad tot ~85 m diep, met rolsteendeuren die van binnenuit sluiten (algemene bron: UNESCO Göreme, whc.unesco.org/en/list/357).
- **[feit]** Angkor (Ta Prohm): bomen (o.a. zijdekatoenbomen, Tetrameles) groeien op en door muren; de ruïne is half boom, half steen. Algemene bron: UNESCO Angkor, whc.unesco.org/en/list/668.
- **[afleiding]** Een poort in deze mod = **drempelreeks**: (1) teken (landmark/torii-achtig), (2) versmalling, (3) bewaker-teken (standbeelden, kettingen, runes), (4) poort/valhek (hier het "zegel"), (5) release.

### 2.6 Hoe ruïnes er echt uitzien (verval)

- **[feit]** Volgorde van verval in de praktijk (bouwhistorie/archeologie, algemeen): hout en dak eerst (rot/brand), dan bovenmuren en spanten, daarna uitstekende elementen (kroonlijsten, bogen zonder sluitsteen). Muren vallen eerder **van bovenaf af** en vormen een **puinhelling** (talus) aan de voet; de gevel die het meest in het weer staat verweert het eerst. Sediment (stof, aarde) vult laaggelegen ruimtes, daarna kolonisatie door planten, eerst mos en korstmos, daarna gras, dan struiken en bomen op de puinhelling.
- **[feit]** Water: kapillair opstijgend vocht eroderen de basis; waar water stroomt (dakgoten, afwatering) zie je groene/zwarte strepen, en uitgesleten voegen.
- **[feit]** Sedimentlagen: gebouwen die half verzonken zijn tonen een duidelijke **waterlijn/sedimentlijn** en een onderste deel dat dicht en goed bewaard is, boven die lijn meer erosie. (Voorbeeld: Pompeii/Herculaneum bewaren onderste verdiepingen onder as; ruïnes in rivierdalen krijgen alluviale lagen.)
- **[afleiding] regels voor een `decay`-pass in de `temple/`-package:**
  1. Bepaal per blok een *blootstelling* (afstand tot buitenlucht, hoogte, oriëntatie op overheersende wind/regen).
  2. Hoog + blootgesteld → grotere kans op verdwijnen; dun element (trap, hek, pilaar-top) eerder dan massief.
  3. Verwijderd materiaal valt als **puin** naar beneden (laagste vrije positie in een kegel eronder, niet willekeurig).
  4. Per ring een eigen puin/verwering-palet (droog = zand/verbrokkeld; moeras = moss/ranken; vulkanisch = as/verglaasd; corrupt = gebarsten met glow).
  5. Sedimentlijn: onderste N blokken van de poort/gang worden gevuld met terreinmateriaal (zand/as/modder) tot een seed-hoogte.
  6. Begroeiing: alleen op horizontale vlakken met licht, dichter bij puinhellingen en waterbronnen.
  Alles met seed + positie als random → deterministisch, ook per chunk bij gedeelde generatie (zie 4: risico's).

### 2.7 Games die gebouwen met landschap laten versmelten

(Beschrijvingen uit gameplay-kennis; geen formele bron geciteerd.)

- **Elden Ring:** Stormveil, Leyndell, Caria Manor etc. zijn geplaatst op **natuurlijke hoogtes/kloven**; je ziet ze eerst als silhouet, bereikt ze via een **omweg** (Limgrave → Stormhill). Legacy dungeons hebben een eigen sfeerverandering bij de poort (mist-poort = letterlijk "fog gate"). Catacombs liggen **onder** de grond, via gewone rotsen of klippen. Mist-poort is de beste referentie voor onze "grensmuur" (witte mist 1→2!).
- **Shadow of the Colossus:** één lange rit naar een kolossale tempel; de wereld is leeg, het landmark constant zichtbaar; de **brug** als gedeelde drempel; elke colossus is een stuk terrein (je beklimt hem). Les: boss = terrein.
- **Zelda BotW/TotK:** "Triangle rule" (heuvels/torens als steeds zichtbare doelen); Divine Beasts als landschapsfeature die je eerst van ver ziet; heiligdommen als kleine drempels met een beloning. TotK's *Depths* en *Sky* als verticale lagen.
- **Journey:** één berg als landmark, de wereld versmalt/verwijdt ritmisch, kleurverandering als drempel (zand → ruïne → sneeuw).
- **[afleiding]** Gemeenschappelijk: (a) landmark ver weg, (b) aanloop met meerdere "kijkmomenten", (c) drempel met een eigen zintuiglijke signatuur (mist, wind, geluid), (d) boss-ruimte is een natuurlijke uitholling van het terrein.

### 2.8 De mythische drempel (Campbell, Vogler)

- **[feit]** Joseph Campbell, *The Hero with a Thousand Faces* (1949): fasen *Departure* (call, refusal, **crossing of the first threshold**, belly of the whale), *Initiation*, *Return*. De **threshold guardian** test of de held klaar is en laat hem (na de proef) door; de "belly of the whale" is de eigenlijke overgang naar de andere wereld. Christopher Vogler, *The Writer's Journey* (1992), vereenvoudigt dit en noemt de drempelbewaker als archetype: hij bewaakt de grens, is niet noodzakelijk de eindvijand.
- **[afleiding]** Past exact op de zegelwachters: ze bewaken de grens van ring N→N+1, zijn "oud en edel" (geen kwaad monster), en het verslaan is geen moord maar het breken van een zegel. Dat geeft een **narratief handvat voor de nasleep**: na de boss ervaar je een rite de passage: stilte, licht verandert, een weg naar buiten die niet de weg is waarlangs je kwam (je "keert niet terug als dezelfde").
- **Praktisch:** de **uitgang aan de andere kant** (sectie 4.3) is het "belly of the whale"-moment: je komt vlak voorbij de muur uit, in een andere atmosfeer, en kunt niet terug door dezelfde poort zonder het zegel te passeren (wat per speler al gebroken is).

---

## 3. Gedeeld sjabloon (voorstel voor de dungeon-engine)

```
  LANDMARK        AANLOOP (compressie)           DREMPEL         DUNGEON            ARENA             UITGANG
  (150-300 bl)    (40-80 bl, 5-7 breed)          (poort)         (1-3 ruimtes)      (39-63 O)         (andere kant)

   /\  silhouet   ##  ##  ##  ##  ##             ||  ||          kamer A -> B       tribunes/zuilen   tunnel/trap/kloof
  /  \ rook/lijn  ## smal ## dalend ##           ||[]||  zegel   (verhaal-scene)    echt release      -> volgende ring
```

Onderdelen (elk een kleine class in `temple/`, **[afleiding]**):
1. **Landmark** — silhouet-element op ringterrein, 1 per tempel.
2. **Approach** — gebogen pad (spline) dat het terrein volgt en 3-4 uitzichtpunten kent.
3. **Threshold** — zegelpoort met gatehouse: tweestaps (teken → poort) en het per-speler-zichtbare gesloten/open zegel.
4. **Dungeon** — 1-3 tussenkamers met één environmental-storytelling-scène elk; optioneel mobs/vallen (ter sparring, zie open vragen).
5. **Arena** — bestaand ontwerp (39/47/55/63), nu als het eind van een route.
6. **Exit** — na de boss: een uitgang die je op de andere kant van de grensmuur (ring N+1-zijde) uitwerpt.
7. **Decay/blend-pass** — verval, sediment, begroeiing, terrasbaan; gedeeld door alle tempels met een ring-palet.

---

## 4. Toepassing per grens

### 4.1 Gemeenschappelijke ontwerpkeuzes

- **Drempelmoment = sensorisch:** per ring één signatuur (witte mist dikker, zandstorm stilvalt, askoude lucht, glitchruis). De grensmuur is het natuurlijke "fog gate"-effect van Elden Ring; de wachter-tempel ligt **vóór** de muur, de uitgang **na** de muur (zie 4.3).
- **Terrein is de dungeon** (decision 14 uit het concept sluit hierop aan: "elke tempel brengt zijn eigen terrein mee").
- **Eén landmark per tempel**, zichtbaar uit de overzijde van de grens (ook vanuit de ring waar je vandaan komt).

### 4.2 Grens 1 → 2: verdorde vlakte met droge geulen (De Sluierwachter, Ø39)

Terrein: vlak, bleek, droge geulen (erosiegeulen) met zachte wanden.

**Concept A — "Het verzonken klooster" (afdalen in de geul)**
- Landmark: een rij gebroken, scheefstaande lantaarnpalen/obelisken langs de geulrand, 's nachts glimt een zielkristal-licht in de diepte; mistsliertjes stijgen uit de geul.
- Aanloop: de speler volgt de geul naar beneden; wanden worden hoger (6 → 15 blok), de geul versmalt tot ~6 breed (Siq-achtig). Sedimentlagen zichtbaar in de wanden (lagen van terrein-blokken).
- Drempel: gatehouse van het klooster, half onder zand, valhek half open; de witte mist (muur-element 1→2) wordt dichter.
- Dungeon: gang → refectorium (tafels, borden = "iedereen zat te eten toen de sluier viel") → kapittelzaal.
- Arena: binnenhof (cloister) met galerijen als tribune, middenvloer stort in (fase 3).
- Uitgang: na winst opent de vloer van de kapittelzaal een trap omhoog naar een **tweede geul** die in ring 2 uitmondt (droge canyonrand).

```
Doorsnede (west-oost):
  ring 1 vlakte ============\                       /===== ring 2 canyonrand
                              \  geul 6->15 diep    /
                               \__ gang __ [cloister] __ trap omhoog
                                    ^zand tot waterlijn
```

**Concept B — "Onder de geul" (tunnel onder het droge bed)**
- Landmark: een droog bed dat plots door een gemetselde boog verdwijnt (de rivier "ging hierheen").
- Dungeon is een **ondergrondse waterafvoer/crypt** onder het geulbed: je loopt onder het zichtbare spoor van het oude water. Eerst niet verlicht; zielkristal-licht ontstaat naarmate je de wachter nadert.
- Voordeel: weinig zichtbare bouwmassa, makkelijk in te passen (carve in terrein), uitgang komt uit in de geul aan de andere kant van de ringrand.

**Concept C — "De mistpoort" (vrijstaande poort-torii in de vlakte)**
- Landmark: een enkele hoge poort (torii/triumfboog) in de vlakte, mist stroomt er doorheen. Door de poort lopen = in de dungeon (portaal-achtige overgang naar een lokale ruimte, bv. instantie niet nodig: een dalende trap direct achter de poort).
- Voordeel: zeer leesbaar; nadeel: vergt een ondergronds volume zonder zichtbaar gebouw; sluit goed aan bij Elden Ring's mist-poort.

### 4.3 Grens 2 → 3: droge rivierbeddingen, canyons, vulkanen aan de horizon (De Zonnewachter, Ø47)

Terrein: roodzand/zandsteen, canyonwanden met lagen, horizon met vulkaansilhouetten; lucht verkleurt naar asrood.

**Concept A — "De uitgehouwen façade" (Abu Simbel/Petra)**
- Landmark: vier kolossale zittende figuren in de canyonwand (de "kolossen"), zichtbaar over de canyon.
- Aanloop: de Siq-variant: smalle slotcanyon (4-6 breed, wanden 20-40 hoog) die gebogen is zodat de façade pas in de laatste bocht verschijnt (compress → reveal).
- Drempel: de façade-poort tussen de kolossen; binnen een voorhal waar het licht van één zonnestraal (lichtschacht) op de vloer valt. Bij de zegelwachter-fase werkt die lichtstraal mee.
- Dungeon: gang door de berg → zonnekamer (zonneschijf-vloer) → arena (uitgehouwen amfitheater, Ø47 op de kloofbodem).
- Uitgang: na winst opent de achterkant van het amfitheater naar een **tweede kloof** die richting vulkanen loopt; je komt op een uitzichtpunt waar de vulkanen voor het eerst groot zijn (reveal als beloning).

```
Plattegrond:
   canyon ====> (bocht) ====> [FACADE] --gang--> (zonnekamer) --> ( ARENA O47 )
                                                                       |
                                                              uitgang kloof -> vulkaanzicht
```

**Concept B — "Door het droge bed omlaag" (uitgedroogde rivier als route)**
- Het droge rivierbed IS de aanloop (je volgt waar het water was). Droge waterval/stroomversnelling-trap als klimmoment. Het bed eindigt in een **verzakte tempelkelder** (het water liep de tempel in en is weg).
- Verval-regel: waterlijnen op de wanden; zand tot de hoogte van de oude waterstand; kaal schoongeschuurde vloer.
- Boss-fase "stormmuur kruipt naar binnen" past: zandstorm komt het bed in.

**Concept C — "Het uitgeholde mesa" (Mesa Verde)**
- Cliff-dwelling in een alcoof halverwege de canyonwand, bereikt via richels en trappen langs de wand (verticaliteit). De arena is de grote alcoof; uitgang is een bovenroute die over de rand komt.
- Voordeel: sterke verticaliteit en prospect (je ziet de route vooruit en waar je was). Nadeel: wandklim-routes in MC zijn veel gerommel (breken van blokken verboden, dus alleen geplaatste trap/richels), goed te genereren maar gevoelig voor terreinvariatie.

### 4.4 Grens 3 → 4: stoomvenen, hoefijzerkloven met watervallen (De Asgezworene, Ø55)

Terrein: moeras-dampen (`steam_fens`) aan de bovenrand; hoefijzerkloof (`verdant_falls`) waar het gestolen water naar beneden stort. Zwarte aswolk en vonken, vulkanische zwarte steen.

**Concept A — "Achter de waterval" (Tempel van de Gebroken Bron)**
- Landmark: de waterval zelf (geluid en nevel van ver), plus een zwart/bronzen kroonrelief boven de kloofrand dat de rand "markeert".
- Aanloop: op de bovenrand loop je via een **dijk/brug** langs de kloofrand; het ruisen groeit. Een pad daalt langs de kloofwand tot **achter** de waterval (zoals Zelda's waterval-ingangen); de watergordijn is de drempel (je loopt er letterlijk doorheen, nat/stoom, geluid wordt gedempt).
- Dungeon: grot achter de waterval met bronzen leidingen/kanalen (het water was ooit hier geleid), een lege reservoirzaal (kruik!).
- Arena: reservoirbekken (Ø55) met lavakanalen, in fase 3 breekt het water in (dit is de natuurlijke "release" van de waterval).
- Uitgang: een kanaal/trap loopt naar beneden in de kloof, langs het gebroken zegelmuur, en komt uit **aan de voet van de val** in `verdant_falls` (ring 4). Dat is een zeer sterke "wedergeboorte": je komt letterlijk in de nieuwe ring via het water.

```
Doorsnede hoefijzerkloof:
  ring 3 rand (steam_fens)  ____
                              |  \   <- dijk langs rand
        waterval  ~~~~~~~~~~~ |   \
        [gordijn]=== DREMPEL  |    \__ trap omlaag
     grot/reservoir ARENA O55 |
                              |__ uitgang aan voet van val -> verdant_falls
```

**Concept B — "De brug over de kloof" (Shadow of the Colossus-brug)**
- Landmark: lange boogbrug (bronzen) die over de hoefijzer loopt naar een eiland/pilaar in het midden.
- Aanloop: de brug zelf (smalle compressie met afgrond/uitzicht = prospect zonder refuge, spanningsvol). Bij de eerste stap zichtbaar waar de arena is, onder de brug.
- Dungeon: brugtoren → neerdalende wenteltrap in de middenpilaar → bronkamer.
- Boss-fase: de brug zelf breekt (fase 3), je valt/glijdt het water in; uitgang via het water naar het meer onderaan (uitgeworpen aan de voet van de val).
- Risico: valhoogte bij fouten in multiplayer; veilige uitworp-regel nodig (zoals de put-regel in het concept, "geen dood").

**Concept C — "De stoompoort" (onder de venen)**
- Landmark: stoomkolommen uit de venen op de bovenrand; de tempel is een **ondergronds ketel-complex** onder `steam_fens`, de ingang een ronde put met trap tussen dampende poelen.
- Voordeel: weinig bouwmassa boven de grond; thema (hitte, pijpen). Nadeel: steam_fens-terrein is plat en nat; de afstand tot de kloof moet via een tunnel (bronkanaal) overbrugd worden, wat mooi kan als verhaal ("de leiding naar de val").

### 4.5 Grens 4 → 5: breukzone, de wereld valt uit elkaar (De Ontbonden Wachter, Ø63)

Terrein: `sundered_reach` ~256 breed, ~75% dichte grond, rest breukspleten/zwevende resten; gif/glitch.

**Concept A — "De geketende put" door de breuk heen**
- Landmark: kettingen die vanuit de breuk omhoog steken en tussen losse rotsblokken zichtbaar spannen; hun glinstering is zichtbaar over de zone.
- Aanloop: een pad over smalle landbruggen/rotsbruggen tussen breukspleten; elke 20 blokken een bredere "rustplek". Gaps worden dieper/langer; voor het eerst zie je de void.
- Drempel: een **ring-poort van hemelglas** op de rand van de put; ze ligt letterlijk op de breuklijn.
- Dungeon: neerwaartse trap/lift langs de kettingen (verticaal), tussenplatform met scène ("de wachters wekten de put toen de wereld brak").
- Arena: de put Ø63 tot aan de void (bestaand ontwerp); fase 2 lage zwaartekracht.
- Uitgang: na winst herstelt een **brug van kettingen** zich naar de andere zijde van de breukzone (ring 5-zijde); je loopt de put uit aan de ring 5-kant, geen terugweg door de put.

```
Plattegrond breukzone:
  ring 4 |==pad==/\ spleet /\ spleet   (PUT O63)   spleet/\==pad==| ring 5
         |   rust    rotsbrug  ... [hemelglas-poort]...      kettingbrug uit
```

**Concept B — "Het zwevende fragment"**
- Het tempelgebouw is een **groot stuk wereld dat losgebroken is** en half omhoog hangt; je betreedt het via een steenvlonder tussen fragmenten. De tempel is "de wereld in het klein, uit elkaar gevallen": een stukje van ring 4 (modder, wortels) en een stukje van ring 5.
- Sterkste verhaal (de wereld breekt) maar duurste worldgen (moet in `sundered_reach` zwevende massa plaatsen en consistent met noise); mag alleen gedaan worden als het fragment zelf geconstrueerd wordt (eigen kleine "eiland" met rand).

**Concept C — "De spleet in" (afdalen in de breuk als geul-spiegel)**
- Parallel met 1→2: je daalt een breukspleet in (zelfde patroon als geul, maar de wanden zijn "gebroken wereld" met lagen die niet bij elkaar passen: bovenaan ring 4-terrein, onderaan ring 5-terrein).
- Voordeel: hergebruikt de aanloop-class; **dramatisch**: je ziet letterlijk door de lagen heen hoe de ringen overgaan.

---

## 5. Hoe kom je na de boss uit aan de kant van de volgende ring?

Opties (**[afleiding]**, te spareren):
1. **Doorwandelen-uitgang** (aanbeveling): een uitgang die fysiek door de grensmuurlijn gaat (hier fysiek een gang/trap/brug). De muur valt per speler weg, dus er is geen blokkade. De speler komt aan de ring-N+1-kant uit en kan **niet vlak terug** (terugweg is geblokt, door een eenrichtingspoort of door verval "bij het breken van het zegel").
2. **Teleport/uitworp** naar vaste positie net voorbij de muur (simpel, deterministisch). Risico: voelt afgeplakt, multiplayer-desync bij meerdere spelers; maar klein.
3. **Terugloop** door de dungeon (dezelfde weg) en de muur is weg. Simpelst, maar de reis voelt niet als doorgang naar de volgende ring.
- **Aanbeveling:** optie 1 met optie 2 als fallback (bij dood/uitlog na de boss). Dit past ook bij de per-speler-vlag in het concept ("zegel N gebroken").
- De uitgang is ook de plek voor het **eerste uitzicht in de nieuwe ring** (reveal): vulkanen (2→3), kloof met groen onder je (3→4), de corruptie aan de horizon (4→5). Dit is de beloning, tegenhanger van de compressie in de aanloop.

---

## 6. Risico's en haalbaarheid in MC 1.21.1

| Punt | Risico | Mitigatie |
|---|---|---|
| Plaatsing op terreinfeature (geul/kloof/waterval/breuk) | Structuur moet op een seed-plek vinden en die plaats bepalen zonder chunk-afhankelijke race; de hoefijzerkloof is al een worldgen-feature met vaste raster (~700 blokken) | Plaats via `StructurePlacement` op basis van `ringAt` + het kloofraster; bepaal posities uit deterministische noise/hash op rasterdelen, niet uit gegenereerd terrein |
| Terrein "uitkerven" voor aanloop en dungeon (carve) | Cross-chunk, grote volumes, chunk-volgorde-afhankelijkheid | Bepaal het hele ontwerp (spline, volumes) **vooraf als pure functie van de seed**, en voer per chunk alleen het deel uit dat in die chunk valt (stateless "canvas"); zoals al het `temple/`-canvas |
| Aanloop-lengte 40–80 bl + landmark ver | Structuren in MC hebben een beperkte bounding box (referenties tot ~128 blokken afstand; hoger kan, maar vergt `StructureStart`-uitbreiding) | Splits in landmark-structure + hoofdstructure; of gebruik meerdere `StructurePiece`s binnen een grotere `BoundingBox` (feitelijk beperkt; controleer in 1.21.1) |
| Verval-pass determinisme | Chunk-grenzen en evenvolgorde | Hash(seed, x, y, z) per blok, geen state; puin-val berekend uit vaste regel, niet sequentieel |
| Watergordijn-drempel | Water in MC is een bron/stroom-systeem en kan verspreiden (vloeistoffen mogen niet vloeien in een beschermde structuur, zie besluit 15) | Gebruik source-blokken met geforceerde stroom (waterlogged/curtain van "bubble column"-achtige constructie) of een vaste pre-gecomputeerde watercurtain; zorg dat het stilstaand is; test chunk-reload |
| Verticale klim-routes | Gebroken terreinvariatie, spelers vallen | Alleen geplaatste trappen/richels (min. 2 blok breed), rand-leuning; "valt = uitworp" regel uit het concept |
| Multiplayer: eenrichtingsdeur, per-speler zegelstatus | Visueel gelijk voor iedereen (blokken zijn globaal); per speler alleen via logica/teleport | Blokken blijven globaal; zegel-status werkt als **toegangsregel** (per speler passeerbaar), niet als per-speler blokweergave |
| Performance | Grote carve volumes en veel blokken per tempel | Gebruik `ChunkGenerator`-fase en `StructurePiece.postProcess`; houd ontwerp binnen een paar duizend blokken per chunk; profiel met bestaande perf-tooling |
| Kosten/tijd | 4 uitgewerkte dungeons + uitgangen is veel | Gedeeld sjabloon (sectie 3); per grens één hoofdconcept, rest optioneel |

---

## 7. Aanbevolen combinaties (onderbouwde voorkeur, geen besluit)

| Grens | Voorkeur | Reden |
|---|---|---|
| 1→2 | **A "Verzonken klooster"** (+ uitgang via tweede geul) | Sluit aan op bestaand ontwerp (klooster in geul), Siq-achtige compressie, goedkoopst |
| 2→3 | **A "Uitgehouwen façade"** met uitgang naar vulkaanzicht | Sterkste reveal; Abu Simbel/Petra-referentie; past bij kolossen en zonnestraal |
| 3→4 | **A "Achter de waterval"** met uitgang aan de voet van de val | Meest unieke drempel (water-gordijn) en de "wedergeboorte" in ring 4; benut bestaande hoefijzerkloof |
| 4→5 | **A "Geketende put door de breuk"** met kettingbrug-uitgang | Houdt bestaande arena; breuk als aanloop; uitgang aan ring-5-zijde |

Alternatieven die elk een eigen karakter bieden (onder voorbehoud van haalbaarheid): 1→2 B (onder het droge bed), 2→3 C (mesa-alcoof, verticaal), 3→4 B (brug over kloof), 4→5 C (spleet in met door elkaar gelegde lagen).

---

## 8. Open vragen voor de sparring

1. **Drempelvorm:** letterlijke "mistpoort" (Elden Ring-stijl) als altijd-zelfde teken, of per grens een eigen drempelvorm (torii, gatehouse, waterval, hemelglasring)?
2. **Dungeon-inhoud:** blijft de tocht "geen vallen of mobs" (voorlopig punt), of mag de aanloop/dungeon lichte uitdaging bevatten (alleen omgevingsgevaar, of echte mobs, of puzzels met de sokkelmaterialen)?
3. **Uitgang:** doorwandelen aan de andere kant (aanbevolen), of altijd een uitworp? Mag de speler terug door de dungeon?
4. **Landmark-bereik:** moet de tempel vanuit de **vorige ring** zichtbaar zijn (past bij het kompas, maar vergt grote landmarks), of alleen vanaf de grens?
5. **Verticaliteit:** is een route met klimmen langs wanden (mesa-concepten) gewenst, gezien MC-ervaring en het verbod op breken/plaatsen?
6. **Storytelling-dichtheid:** hoeveel "scènes" per dungeon (1 per ruimte, of vrijwel niets), en mag er tekst/lore in (boeken/borden) of strikt visueel?
7. **Hergebruik:** één sjabloon met ring-palet (goedkoop, risico op herhaling) of per grens een volledig eigen compositie (duur, uniek)?
8. **Muur vs poort:** is de ringgrensmuur zelf (fase 5) de visuele poort, of is de tempel de poort en is de muur alleen de afsluiting (aanbevolen: tempel = poort, muur = gevolg)?
9. **Beschermd terrein:** hoe groot is het beschermde gebied buiten het gebouw zelf (aanloop, landmark)? Besluit 15 beschermt "de hele tempel"; geldt dit ook voor de aanloop?

---

## 9. Bronnenlijst (alleen de punten bovenaan zijn via zoekresultaten bevestigd; de rest uit geheugen)

- Smith, H. & Worch, M. (2010). "What Happened Here? Environmental Storytelling." GDC (gdcvault.com).
- Jenkins, H. (2004). "Game Design as Narrative Architecture." In *First Person* (MIT Press).
- Lynch, K. (1960). *The Image of the City.* MIT Press.
- Appleton, J. (1975). *The Experience of Landscape.* Wiley.
- Alexander, C. et al. (1977). *A Pattern Language.* Oxford University Press (patterns 110, 112, 127).
- Campbell, J. (1949). *The Hero with a Thousand Faces.* Vogler, C. (1992). *The Writer's Journey.*
- UNESCO World Heritage: Petra (whc.unesco.org/en/list/326), Abu Simbel/Nubian Monuments (whc.unesco.org/en/list/88), Göreme/Cappadocië (whc.unesco.org/en/list/357), Angkor (whc.unesco.org/en/list/668); National Park Service, Mesa Verde (nps.gov/meve).
- Games: Elden Ring (FromSoftware, 2022), Shadow of the Colossus (Team Ico, 2005), The Legend of Zelda: Breath of the Wild / Tears of the Kingdom (Nintendo, 2017/2023), Journey (thatgamecompany, 2012): observaties uit speelervaring, geen formele bron.
