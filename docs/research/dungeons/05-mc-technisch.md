# 05 — Technische mogelijkheden voor grote procedurele dungeons (MC 1.21.1 / NeoForge 21.1)

Onderzoek r05, 2026-12-09. Notatie: **[B]** = feit met bron (URL, of de vanilla/NeoForge-broncode in
`build/moddev/artifacts/neoforge-21.1.252-sources.jar`, hieronder "1.21.1-bron" met klassenaam), **[A]** = eigen afleiding of schatting.
Projectcode alleen gelezen in `P:/Projecten/Java/wt/f4-wint/.../temple/` en `worldgen/chunk/RingChunkGenerator.java`.

---

## Samenvatting

1. Eén structure-start mag in 1.21.1 hooguit **8 chunks** van zijn startchunk reiken (±128 blokken, ±116 met terrain adaptation). Een dungeon van 100–200 blokken past dus in één start; de huidige `TempleLayout.MAX_REACH = 112` is de juiste grens. Groter dan ~224 betekent meerdere starts.
2. De huidige aanpak (eigen `Structure` + `StructurePlacement` + piece dat per chunk tekent op een geclipt `TempleCanvas`) is precies hoe grote mod-structuren schalen. Twilight Forest doet het ook zo. Twee verbeteringen: **meerdere pieces (één per zaal/vleugel)** en **per chunk alleen de elementen tekenen die die chunk raken**.
3. Terrein rond en boven de dungeon stuur je het best in de **noise-fase** aan: NeoForge's `PieceBeardifierModifier` geeft elk piece een eigen box en `TerrainAdjustment`. Omdat het project een eigen `RingChunkGenerator` en `RingAquifer` heeft, kan een **eigen dichtheidsterm plus een dungeonmasker** (zoals TF's `CustomDensitySource`) veel meer.
4. Carvers en aquifers kijken niet naar structures. Water en lava stromen de dungeon in via vloeistoffen die als "post-processing" gemarkeerd zijn. Oplossing: binnen het dungeonmasker laat `RingAquifer` geen vloeistof toe en geeft `null` terug aan carvers. Dat laatste werkt als barrière en wordt al gebruikt voor lava (42b).
5. Alle statische blokken bouw je bij **worldgen**: belichting gratis, geen hapering op de hoofdthread, deterministisch. Bouwen ná generatie alleen voor dynamiek, resets en eventueel retrofit.
6. Bewegende delen: **block displays** (soepele client-side interpolatie, geen botsing) plus een **blokwissel** op begin en eind. Platforms die spelers meedragen zijn in vanilla niet goed te maken: dat vergt Create-achtige client-botsingslogica. Vermijden of klein houden.
7. Staat hoort in `SavedData` (wereld) en attachments (speler), met een controller die alleen tikt als er spelers in de buurt zijn. Voor actieve gevechten: `TicketController`. Bescherming bestaat al. Gaten: enderparels en chorusfruit (`EntityTeleportEvent`), en eigen zuigers, die de huidige `TempleProtection` zelf zou blokkeren.
8. Sfeer: licht (inclusief verborgen `minecraft:light`-blokken) zet je bij worldgen. Fog en geluid per regio lopen via een gesynchroniseerde regiotabel: de client kent de seed niet en kan het plan dus niet zelf uitrekenen. Een eventueel eigen "dungeonbiome" geeft ambient sound, music, fogkleur en spawns gratis, maar per cel van 4×4×4.
9. De grootste risico's: kosten per chunk als elke chunk het hele ontwerp herberekent, carver- en aquifergaten, "bevroren" vloeistof en zand na worldgen, zuigers en botsing bij bewegende delen, en simulatieafstand (mechanismen buiten bereik staan stil).
10. Aanbevolen architectuur: **Plan (puur, gecachet) → Masker/dichtheid (noise) → Room-pieces (features) → Runtime (SavedData-controller, displays, reset) → Regio-sync (fog/geluid)**. Zie §6.

---

## 1. Structure-API in 1.21.1

### 1.1 Levenscyclus van een chunk, en waar een structure ingrijpt [B: 1.21.1-bron `ChunkPyramid`, `ChunkGenerator`, `NoiseChunk`, `LevelChunk`]

| Status | Wat er gebeurt | Relevant voor de dungeon |
|---|---|---|
| `STRUCTURE_STARTS` | Per chunk: is dit een startchunk (`StructurePlacement.isPlacementChunk`)? Zo ja, `Structure.findGenerationPoint` → pieces. | Hier ontstaat het plan (de pieces) |
| `STRUCTURE_REFERENCES` | Vereist dat alle chunks binnen **radius 8** hun starts hebben. `createReferences` loopt `j-8..j+8` af. | De **8-chunk-grens** (§1.2) |
| `BIOMES` | BiomeSource | Optioneel dungeonbiome (§5.3) |
| `NOISE` | `NoiseChunk`: `finalDensity + Beardifier`, daarna `aquifer.computeSubstance(...)` | Terreinaanpassing, aquifers (§1.5, §3) |
| `SURFACE` | Surface rules | |
| `CARVERS` | Grotten en ravijnen; geen structure-check | Gaten in de dungeon (§3) |
| `FEATURES` | Per decoratiestap: eerst `StructureStart.placeInChunk(...)` voor structures van die stap, dan features. Schrijfgebied = deze chunk (`getWritableArea`), `blockStateWriteRadius(1)` | Hier worden de blokken gezet |
| `INITIALIZE_LIGHT` / `LIGHT` | Licht één keer berekend | Worldgen-licht is "gratis" (§2) |
| `FULL` | `LevelChunk.postProcessGeneration()`: gemarkeerde posities met vloeistof krijgen direct `fluidState.tick(...)` | Water stroomt hier binnen (§3) |

### 1.2 Harde reikwijdte: 8 chunks [B: 1.21.1-bron]
- `ChunkGenerator.createReferences` kent een start alleen toe aan chunks binnen ±8 chunks van de startchunk (`int i = 8`). `ChunkPyramid`: `STRUCTURE_REFERENCES` vereist `STRUCTURE_STARTS` met radius 8.
- Alles wat een piece buiten die 17×17 chunks wil tekenen, wordt nooit getekend: de structuur wordt **afgesneden**.
- Vanaf de oorsprong in de startchunk is gegarandeerd **±128 blokken** beschikbaar [A: (8·16)+offset in de chunk].
- `Structure.adjustBoundingBox` vergroot de box met **12** als `terrain_adaptation ≠ none` [B]. Dan blijft ±116 over. Vanilla jigsaw dwingt dat af: `verifyRange`, "Structure size including terrain adaptation must not exceed 128" [B; ook MC-260561].
- Het project hanteert `TempleLayout.MAX_REACH = 112` met de juiste reden in het commentaar. Dat is ±4 marge boven 116 [A]. **Een dungeon tot ~224 × 224 past in één start.**

### 1.3 Jigsaw: limieten en wat mods eraan doen
- Vanilla `JigsawStructure` [B: 1.21.1-bron]:
  - `size` (diepte) 0–20 (`MAX_DEPTH = 20`)
  - `max_distance_from_center` 1–128 (`MAX_TOTAL_STRUCTURE_RANGE`)
  - nieuw in 1.21: `dimension_padding`, `liquid_settings` (waterlogging van templates), `pool_aliases`
  - Wiki: horizontaal 1–128 bij `none`, anders 1–116 [B: Minecraft Wiki "Structure definition"].
- **YUNG's API** `yungsapi:jigsaw`: `size` 0–**128**, maar `max_distance_from_center` blijft ≤128. Verder `min_y`/`max_y` en `enhanced_terrain_adaptation` (bv. "carved_top_no_beard": lucht boven, geen baard eronder), met dezelfde 116/128-validatie [B: YUNG's API-bron]. **Cataclysm** (1.20.1-bron) bevat een kopie hiervan: `CataclysmJigsawManager`, `EnhancedTerrainAdaptationType`, en structure-"actions" zoals `DelayGenerationAction` [B].
- **Lithostitched** `lithostitched:jigsaw`: `size` tot 128 [B: Lithostitched-wiki]. **Repurposed Structures** regelt via `rs_pieces_spawn_counts` hoe vaak een piece mag voorkomen [B: RS-changelog].
- **Structure Layout Optimizer** (TelepathicGrunt) versnelt de jigsaw-layout: vroege bounds-check, minder botsingscontroles [B]. Dat jigsaw-layout traag kan zijn bij veel pieces is dus een bekend probleem.
- **[A] Conclusie:** geen enkele mod doorbreekt de grens van 128 blokken; ze verhogen alleen de diepte. Jigsaw met NBT-templates past ook niet bij het besluit "procedureel in Java, geen NBT" (2026-10-23). De bruikbare ideeën (pools met gewichten, max/min per piece-type, "verplicht piece") kun je in een eigen planner nabouwen zonder de NBT-last.

### 1.4 Eigen `StructurePlacement`
- Het project heeft `WardenSitePlacement`: precies één chunk per wereld via `WardenSites.spot(kind, seed)`.
- **Valkuil [B: 1.21.1-bron `ChunkGenerator.findNearestMapStructure`]:** `/locate` en verkennerskaarten kennen alleen `ConcentricRingsStructurePlacement` en `RandomSpreadStructurePlacement`. Eigen placements vinden ze niet. Het bewakerskompas moet `WardenSites` dus direct gebruiken; dat kan, want het is een pure functie van de seed.
- [A] `isPlacementChunk` wordt voor zeer veel chunks aangeroepen. `WardenSites.spot` moet gecachet zijn per seed (niet nagekeken; controleren bij de bouw).

### 1.5 `TerrainAdjustment` en de Beardifier [B: 1.21.1-bron `Beardifier`, `NoiseChunk`, `JigsawStructure`]

**Werking**
- `NoiseChunk` rekent `finalDensity + BeardifierMarker` uit, buiten de interpolatie. De beard wordt dus **per blok** berekend, niet per noise-cel.
- De som gaat naar `aquifer.computeSubstance(ctx, density)`. Dichtheid > 0 wordt vast; ≤ 0 wordt lucht of vloeistof (de aquifer beslist).
- `Beardifier.forStructuresInChunk` neemt per piece binnen 12 blokken van de chunk een "Rigid"-box. Dat gebeurt alleen voor structures met `terrainAdaptation() ≠ NONE`.

| Modus | Formule in 1.21.1 | Effect [A-interpretatie] |
|---|---|---|
| `bury` | `getBuryContribution(dx, (y−minY)/2, dz)`, lineair 1→0 over afstand 6 | vult rond de onderkant: ±6 horizontaal, ±12 verticaal |
| `beard_thin` | `getBeardContribution(...)·0.8`, kernel 24³ (radius 12) | onder de box vullen, erboven wegsnijden; alleen rond de bodem |
| `beard_box` | idem, maar y-afstand tot de **hele** box | box vrij, sokkel eronder |
| `encapsulate` | `getBuryContribution(dx/2, dy/2, dz/2)·0.8` | box **en** ~12 blokken eromheen massief: grotten kunnen er niet tegenaan (trial chambers) |

**Per piece aanpassen**
- NeoForge-hook **`PieceBeardifierModifier`** (`getBeardifierBox`, `getTerrainAdjustment`, `getGroundLevelDelta`) [B].
- Een piece dat dit implementeert, levert een **eigen box en modus** (of `NONE` om niet mee te doen).
- Voorwaarde: de structure zelf staat op `terrain_adaptation ≠ none`, anders wordt de lijst nooit bekeken. Dat kost de 12 extra blokken uit §1.2.
- Vanilla-modi zijn grof en volgen grote hoogteverschillen niet. Mojang-feedback vraagt om fijnere, per-zaal-terreinaanpassing [B: feedback.minecraft.net].
- **Twilight Forest** (1.21.1-branch) heeft hiervoor `CustomDensitySource`: een structure levert per chunk een eigen `DensityFunction` die bij de beardifier wordt opgeteld, bv. een "omgekeerde piramide" die terrein boven de structure wegsnijdt. Hun `CustomTerrainBeardifier` telt die op bij de vanilla-beard [B: TF-bron; die klasse gezien op de standaardbranch met nieuwere MC-API].

### 1.6 Hoe pieces per chunk geplaatst worden, en waarom dat schaalt [B: 1.21.1-bron `StructureStart.placeInChunk`]
- Per chunk in `FEATURES`: voor elk piece waarvan `getBoundingBox().intersects(chunkBox)` → `piece.postProcess(level, ..., chunkBox, chunkPos, pivot)`. Het piece mag alleen binnen `chunkBox` schrijven.
- **Waarom dit schaalt [A]:**
  - Het werk wordt verdeeld over de chunks die toch al gegenereerd worden.
  - Het loopt op worldgen-workerthreads, niet op de server-tick.
  - Er hoeft nooit meer dan 3×3 chunks geladen te zijn.
  - Het plan is klein: het project bewaart alleen `warden` en `site` in de piece-NBT en rekent de rest opnieuw uit.
- **Gevolgen [A]:**
  1. `postProcess` moet een **pure functie** zijn van (seed, plan, chunk). De volgorde van chunks is willekeurig, dus nooit lezen wat de eigen structure in een andere chunk zette.
  2. **Draadveiligheid:** meerdere chunks van dezelfde dungeon worden tegelijk gebouwd. Elke statische cache moet `ConcurrentHashMap`-achtig zijn.
  3. **Kosten:** `WardenTemplePiece.postProcess` roept per chunk `kind.temple().build(canvas)` aan. Als het ontwerp intern de hele tempel doorloopt en het canvas wegklipt, kost elke chunk evenveel als de hele tempel. Bij 200 × 200 zijn dat ~169 chunks × volledig ontwerp. Voor een tempel van 39–63 Ø viel dat mee; voor een dungeon niet.
  4. Wat de eigen chunk "nu" bevat, kan afhangen van de volgorde waarin buurchunks hun features plaatsten: bomen en rotsblokken van een buur kunnen er al wel of nog niet in staan. `TempleCanvas.ground` negeert stammen en bladeren, wat het grootste deel opvangt. Leun voor beslissingen die ertoe doen op `surface()` (noise-sampling, ordeloos).

### 1.7 Grote structuren (>256 blokken): valkuilen
- **[B]** Afsnijden buiten 8 chunks (§1.2).
- **[A]** Oplossing: meerdere starts ("vleugels"), elk met eigen startchunk en dezelfde gedeelde `DungeonPlan`. Elke vleugel blijft binnen ±112 van zijn eigen oorsprong. De placement geeft `true` voor 2–4 chunks.
- **[A]** De beardifier loopt per blok alle Rigid-boxes binnen 12 blokken af. 50 pieces rond één chunk betekent ~50 box-tests × ~98k blokken per chunk (16×16×384). Houd het aantal beard-pieces rond één chunk beperkt (orde ≤10–20), of gebruik één eigen dichtheidsterm met een vroege bbox-uitstap.
- **[A]** Veel pieces in de startchunk-NBT (jigsaw-stijl, elk met template) maken die chunk groot. Het projectpatroon (piece = sleutel, plan herberekend) heeft dat probleem niet.
- **[B]** `/locate` werkt niet voor eigen placements (§1.4).

---

## 2. Bouwen tijdens worldgen of eenmalig na generatie

| Criterium | Tijdens worldgen (structure, nu) | Eenmalig na generatie (SavedData-plan, per chunk afspelen) |
|---|---|---|
| Grootte | max ±128 per start (§1.2) | onbeperkt |
| Hoofdthread | nee, worldgen-workers | **ja**: elke `setBlock` op de server-tick |
| Licht | één keer berekend in `LIGHT` [B] | elke wijziging gaat door de lichtengine; grote lucht-holtes en daken zijn duur [A] |
| Netwerk | chunk gaat compleet naar de client | `ChunkHolder` bundelt wijzigingen per sectie per tick (`ClientboundSectionBlocksUpdatePacket`) [B]; bij grote verbouwingen veel verkeer [A] |
| Determinisme | puur per seed | afhankelijk van wat spelers al deden (gebouwd, gegraven, entiteiten) |
| Pop-in | geen | zichtbaar als spelers dichtbij staan; tussenstaat bij crash, dus een journal nodig |
| Ontwerp wijzigen | bestaande chunks veranderen niet; nieuwe wereld nodig | plan met versienummer, kan opnieuw afgespeeld worden (retrofit) |
| Entiteiten / block entities | kan (ProtoChunk), beperkt | volledig |

**setBlock-vlaggen** [B: 1.21.1-bron `Block`]:
- `UPDATE_NEIGHBORS = 1`, `UPDATE_CLIENTS = 2`, `UPDATE_INVISIBLE = 4`, `UPDATE_IMMEDIATE = 8`, `UPDATE_KNOWN_SHAPE = 16`, `UPDATE_SUPPRESS_DROPS = 32`, `UPDATE_MOVE_BY_PISTON = 64`.
- Lichtupdates hangen **niet** aan een vlag: `Level.setBlock` meldt elke wijziging aan de lichtengine. Dat omzeil je alleen door direct in `LevelChunkSection` te schrijven, en dan klopt er niets meer van licht, heightmaps en client-sync [A].
- Het project schrijft al met `UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE` (canvas en `ArenaSnapshot`): geen buurupdates, dus geen kettingreacties. Goed. Gevolg: zie "bevroren" vloeistof en zand in §3.

**Hoe anderen het doen**
- **Twilight Forest** [B: TF-bron]:
  - Structures zijn piece-bomen in Java, bv. `FinalCastleStructure` → `FinalCastleMainComponent`; landmarks liggen op een raster.
  - Terrein via `CustomDensitySource`.
  - Voortgangsstaat in de **StructureStart zelf**: `TFStructureStart.conquered`, opgeslagen in de start-NBT, met `setUnsaved` op de startchunk. Daarnaast `ConquerableStructure`, `ProgressionStructure` en `AdvancementLockedStructure` voor progressie-sloten.
- **Cataclysm** (1.20.1) [B]: jigsaw-manager naar YUNG's model, met eigen terreinaanpassing en "actions"; NBT-templates.
- **Lichtengine-kosten:** Starlight (nu in Moonrise) bestaat omdat de vanilla-lichtengine op grote servers "ungodly slow" was [B: Starlight-README]. [A] Licht is dus hét argument om grote hoeveelheden blokken niet runtime te zetten.

**[A] Advies: hybride.**
- Alle statische blokken via worldgen (zoals nu).
- Runtime alleen voor dynamiek (deuren, instortingen, sokkels), resets (zoals `ArenaSnapshot`) en een ontwikkelcommando dat de hele dungeon opnieuw bouwt. Het canvas ondersteunt al een "hele-tempel"-clip.
- Wil je retrofit in bestaande werelden: een versienummer per dungeon in `SavedData` plus een gefaseerde rebuild (≤ een paar duizend blokken per tick, alleen in geladen chunks, nooit tijdens een gevecht).

---

## 3. Ondergrondse ruimtes: carvers, aquifers, water, lava

### 3.1 Feiten [B: 1.21.1-bron, tenzij anders vermeld]
1. **Aquifer in de noise-fase:**
   - Waar dichtheid (incl. beard) ≤ 0 is, kiest de aquifer lucht, water of lava.
   - Een beard die lucht maakt onder het lokale waterniveau, levert dus **water** op.
   - Waar de aquifer dat aangeeft (`shouldScheduleFluidUpdate`), markeert `NoiseBasedChunkGenerator` de vloeistof voor post-processing.
2. **Carvers kijken niet naar structures:**
   - `WorldCarver.getCarveState`: onder `lavaLevel` wordt **altijd lava** gezet. Anders vraagt hij `aquifer.computeSubstance(...)`; `null` betekent niet uitsnijden (barrière).
   - Carvers markeren ook vloeistoffen voor post-processing.
   - Mojira MC-266446: trial chambers (encapsulate) kunnen sinds 1.20.5 niet meer tegen noise-grotten liggen. Carver-grotten wel, en dat is "Won't fix" [B: mojira].
3. **Structure-blokken komen ná carvers** (`FEATURES`). Een dungeonmuur overschrijft dus carvergaten. Maar een carvergat **naast** de muur blijft een open grot, met eventueel water of lava erin.
4. **Bij `FULL`** krijgt elke gemarkeerde vloeistof `fluidState.tick` (`LevelChunk.postProcessGeneration`). Water of lava naast dungeonlucht gaat dan **meteen stromen**.
5. Vanilla `StructurePiece.placeBlock` plant voor elke geplaatste vloeistof een tick in (`scheduleTick(..., 0)`) en markeert vormgevoelige blokken (hekken, trappen…) voor post-processing.
   - `TempleCanvas.set` doet dat **niet**: `UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE`, geen tick. Door de tempel geplaatst water of zand blijft "bevroren" tot iets een buurupdate geeft: een speler, een gevecht, een restore.
   - [A] Dat is handig (stabiel) en tegelijk een valkuil: zandplafonds of wateroppervlakken kunnen ineens gaan bewegen.

### 3.2 Voorkomen (aanbevolen volgorde) [A]
1. **Dungeonmasker in `RingAquifer`/`RingFluidPicker`.** Binnen het volume plus ~3 blokken marge: geen vloeistof (vast of lucht zoals het plan wil). In carving-modus geeft hij `null` (barrière). Het project gebruikt dit mechanisme al voor de band rond lava (42b), dus dit is een kleine uitbreiding. Let op: onder `lavaLevel` helpt dit niet, want de carver zet daar lava vóór de aquifervraag (§3.1). Houd de dungeon boven het lavaniveau van de carvers, of filter de carver zelf in `applyCarvers`.
2. **Massieve schil in de noise-fase.** `encapsulate` via `PieceBeardifierModifier` per ondergronds piece, of een eigen dichtheidsterm (TF-stijl) met de exacte vorm: schil vast, eventueel binnenruimte al lucht. Zo kunnen noise-grotten (cheese, spaghetti, noodle) niet aansluiten.
3. **Schil in de blokken** (al gebruikelijk): het canvas zet in de marge 1–3 blokken muur en vervangt daar vloeistoffen. Dit vangt alles op wat 1 en 2 missen.
4. **Geen zwaartekrachtblokken** in plafonds en bogen (zand, grind, concrete powder), of alleen boven een vaste laag. Water en lava die bedoeld zijn: bewust een tick inplannen (`level.scheduleTick`) of als bewust stilstaande "bevroren" bron plaatsen en documenteren.
5. **Ander lavaniveau en eigen bronnen:** ondergrondse lava-aquifers van het project (ring 3) moeten het masker ook kennen.

### 3.3 Benutten [A]
- **Gecontroleerde inbraak:** het plan beslist wáár natuur binnenkomt, bv. een carvergat dat in een zijgang eindigt, of een "breuk" in een muur waar wortels of water binnenkomen. Met masker en schil is dit een keuze, geen toeval.
- **Water als thema (3→4):** eigen bronnen met ingeplande ticks. De ingebouwde stoffen staan in `restore`-boxen (`ArenaSnapshot` herstelt al vloeistoffen).
- **Lava als lichtbron (3→4):** lava geeft blocklicht 15, berekend bij worldgen.
- **Void (4→5):** geen aquifer-problemen, wel "uitworp" en het risico dat een speler met een elytra of enderparel uit de put komt (§4.5).

---

## 4. Dynamische dungeon-elementen (server-side, multiplayer-veilig)

### 4.1 Display- en interaction-entities [B]
- **Block/item/text displays** (`Display`):
  - bewegen niet, nemen geen schade en hebben **geen botsing** [B: Minecraft Wiki "Display"]
  - velden in 1.21.1: `transformation`, `interpolation_duration`, `start_interpolation`, `teleport_duration` (geklemd op **0–59** ticks), `brightness`, `view_range`, `width`/`height` (culling), `billboard`, glow [B: 1.21.1-bron `Display`, Wiki-sjabloon]
  - Interpolatie is client-side: de server stuurt één nieuwe transformatie en de duur, de client interpoleert (lineair). Bekend: grote `teleport_duration` beweegt ongelijkmatig (MC-272599, open) [B].
  - [A] Ease-in/out: een paar keyframes van 4–10 ticks in plaats van één lange interpolatie.
- **Interaction:**
  - onzichtbare hitbox (`width`, `height`) die links- en rechtsklikken registreert (`attack`, `interaction`, `response`)
  - geen botsing [B: 1.21.1-bron `Interaction`; Paper-javadoc]
  - [A] Bruikbaar voor runen, kettingen of beelden die "aanklikbaar" zijn zonder blok. Server-side afhandelen via `PlayerInteractEvent.EntityInteract` en `AttackEntityEvent`.
- Botsing voor display-objecten: met datapacks gebeurt dat via onzichtbare shulkers. Dat geldt als "sometimes buggy" [B: Mojang-feedback "Collision Entities"]; datapackmakers melden daarnaast dat shulkers niet helemaal onzichtbaar te maken zijn en een aanvalsgeluid geven (secundair, niet zelf geverifieerd).
  - In Java is een eigen entity met `canBeCollidedWith() = true` (zoals boot of shulker) een nettere variant [B: 1.21.1-bron `Entity#canBeCollidedWith`].
  - [A] Maar: een speler die óp zo'n bewegend entity staat, beweegt **niet vanzelf mee** en de client-voorspelling hapert. Create heeft hiervoor een eigen `ContraptionCollider` (client + server) [B: Create-bron]. Dat is te zwaar voor dit project.

### 4.2 Patronen [A]
| Element | Aanpak | MP-veilig | Kosten |
|---|---|---|---|
| Deur, poort, valhek | **Blokwissel + display:** echte blokken weg (of op begin/eind), display-kopie interpoleert 20–40 ticks, daarna blokken op de eindpositie. Staat in SavedData vóór de animatie start. | ja (server-autoritair, client toont alleen) | ~1 pakket per segment; licht één keer aan begin en eind |
| Instortende vloer/brug | Waarschuwing (deeltjes, geluid, trillende display), dan blokken weg plus `FallingBlockEntity` of displays die vallen. Restore via snapshot (bestaat: `ArenaSnapshot` + `TEMPORARY_TAG`). | ja | licht en updates per blok; beperk tot honderden blokken |
| Lift, bewegend platform | Vermijden, of: kort en verticaal met blokken die per stap verschuiven, terwijl de display de beweging vloeiend toont; spelers via `setDeltaMovement` + `hurtMarked` meeduwen. Liever "verschijnende" platforms (blokwissel in fasen) dan dragende. | matig: rubberbanding bij lag | zie risico's |
| Slingerende kettingen, roterende ringen (4→5) | Alleen display (geen botsing nodig), langzame rotatie-keyframes | ja | laag |
| Vallen (pijlen, vlammen, stoom) | Drukplaat of tripwire → `scheduleTick` op een eigen blok → effect | ja | laag |
| Zegelsokkels, schakelaars | Custom block (bestaat: `SealPedestalBlock`), eventueel block entity voor eigen staat | ja | laag |

### 4.3 Zuigers [B/A]
- [B] Max 12 blokken per duw (`PistonStructureResolver.MAX_PUSH_DEPTH = 12`).
- [A] Zuigers gebruiken een `moving_piston` block entity, dragen entities soepel mee en zijn "echt". Maar elke duw geeft blok- en lichtupdates, en tientallen tegelijk geven zichtbare hapering.
- **Let op:** `TempleProtection.onPiston` annuleert élke zuiger die een beschermde positie raakt. Eigen dungeonzuigers vallen daar ook onder en hebben een uitzondering nodig, bv. een "door de dungeon gestuurd"-vlag tijdens de eigen activatie.
- [A] Displays plus blokwissel zijn bijna altijd beter, behalve voor kleine authentieke mechanismen (een geheime muur van 2 blokken).

### 4.4 Ticks, block entities, laden
- **Scheduled ticks** worden met de chunk opgeslagen en lopen alleen in tickende chunks [A: vanilla-gedrag].
- **Block-entity tickers** draaien alleen in geladen tickende chunks.
- **Simulatieafstand** (vanilla server: `simulation-distance=10`, dus ±160 blokken) [A]: een dungeon van 200 blokken kan half "bevroren" zijn als de groep zich verspreidt.
- [A] **Staat nooit alleen in entities of block entities bewaren**, maar in `SavedData` (dungeonstaat) en attachments (per speler). Eén **controller** per dungeon tikt via `LevelTickEvent.Post` alleen als er een speler binnen de dungeon-bbox plus marge is: 0 kosten als de dungeon leeg is.
- **Gevecht of sequentie actief:** chunks vasthouden met NeoForge **`TicketController.forceChunk(level, owner, x, z, add, ticking)`**, geregistreerd via `RegisterTicketControllersEvent` [B: 1.21.1-bron], en daarna weer vrijgeven.

### 4.5 Bescherming [B/A]
- `TempleProtection` dekt al: breken, plaatsen, multiplace, items gebruiken, emmers, explosies, zuigers, mob-griefing, `LivingDestroyBlockEvent` en boomgroei.
- **Gaten** [A]:
  - **Enderparel en chorusfruit**: `EntityTeleportEvent.EnderPearl`/`ChorusFruit`, annuleerbaar [B]. Nodig zodat niemand een gesloten poort of afgesloten vleugel overslaat. Ook `EnderEntity` (endermen).
  - **Vloeistof van buiten** die de dungeon in stroomt: emmers zijn afgedekt, maar natuurlijke stroming niet. Daarom de vaste schil (§3.2).
  - **Eigen mechanismen** (zuigers, vallende blokken) moeten de bescherming kunnen passeren.
  - Mobs die blokken pakken (endermen) via griefing: al afgedekt.
- Spelers die "om de poort heen graven" is afgedekt door de breekbescherming over het hele volume. Ook de schil hoort in `protect`.

### 4.6 Resetten per groep (gedeelde wereld) [A]
Opties:
1. **Gedeelde staat met auto-reset per sectie.** Een sectie (vleugel, arena) wordt teruggezet als er X minuten geen speler in is, via een veralgemeende `ArenaSnapshot`: snapshot bij het eerste betreden, gespreid terugzetten.
2. **Voortgang per speler** in attachments (sleutels, geopende shortcuts), terwijl de wereld gedeeld blijft. Een shortcut gaat dan open zodra *iemand* hem opent en blijft open, of per speler via optie 3.
3. **Per-speler-doorgang:** een eigen blok waarvan `getCollisionShape` via `EntityCollisionContext#getEntity()` [B] de vlag van de speler leest. Zo kan het blok voor de één dicht en voor de ander open zijn; hetzelfde principe als de per-speler-grensmuur.
   - De vlag moet naar de client gesynct worden, anders voorspelt de client verkeerd en krijg je rubberbanding.
   - De render is voor iedereen hetzelfde, tenzij een client-side renderer de vlag gebruikt.
4. **Pocket-instanties** (eigen dimensie per groep): echte isolatie, maar zwaar, en het botst met "echte poort in de wereld".

Restorebudget: zie §7.

---

## 5. Licht en sfeer

### 5.1 Licht
- Worldgen-licht wordt één keer berekend in `LIGHT` [B: `ChunkPyramid`]. Alle lampen, lava en gloeiende blokken die bij worldgen staan, kosten runtime niets.
- **`minecraft:light`**: onzichtbaar blok, level 0–15, waterlogbaar, voor mapmakers [B: Minecraft Wiki "Light (block)"].
  - [A] Gebruik: "licht zonder bron" in plafonds, achter tralies of in nissen, voor gericht schemerlicht. Let op: het blok is in survival onzichtbaar en niet aanklikbaar, maar de bescherming dekt het volume toch.
- Blocklicht valt 1 per blok af (taxicab) [B: Wiki "Light-emitting blocks"].
  - [A] Ontwerp in "eilanden van licht" met donkere tussenruimtes; dat vraagt fakkels die spelers mogen plaatsen. Beslissen: mogen spelers in de dungeon fakkels zetten? De bescherming verbiedt plaatsen nu helemaal.
- **Runtime licht** (lampen die aangaan, plafond dat opengaat): goedkoop bij enkele blokken. Duur bij grote openingen naar de lucht, want dan propageert skylight door een hele zaal [A].
- Display `brightness`-override: displays kunnen eigen licht tónen zonder echt licht te geven. Handig voor runen en zegels [B: `Display`-velden].

### 5.2 Geluid
- **Server one-shots:** `level.playSound(null, pos, ...)` gaat naar spelers in de buurt; voor ritueel, deuren, instortingen.
- **Ambient loops:** client-side `AbstractTickableSoundInstance`, gestart als de speler een regio binnenkomt (regiotabel via payload, §5.4).
- **Biome-geluid:** de biome-effecten in 1.21.1 hebben `fog_color`, `water_color`, `water_fog_color`, `sky_color`, plus optioneel `ambient_sound`, `mood_sound`, `additions_sound`, `music` en `particle` [B: 1.21.1-bron `BiomeSpecialEffects`; Wiki "Biome definition"].

### 5.3 Optie: een "dungeonbiome" per ondergronds volume [A]
- `RingBiomeSource` kan voor 3D-cellen binnen het plan een eigen biome teruggeven. Het plan is een pure functie van de seed, dus dat kan in de `BIOMES`-fase.
- **Wat het oplevert:**
  - ambient, mood en music gratis en client-side
  - fogkleur met vanilla-overvloeiing
  - eigen spawnlijst (fase 4: mobs in de dungeon)
  - geen features (geen ertsen of bomen in de dungeon)
- **Nadelen:**
  - resolutie 4×4×4 (grove randen)
  - surface rules en features kijken naar biome, dus testen
  - BiomeSource-aanroepen zijn heet, dus de maskercheck moet O(1) zijn (bbox per vleugel)
  - fog-*afstand* zit niet in de biome; die blijft client-code
- `spawn_overrides` per structure (`bounding_box: piece` of `full`) is een lichtere manier om alleen de spawns te regelen. Met room-pieces kan dat per zaal [B: vanilla-structureveld; het project gebruikt `full`].

### 5.4 Fog per regio
- Client: `ViewportEvent.RenderFog` en `ComputeFogColor`. Het project heeft dit patroon al (`client/entity/lostkeeper/KeeperMistFog`).
- **De client kent de wereldseed niet** [A: vanilla stuurt alleen een gehashte seed], dus kan het plan niet zelf uitrekenen.
  - De server stuurt bij nadering een **regiotabel**: boxen, fogtype, dichtheid, geluid. Dat is één `CustomPacketPayload`, ruim binnen de S2C-limiet van **1 MiB** (C2S 32767 bytes) [B: 1.21.1-bron `ClientboundCustomPayloadPacket`/`ServerboundCustomPayloadPacket`].
  - Plus een toestandspakket bij wijzigingen ("aswolk actief").
- Client-only code in `client/`, geladen via `Dist.CLIENT` (CLAUDE.md §7).

---

## 6. Toepassing op dit project: aanbevolen architectuur

### 6.1 Lagen [A, voorstel, geen besluit]
```
DungeonPlan (puur: seed + kind + site + HeightContext)  ── gecachet per (seed, kind), draadveilig
  ├─ rooms[]      (box, rol: hal/gang/schatkamer/voorhof/arena, verbindingen, hoogte)
  ├─ volumes[]    (SHELL_SOLID / AIR / FLUID / OPEN_TO_SKY) → masker voor noise + aquifer + carvers
  ├─ mechanisms[] (deur, brug, instorting, val: box + soort + sleutel)
  ├─ regions[]    (fog/geluid/licht-thema per box) → regiotabel voor de client
  └─ protect/restore/gates/exit (bestaat als TempleLayout; uitbreiden per sectie)

worldgen   NOISE     : DungeonDensity-term (+ PieceBeardifierModifier per room-piece), RingAquifer-masker
           CARVERS   : RingAquifer(carving) → null binnen masker
           FEATURES  : DungeonStructure → N RoomPieces; elk tekent alleen zijn eigen elementen in deze chunk
runtime    SavedData : DungeonState (deuren, shortcuts, secties, reset-timers, versie)
           tick      : DungeonController (alleen met spelers in de buurt), TicketController tijdens gevecht
           client    : regiotabel → fog/ambient; displays voor animatie
```

### 6.2 Concrete stappen [A]
1. **Plan los van tekenen.** `TempleDesign.build(canvas)` wordt `DungeonPlan` (één keer) plus `rasterize(element, canvas)`. Bewaar elementen per chunk in een index: `Long2ObjectMap<chunk → List<Element>>`. `postProcess` haalt alleen de lijst van zijn chunk op. De kosten per chunk worden evenredig met de inhoud van die chunk, niet met de hele dungeon.
2. **Room-pieces.** Een `RoomPiece(kind, roomIndex)` per zaal of vleugel met eigen bbox. Vanilla roept dan alleen de pieces aan die de chunk raken (§1.6). Elk piece implementeert `PieceBeardifierModifier`:
   - ondergrondse zalen → `ENCAPSULATE` of `NONE` (eigen dichtheid)
   - voorhof en poort → `BEARD_BOX`
   - torens → `BEARD_THIN`
   - de put (4→5) → `NONE`

   De structure-JSON gaat dan van `"terrain_adaptation": "none"` naar bv. `"beard_thin"`. De reikwijdte zakt naar ±116; `MAX_REACH = 112` blijft goed.
3. **Eigen dichtheidsterm** in `RingChunkGenerator.createNoiseChunk` (TF-model), als de vanilla-modi te grof blijken. Vormen met SDF: kapel- of grotvormige zalen, hellingen naar de ingang, een kloof naar de poort. [A] Controleer eerst de schaal van de eigen `finalDensity`: de beard-bijdrage is ≤ 0.8–1.0. Als de ringdichtheid veel groter is (steile kliffen), wint de beard niet en heb je een eigen term met hogere weging nodig.
4. **Masker in `RingAquifer`.** Geen vloeistof in het dungeonvolume plus marge, `null` in carving-modus (§3.2).
5. **Runtime-laag.** Veralgemeen `WardenArena`/`ArenaSnapshot` naar `DungeonSection` (snapshot plus reset), met een `DungeonState` in de bestaande `WardenArenas`-SavedData of een broer daarvan. Mechanismen als data (box + soort), uitgevoerd door één controller.
6. **Regio-sync.** Payload met regio's bij betreden (en bij login in de dungeon). De client-fog volgt het `KeeperMistFog`-patroon.
7. **Bescherming uitbreiden** met teleport-events en een uitzondering voor eigen mechanismen (§4.5).

### 6.3 Per grens [A]
| Grens | Terrein / ligging | Technische aandachtspunten |
|---|---|---|
| 1→2 Sluierklooster (`withered_expanse`, droge geul) | half verzonken klooster, crypte of onderkerk eronder | `ENCAPSULATE` voor de crypte; weinig aquiferrisico (droog), wel noise-grotten. Mist = regio-fog, sterker naarmate je dieper gaat. Lantaarnlicht en `light`-blokken bij worldgen. Geen zandplafonds. |
| 2→3 Zonnewachter (kloofwand, `dry_riverbeds`) | galerijen uitgehouwen in de kloofwand, amfitheater op de bodem | De wand is noise-terrein: eigen dichtheidsterm houdt de wand massief rond de gangen. **Zand en grind**: geen zwaartekrachtblokken in plafonds. Zandstorm als regio-fog met deeltjes; zonlicht door schachten (skylight bij worldgen = gratis, runtime niet). |
| 3→4 Asgezworene (hoefijzerkloof, `steam_fens` → `verdant_falls`) | tempel op de rand, ondergrondse waterleiding en bron | **Hoogste waterrisico**: watervallen en aquifers. Masker plus schil zijn verplicht; eigen water bewust met ticks in restore-boxen. Lavakanalen als licht. Stoom = deeltjes; aswolk = fog. Carvers rond kloven: barrière via aquifer. |
| 4→5 Ontbonden Wachter (`sundered_reach`, put tot de void) | afdaling via platforms en kettingen in een put | Geen aquiferprobleem, wel **bewegende delen**: kettingen en ringen als display (geen botsing), platforms als blokwissel met waarschuwing (3 s, zoals voorlopig). Lage zwaartekracht via attribuut (bestaat). Enderparel en elytra uit de put: bescherming en teleport-events. Glitch-fog client-side. |

---

## 7. Harde limieten en budgetten

| Onderwerp | Limiet / budget | Bron |
|---|---|---|
| Reikwijdte van één structure-start | ±128 blokken (8 chunks); ±116 met terrain adaptation; project 112 | [B] `ChunkGenerator.createReferences`, `Structure.adjustBoundingBox` |
| Jigsaw | `size` ≤20, `max_distance_from_center` ≤128 (≤116 met adaptation); mods: diepte ≤128 | [B] `JigsawStructure`, YUNG, Lithostitched |
| Schrijven tijdens FEATURES | alleen de eigen chunk voor structures; features 3×3 (`blockStateWriteRadius 1`) | [B] `ChunkPyramid` |
| Beardifier | kernel radius 12; bijdrage ≤0.8 (beard/encapsulate), ≤1 (bury); per blok | [B] `Beardifier` |
| Carvers | geen structure-check; lava onder `lavaLevel` altijd | [B] `WorldCarver` |
| Zuiger | 12 blokken per duw | [B] `PistonStructureResolver` |
| Display teleport-interpolatie | 0–59 ticks | [B] `Display` |
| Payloads | S2C 1 MiB, C2S 32767 B | [B] custom-payloadpakketten |
| Biomeresolutie | 4×4×4 | [A] vanilla QuartPos |
| Simulatieafstand | standaard 10 chunks op een dedicated server | [A] |
| Worldgen-kosten per chunk (dungeon-piece) | **doel** mediaan ≤5 ms, max ≤20 ms per chunk; meten via de bestaande debuglog in `WardenTemplePiece` | [A] schatting |
| Runtime blokwijzigingen | **doel** ≤2–5k `setBlock`/tick, gespreid; restore van een arena over meerdere ticks; nooit grote skylight-openingen | [A] schatting, met JFR verifiëren |
| Controller | 0 ms als de dungeon leeg is; ≤0,5 ms/tick actief | [A] |
| Displays | tientallen tot enkele honderden per dungeon; animeren met keyframes, niet elke tick teleporteren | [A] |

---

## 8. Risico's en haalbaarheid in 1.21.1

| Risico | Kans/impact | Mitigatie |
|---|---|---|
| Per-chunk herberekening van het hele ontwerp (kwadratische kosten) | hoog / hoog bij 200 × 200 | plan cachen + elementindex per chunk + room-pieces (§6.2) |
| Water of lava stroomt binnen (aquifer, carvers, buurgrotten) | hoog bij 3→4, middel elders | masker in `RingAquifer` + schil + marge (§3.2) |
| Dungeon boven 224 blokken | middel | meerdere starts (vleugels) met gedeeld plan |
| Beard te zwak t.o.v. de ringdichtheid | onbekend | eigen dichtheidsterm met weging; met de terrainmap-tool testen |
| Bevroren zand of water komt los bij een buurupdate | middel | geen zwaartekrachtblokken in plafonds; vloeistoffen bewust inplannen; restore-boxen |
| Bewegende platforms haperen of laten spelers vallen (lag, client-voorspelling) | hoog als je dragende platforms wilt | blokwissel + display; geen dragende platforms; of klein en traag |
| Eigen zuigers geblokkeerd door de eigen bescherming | zeker (huidige code) | uitzondering voor door de dungeon gestuurde acties |
| Mechanismen staan stil buiten de simulatieafstand | middel | staat in SavedData; `TicketController` tijdens sequenties |
| Ontwerpwijziging werkt niet in bestaande werelden | zeker (worldgen) | voor dev: rebuild-commando; voor spelers: versie + retrofit (optioneel) |
| Niet-determinisme door volgorde van buur-features | laag | beslissingen op `surface()` (noise) baseren, niet op de wereldtoestand |
| Draadveiligheid van caches tijdens parallelle worldgen | middel | alleen onveranderlijke plannen + concurrente caches |
| `/locate` en kaarten vinden de dungeon niet | zeker | kompas via `WardenSites` (al zo bedoeld) |

**Haalbaarheid [A]:** alles in §6 kan met vanilla en NeoForge 21.1 zonder extra afhankelijkheden. Het zwaarste stuk is de eigen dichtheidsterm en het masker; daar heeft het project al de ingangen (`createNoiseChunk`, `RingAquifer`, carving-modus). Bewegende delen blijven bewust bescheiden.

---

## 9. Open vragen voor de sparring

1. **Grootte en vorm:** één aaneengesloten dungeon per grens (≤ ~220 blokken, één start), of meerdere vleugels/starts (groter, complexer)?
2. **Hoeveel ondergronds?** Bepaalt hoeveel werk masker, schil en aquifer kosten, vooral bij 3→4 (water).
3. **Terreinvorming:** vanilla-modi per zaal (`PieceBeardifierModifier`) eerst proberen, of meteen een eigen dichtheidsterm (TF-stijl) voor organische grot- en kloofzalen?
4. **Staat en reset:** gedeelde dungeon met auto-reset per sectie, permanente shortcuts per wereld, of shortcuts per speler (eigen blok met `EntityCollisionContext`)?
5. **Bewegende delen:** accepteren we "geen dragende platforms" (alleen blokwissel + display), of willen we liften/platforms met het hapering-risico?
6. **Licht en spelers:** mogen spelers in de dungeon fakkels of licht plaatsen (nu verboden door de bescherming), of is duisternis met vaste lichteilanden een ontwerpkeuze?
7. **Sfeer via een dungeonbiome** (gratis geluid, fogkleur, spawns; grof 4×4×4) of alleen via regiotabel en client-code?
8. **Retrofit:** moeten bestaande testwerelden nieuwe dungeonversies krijgen (rebuild-systeem), of volstaat "nieuwe wereld" plus het dev-commando?

---

## Bronnen

- Vanilla 1.21.1 + NeoForge 21.1.252-broncode (lokaal `build/moddev/artifacts/neoforge-21.1.252-sources.jar`): `ChunkGenerator`, `ChunkPyramid`, `Structure`, `StructureStart`, `StructurePiece`, `JigsawStructure`, `TerrainAdjustment`, `Beardifier`, `NoiseChunk`, `WorldCarver`, `LevelChunk`, `Block`, `Display`, `Interaction`, `Entity`, `PistonStructureResolver`, `BiomeSpecialEffects`, `EntityCollisionContext`, `Clientbound/ServerboundCustomPayloadPacket`, NeoForge `PieceBeardifierModifier`, `TicketController`, `EntityTeleportEvent`, `ChunkEvent.Load#isNewChunk`.
- Minecraft Wiki, Structure definition: https://minecraft.wiki/w/Custom_structure (spiegel bekeken: https://wiki.ronlab.site/content/minecraftwiki_en_all_maxi_2025-11/Custom_structure)
- Minecraft Wiki, Jigsaw structure (spiegel): https://wiki.ronlab.site/content/minecraftwiki_en_all_maxi_2025-11/Jigsaw_Structure
- MC-260561 (validatie beard_thin >116): https://bugs-legacy.mojang.com/browse/MC-260561
- MC-266446 (trial chambers, noise-grotten opgelost; carvers Won't fix): https://mojira.dev/MC-266446
- Mojang-feedback "Terrain Adaptation Template Pool Element": https://feedback.minecraft.net/hc/en-us/community/posts/39203733004685-Terrain-Adaptation-Template-Pool-Element-for-Jigsaw-structures
- Display-entity: https://minecraft.fandom.com/wiki/Display, https://minecraft.wiki/w/Template:Nbt_inherit/display_entity/template, https://minecraft.wiki/w/Item_display
- MC-272599 (niet-lineaire teleport-interpolatie): https://bugs-legacy.mojang.com/browse/MC-272599
- Botsing voor display-achtige entities (feedback): https://feedback.minecraft.net/hc/en-us/community/posts/13705418336397-Collision-Entities en https://feedback.minecraft.net/hc/en-us/community/posts/27962304507789-Add-collision-NBT-option-to-display-entities
- Interaction-entity (Paper-API): https://jd.papermc.io/paper/1.21.0/org/bukkit/entity/Interaction.html
- Light-blok: https://minecraft.wiki/w/Light_Block_2 ; Light-emitting blocks: https://minecraft.wiki/w/Light-emitting_blocks
- Biome definition: https://minecraft.wiki/w/Custom_biomes
- NeoForge-docs 1.21.1: https://docs.neoforged.net/docs/1.21.1/datastorage/attachments , https://docs.neoforged.net/docs/1.21.1/networking/payload
- Twilight Forest, `CustomDensitySource` (1.21.1): https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/world/components/structures/CustomDensitySource.java ; `TFStructureStart` (conquered-vlag): https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/world/components/structures/start/TFStructureStart.java ; `ConquerableStructure`: https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/world/components/structures/util/ConquerableStructure.java ; `CustomTerrainBeardifier` en `FinalCastleStructure` (standaardbranch): https://github.com/TeamTwilight/twilightforest/tree/HEAD/src/main/java/twilightforest/world/components
- YUNG's API `YungJigsawStructure`: https://github.com/YUNG-GANG/YUNGs-API/blob/HEAD/Common/src/main/java/com/yungnickyoung/minecraft/yungsapi/world/structure/YungJigsawStructure.java
- L_Ender's Cataclysm (1.20.1-bron, structures): https://github.com/lender544/new1.20.1/tree/HEAD/src/main/java/com/github/L_Ender/cataclysm/world/structures
- Lithostitched, Structure Types: https://github.com/Apollounknowndev/lithostitched/wiki/Structure-Types
- Repurposed Structures changelog (`rs_pieces_spawn_counts`): https://modrinth.com/mod/repurposed-structures-forge/changelog?page=4
- Structure Layout Optimizer: https://modrinth.com/mod/structure-layout-optimizer
- Starlight (lichtengine-herschrijving): https://github.com/PaperMC/Starlight
- Create, `ContraptionCollider`: https://github.com/Creators-of-Create/Create/blob/HEAD/src/main/java/com/simibubi/create/content/contraptions/ContraptionCollider.java
