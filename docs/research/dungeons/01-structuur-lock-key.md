# Onderzoek 01 — Dungeonstructuur en lock-and-key (2026-12-09)

Status: onderzoeksinput voor de sparring, geen besluit. Labels: **[bron]** = uit een gevonden bron, **[kennis]** = algemene vakkennis uit het hoofd (niet in deze sessie geverifieerd), **[afleiding]** = eigen redenering voor dit project.

Beperking: de Boss Keys-video's zelf (YouTube) zijn niet bekeken; ik leun op samenvattingen/artikelen. De pagina's van Boris the Brave en Game Developer kon ik niet volledig laten ophalen (fetch leverde geen rapport), dus daarvan gebruik ik alleen wat de zoekresultaten zelf melden.

**Update 2026-12-09 (verificatie):** de Boris the Brave-artikelen "Lock and Key Dungeons", "Dungeon Generation in Unexplored" en "Graph Rewriting" en het Game Developer-artikel over Unexplored zijn alsnog volledig gelezen (uittreksel: `_raw/11-boris-lockkey-unexplored.md`). §1.1 en §1.2 zijn bijgewerkt; correcties staan als **Gecorrigeerd**.

## Samenvatting

1. Een dungeon is, abstract, een **graaf**: knopen = kamers/gebieden, takken = verbindingen, plus **sloten** (locks) en **sleutels** (keys). Mark Brown's Boss Keys tekent dit met ruiten voor sleutels en vierkanten voor sloten.
2. Sleutelsoorten verschillen in graafvorm: kleine sleutel = veel sleutels voor veel sloten, bosssleutel = één sleutel voor één slot, dungeon-item = één sleutel voor veel sloten.
3. Goede dungeons hebben een **kerngimmick** die wordt geïntroduceerd, gevarieerd en in de boss getoetst; de graaf dwingt de speler er herhaaldelijk doorheen.
4. **Cycli en shortcuts** (een lus terug naar de ingang) zijn wat een dungeon "een geheel" maakt; Dormans' cyclische generatie bouwt ze er bewust in.
5. Voor dit project past het **hub-patroon met 4 sleutelknopen** het best: de 4 zegelsokkels worden de 4 sleutelplekken verspreid in de dungeon; de arena is de eindboss-kamer achter het "bosssleutel"-slot (de 4 sokkels vol).
6. Per grens is het element van de muur het gimmick-materiaal (mist = zicht/verbergen, zand = beweging/dekking, as = hitte/blussen, gif→glitch = ruimte die niet klopt).
7. Multiplayer: toestand per **dungeon-instantie in de wereld** (gedeeld) of per speler? Aanbeveling: sloten staan permanent open voor wie ze opende (per-speler vlag) of gedeeld-na-opening, nooit "verbruikt" zodat een tweede speler vastzit. Zie "Multiplayer".
8. Maat: 10-25 min = ongeveer 8-14 kamers, 4 sleutelknopen, 1-2 shortcuts. Per grens groeiend.
9. Twee varianten per grens: een **hub/ster** (flexibele volgorde) en een **keten met lus** (strakker, meer verhaal).
10. Haalbaarheid: de graaf (knopen, sloten, sleutels) is data; de ruimtelijke uitwerking in Java met seed-RNG is goed te doen. Risico zit in soft-locks en bescherming van de tempel (alles is niet-breekbaar).

---

## 1. Bevindingen

### 1.1 De dungeon als graaf (Boss Keys)
- **[bron]** Brown's Boss Keys reduceert Zelda-dungeons tot een abstracte graaf; diamanten = sleutels, vierkanten = sloten; diagrammen tonen zowel fysieke verbindingen als sloten/sleutels, wat de backtracking zichtbaar maakt. (zoekresultaten naar Game Informer / Kotaku, zie bronnen; bevestigd door Boris, die Brown's iconen gebruikt en zijn diagrammen aanraadt om backtracking te zien [bron: https://www.boristhebrave.com/2021/02/27/lock-and-key-dungeons/])
- **[bron]** Link's Awakening-aflevering: kleine sleutels = veel sleutels voor veel sloten; Nightmare (boss) key = één sleutel voor één slot; een item = één sleutel voor veel sloten.
- **[bron: https://www.boristhebrave.com/2021/02/27/lock-and-key-dungeons/]** Boris the Brave, "Lock and Key Dungeons" (2021), gelezen 2026-12-09:
  - Een slot is *alles* wat voortgang tegenhoudt, een sleutel *alles* wat hem mogelijk maakt: items (Zelda), upgrades (metroidvania), wachtwoorden/kennis (Myst, of "heeft de speler de tutorial geleerd") en onzichtbare event flags.
  - **Hard vs soft:** een hard slot moet op de bedoelde manier; een soft slot moedigt aan maar is bewust te omzeilen (bv. een zware vijand die een vaardige speler kan ontwijken).
  - **Mission graph:** van plattegrond naar logische afhankelijkheden (pijl = "is vereist voor"). Laat zien waar de speler keuze heeft, welke paden optioneel zijn en welke encounters onmogelijk zijn. Veel Zelda-dungeons voelen complex maar zijn in vaste volgorde; een doolhof met alleen doodlopende gangen is logisch lineair.
  - Sloten en sleutels hoeven niet in paren (één double-jump, veel richels; één portaal dat vijf artefacten eist); generaliseerbaar naar "encounters" met afhankelijkheden.
  - Mission graphs laten de fysieke verbindingen weg; voor backtracking raadt hij Brown's Boss Keys-diagrammen aan.
- **[afleiding]** Voor ons: de vier zegelsokkels vormen het patroon "veel sleutels, één slot" (Boris' portaal met vijf artefacten); het muur-element (mist, zand, as, glitch) is een kandidaat voor een **soft lock** (te doorstaan, maar met de juiste sleutel makkelijker), de sokkels en de arena zijn **hard**.
- **[bron]** FLAIRS-paper: Zelda-dungeon als schaarse, ongerichte graaf met sloten en sleutels; de kortste wandeling door de graaf als kwaliteitsmaat. (https://journals.flvc.org/FLAIRS/article/download/135299/139628/259510)
- **[kennis]** Brown's vergelijking lineair vs. niet-lineair: Zelda 1 is een open verzameling kamers, ALttP/Ocarina zijn sterker gegate en hebben een duidelijke hoofdroute; Twilight Princess-dungeons zijn "simpel en elegant": een ingang, een sleutelitem in het midden, boss aan het eind. Wind Waker en Minish Cap hebben weinig, maar scherp ontworpen sloten. Details uit mijn geheugen, niet geverifieerd.
- **[kennis]** Ocarina of Time/Twilight Princess: **het dungeon-item** (bv. hookshot) wordt halverwege gevonden, opent veel sloten en wordt in de boss getoetst. BotW divine beasts: één gimmick (de kaart draaien, water omhoog/omlaag), verspreide terminals. TotK-tempels: gimmick-element (water, wind, vuur) als puzzelkern.

### 1.2 Mission versus space, cycli (Dormans, Unexplored)
- **[bron]** Dormans scheidt **missie** (doelen, graaf, opgebouwd met een graafgrammatica) van **ruimte** (de fysieke layout, daarna uit de missie gegenereerd). (Thomas Smith e.a., geciteerd in https://repositorio.ulisboa.pt/bitstream/10451/61522/1/TM_Diogo_Soares.pdf)
- **[bron]** Unexplored: **cyclische generatie**: de structuur is een lus met een route van start naar doel en een andere route terug; de takken van de lus zijn niet per se fysieke paden. De grammatica herschrijft de missiegraaf met ontwerpersregels (thema's, schatten toevoegen). (https://gamedeveloper.com/design/unexplored-s-secret-cyclic-dungeon-generation-, https://www.boristhebrave.com/2021/04/10/dungeon-generation-in-unexplored/) **Geverifieerd 2026-12-09** in beide artikelen; nuance (Boris): ingang en doel verdelen de lus in **twee bogen die allebei tussen ingang en doel lopen**; het gekozen *cycle type* bepaalt hoe ze gebruikt worden (twee alternatieve routes, heen via de ene en terug via de andere, enz.).
- **[bron: https://www.boristhebrave.com/2021/04/10/dungeon-generation-in-unexplored/]** Details uit Boris' analyse:
  - Per level: 5×5-grid van graafknopen → start, doel en een grote cirkel → één van **24 major cycle types** → **minor cycles** als korte omwegen (vaak met extra sleutels/obstakels) → doodlopende takken → abstracties invullen → grid ×2 en ×5 naar tiles. Het grid houdt de vormloze graafherschrijving in een haalbaar 2D-plan.
  - Voorbeelden van cycle types: **ThreeLeverHub** (doel achter drie willekeurig geplaatste sleutels, guardian bij de deur), **hub** (lus vrij, uitgang achter een uitdaging), **lake** (lus als oever van een meer). Eenrichtings-"valves" beperken backtracking.
  - **Abstract eerst:** non-terminals `Obstacle` en `Lock`/`Key` worden pas laat concreet gemaakt op basis van **thema** (bv. fire: lava, vuurvijanden, geen water) en **rol** van het deelgebied. Een key houdt een edge naar zijn lock, zodat ze consistent blijven als knopen verschuiven.
  - Die relaties blijven in de output: voor debug én voor de in-game hulp "Pray For Help", die bepaalt wat de speler blokkeert.
  - Schaal: twee generatoren met samen ~5000 handgeschreven find-replace-regels. Dormans: "it is so much more interesting to generate small levels".
- **[bron: https://www.gamedeveloper.com/design/unexplored-s-secret-cyclic-dungeon-generation-, Tommy Thompson 2021]** Lock-patroon op de lus: pad A → dichte deur, pad B → sleutel, terug via A; met nuances (B onbereikbaar vanaf de start, vallen op A die pas na de sleutel actief worden, B sluit achter je). **Cycles within cycles:** nieuwe knopen gaan *in* de bestaande lus; een gemiddeld level heeft maar "a couple of embedded cycles". Elk level is in beide richtingen oplosbaar. Sloten kunnen conditional of non-conditional zijn, permanent of tijdelijk, opnieuw te sluiten, eenrichting (instortende brug), en safe of unsafe (hoofdcycli altijd safe). Sleutels zijn herbruikbaar of verbruikt.
- **[bron]** Dormans' paper: "Mission Space: Elemental Morphology for Level Design" (IEEE-CIG 2010); volledige tekst niet gelezen. ~~Boris the Brave heeft ook een algemeen artikel "Lock and Key Dungeons" — inhoud niet gelezen.~~ Inmiddels gelezen, zie §1.1. Boris' "Graph Rewriting" noemt de Dormans & Bakkes-regels: lineair → vertakt, lock-and-key invoegen, **slot naar voren schuiven, sleutel naar achteren schuiven** [bron: https://www.boristhebrave.com/2021/04/02/graph-rewriting/].
- **[afleiding]** Uit de lock-eigenschappen volgt een multiplayerregel voor ons: op het hoofdpad alleen **safe** sloten met **niet-verbruikte** sleutels; eenrichting (instortende brug) alleen als er altijd een route terug is (vgl. §2.3). Een "Pray For Help"-achtige check (welk slot blokkeert deze speler?) is goedkoop als de graaf de lock-key-relaties bewaart.
- **[bron]** Hergebruik in onderzoek: graafgrammatica voor layout plus ander mechanisme voor kamerinhoud (Gutierrez & Schrum, https://arxiv.org/pdf/2001.05065v2).
- **[afleiding]** Missie-eerst werkt voor ons: de **graaf per grens** is handontworpen (of door een kleine grammatica gevarieerd), de seed bepaalt alleen de fysieke indeling en cosmetica. Dat houdt het horror/verhaal onder controle en is deterministisch.

### 1.3 Gimmick-structuur
- **[kennis]** Patroon uit de Zelda-literatuur: (1) *introductie* veilig, (2) *variatie/ontwikkeling* met toenemende eisen, (3) *twist* (gimmick keert om of combineert), (4) *toets in de boss*. Mark Brown gebruikt dit niet als formele term in elk video, maar het komt overeen met zijn Zelda-analyses en met de Nintendo "kishotenketsu"-lezing (niet door mij nagezocht).
- **[afleiding]** Voor ons: elke dungeon heeft één wereldmechaniek (mist, zand, as, glitch) die in de eerste kamer gratis te begrijpen is, daarna als slot dient, en in de arena als arena-mechaniek terugkeert.

### 1.4 Hub, shortcuts en lussen
- **[kennis]** Hub-patroon: een centrale kamer waaruit meerdere takken lopen die elk een sleutel/schakelaar leveren; bij terugkomst is de hub veranderd (open poort, ander licht). Voorbeelden: Water Temple (OoT, niveau-regulatie via hub), Forest Temple (OoT, twist in de hub). Shortcuts: eenrichtingsdeuren/bruggen die pas van de andere kant opengaan, zodat de speler na de boss of na een sleutel snel terug is.
- **[afleiding]** Voor herbevechten en voor teamleden die later aansluiten zijn shortcuts essentieel: de tocht ingang -> arena hoeft na de eerste keer niet opnieuw 20 minuten.

---

## 2. Toepassing op dit project

### 2.1 Tempel als dungeon: kernidee
De huidige tempel = voorhof + poort + arena. Voorstel (optie, geen besluit): de **arena is de laatste kamer**; ervoor ligt een dungeon met 4 "sokkelknopen". De 4 zegelsokkels worden **verspreid** over de dungeon (in elke tak één); elk wordt gevuld met één sleutelmateriaal (zielkristal, dauwkristal, oerijs, hemelglas), en pas bij vier gevulde sokkels opent de boss-deur ("de bosssleutel" = het ritueel). Het wekken gebeurt dan niet met een sokkel-ritueel in de arena, maar met een ritueel in de dungeon; de arena heeft eventueel 4 gesloten "echo-sokkels" die in het gevecht meedoen (besluit 4 blijft dan voor de sokkel-mechaniek geldig, zie open vragen).

Belangrijke aanpassing: de sleutelmaterialen komen uit de Nether en zijn al schaars; **het 4-sokkelslot hoeft dus niet nog een tweede sleutelcircuit in de dungeon** nodig te hebben. Dungeon-sloten moeten **binnen de dungeon** oplosbaar zijn (gimmick-sleutels: schakelaars, lichtbron, "zegelsteen"), anders moet de speler uit de dungeon terug.

Voorgestelde twee-lagen sleutelstructuur:
- **Laag A (extern, uit het ontwerp):** 4 materialen -> 4 sokkels -> bossdeur. Dit is de "bosssleutel"-structuur (vier-van-vier).
- **Laag B (intern, dungeon-gimmick):** schakelaars/mechanismen die de 4 takken van elkaar scheiden; geen dure materialen; terug te zetten of permanent.
- Een sokkel mag **pas gevuld worden als de speler zijn tak heeft bereikt**; zo is de sokkel zelf het "beloningsmoment" van de tak.

### 2.2 Dungeon-item in plaats van sleutel?
- **[afleiding]** Een dungeon-item per tempel (zoals de hookshot) staat haaks op besluit 8 ("geen eigen drops, geen uniek item"). Alternatief: **tijdelijk dungeon-effect** in de dungeon zelf (bv. een lantaarn in tempel 1 die mist doorziet, alleen binnen de tempel; wordt niet meegenomen). Dat is het "dungeon-item"-patroon zonder permanente drop. Voorstel voor sparring.

### 2.3 Multiplayer, soft-locks, herbespelen
- **Instantie:** Minecraft kent geen instanties; de dungeon is een statische wereldstructuur. Twee keuzes: (a) **wereld-toestand** (gedeeld: opent een speler een slot, dan is het open voor iedereen), (b) **per-speler-toestand** (attachment per speler, deuren zijn "illusie" per speler: blokken verdwijnen niet maar `collision` per speler is niet mogelijk in vanilla). **[afleiding]** (b) is niet haalbaar zonder client-trucjes; kies (a) en maak sloten **monostabiel gedeeld**: eenmaal open blijft open tot de tempel "reset" (alle spelers weg en arena rust).
- **Geen soft-locks:** (1) elke sleutel is bereikbaar vóór het slot dat hem vereist (graaf wordt gevalideerd bij generatie: BFS/DFS met sleutelverzameling, **[kennis]** standaardtechniek in lock-and-key-generatoren); (2) sleutels zijn geen verbruikbare items maar **toestanden** (schakelaar blijft aan); (3) een speler zonder materialen kan altijd terug naar de ingang (altijd een open weg, eventueel eenrichtingsshortcut); (4) de dungeon-reset gebeurt niet midden in andermans tocht (alleen als de tempel leeg is).
- **Herbespelen door anderen:** een tweede speler komt in een half- of volledig geopende dungeon. Opties: dungeon na winst volledig resetten (hele graaf terug op slot), of laten staan met alleen de arena gereset. **[afleiding]** Voorkeur: bij "iedereen weg" na het gevecht reset alleen de **sokkels en de bossdeur**; de dungeon-gimmicks blijven open (shortcut-werking, tijd besparen voor een helper). Bevestig bij sparring.
- **Meerdere spelers tegelijk:** grafen met parallelle takken laten 2-4 spelers in verschillende takken tegelijk werken (natuurlijke coöp, hub-patroon past). Eis: geen taak mag een andere speler **blokkeren** (bv. schakelaar die alleen blijft staan zolang iemand er op staat is OK voor coöp-puzzels, maar mag nooit het enige pad zijn).
- **Bescherming (besluit 15):** alles niet-breekbaar; mechanismen moeten door **server-side blok-updates van de mod zelf** gebeuren (eigen blokken met `BlockEntity`, geen vanilla-redstone), anders conflict met de bescherming.

### 2.4 Grootte en tempo
- **[afleiding]** 10-25 min speeltijd: ~1 min per kamer lopen/begrijpen + gimmick-momenten + 1-2 min per sokkeltak boss-voor-de-boss. Richtwaarden: grens 1: 8 kamers/~10 min; grens 2: 10/~13; grens 3: 12/~18; grens 4: 14/~22-25.
- **Mobs:** dit onderzoek zegt niets over mobs; voor de brief is het huidige "geen mobs" ter discussie. Niet beslist hier; wel handig: minibaas/"echo van de wachter" per sokkeltak in plaats van gewone monsters (vergelijkbaar met Zelda mini-bosses; **[kennis]**).

---

## 3. Per grens: gimmick en twee graafvarianten

Notatie: **K1..K4** = sokkelknopen (de vier sokkelplekken), **S** = slot, **s** = interne schakelaar/gimmick-sleutel, **H** = hub, **A** = arena, **->** pad, **=>** eenrichtingsshortcut, **#** = slot.

### Grens 1->2 — Sluierwachter, element: witte mist (zicht)
Gimmick: **mist verbergt wegen en gevaren; zielkristallicht en lantaarnlicht maken stukken vast/zichtbaar**. Eerste kamer leert: in mist ben je blind, bij een lichtpunt zie je. De boss (fase 2: wachter wordt mist, alleen in sokkellicht vast) toetst dat.

**Variant 1A — Ster (hub, flexibele volgorde), 9 kamers**
```
Ingang -> Hof(H) -> Westvleugel -> K1
                  -> Noordvleugel -> K2     (3 takken kunnen in elke volgorde)
                  -> Oostvleugel -> K3
Hub -> Kapel #S(ritueelslot: K1+K2+K3 gevuld) -> Crypte -> K4 -> A
Shortcut: Crypte => Ingang
```
- Elke tak: een lichtpuzzel (lantaarn dragen/plaatsen om een mistpad vast te maken). K4 pas na drie takken (de ster sluit zich).
- Voordeel: parallelle takken = coöp; nadeel: iets meer ruimte, minder verhaal.

**Variant 1B — Verzonken klooster als keten met lus, 8 kamers**
```
Ingang -> Poortgebouw -> Hof(H) -> Gang1 -> K1 -> Kloostergang
        -> Refectorium -> K2 -> Bibliotheek # (s: lantaarn-sleutel) -> K3
        -> Kruisgang -> K4 -> A
Lus: Kloostergang => Hof (terug aan de hub); Bibliotheek => Poortgebouw
```
- Lineairder, sterkere sfeer (verzonken klooster, gang na gang); mist wordt dichter naarmate je dieper komt.

### Grens 2->3 — Zonnewachter, element: zandstorm (beweging/dekking)
Gimmick: **zandstorm drukt je (wind) en verbergt zicht; zuilen/muren geven dekking; luiken en zandvloeren glijden mee**. Introductie: eerste kamer heeft een windstoot-gang; later kamers met op-/afrollende zandvloeren; boss (duinen stijgen, stormmuur kruipt) toetst dat.

**Variant 2A — Kloofwand met terrassen (hub verticaal), 11 kamers**
```
Ingang (kloofbodem) -> Terras1 -> Windgang -> K1
         -> Trap omhoog -> Hub(zonnezaal, H)
Hub -> Oost: zandsluis -> K2
Hub -> West: spiegelzaal -> K3
Hub -> Boven: Zonnetrap # (S: K2 + K3 gevuld) -> K4 -> A (op de bodem)
Shortcut: Zonnetrap => Ingang (lift/zandglijbaan)
```
- Verticale hub; takken ter linker en rechter wand; het slot is een zonnemechaniek.

**Variant 2B — Amfitheater-ringgang (cyclisch), 10 kamers**
```
Ingang -> Buitenring (gang rond de arena, 4 poorten die elk naar een tak leiden)
  Poort N -> Vleugel -> K1 (windpuzzel)
  Poort O -> Vleugel -> K2 (zandvloerpuzzel)
  Poort Z -> Vleugel -> K3
  Poort W -> Vleugel -> K4
Buitenring blijft doorlopend (cyclus), poort # pas open met s in de vleugel ervoor.
A pas bereikbaar als K1-K4 gevuld (centrale poort).
```
- Je ziet de arena al door de ringgang (gate-gevoel: "daar moet ik heen"); gelijktijdige coöp op 4 takken.

### Grens 3->4 — Asgezworene, element: aswolk met vonken (hitte/blussen)
Gimmick: **hitte en as: koud lava/brons wordt begaanbaar met water-sleutels; vonken steken dingen aan; waterbronnen blussen/verkoelen**. Introductie: eerste kamer heeft een smeulende vloer en een bron die afkoelt; de boss (water breekt in, stoom, glad) toetst water-als-sleutel.

**Variant 3A — Smederij-hub bij de kloof, 12 kamers**
```
Ingang (kloofrand) -> Smederij (H, centrale oven)
  Smederij -> Gietzaal -> K1 (koel lava met water, brug)
  Smederij -> Aswerf -> K2 (blus vonkzaal)
  Smederij -> Kanaalzaal -> K3 (leid water om)
  Kanaalzaal # (S: K1+K2+K3) -> Bronkamer -> K4 -> A
Shortcut: Bronkamer => Smederij (waterval-schacht)
```
- Water omleiden als gimmick-sleutel (blokkeerbaar kanaal), K4 aan de gebroken bron.

**Variant 3B — Dalende tempel langs de waterval (keten met lus), 11 kamers**
```
Kloofrand-ingang -> Voorhof -> Trap1 -> K1 -> Gangen -> K2
  -> Middenplatform (H, uitzicht op de gebroken bron)
  -> Trap2 -> K3 -> Trap3 (# s) -> K4 -> A
Lus: Trap3 => Voorhof (via waterval-lift)
```
- Verticale afdaling met de gebroken bron als doel, K1-K4 verspreid over niveaus; sterk verhaalgevoel.

### Grens 4->5 — Ontbonden Wachter, element: gifdamp -> glitch (ruimte klopt niet)
Gimmick: **de ruimte is onbetrouwbaar: delen verdwijnen/verschijnen, kamers verwijzen naar elkaar op de verkeerde plek (teleport-looping), platforms vallen in de void; hoe dieper, hoe meer glitch.** Introductie: eerste kamer toont een kleine "glitchvloer" (platform verdwijnt na 3 s, waarschuwing zichtbaar); in de arena toetst de boss dat (platen cirkelen, tussenplatforms breken, lage zwaartekracht).

**Variant 4A — Put-hub (verticaal, kettinggalerijen), 14 kamers**
```
Ingang (put-rand) -> Kettingbrug -> Hub(platform, H, aan kettingen)
  Hub -> Pad Gif -> K1 (gifdamp, filter-sleutel)
  Hub -> Pad Rooster -> K2 (verdwijnende platforms)
  Hub -> Pad Echo -> K3 (spiegelruimte)
  Hub -> Pad Void # (S: K1+K2+K3 gevuld) -> K4 -> A
Shortcut: K4 => Ingang (ketting-lift)
```
- Vier "gifniveaus" per tak, glitch groeit naarmate sokkels vullen: de put verandert (korte feedback).

**Variant 4B — Glitch-loop (cyclisch, wereld "klopt niet"), 12 kamers**
```
Ingang -> Kamer A (normaal) -> Kamer B (lijkt hetzelfde, subtiel anders: de deur terug leidt elders heen)
  -> Kamer C -> ...
Lus: 3 kamers die ten opzichte van elkaar niet kloppen (portalachtig, server-side verplaatsing)
K1-K4 liggen in "verkeerde" varianten van dezelfde kamer; juiste route = gimmick (kijk naar de verandering).
```
- Meest thematisch maar duur: vereist **server-side teleports binnen de dungeon** (vergelijkbaar met de voorlopige "uitworp naar het voorhof") en risico op desoriëntatie bij multiplayer (iedere speler moet hetzelfde zien). Alleen als (a) de teleport nauwkeurig en soft-lock-vrij is.

---

## 4. Risico's en haalbaarheid in MC 1.21.1

- **Deterministische generatie:** graaf = data (hand of grammatica), layout = seed-RNG; **[afleiding]** valideer de graaf bij generatie met een solver (BFS met sleutelverzameling) en schrijf een test (unit-test voor alle seeds van een steekproef).
- **Chunk-grenzen:** een dungeon van ~14 kamers kan > 100 blokken beslaan; de structure-engine plaatst per chunk; dit onderzoek heeft niet nagekeken hoe `temple/` dat afhandelt. Open vraag aan het team.
- **Bescherming vs. mechanismen:** alle mechanismen als eigen blokken/BlockEntities met server-state, niet via vanilla-redstone of zuigers.
- **Toestandsopslag:** per tempel een `SavedData`-record (sleutels/schakelaars/sokkels); per speler alleen "zegel gebroken" (attachment).
- **Chunk-unloading:** een open tak mag niet "vergeten" worden als chunks uitladen; toestand uit SavedData herbouwen bij laden.
- **Prestaties:** dynamische mechanismen (verdwijnende platforms, zand) beperken tot actieve spelersafstand.
- **Eerste ervaring:** de speler moet het slotprincipe snel snappen; sokkelknopen moeten van verre herkenbaar zijn (licht, rook).

## 5. Open vragen voor de sparring

1. **Sokkels in de dungeon of in de arena?** Verspreide sokkels veranderen besluit 4 (ritueel in de arena) en besluit 6 (arena sluit bij ontwaken). Wat blijft van het "wekken"? (Voorstel: wekken door de vierde sokkel, de arena gaat dan open voor de speler.)
2. **Dungeon-item of tijdelijk dungeon-effect** versus besluit 8 (geen unieke items)?
3. **Mobs in de dungeon?** (Brief zegt: "geen vallen of mobs" staat ter discussie.) Minibaas/echo's per sokkeltak?
4. **Resetgedrag:** bij herbevechten alles terug op slot, of alleen sokkels en arena?
5. **Gedeelde wereld-toestand versus dwingende volgorde** (hub: vrij, keten: vast). Welke variant per grens (A of B)?
6. **Welke varianten zijn technisch haalbaar** (4B vraagt server-side ruimte-trucs).
7. **Tijdsbudget:** is 25 minuten per tempel (grens 4) acceptabel, of moet alles onder ~15 min?
8. **Ringgrens-poort:** is de "echte poort" een eigen bouwwerk (de dungeon is de tocht) of valt de muur gewoon weg? (hangt samen met onderzoek van collega's.)

## Bronnen

- Lock and Key Dungeons (Boris the Brave, 2021): https://www.boristhebrave.com/2021/02/27/lock-and-key-dungeons (gelezen 2026-12-09)
- Dungeon Generation in Unexplored (Boris the Brave, 2021): https://www.boristhebrave.com/2021/04/10/dungeon-generation-in-unexplored/ (gelezen 2026-12-09)
- Graph Rewriting for Procedural Level Generation (Boris the Brave, 2021): https://www.boristhebrave.com/2021/04/02/graph-rewriting/ (gelezen 2026-12-09)
- Unexplored's secret cyclic dungeon generation (Tommy Thompson, Game Developer, 2021): https://gamedeveloper.com/design/unexplored-s-secret-cyclic-dungeon-generation- (gelezen 2026-12-09)
- Zelda-dungeongrafen, FLAIRS: https://journals.flvc.org/FLAIRS/article/download/135299/139628/259510
- Zelda Boss Keys-samenvattingen: https://kotaku.com/a-look-at-how-zelda-dungeons-are-designed-1787085981 ; https://www.gameinformer.com/b/news/archive/2016/09/27/video-analyzes-the-dungeon-design-of-the-zelda-oracle-games.aspx ; https://gameinformer.com/b/news/archive/2017/01/21/latest-boss-keys-video-dives-into-the-intricate-simplicity-of-twilight-princess-39-dungeons.aspx
- Ondertitels Boss Keys Link's Awakening (key-typen): https://amara.org/subtitles/sA8tGCZJvrxP/en-gb/1/download/The%20Legend%20of%20Zelda%20Links%20Awakenings%20dungeon%20design%20%20Boss%20Keys.en-gb.txt
- Mission/space-techniek (thesis Diogo Soares): https://repositorio.ulisboa.pt/bitstream/10451/61522/1/TM_Diogo_Soares.pdf
- Graafgrammatica + GAN-kamers: https://arxiv.org/pdf/2001.05065v2
- Dormans, "Mission Space: Elemental Morphology for Level Design" (IEEE-CIG 2010; niet gelezen)
