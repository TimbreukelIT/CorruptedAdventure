# Research 03 — Procedurele dungeongeneratie als fundament voor de dungeon-engine (2026-12-09)

Onderzoeksnotitie voor de sparring; geen besluiten. Context: `00-brief.md`. Bronlabels: **[B]** = uit een gevonden bron, **[K]** = eigen kennis/afleiding (niet in deze sessie geverifieerd, controleer voor je erop bouwt).
Let op: de zoekresultaten gaven soms alleen titels/fragmenten; waar een artikel niet volledig gelezen is, staat dat erbij.

## 1. Samenvatting

1. Voor **vier unieke tempels** is geen oneindige variatie nodig. De sterkste aanpak is **hybride**: per grens een *handontworpen missiegraaf* (vaste dramaturgie: poort, voorhof, sleutelkamers, cycli, bossarena) plus een *procedurele ruimtelijke embedding* die zich aan het terrein van de seed-plek aanpast, plus een *detail-grammar* voor decor/verval.
2. **Dormans' cyclic generation / Unexplored** [B] is het beste referentiemodel voor "dungeon die als dungeon aanvoelt": cycli (lussen, shortcuts, terugkeer langs een andere route) geven een betekenisvolle spanningsboog. Voor ons vooral als *vocabulaire* voor de handgemaakte graaf, niet als willekeurige generator.
3. **Mission/space-scheiding** (Dormans & Bakkes) [B]: eerst een missiegraaf (taken, sloten, sleutels), daarna een ruimtegraaf/layout die de missie moet dragen. Past 1-op-1 op "vaste graaf per grens + layout die zich aanpast".
4. **Lock-and-key** [B/K]: sleutels moeten bereikbaar zijn vóór hun slot. Bij een vaste graaf is dit statisch te bewijzen; bij procedurele layout valideer je het met een flood-fill/reachability-check.
5. **WFC/model synthesis** [B] is krachtig voor *lokale* detailvulling (muren, verval, puin, decor) maar slecht voor globale structuur en kent contradicties/backtracking-problemen, zeker in 3D. Gebruik het hooguit voor kleine, begrensde gebieden (chunked, Merrell-stijl) of laat het weg en gebruik een eenvoudige grammar.
6. **Rooms-and-corridors/BSP** geeft herkenbaar generieke "dungeon-soep"; voor Elden-Ring-kwaliteit raadt dit onderzoek het af als hoofdstructuur. Wel nuttig als hulpmiddel (ruimteverdeling binnen één zone).
7. **Minecraft jigsaw** is in feite een boom-/graafgenerator met template-stukken [K]; het kan, maar eist NBT/template-pools — in strijd met het besluit "geen NBT". Het *principe* (connectors, depth, collision-check) is wel overneembaar in eigen Java.
8. **Authored feel** komt uit: unieke set pieces, ruimtelijke rijkdom (hoogteverschil, zichtlijnen, "onthullingen", shortcuts), materiaal-/verval-verhaal en een vaste ontwerper-graaf — niet uit veel variatie. Spelunky/Dead Cells/Gungeon hebben variatie nodig; wij niet [K].
9. **Aanbevolen pijplijn**: plek → (vaste) graaf → embedding in terrein → ruimtes/gangen → detail-grammar → verval/blend → validatie, met generate-and-test + seed-retry waar de embedding faalt.
10. Grootste risico's: embedding in extreem terrein (kloof, waterval, put), chunk-grenzen bij generatie, en het testbaar/debugbaar houden zonder NBT-tools (een "preview/dump"-modus is vrijwel verplicht).

## 2. Bevindingen met bronnen

### 2.1 Cyclic dungeon generation (Dormans, Unexplored)
- **[B]** Standaardgeneratoren produceren één pad start→doel; Dormans' *cyclic generation* voegt cycli toe (een tweede route terug naar het begin) en geeft levels daarmee een betekenisvolle voortgangsboog en pacing. Boris the Brave's analyse "Dungeon Generation in Unexplored" behandelt de floorplan-generator, graph rewriting en lock-and-key-concepten die eraan voorafgaan.
  - https://www.boristhebrave.com/2021/04/10/dungeon-generation-in-unexplored/
  - https://gamedeveloper.com/design/unexplored-s-secret-cyclic-dungeon-generation-
  - https://www.boristhebrave.com/2021/04/02/graph-rewriting/ (Graph Rewriting for Procedural Level Generation)
  - https://www.gamedeveloper.com/game-platforms/the-theory-of-the-place-a-level-design-philosophy-for-unexplored-2 (ontwerpfilosofie Unexplored 2; niet gelezen, alleen titel)
  - De eerste drie zijn op 2026-12-09 volledig gelezen. Boris' "Graph Rewriting" noemt de Dormans & Bakkes-regels: lineair → vertakt, lock-and-key invoegen, **slot naar voren schuiven, sleutel naar achteren schuiven**; Dungeon Architect: complexe patronen maar **geen lussen**; Gungeon: vervanging meestal op één kamer.
- **[K]** Typische cycli: *lock-and-key loop* (je ziet het slot vroeg, vindt de sleutel via een omweg), *shortcut loop* (na de boss/laatste kamer open je een route terug naar de ingang), *hidden-route loop*, *gate-with-two-paths*. Cycli worden in Unexplored als grammatica-regels op een graaf toegepast ("vervang een enkele verbinding door een cyclus met een slot").
  - **Verificatie 2026-12-09 [B: https://www.boristhebrave.com/2021/04/10/dungeon-generation-in-unexplored/, https://www.gamedeveloper.com/design/unexplored-s-secret-cyclic-dungeon-generation-]:** de *bedoeling* klopt, de details niet helemaal. **Gecorrigeerd:** (1) de hoofdlus komt niet uit het vervangen van één verbinding: op een 5×5-grid van graafknopen tekent de generator start, doel en een grote cirkel; ingang en doel verdelen die in **twee bogen die allebei tussen ingang en doel lopen**, en een van **24 major cycle types** bepaalt hoe ze gebruikt worden. (2) Pas dáárna komen **minor cycles** (korte omwegen met extra sleutels/obstakels) en "cycles within cycles": nieuwe knopen worden *in* de bestaande lus gezet, en een tweede lock-and-key-cyclus kan in één pad worden geïnjecteerd; dat deel lijkt wel op de geciteerde regel. (3) De vier cyclusnamen hierboven zijn mijn eigen labels, geen Unexplored-namen. Wel genoemd: het locked-door pattern (A → deur, B → sleutel, terug via A), twee alternatieve routes, kort/lang, risico/beloning, eenrichtings-"valves", **ThreeLeverHub**, **hub** en **lake**.
  - **[B]** Verder geverifieerd: ~5000 find-replace-regels in PhantomGrammar/Ludoscope; abstracte non-terminals (`Obstacle`, `Lock`/`Key`) die pas laat via **thema** en **rol** concreet worden; de key houdt een edge naar zijn lock; die relaties gaan mee in de output ("Pray For Help" bepaalt wat de speler blokkeert); elk level in beide richtingen oplosbaar; gemiddeld maar "a couple of embedded cycles". Uittreksel: `_raw/11-boris-lockkey-unexplored.md`.
- **[K]** Waarom het werkt: de speler leert de ruimte, komt later terug langs een nieuwe hoek ("ah, dát was die deur") — exact de Souls/Elden-Ring-ervaring (Stormveil, Dark Souls' Firelink-lussen).

### 2.2 Graph grammars, mission/space (Dormans & Bakkes)
- **[B]** Dormans & Bakkes, "Generating Missions and Spaces for Adaptable Play Experiences" (IEEE TCIAIG 2011): missie en ruimte zijn aparte structuren, in twee stappen gegenereerd; missie = gerichte graaf van taken waarbij voltooien van de ene de volgende ontgrendelt; ruimte = ruimtelijke structuur, erna gebouwd om de missie te dragen. Elke structuur gebruikt de grammatica-soort die erbij past.
  - https://www.pcgworkshop.com/archive/dormans2011design.pdf
  - https://pcgworkshop.com/archive/dormans2010adventures.pdf (voorloper "Adventures in Level Design")
  - https://research-portal.uu.nl/en/publications/generating-missions-and-spaces-for-adaptable-play-experiences/
- **[B]** Vervolgwerk breidt de missiegrammatica uit met gameplayregels voor key-and-lock-completeerbaarheid: https://ceur-ws.org/Vol-4090/short5.pdf. Een masterscriptie vindt dat meerdere kleine, gerichte grammatica's beter werken dan één grote: https://repositorio.ulisboa.pt/bitstream/10451/61522/1/TM_Diogo_Soares.pdf.
- **[B]** Zoekresultaten bevestigden *niet* hoe shape grammars precies in het paper worden ingezet (Dormans gebruikt ze, volgens mijn herinnering **[K]**, voor de ruimtelijke stap). Controleer in het paper.
- **[K]** Voor ons: de *missiegraaf* schrijft de ontwerper (hand), de *ruimtegraaf* is de afgeleide die we aan het terrein passen. Grammatica-regels hoeven we alleen te gebruiken voor het variëren van sub-structuren (bv. een zijvleugel wel/niet met lus) — niet om de hele tempel te genereren.

### 2.3 Template-plaatsing langs een graaf (Spelunky, Gungeon, Dead Cells)
- **Spelunky [B/K]:** 4x4-grid, eerst een *solution path* (ingang→uitgang), daarna kamers uit handgemaakte templates met kansplekken; "half gegenereerd, half ontworpen". Bronnen: Darius Kazemi's "Spelunky Generator Lessons" (https://tinysubversions.com/spelunkyGen), Kotaku https://kotaku.com/see-how-spelunky-levels-are-made-1479192650. Derek Yu's eigen beschrijving werd niet gevonden.
- **Enter the Gungeon [B]:** meerdere level-graphen per stage, regel-vervanging (graph replacement) voor variatie; deuren sluiten/vergrendelen bij gevechtskamers; sommige gangen alleen van de andere kant te openen. Boris: https://www.boristhebrave.com/2019/07/28/dungeon-generation-in-enter-the-gungeon (alleen de intro in de zoekresultaten gelezen); Edgar-docs: https://ondrejnepozitek.github.io/Edgar-Unity/docs/examples/enter-the-gungeon.
- **Dead Cells [B]:** "hybride aanpak": vaste elementen kaderen de generatie; een *concept graph* stuurt lengte, aantal speciale tiles, hoe labyrintisch, afstand ingang→dichtstbijzijnde uitgang. Bénard (Gamasutra-herpublicatie): https://www.gamedeveloper.com/design/building-the-level-design-of-a-procedurally-generated-metroidvania-a-hybrid-approach- en https://deepnight.net/tutorial/the-level-design-of-dead-cells-a-hybrid-approach/.
- **[K] Les voor ons:** al deze games hebben variatie per run nodig en lossen dat op met veel handgemaakte kamers. Wij hebben *één* run per seed, dus draaien we het om: weinig vaste kamers, elk uniek en met naam, maar **geometrie die zich per seed aanpast** (maat, hoogte, oriëntatie, hellingen, puin).
- Dungeon-PCG overzicht: https://www.pcgbook.com/chapter03.pdf (PCG book hoofdstuk 3, "Constructive generation methods for dungeons"; niet volledig gelezen) en https://antoniosliapis.com/articles/pcgbook_dungeons.php.

### 2.4 BSP en rooms-and-corridors
- **[K]** BSP: recursief de bounding box splitsen, in elk blad een kamer, daarna gangen langs de boom. Snel, deterministisch, eenvoudig. Nadeel: platte 2D-lay-out, geen cycli tenzij toegevoegd, herkenbaar generiek "roguelike-gevoel", geen verticale ruimtelijkheid.
- **[K]** Nuttig als *sub-tool*: binnen één zone (bv. het binnenste van een kloosterblok) kamers verdelen. Niet als hoofdstructuur.

### 2.5 WFC / model synthesis
- **[B]** Boris: model synthesis richt zich op chunky 3D-tiles; WFC meer op pixel-/textuursynthese; "elke constraint-solver kan via willekeur een generator worden"; grootste probleem = **contradicties**. Merrell's model synthesis werkt *in blokken* ("modifying in blocks"), wat de faalkans in grote 3D-problemen sterk verlaagt. https://www.boristhebrave.com/2021/10/26/model-synthesis-and-modifying-in-blocks/ en https://www.boristhebrave.com/2021/10/31/constraint-based-tile-generators/
- **[B]** Boris' bibliotheek DeBroglie biedt o.a. backtracking en *path constraints* (alleen verbonden paden); tips-and-tricks-post bevat een sectie "dungeon generation with pathing": https://boristhebrave.com/2020/02/08/wave-function-collapse-tips-and-tricks (alleen titel/fragment gezien). Uitleg constraint solving: https://boristhebrave.com/2020/04/13/wave-function-collapse-explained. Origineel: https://raw.githubusercontent.com/mxgmn/WaveFunctionCollapse/master/README.md. Overzicht: https://en.wikipedia.org/wiki/Model_synthesis.
- **[K]** Voor ons problematisch: een 3D-tileset moet met de hand ontworpen worden (de brief verbiedt NBT/handbouw, maar tiles in Java definiëren is wél mogelijk); output is lokaal plausibel maar globaal "betekenisloos" (geen dramaturgie); debuggen is moeilijk; deterministisch per seed kan (vaste volgorde + seeded RNG), maar contradictie-retries moeten ook deterministisch zijn.
- **[K]** Waar het wél past: *verval/puin/mos/muurtextuurvariatie* in een begrensd volume, of "wat staat er in dit puinveld", met een kleine tileset en harde rand-constraints. Een eenvoudigere, voorspelbaardere variant: **noise + regels** (zie 4.5).

### 2.6 Generate-and-test, evaluator
- **[K]** Standaardpatroon: genereer kandidaat (seed-afgeleide sub-seed n), evalueer met een score/hard-eisen, accepteer de eerste die slaagt (of de beste van N). Deterministisch zolang N en de sub-seed-volgorde vast zijn. Hard-eisen: bereikbaarheid, sleutel-voor-slot, geen overlap, in-terrein, minimale vrije hoogte. Zachte score: pad-lengte, aantal cycli, hoogte-variatie, hoeveel terrein-doorsnijding.
- **[K]** Voor ons: per grens zijn er maar weinig sub-seeds nodig (bv. 8–32); gooi bij falen de *locatie* weg of pas de embedding aan (schaal, rotatie, hoogte-offset), in vaste volgorde.

### 2.7 Lock-and-key en solvability
- **[B: https://www.boristhebrave.com/2021/02/27/lock-and-key-dungeons/]** Boris' "Lock and Key Dungeons" is op 2026-12-09 gelezen. Kern: slot/sleutel = alles wat voortgang blokkeert of mogelijk maakt (items, upgrades, kennis, event flags); hard vs soft; de **mission graph** (pijl = "vereist voor") maakt keuze, optionele paden en onmogelijke encounters zichtbaar en scheidt het plan van de fysieke layout. Hij geeft geen solvability-algoritme; het kernalgoritme hieronder blijft [K]. Uit het Game Developer-artikel over Unexplored [B]: hoofdcycli gebruiken alleen **safe** sloten (altijd oplosbaar); unsafe sloten alleen buiten het hoofdpad. Sleutels kunnen herbruikbaar of verbruikt zijn. Oorspronkelijk: Boris' artikel was gerefereerd, maar niet opgehaald. Academisch: lock-and-key-correctheid via constraint solving (core.ac.uk/download/161919052.pdf; niet gelezen); Zelda-graaf-grammatica: https://arxiv.org/pdf/2001.05065v2. Dungeon Architect (commercieel) heeft key/lock-implementatie: https://raw.githubusercontent.com/coderespawn/docs.dungeonarchitect.dev/main/unity/sgf-setup-key-locks.html.
- **[K]** Kernalgoritme: loop de graaf af in "mission order"; houd de verzameling vergaarde sleutels bij; een slot-kant is pas doorloopbaar als de sleutel vergaard is; flood-fill vanuit de ingang met huidige sleutels, herhaal tot geen nieuwe sleutels, en eis dat de bossarena + uitgang bereikt wordt. Bij een vaste graaf bewijs je dit eenmalig op papier; in code een unit-test.
- **[K]** Speciaal voor ons: sleutels zijn al buiten het gebouw (zegelsokkels, Nether-materialen) — de *interne* sloten kunnen simpeler: poortmechanismen, levers, kapotte bruggen, boss-mini-fases.

### 2.8 Minecraft jigsaw als graaf-generator
- Zoekopdracht leverde hierover **geen bronnen** op; onderstaande is **[K]**, verifieer in de 1.21.1-bronnen (`JigsawPlacement`, `StructureTemplatePool`, `SinglePoolElement`, `JigsawStructure`).
- Jigsaw: start-pool → een template met "jigsaw connectors" (naam, doelpool, joint-type, richting); recursief aanknopen tot `max_depth`; elke geplaatste piece moet in de toegestane bounding box passen en niet met eerdere pieces overlappen (voxel-shape-check). Dat is een **boom-/random-walk-graaf met collision-check**, zonder cycli of sloten/sleutels, en met beperkte ruimtelijke reasoning.
- Terrein-aanpassing: `terrain_adaptation` (beard_thin/beard_box) en `project_start_to_heightmap` voor oppervlakte-structuren; ondergronds kan een jigsaw-structure op vaste hoogte of random Y.
- Relevantie voor ons: (a) jigsaw wil NBT-templates (conflict met besluit); (b) de **concepten** (typed connectors, geplaatste-pieces-lijst, overlap-check via bounding boxes, depth-limiet) zijn precies wat een eigen Java-graaf-embedder ook nodig heeft. Eigen `Piece`-klassen kunnen wel `StructurePiece` extenden en zo via `StructureType` + `StructurePlacement` in het vanilla structure-systeem hangen (chunk-gebaseerd plaatsen, `StructureStart`, bounding boxes, structure-references voor vindbaarheid met `/locate` en kompas).

## 3. Speelbaarheid en solvability controleren

**[K]** voorstel, gelaagd (goedkoop → duur):
1. **Structurele checks op de graaf** (tijdens ontwerp/unit-test): elke kamer bereikbaar; elk slot heeft sleutel in eerder-bereikbare deel; geen dead-end met verplichte sleutel; ten minste N cycli.
2. **Geometrische checks op de embedding** (runtime, na layout): geen overlap tussen ruimtes; elke verbinding heeft vrije doorgang (bv. 2x3 blokken) en een traverseerbaar vloerprofiel (stapjes ≤ 1 blok of trap/helling; geen val >3 tenzij bedoeld).
3. **Voxel-flood-fill na het bouwen** (op een kopie van het canvas voordat het naar de wereld gaat): loop met een speler-bounding-box (hoogte 2, step-up 1) van ingang naar arena; houd rekening met sleutels/poorten als open na hun trigger. Dit vangt zowel layoutfouten als blend-fouten (puin dat een gang dichtgooit).
4. **Debug-/preview-modus**: command (alleen dev) dat de tempel rond een gegeven positie/seed bouwt in een lege testwereld en een rapport geeft (aantal kamers, pad-lengte, flood-fill-resultaat, bounding box). Zonder NBT is dit je belangrijkste ontwikkeltool.
5. **Seed-sweep test**: batch van bv. 1000 seeds × 4 grenzen op een gegenereerd heightmap (zonder volledige wereld) → faalstatistiek van de embedding. Pas dit toe vóór de gebruiker speelt.
6. **Anti-softlock in runtime**: arena-uitgang na de boss altijd open; teleport/terugkeer-shortcut; geen onomkeerbare dichte deuren zonder terugweg (niet "je valt in een put zonder uitweg").

## 4. Authored feel behouden (Elden Ring-kwaliteit)

**[K]** (design-observaties; Elden Ring/Souls zijn geen bron uit deze sessie):
1. **Eén vaste ontwerper-graaf per grens** met naam en betekenis per kamer (poort, voorhof, offerzaal, sleutelkamer, schacht, bruggen, arena). Geen kamer-pool.
2. **Set pieces**: 3–5 per tempel, met handgetekende compositie (centrale trap, kolossen, ruïne-onthulling, uitzicht) — in Java als parametrische generator-functie (bv. `amphitheater(centre, radius, tiers, style)`), niet als blok-voor-blok.
3. **Variatie binnen unieke ruimtes**: seeded parameters (aantal pilaren, ingestorte stukken, diagonale scheuren, schuine vloer) zodat het geen kopieerbare stempel is, maar de dramaturgie vast blijft.
4. **Zichtlijnen en onthulling**: compositie-regels in de graaf: kamer A heeft een raam/gat naar kamer C (voorbeschouwing van de arena), de poort is vanaf de voorhof zichtbaar maar dicht, shortcuts openen terug naar het begin.
5. **Verticaliteit**: gebruik terrein-hoogteverschil actief: ingang laag, arena op het hoogste/diepste punt; layout krijgt een "hoogtedoel" per kamer.
6. **Detail-grammar** (low-tech): per oppervlak een regelset: muur → baksteen-variatie (zelfde palet, vaste ratio's), barsten (seeded noise-drempel), mos/as/zand-accumulatie bij hoeken en laaggelegen vloeren, puinkegels onder ingestorte plafonds, "dun/dik" muurprofiel (pilasters, kroonlijsten). Gebruik 2–3 noise-lagen + *rand-/hoek-bewuste* regels (ambient-occlusion-achtig): detail concentreert zich langs randen, niet uniform. Dit levert veel van het "oude steen"-gevoel zonder WFC.
7. **Kleine verhalende details** (als markeringen voor de latere lore-fase, niet nu bouwen): wandreliëfs, omgevallen standbeelden, een lantaarnpad van de wachter. In de pijplijn als "dressing slots" met positie + type.
8. **Vermijd herhaling**: geen identieke cellen/gangen > 2×; gangen krijgen uniek profiel via seeded parameters (breedte, kromming, verval).

## 5. Toepassing op dit project

### 5.1 Aanbevolen combinatie
**Vaste missiegraaf per grens (handontworpen, in Java als data) + parametrische ruimte-embedder (procedureel, terrein-bewust) + detail-grammar + validator.** Dus niet: pure WFC, niet: pure BSP, niet: jigsaw/NBT.

Waarom (afgeleid):
- 4 tempels × unieke ontwerpen → geen kans-/variatieprobleem, wel een *aanpassingsprobleem* (terrein).
- Dormans/Unexplored geeft het cyclus-vocabulaire; Dead Cells' "concept graph" is conceptueel dichtbij (graaf stuurt geometrie).
- Java-only-eis past bij parametrische generators beter dan bij tileset-synthese.

### 5.2 Per grens (schets, geen ontwerp)
- **1→2 Sluierklooster** (verzonken in droge geul): graaf = voorhof-poort → kloostergang met lus (kruisgang rond binnenplaats) → sleutelcel/lantaarnkamer → neerdalende trap → arena. Cyclus: kruisgang. Embedding: volgt de geul-as; terrein-adaptatie via cut-and-fill langs de geul.
- **2→3 Amfitheater** (kloof, kolossen): graaf = kloofrand-ingang → kolossen-gang (kolossen als wanden/bruggen) → ondergrondse arena-rondgang → arena in het centrum. Cyclus: buitenste rondgang ↔ binnenste trappen. Embedding: radiaal rond een centrum dat op een kloofwand ligt; vereist een kloof-detector in de plekkeuze.
- **3→4 Tempel van de Gebroken Bron** (waterval-kloofrand): graaf = brug/ingang → bronhal (lege bronkruik als centrum) → neerwaartse gang langs de waterval → arena. Cyclus: gang achter de waterval ↔ bovenpad. Embedding: loodrecht op de kloofrand; waterval-blok-lijn als externe constraint.
- **4→5 Geketende Put** (platforms aan kettingen tot de void): graaf = rand → ketting-platformen als *verticale* graaf (diepte = progressie) → arena op de diepste platform-ring. Cyclus: lift/ketting-terugweg als shortcut. Embedding: verticaal; grootste risico qua speelbaarheid (val-dood, void). Bijzonder: de graaf is hier 3D-gelaagd; het ruimtelijk model moet kolom-gebaseerd zijn.
- **Algemeen**: de poort (grensmuur-doorgang) hoort in de graaf als eindknoop *na* de arena (het ritueel/de boss maakt de muur doorloopbaar); zie ook de andere onderzoeksnotities voor het poort-ontwerp.

### 5.3 Engine-pijplijn (schets)
| # | Fase | Techniek | Risico's |
|---|---|---|---|
| 1 | **Plek kiezen** | Bestaand seed-plek-systeem; scoor kandidaten (heightmap-sample op raster: helling, kloof/waterbreedte, water, afstand tot grens) via deterministische kandidatenlijst `hash(seed, grens, i)`; kies de eerste die de hard-eisen haalt. Sampling met `ChunkGenerator.getBaseHeight`/noise-sampler, niet met geladen chunks. | Plek verschilt tussen `/locate`, kompas en generatie → één bron van waarheid (SavedData of puur-functie van seed). Terrein-sampling duur; cachen. |
| 2 | **Graaf** | Vaste missiegraaf (data in Java: knopen met type, afmeting, hoogtedoel, verbindingen met type: gang/trap/brug/poort/slot). Optioneel enkele grammatica-regels voor zijtakken. | Te veel handwerk → houd knopen grof (8–20 per tempel). |
| 3 | **Embedding in terrein** | Constraint-/relaxatie-plaatsing: plaats knopen op 3D-posities volgens richtingen/hoogtedoelen (force-directed of voorgeprogrammeerde "ankers" + offsets), toets met heightmap (binnen bovengrens/ondergrond, geen water), overlap-check met bounding boxes (zoals jigsaw). Bij falen: volgende kandidaat-plek/rotatie/schaal. | Dit is het moeilijkste deel. Kloof/waterval/put-terrein is extreem; voorzie hand-ankers per grens (bv. "arena = laagste punt in zoekstraal") en een fallback. |
| 4 | **Kamers en gangen** | Per knoop een parametrische generator → schrijft naar een `Canvas` (het bestaande `temple/`-concept); gangen via 3D-pad-routing (A*/Dijkstra met voorkeur voor rechte stukken + trappen/hellingen, vermijdt andere kamers). | Gangen die ruimtes doorsnijden; aansluiting op hoogteverschil; deterministische pad-tiebreaks. |
| 5 | **Detail/decor** | Detail-grammar (§4.6), dressing slots, lichtplaatsing (mobspawn-bescherming: licht + geen natuurlijke spawn), set-piece decor, blokmateriaal-palet per grens. | Blokstate-aantal/performance; uniformiteit; licht-updates bij bouwen. |
| 6 | **Verval/blend** | Bestaande blend-helper: cut/fill tot oppervlak, puin op hellingen, begroeiing/zand/as/mos per ring, ingestorte delen (seeded gaten, maar nooit op het kritieke pad), terrein-lagen langs de buitenwand. | Verval mag de graaf niet breken → eerst verval, dan validatie (of verval met "kritiek-pad"-masker). |
| 7 | **Validatie** | §3: geometrie-checks + flood-fill op het canvas; bij falen: ander sub-seed of fallback-schaal; in dev: rapport. | Rekentijd; 3D-flood-fill op ~100×100×100 is goedkoop (≈10^6 cellen). |
| 8 | **Wegschrijven** | Canvas → wereld in chunk-delen (zie §6), `StructureStart`/pieces met bounding boxes, bescherming, arena-restore-snapshot. | Chunk-grenzen, ladende chunks, spiegeling/rotatie. |

### 5.4 Architectuurkeuzes die uit het onderzoek volgen
- **Bouw eenmalig of per chunk?** **[K]** Twee varianten: (A) plan+canvas volledig berekenen bij structure-start (eerste chunk dat de structure raakt) en dan per chunk alleen het stuk uit het canvas schrijven (`postProcess` van de pieces); (B) alles bij eerste spelerbezoek. A past bij vanilla structure-systeem, is deterministisch per seed en multiplayer-veilig; vereist dat het plan (`graaf+embedding+canvas`) puur functie van `(seed, grens)` is en bij elke chunk opnieuw of uit een cache beschikbaar is. Cache-sleutel = `(seed, grens)`; thread-safe (worldgen-threads!).
- **Terrein-onafhankelijk plan**: bereken embedding op basis van *worldgen-heightmap* (noise), niet van wereldblokken, zodat de uitkomst niet afhangt van welke chunks al staan.
- **Randomness**: alleen `RandomSource` afgeleid van `hash(seed, grens, fase-id)`; nooit `new Random()`/tijd/volgorde van chunk-lading.
- **Grote structuur over veel chunks**: ∅63 arena + tempel kan > 100×100 zijn → vanilla structure-bounding-box en `StructurePiece.postProcess` werken per chunk met `BoundingBox`-clipping. Let op reikwijdte-limieten van structure-referenties (structuren worden pas gegenereerd binnen een straal chunk-status `STRUCTURE_STARTS`); **[K]** controleer dat 1.21.1 geen harde limiet voor de afstand bounding-box-tot-start oplegt (er is een 'structure reference'-bereik van enkele chunks voor grote structuren; vergelijk met vanilla ancient city/trial chambers).
- **Bescherming/arena-restore** hebben het canvas (of de piece-lijst) als bron van waarheid → regenereer-vanuit-plan i.p.v. snapshot-opslag (kleiner, deterministisch).

## 6. Risico's en haalbaarheid in MC 1.21.1

| Risico | Impact | Mitigatie |
|---|---|---|
| Embedding faalt in extreem terrein | hoog | hand-ankers, vaste fallback-geometrie ("platte kuil"-variant), seed-sweep-test, plek-selectie die geschikt terrein kiest |
| Chunk-grenzen/ladende chunks tijdens generatie | hoog | plan puur uit seed; per-chunk uit canvas schrijven; geen wereld-lees tijdens `postProcess` buiten eigen bounding box |
| Thread-safety bij worldgen | middel | immutable plan, `ConcurrentHashMap`-cache, geen gedeelde RNG |
| WFC-contradicties/onvoorspelbaarheid | middel | WFC vermijden of begrensd en met retry-budget gebruiken |
| Prestaties (flood-fill, A*, noise-sampling) | middel | klein volume, eenmalig per (seed, grens), cache; zie profilering later |
| Debuggen zonder NBT/visuele editor | hoog | dev-command + preview + ASCII-lagenkaart/dump van het canvas (per Y-laag) + `structure_blocks`-vrije export van screenshots |
| "Procedureel = generiek" | middel | vaste graaf + set pieces + seeded parameters (zie §4) |
| Verval breekt kritiek pad | middel | masker + validatie ná verval |
| Verticale put (grens 4→5) val-/void-risico | hoog | veilige fallback-platformen, valbescherming-regel binnen structuur, validatie van traverseerbaarheid |
| Multiplayer: meerdere spelers bouwen/triggeren tegelijk | middel | server-side state per tempel (SavedData), mutex/queue voor arena-restore |
| Ruimtelijk "voelt als arena" blijft | hoog (ontwerp) | niet technisch; vereist ontwerpbesluit (zie open vragen) |

Haalbaarheid: **[K]** de pijplijn is haalbaar in Java zonder externe libs; het zwaartepunt ligt in embedding + debug-tooling, niet in algoritmes. Geen aparte WFC-library nodig.

## 7. Open vragen voor de sparring

1. **Hoeveel "dungeon" per grens?** Eén doorlopende route met 1–2 cycli (kleine, af te maken dungeon) of een echt vertakkend labyrint (uren spel)? Bepaalt graaf-grootte en embedder-complexiteit.
2. **Wil de gebruiker variatie tussen seeds** (zelfde ontwerp, andere geometrie) of ook andere kamervolgordes? Aanbeveling hier: vaste volgorde, variabele geometrie.
3. **Sleutel/sloten binnen de tempel?** Alleen sokkels (huidig) of ook interne sloten (bruggen, levers, mini-bosses)? Beïnvloedt validatie-ingewikkeldheid.
4. **Mobs/vallen in de dungeon?** (Het huidige punt "geen vallen of mobs" staat ter discussie; fase-4-mobs bestaan voor gewone mobs.) Nodig voor spawn-plekken in de graaf (kamer-types).
5. **Ondergronds vs. bovengronds**: tempels (half) in de grond graven, of boven op het terrein? Verschil in embedding (cut vs. fill) en in bescherming/verlichting.
6. **Plek-selectie**: mag de engine de plek verplaatsen binnen een zoekstraal rond de seed-plek (vereist consistentie met kompas/locate), of is de plek vast en past alleen de tempel aan?
7. **Detailniveau van de detail-grammar**: tevreden met noise+regels (aanbeveling) of is een rijker systeem (WFC voor puin/decor) gewenst?
8. **Debug-tooling**: akkoord met een dev-command + preview-wereld als onderdeel van de engine (categorie `infra`)?
9. **Cyclus-doel**: is de terugkeer-shortcut na de boss gewenst (Souls-gevoel) of leidt de poort direct naar de volgende ring (eenrichting)?

## 8. Bronnenoverzicht
- Boris the Brave: Unexplored — https://www.boristhebrave.com/2021/04/10/dungeon-generation-in-unexplored/ ; Graph rewriting — https://www.boristhebrave.com/2021/04/02/graph-rewriting/ ; Gungeon — https://www.boristhebrave.com/2019/07/28/dungeon-generation-in-enter-the-gungeon ; Model synthesis — https://www.boristhebrave.com/2021/10/26/model-synthesis-and-modifying-in-blocks/ ; Constraint-based tile generators — https://www.boristhebrave.com/2021/10/31/constraint-based-tile-generators/ ; WFC tips — https://boristhebrave.com/2020/02/08/wave-function-collapse-tips-and-tricks ; WFC explained — https://boristhebrave.com/2020/04/13/wave-function-collapse-explained
- Game Developer: Unexplored cyclic generation — https://gamedeveloper.com/design/unexplored-s-secret-cyclic-dungeon-generation- ; Dead Cells hybride — https://www.gamedeveloper.com/design/building-the-level-design-of-a-procedurally-generated-metroidvania-a-hybrid-approach-
- Dormans & Bakkes 2011 — https://www.pcgworkshop.com/archive/dormans2011design.pdf ; Dormans 2010 — https://pcgworkshop.com/archive/dormans2010adventures.pdf
- Spelunky (Kazemi) — https://tinysubversions.com/spelunkyGen
- PCG-boek hoofdstuk 3 — https://www.pcgbook.com/chapter03.pdf
- Edgar (Gungeon-voorbeeld) — https://ondrejnepozitek.github.io/Edgar-Unity/docs/examples/enter-the-gungeon
- Zelda graph grammar + GAN — https://arxiv.org/pdf/2001.05065v2
- Model synthesis overzicht — https://en.wikipedia.org/wiki/Model_synthesis ; WFC origineel — https://github.com/mxgmn/WaveFunctionCollapse

Niet geverifieerd: de details van vanilla jigsaw/structure-referentiebereik (§2.8, §5.4) en de exacte inhoud van de niet-volledig gelezen artikelen; die zijn **[K]**.
