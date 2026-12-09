# 20 — Codebase: wat de tempelbouw al kan, als basis voor een dungeon-engine

Onderzoek 2026-12-09, alleen lezen. Bronnen in de code:
- **`temple/`** = `P:/Projecten/Java/wt/f4-wint/src/main/java/nl/timtoys/corruptedadventure/temple/` (branch `f4/warden-int`,
  HEAD `d4c16831` met base/sun/ash/unbound; de veil-merge stond daar op het moment van lezen half gestaged).
- **`veil/`** = `P:/Projecten/Java/wt/f4-w1/src/main/java/nl/timtoys/corruptedadventure/temple/veil/` (branch `f4/warden-veil`,
  `f4a7ec05`).
- **`arena/`** = `.../corruptedadventure/entity/warden/arena/` in `f4-wint`.
- Plannen: `wt/f4-wint/docs/plans/fase-4/W0.md`…`W4.md`, `voorlopig-zegelwachters.md`; hoofdrepo
  `docs/plans/structures/engine-case-study.md`, `s0-studio.md`.
- Meetdata: `wt/f4-wint/build/test/server-wint1.log` en `server-wint2.log` (INT-run 2026-12-07, debug-regels van
  `WardenTemplePiece`).

Regelnummers gelden voor de genoemde commits. "Feit" = staat zo in code/doc/log; "afleiding" = eigen conclusie.

---

## Samenvatting

1. De tempels draaien op een kleine, nette gedeelde kern (~1.400 regels): plekkeuze uit de seed (`WardenSites`), één
   structure met één piece per tempel, een geclipt tekenvlak per chunk (`TempleCanvas`), een terreinrok (`temple/blend/`),
   bescherming (`TempleProtection` + 3 mixins) en een blok-snapshot/restore voor de arena (`ArenaSnapshot`).
2. Daarboven zit ~4.400 regels per-tempel code (76 %), in **vier verschillende codeerstijlen**, zonder gedeelde bouwstenen:
   zuilen, bogen, steunberen, zegelvloeren, kolossen, strata, verval en ruis zijn per tempel opnieuw geschreven.
3. Determinisme is goed geregeld (alles een pure functie van positie + seed, chunkvolgorde maakt niet uit), en de
   tempelcode zelf is goedkoop: 1–6 ms gemiddeld per chunk, < 1 s per hele tempel (logs). De bekende stilstanden komen van
   generator-hoogtevragen per kolom (W3: ~40 s, opgelost) en van het synchroon genereren van veel chunks.
4. Harde grens: alles binnen **112 blokken** van het midden (`TempleLayout.MAX_REACH`). Sluier en Zon zitten met arena +
   rok al op 111. Een dungeon vóór de tempel past daar niet bij; ónder de tempel (verticaal) wel.
5. Er is geen begrip "kamer", "gang", "zone", "staat" of "encounter"; één arena, één beeld, precies vier sokkels, één
   uitgang. Geen block entities (loot, spawners), geen spawns (structure zet monsters uit), geen mechanismen buiten
   sokkels en poorten; zuigers en explosies worden door de bescherming geweigerd.
6. Herbruikbaar als fundament: canvas, site-transform, plekkeuze, blend, bescherming, snapshot/restore, arena-runtime,
   en het patroon "plan-klasse gedeeld door generator, gevecht en tests" (Veil/Ash/Unbound).
7. Voorstel: een gelaagde engine (plek → graaf → ruimtelijke layout → generatie-ruggengraat → module-bouwers → stijlrollen
   → verval/blend → interactie/staat → validatie + studio). De grootste open keuze is de ruggengraat: één piece met een
   plan-index, één piece per module, of meerdere gekoppelde structures per grens.

---

## 1. Architectuur nu

### 1.1 Pijplijn: van plek tot blokken (feit)

| # | Stap | Waar | Wat er gebeurt |
|---|---|---|---|
| 1 | Placement | `temple/structure/WardenSitePlacement.java:31-34` | Precies één chunk per wereld: de chunk van `WardenSites.spot(kind, seed)`. Geen spacing/salt; eigen `StructurePlacementType`. |
| 2 | Plek (x, z, facing) | `temple/WardenSites.java:41-49` → `TempleDesign.locate` (`temple/TempleDesign.java:27-29`) | Eén keer per wereld berekend en in een `ConcurrentHashMap` gecachet (bewust geen `computeIfAbsent`: een zoeker kan lang duren). Leeg bij `ServerStoppedEvent` (`:32-38`). |
| 2a | Standaardplek | `temple/SpotContext.java:63-66`, `:41-56` | Geseede hoek, bisectie (24 stappen) naar het punt waar `RingLayout.effectiveDistance` de grensstraal raakt; front kijkt naar het wereldmidden. |
| 2b | Eigen zoekers | `veil/VeilSiteFinder.java:25-47`; `temple/ashsworn/AshswornTemple.java:75-85` | Sluier: tot 3 × 96 kandidaten langs de grens, elk tot 25 hoogtemonsters (vlak en droog). Asgezworene: dichtstbijzijnde hoefijzerkloof via `IslandField`. Zon en Ontbonden: standaardplek. |
| 3 | Hoogte (origin y) | `TempleDesign.originY` (`:32-34`); overrides in `veil/VeilCloisterDesign.java:83-92`, `ashsworn/AshswornTemple.java:88-103`, `unbound/ChainedPitTemple.java:128-139`, `sun/SunTemple.java:91-95` | Generatorhoogte (`getBaseHeight`, noise-only). Drie tempels nemen de **mediaan** van 7–16 monsters (zelfde patroon, drie keer geschreven). |
| 4 | Structure start | `temple/structure/WardenTempleStructure.java:35-42` | Alleen in een `RingChunkGenerator`-overworld (`:36`); maakt `WardenSite` (origin + facing) en **één** `WardenTemplePiece` met de wereld-bounds van de hele tempel. |
| 5 | Per chunk | `temple/structure/WardenTemplePiece.java:46-52` | `postProcess` krijgt de chunk-box en roept `kind.temple().build(new TempleCanvas(...clip = chunk...))`; meet de tijd (debug-log `:51`). |
| 6 | Tekenvlak | `temple/TempleCanvas.java:39-57` | Clip = chunk ∩ bounds ∩ wereldhoogte; schrijven in lokale coördinaten, `set` roteert de state mee (`:86-91`), vlaggen zonder buurupdates (`:26`). |
| 7 | Ontwerp | `TempleDesign.build` (`:21`) | Eerst terrein (`TempleBlend.apply`, eigen kloof/put/massief), dan de tempel, dan de sokkels. |
| 8 | Runtime | `arena/WardenArenas` (SavedData), `arena/WardenArena.java` | Arena bestaat vanaf serverstart op de natuurlijke plek (`WardenArenas.ensureNatural`), los van of de chunks al gegenereerd zijn. Beeld wordt bij laden gespawnd (`WardenArena.tickIdle`, `:522`). |

Worldgen-JSON: `src/main/resources/data/corruptedadventure/worldgen/structure/<kind>_temple.json` — `step:
top_layer_modification`, `terrain_adaptation: none`, `spawn_overrides` monster/creature `[]` met `bounding_box: full`;
`structure_set/<kind>_temple.json` met placement `corruptedadventure:warden_site`. Registratie in `registry/ModWardens`
(structure type, piece type `warden_temple`, placement type). Koppeling soort → ontwerp: `WardenKind.define(new
WardenDefinition(entity, memoizedTemple))` (`entity/warden/WardenDefinition.java:15-16`).

`RingChunkGenerator` (`worldgen/chunk/RingChunkGenerator.java`, 279 r.) heeft **geen** tempelhaak: de structure vraagt
alleen `dimension()` (`:93`); de vanilla-`Beardifier` (`:103`) doet niets omdat `terrain_adaptation` `none` is. Bomen
worden geweerd via `mixin/TempleTreeMixin.java:21-28` → `temple/TempleTreeClearance.java:30-39` (`WardenSites.keptClear`,
marge 3–11 blokken met ruis; dood hout mag tot de muur).

### 1.2 Hoe chunks en pieces gebouwd worden (feit)

- **Eén piece per tempel**, bounding box = hele `layout.bounds` incl. rok (`WardenTemplePiece.java:27-31`). Vanilla roept
  `postProcess` aan voor elke chunk die die box raakt; het ontwerp krijgt dus 72–225 keer een canvas met een andere clip.
- Het ontwerp loopt alleen over de kolommen van de clip (`TempleCanvas.columns`, `:66-75`) en evalueert per kolom zijn
  hele y-bereik. Er is geen ruimtelijke index: elke chunk loopt alle tempelonderdelen langs (afleiding uit de
  `stateAt`-structuur, bv. `veil/VeilCloisterBlocks.java:29-68`).
- Grond lezen: `canvas.ground(x, z)` = echte wereld, goedkoop, **alleen** kolommen van de eigen chunk (`:136-148`).
  `canvas.surface(x, z)` = generatorhoogte op een raster van 8 blokken, gecachet en geïnterpoleerd (`:161-169`,
  `WardenSites.sampled` `:52-61`), ook buiten de chunk, "een blok of twee ernaast".
- Rotatie: alleen draaien in vier richtingen (`temple/WardenSite.java:15-22`), **geen spiegeling**.
- Buurverbindingen (muren, tralies, trappen) worden niet berekend: elke tempel zet ze zelf (`veil/VeilCloisterBlocks.java:314-319`,
  `:372-377`; `unbound/ChainedPitShape.java:62-67`). W0 noemt dit expliciet als valkuil.
- `/ca warden build <kind>` bouwt dezelfde tempel in één keer met clip = hele tempel op de plek van de speler
  (`command/WardenCommand.java:124-140`); dan werkt `canvas.ground` overal.

### 1.3 Determinisme (feit + afleiding)

- Contract in `TempleDesign.java:16-21`: `build` is een pure functie van de positie (en `canvas.random`), "never of what an
  earlier call did"; chunks komen in willekeurige volgorde.
- `canvas.random(x, y, z)` = Xoroshiro op wereldpositie ^ seed (`TempleCanvas.java:176-179`).
- De **gebouwen zelf zijn seed-onafhankelijk**: `VeilCloisterBlocks.noise` (`veil/…Blocks.java:547`), `SunTempleShape.hash`
  (`sun/SunTempleShape.java:190`), `ChainedPitLayout.hash` (`unbound/ChainedPitLayout.java:210`, "the same in every world")
  hashen alleen lokale coördinaten. Alleen de Asgezworene gebruikt de seed (`AshswornNoise(canvas.seed())`) en de blend
  gebruikt `seed ^ origin` (`blend/TempleBlend.java:45`). Wat per wereld verschilt: plek, hoogte, rotatie, terreinrok.
- Afleiding: een dungeon met een **seed-afhankelijke indeling** is nieuw terrein. Het plan moet dan één keer per wereld
  worden afgeleid (cache zoals `WardenSites.SPOTS`, of opgeslagen in de structure start), anders rekent elke chunk het
  opnieuw uit.
- Grensgeval: features van buurchunks kunnen ná de tempel nog in een tempelchunk schrijven. Voor bomen is dat met
  `TempleTreeMixin` opgelost; voor ondergrondse features (erts, geodes, lavameren, druipsteen) bestaat niets (afleiding:
  relevant zodra er ondergrondse ruimtes zijn).

### 1.4 Grootte-limieten (feit)

`TempleLayout.MAX_REACH = 112` (`temple/TempleLayout.java:25-26`, "Vanilla references a structure from at most 8 chunks
away from its start chunk"), afgedwongen in de constructor (`:37-39`). Verticaal is er geen grens.

| Tempel | Arena Ø | Bounds (lokaal, x / z) | y-bereik bounds | Bron |
|---|---|---|---|---|
| Sluierklooster | 39 (hof), muur 47 | ±78 / **±111** (geul) | −24 … +42 | `veil/VeilCloisterLayout.java:41-47`, `veil/VeilCloisterDesign.java:52-53` |
| Zon | 47 | **±111** (EXTENT 70 + rok 41) | −40 … +90 | `sun/SunTemple.java:39-42, 62-64`; `sun/SunTempleShape.java:31-35` |
| Asgezworene | 55 | ±63 / −63 … +74 (weg; W3: ~127 × 137) | −48 … +64 | `ashsworn/AshswornTemple.java:34-62` |
| Geketende Put | 63 | ~±85 | −400 … +64 (put tot de void) | `unbound/ChainedPitTemple.java:29-70` |
| Placeholder | 31 | ±57 / −57 … +64 | −32 … +40 | `temple/placeholder/PlaceholderTemple.java:29-41` |

Twee tempels gebruiken het horizontale budget al volledig. Een "honderd+ blokken"-dungeon past in hetzelfde budget alleen
als hij **onder of in** de tempelvoetafdruk ligt, of als de rok kleiner wordt.

### 1.5 Generatietijden

**Uit de logs (feit, eigen telling van de `WardenTemplePiece`-debugregels):**

| Tempel | Chunks | Totaal `postProcess` | Gem. per chunk | Max per chunk | Log |
|---|---|---|---|---|---|
| Sluier | 72 | 83 ms | 1,2 ms | 10,2 ms | wint1 |
| Zon | 224 / 225 | 747 / 826 ms | 3,3 / 3,7 ms | 31,5 / 38,5 ms | wint1 / wint2 |
| Asgezworene | 90 | 113 / 137 ms | 1,3 / 1,5 ms | 6,5 / 17,7 ms | wint1 / wint2 |
| Ontbonden | 132 | 690 / 780 ms | 5,2 / 5,9 ms | 38,2 / 29,0 ms | wint1 / wint2 |

In dezelfde runs staan vijf `Can't keep up!`-waarschuwingen per log (3–25 s achter), telkens tijdens de forceload-sweeps
van het testscript (3 × 3-chunkblokken, synchroon op de serverthread).

**Uit de rapporten (feit):**
- W2: 225 chunks rond de Zon-tempel koud in 38 s; kaal terrein 121 chunks in 23 s; "de eerdere stilstand is weg"
  (W2.md:45).
- W3: `canvas.surface()` per kolom liet de server ~40 s hangen (client time-out); opgelost door `canvas.ground` en een
  `Sink.support` die de echte wereld leest (W3.md:49-50; code-commentaar `ashsworn/AshswornTemple.java:189-190`).
- W0: placeholder met rok, 72 chunks, 97 ms samen, max 23 ms per chunk (W0.md:50).
- Opgave in deze opdracht: Asgezworene ~18 s stilstand, Zon +6 s op 225 chunks. Die getallen heb ik in de repo en logs
  niet teruggevonden; ze zijn hier als opgave overgenomen.

**Afleiding:** de tempelcode zelf kost minder dan 1 s per tempel en is niet de hoofdpost. De dure dingen zijn (1)
generatorvragen per kolom (`getBaseHeight` = een hele noise-kolom), (2) plekzoekers die bij de eerste vraag honderden
tot duizenden van die vragen doen (Sluier: tot 3 × 96 × 25 monsterposities), en (3) het genereren van veel chunks synchroon op de
serverthread (forceload, teleport). Diepe uitsparingen (put tot −400) kosten vooral in licht/heightmaps, niet in
`postProcess`. Les voor een dungeon: lees de wereld in de eigen chunk, vraag de generator alleen op een grof raster, en
reken het plan één keer uit.

### 1.6 Bescherming (feit)

- `temple/TempleProtection.java:30-138`: in survival geen breken/plaatsen (ook multi-place), geen item-gebruik op
  tempelblokken (het **blok** houdt zijn eigen gebruik: deuren, hendels en sokkels werken, `:75-82`), emmers geweigerd
  (`:85-98`), explosies halen tempelblokken uit hun lijst (`:100-102`), **zuigers geweigerd** zodra ze iets beschermds raken
  (`:104-116`), geen mob-griefing in of naast de tempel (`:118-125`), geen boom-/paddenstoelgroei (`:133-137`).
  Creative mag alles. Configureerbaar (`[wardens] protectTemples`).
- Mixins: `TempleFluidMixin` (vloeistof van buiten stroomt niet naar binnen), `TempleDispenserMixin` (dispenser van
  buiten werkt niet in de tempel), `TempleTreeMixin` (zie 1.1).
- Opzoeken: `WardenArena.protects` loopt de `layout.protect`-boxen af (gecachet als wereld-boxen, `arena/WardenArena.java:615-626`);
  `WardenArenas.protects` loopt alle arena's af. `protect` is "alleen de tempel"; de rok is gewoon land.

### 1.7 Restore en arena-runtime (feit)

- Ontwaken (`arena/WardenArena.java:260-291`): deelnemers = survival-spelers binnen `inArena`; snapshot van alle
  `layout.restore`-boxen + poortboxen (`:281`); poorten vullen met de gesloten state, alleen waar vervangbaar (`:297-320`);
  wie in een poort stond, wordt naar binnen geschoven.
- `arena/ArenaSnapshot.java`: per box een palet + `int[]` (x snelst, dan y, dan z) + block-entity-NBT (`:52-76`); opgeslagen
  met het level (`:135-158`), dus een herstart midden in een gevecht verliest niets. Herstel gespreid
  (`restoreBlocksPerTick`, standaard 2000; max. 20 scans per wijziging), poorten eerst, elke box van onder naar boven,
  vallende blokken en entities met tag `corruptedadventure.warden_temp` weg, sokkels leeg terug (`:87-133`).
- Uitworp, credit, bossbar, HP-schaling, gesyncte "waarden" naar de client (payload `warden_arena`) zitten in
  `WardenArena`; het gevecht zelf verandert blokken rechtstreeks via per-wachter klassen (`VeilCollapse`,
  `SunArenaChanges`/`SunDunes`, `AshswornArenaChanges`, `UnboundArenaScript`), die de **plan-klasse van de tempel** lezen
  (bv. `VeilCloisterLayout.inCollapseStrip`, `AshswornArenaPlan.isChannel/isBridge`, `ChainedPitLayout.partAt`).
- Geen chunk tickets tijdens een gevecht (alleen GameTests forceren chunks, `gametest/SealWardenGameTests.java:222`).

### 1.8 Validatie en kijklus nu (feit)

- Unit tests op de **pure vorm**, zonder wereld: `SunTempleShapeTest` heeft een BFS-"loper" (stap max. 1 op/neer, 2 hoog
  vrij; `:23`) en toetst de route boven → hal → arena → kloof (`:47`) en dat de arena alleen via de poorten opent (`:57`);
  `ChainedPitLayoutTest.theWholeArenaCanBeWalkedFromTheGate` (`:27`); `AshswornArenaPlanTest` (sokkels/bruggen/kanalen);
  `BlendProfileTest`.
- GameTests per wachter; screenshots via `/ca warden tp` + `client.sh shot` (`build/test/shots/W*-report/`).
- De fotostudio (S0, hoofdrepo `command/studio/`) kan een warden-tempel **niet** in de studiodimensie zetten:
  `WardenTempleStructure.findGenerationPoint` geeft niets buiten een `RingChunkGenerator`-overworld (`:36`), en
  in-situ zou hij op de natuurlijke plek landen. Tempels zijn tot nu toe in-situ gefotografeerd.

---

## 2. Herbruikbaarheid

### 2.1 Generieke onderdelen (feit: regels; afleiding: oordeel)

| Onderdeel | Regels | Wat het is | Voor een dungeon |
|---|---|---|---|
| `TempleCanvas` | 197 | geclipt, geroteerd tekenvlak; `set/fill/air/place/get/ground/surface/random/columns` | **Direct bruikbaar** als laagste schrijflaag. Mist: block entities (loot, spawners), spiegelen, een lokale sub-transform per kamer, een "verbindingen"-pass. |
| `WardenSite` | 82 | lokaal ↔ wereld voor blokken, `Vec3`, boxen; NBT | Direct bruikbaar; per kamer een tweede (geneste) transform nodig. |
| `SiteSpot`, `SpotContext`, `HeightContext` | 136 | grensmeetkunde, geseede random, generatorhoogtes, `islands()` | Bruikbaar voor de grens- en poortplek. Mist: ondergrondse info (rots, aquifer, grotten). |
| `WardenSites` | 93 | seed → plek-cache, hoogte-cache op raster, `keptClear` | Patroon herbruikbaar voor een plan-cache per (seed, soort). `keptClear` uitbreiden naar 3D-volumes voor ondergrondse features. |
| `TempleDesign` / `TempleLayout` | 100 | contract + maten (1 arena, 1 beeld, **precies 4** sokkels, poorten, restore, protect, exit) | Contract bruikbaar voor de **arena**-module; voor een dungeon te smal (geen kamers/zones). |
| `blend/` (`TempleBlend`, `BlendStyle`, `BlendProfile`, `BlendNoise`, `Footprint`) | 382 | rok van tempel naar land: hellingen in eigen aardlagen, terrassen, wal, puin, begroeiing; `foundation`, `clearAbove`, `crumbled` | **Direct bruikbaar** voor alles wat bovengronds aansluit (poort, ingang, ingestorte schachten). `crumbled` is een generiek vervalmasker. `Footprint` kent alleen `or` (geen aftrek/doorsnede). Kolom-georiënteerd: niets voor ondergrondse ruimtes. |
| `structure/` (placement, piece, structure) | 141 | één chunk per wereld, één piece | Patroon bruikbaar; aan `WardenKind` (4 waarden) en de ring-overworld gekoppeld. |
| `TempleProtection` + 3 mixins | 138 + ~90 | volledige tempelbescherming | Bruikbaar; voor puzzels uitzonderingen nodig (zuigers, explosies, eigen mechanismen). |
| `ArenaSnapshot` | 180 | volume-snapshot + gespreid herstel + NBT | **Generiek** (package-private). Bruikbaar voor kamer-resets; voor grote volumes zwaar (1 int per blok in SavedData). |
| `WardenArena(s)` | 915 | wekken, poorten, deelnemers, uitworp, credit, bossbar, sync-waarden, idle-beeld | Bruikbaar voor de bossarena; het **patroon** (SavedData per level, trigger via `isInArena`, gesyncte waarden) is het model voor dungeon-zones. |
| `PlaceholderTemple` | 97 | minimale `TempleDesign` + voorbeeld | Voorbeeld/sjabloon. |

Totaal gedeeld ~1.400 regels (`temple/` root 797 + `blend/` 382 + `structure/` 141 + placeholder 97); daarnaast `arena/` 1.095.

### 2.2 Per tempel hardgecodeerd (feit)

| Tempel | Bestanden (regels) | Plan-klasse | Bouwstijl | Eigen terrein |
|---|---|---|---|---|
| Sluier | `VeilCloisterBlocks` 552, `Design` 168, `Layout` 73, `Gully` 125, `Outworks` 141, `SiteFinder` 71 = **1.130** | `VeilCloisterLayout` (constanten + `isPillarSpot`, `inCollapseStrip`, `pitStepTop`) | `stateAt(x,y,z) → BlockState\|null`, een grote beslisboom (`:29-68`) | geul (`VeilGully`), aardverschuiving, buitenwerken |
| Zon | `SunTempleShape` 707, `SunTemple` 202 = **909** | constanten in `SunTempleShape` | `at(x,y,z) → Cell` (**rol-enum**, `:72`, `:214`), Cell → BlockState in `SunTemple.state` (`:163-184`) | rotsmassief, kronkelkloof, strata op wereld-y (`:190-201`) |
| Asgezworene | `Shape` 578, `Temple` 208, `Surroundings` 205, `ArenaPlan` 119, `Gorge` 74, `Noise` 61 = **1.245** | `AshswornArenaPlan` (+ test) | kolomschrijver met `Sink` (`set/ground/support`, `:23-33`) in eigen frame (u, w = −z, y − 1) | uitlopers, puinwaaiers, oude weg, twee blend-stijlen (verbrand/begroeid) |
| Ontbonden | `Shape` 502, `Terrain` 283, `Layout` 222, `Temple` 145 = **1.152** | `ChainedPitLayout` (`Part`, `Column`, `columnAt`, `partAt`; + test) | `stateAt` (`:45`) + imperatieve terreinsnijder die de wereld leest (`ChainedPitTerrain.cut`, `:62-89`) | put tot de void, scheuren, losse brokken, richels, strata |

Totaal ~4.440 regels, 76 % van het `temple/`-package.

### 2.3 Vier codeerstijlen naast elkaar (afleiding)

| Stijl | Waar | Voordeel | Nadeel voor een engine |
|---|---|---|---|
| A. Veld → `BlockState` | Sluier, Ontbonden-gebouwen | puur, volgorde-onafhankelijk, makkelijk te clippen | volgorde/voorrang zit in `if`-ketens; elk blok loopt de hele keten af; palet zit in de vorm |
| B. Veld → rol (`Cell`) → palet | Zon | vorm en materiaal gescheiden; testbaar **zonder Minecraft-bootstrap** (BFS-test werkt op `Cell`) | rollen zijn per tempel; geen gedeelde rollenset |
| C. Kolomschrijver (`Sink`) | Asgezworene | per kolom één keer hoek/afstand rekenen; funderingen en grond natuurlijk | imperatief: volgorde binnen een kolom telt; lastiger te testen |
| D. Wereldlezer (terrein) | `TempleBlend`, `ChainedPitTerrain`, `VeilGully` | past zich aan het echte land aan | alleen eigen chunk; niet puur testbaar zonder wereld |

Een engine moet hier één keuze in maken; B (rollen) + D (terrein apart) is wat de Zon al doet en het best te valideren.

### 2.4 Duplicatie: patronen die zich herhalen (feit: plekken; afleiding: generaliseerbaar)

| Patroon | Sluier | Zon | Asgezworene | Ontbonden | Generaliseerbaar als |
|---|---|---|---|---|---|
| Zegelvloer (ringen, stralen, runen, oog) | `floor` `:109` | `floorPattern` `:277` | `paving` `:100-142` | `floor` `:172` | `RadialSeal(rings, rays, runes, accent)` |
| Zuil (voet, schacht, kapiteel, afgebroken) | `arcade` `:322-338` | `pillar` `:312` | `pillar` `:148-179` | masten `:295` | `Pillar(profile, height, broken)` |
| Bogen / arcade / galerij | `gallery` `:187-252` | zuilengang terras | arcade 20 hoog | galerijen op bogen | `Arcade(bay, springer, levels)` |
| Steunberen | `buttress` `:381-403` | `buttress` `:697` | uitlopers/steunberen | — | `Buttress(rhythm, depth, stepBack)` |
| Kolossen/beelden | nissen met beelden `:286-312` | `colossus` `:562` | `colossus` `:333` | — | `Colossus(pose, size, damage)` |
| Poort + poortgebouw/toren | klokkentoren | gevel, poort Z/N | twee kroontorens | poortgebouw `:380` | `Gate(width, height, closer, towers)` |
| Trappen (vluchten, getrapte treden) | puttrappen | `sideStair`, `wallStairs` | tribunes | ophaalbrug | `Stair(straight, landing, spiral)` |
| Verval (bres, kroon, instorting) | `ruin`, `bay`, `crumbled` | gevallen zuil | `collapse`, 4 instortingen | gebroken mast | één `Decay`-veld per kamer |
| Corruptie-ader | `corruption` `:162` | `VEIN`-cel | witte ader `:126-129` | corrupt naar de rand | `CorruptionVein(seed, from, to)` |
| Strata / aardlagen | — (blend) | `strata` `:190-201` | `dressed` | `ChainedPitTerrain.strata` `:138` + blend `reshape` | één `Strata`-functie op wereld-y |
| Licht (lantaarns, braziers, froglights) | zielslantaarns | `LAMP`-cel | braziers, kampvuren | lampen | `LightRule(spacing, kind)` |
| Hash/ruis | `noise` `:547` | `hash/noise` `:190-197` | `AshswornNoise` | `noise/hash` `:191-210` + `ChainedPitShape.hash` | één `DungeonNoise` (5 implementaties nu, + `BlendNoise`) |
| Mediaan-origin y | `:83-92` | — | `:88-103` | `:128-139` | `HeightContext.median(samples)` |
| Muur/tralie-verbindingen | `wallPiece`, `bars` | — | — | `joinsWall`, `side` | automatische verbindingen-pass |

### 2.5 Wat goed werkt en behouden moet blijven (afleiding)

1. **Plan = één bron** voor generator, gevecht en tests (Sluier, Asgezworene, Ontbonden). Voor een dungeon: hetzelfde
   plan voedt bouw, puzzels/encounters, kompas (fase 5) en validatie.
2. **Pure functies van positie** maken chunkvolgorde irrelevant en tests zonder wereld mogelijk.
3. **Grond uit de eigen chunk, generator alleen op raster** (de 40 s-les uit W3).
4. **Runtime-spawn van het beeld** (niet bij worldgen) en **snapshot/restore** als generieke "reset".
5. `TempleBlend` als gedeelde, goed geteste overgang naar het land.

---

## 3. Beperkingen voor een dungeon (wat ontbreekt)

| Eis | Wat er nu is | Wat ontbreekt | Gewicht |
|---|---|---|---|
| **Meerdere kamers** | `Footprint.or`, één monolithisch `build` per soort | begrip kamer/gang/zone; plan-object; ruimtelijke index; aftrekken/doorsnijden (CSG); per-kamer transform; voorrangsregels tussen kamers | hoog |
| **Ondergronds** | `blend.foundation`, `clearAbove`, `TempleFluidMixin` | omhulling (grotten, aquifers, lava rondom dichtzetten); weren van ondergrondse features van buurchunks; ondergrondse plekanalyse (rotsdikte, grondwaterpeil); geen `terrain_adaptation` | hoog |
| **100+ blokken** | 112 horizontaal, verticaal vrij | budget is bij Sluier/Zon al op; groter = meerdere structures of verticaal bouwen | hoog |
| **Meerdere verdiepingen** | canvas kan elke y | verdiepingsbegrip (vloerhoogtes, schachten, trappen tussen lagen); studio-doorsneden bestaan wel (`StudioFloors`) | middel |
| **Interactieve elementen** | sokkel, poorten (dicht bij wekken, open na restore), gesyncte arena-waarden | deuren/hendels/sleutels/shortcuts/vallen als data; staat per dungeon (SavedData); triggers; resets per kamer; uitzonderingen in de bescherming (zuigers, explosies) | hoog |
| **Mobs/spawns** | monsters uit in de hele bounds (`spawn_overrides`); beeld via runtime | encounter-systeem (wie, wanneer, hoeveel, schaal per speler, reset); of spawners/`piece`-spawns; chunk-load tijdens encounters | hoog |
| **Licht** | ad-hoc lichtbronnen per tempel | lichtregels als rol; validatie op donkere loopvlakken (staat in case study §4, niet gebouwd) | middel (hoog als spawns aan gaan) |
| **Loot / block entities** | snapshot kan block entities terugzetten | canvas kan geen block entity/loot table zetten; geen kisten/spawners/kaders | middel |
| **Multiplayer-staat** | arena per wereld, `SealProgress` per speler | keuze per wereld vs per speler voor deuren/shortcuts; wat als speler 2 later komt | middel (ontwerp) |
| **Seed-variatie** | gebouwen identiek per seed | seed-afhankelijke graaf/layout (als gewenst) + plan-cache | middel (ontwerp) |
| **Kijklus** | in-situ shots, BFS-tests per tempel | studio-modus voor tempels/dungeons; generieke validators; tijdsbudget per chunk als test | middel |
| **Spiegelen** | alleen rotatie | spiegelen van kamers (variatie zonder extra code) | laag |

Concreet over de grens van 112 (afleiding): vanilla zoekt structure-starts binnen 8 chunks; een piece-box mag daar niet
buiten. Dat geldt ook voor een aanpak met meerdere pieces of jigsaw (case study §4: jigsaw max. 20 diep en 128 blokken van
het midden). Groter dan ~224 × 224 vraagt dus **meerdere structure-starts** die elkaar kennen.

Concreet over ondergronds (afleiding): de tempel bouwt in `top_layer_modification`, ná grotten en aquifers; overschrijven
gaat dus vanzelf goed, maar (1) blootgelegde aquifer-vloeistof naast een kamer blijft "hangen" tot een buurupdate
(`TempleFluidMixin` houdt instroom van buiten tegen, maar alleen binnen `protect`), (2) features van een buurchunk kunnen
later nog in de kamer schrijven, (3) een grot kan dwars door een muur lopen: er is geen "minimaal N blokken schil" regel.

Concreet over interactie en bescherming (feit): blokken behouden hun eigen gebruik (`TempleProtection.java:75-82`), dus
hendels/knoppen/deuren werken al; zuigers die iets beschermds raken worden geweigerd (`:104-116`) en explosies laten
tempelblokken staan (`:100-102`). Puzzels met zuigers of TNT vragen dus een eigen uitzondering of eigen blokken.

---

## 4. Voorstel in hoofdlijnen: lagen van een dungeon-engine

```
 L0 Plek            seed + grens → poortplek, ingang, diepte          (hergebruik: SpotContext, WardenSites)
 L1 Graaf           kamers + verbindingen + sloten/sleutels           (nieuw)
 L2 Ruimtelijk      graaf → 3D-boxen/vormen op verdiepingen           (nieuw)
 L3 Ruggengraat     plan → structure(s)/pieces → per-chunk aanroep    (hergebruik: structure/, TempleCanvas)
 L4 Modules         kamer, gang, trap, brug, poort, arena, schacht    (extractie uit de 4 tempels)
 L5 Stijlrollen     rol → BlockState per ring/grens, verwering        (generalisatie van Zon-Cell)
 L6 Verval/blend    verval-, corruptie- en strataveld; terreinrok     (hergebruik: blend/, crumbled)
 L7 Interactie      zones, triggers, deuren, encounters, resets       (hergebruik: WardenArena, ArenaSnapshot)
 L8 Validatie       graaf- en voxeltoetsen, tijdsbudget, studio       (generalisatie van de BFS-tests, S0)
```

Elke laag produceert een **onveranderlijk** resultaat dat de volgende leest; L0–L2 zijn pure functies van (seed, grens)
en daarmee één keer per wereld te berekenen; L3–L6 draaien per chunk; L7 draait op de server tijdens het spelen.

### L0 — Plek

- **Hergebruik:** `SpotContext.onBoundary/inward/random/surface/floor/islands`, `WardenSites`-cache, `AshswornGorge`,
  `VeilSiteFinder` (als voorbeelden van zoekers).
- **Nieuw:** behalve (x, z, facing) ook de **verticale** kenmerken: diepte tot vaste rots, zeeniveau/aquifer-risico,
  hoogte van de kloofbodem; en de plek van de **poort** (de overgang naar de volgende ring) los van de arena.
- **Opties:**
  - *a. Eén ankerpunt* (zoals nu), dungeon relatief eraan. + simpel, kompas wijst één punt aan. − de dungeon moet zich
    naar het terrein van dat punt voegen.
  - *b. Ankerpunt + routepunten* (ingang ring N, arena, poort ring N+1), elk met eigen terreincheck. + "echte poort"
    naar de volgende ring; dungeon kan de grens kruisen. − meer generatorvragen; meerdere structures nodig als de punten
    verder dan ~200 blokken uit elkaar liggen.
- **Aandacht:** zoekers lopen bij de eerste `spot()`-vraag, mogelijk op een worldgen-thread; hou het aantal
  `getBaseHeight`-vragen begrensd (Sluier: tot 3 × 96 × 25 = 7.200 monsterposities met elk 1–2 vragen, per kolom
  gecachet, in het slechtste geval).

### L1 — Graaf

- **Nieuw.** Knopen: ingang, voorhof, hal, puzzelkamer, schatkamer, rustpunt, shortcut-deur, mini-encounter,
  voorkamer, bossarena, poort. Kanten: gang, trap, brug, val/drop (eenrichting), deur, slot (+ sleutel), shortcut
  (alleen van één kant te openen).
- **Opties:**
  - *a. Vaste graaf per grens* (met de hand ontworpen, als data in Java). + volledig te ontwerpen pacing; makkelijk te
    sparren en te testen. − elke wereld dezelfde volgorde (net als de tempels nu).
  - *b. Vaste ruggengraat + variabele zijtakken* (seed kiest uit een paar varianten per knoop). + herkenbaar én per wereld
    iets anders. − meer validatiewerk.
  - *c. Grammatica-generatie* (missie-graaf uit regels). + veel variatie. − moeilijk te sturen naar "Elden Ring-niveau";
    hoog risico op saaie of kapotte dungeons; zwaar te valideren.
- **Afleiding:** omdat er per grens precies één dungeon is, levert variatie per seed weinig op voor één speler; a of b
  ligt dichter bij hoe de tempels nu ontworpen worden (plaat → bouw → teststop).

### L2 — Ruimtelijke layout

- **Nieuw.** Zet elke knoop om in een volume (box, cirkel, vrije `Footprint` + y-bereik + verdieping) en elke kant in een
  route (gang/trap/brug) met poortjes op de kamerwanden. Uitvoer: een `DungeonPlan` (records: kamers, verbindingen,
  zones, sockets voor licht/loot/spawns/props).
- **Opties:**
  - *a. Handgelegde skeletten in lokale coördinaten* (zoals `VeilCloisterLayout`, nu per kamer). + volledige controle,
    makkelijk te testen; past bij de huidige werkwijze. − elke dungeon is veel handwerk in constanten.
  - *b. Rooster-plaatsing met backtracking* (grof 3D-rooster, bv. cellen van 4–8 blokken, A* voor gangen). + kamers
    passen zich aan elkaar aan; verdiepingen vanzelf. − vreemde vormen als regels ontbreken; meer code.
  - *c. Terrein-gestuurd* (de kloof/put/geul bepaalt de vorm, zoals nu Asgezworene en Ontbonden). + "speelt met de
    omgeving"; uniek per grens. − sterk per grens, weinig hergebruik.
- **Randvoorwaarde (feit):** alles binnen 112 van het ankermidden per structure; verticaal vrij. **Afleiding:** een
  dungeon die **onder** de tempel/arena afdaalt (of eruit omhoog klimt) blijft binnen het budget zonder nieuwe
  ruggengraat.

### L3 — Generatie-ruggengraat (de grootste technische keuze)

| Optie | Hoe | Voor | Tegen |
|---|---|---|---|
| **A. Eén piece + plan-index** (uitbreiding van nu) | `WardenTemplePiece` blijft; `build` vraagt het plan welke modules de chunk-clip raken en tekent alleen die | minste nieuwe code; alle huidige tempels blijven werken; determinisme bewezen | één grote box: `postProcess` voor elke chunk erin; spawn-overrides alleen "full"; 112-grens blijft |
| **B. Eén piece per module** (vanilla-stijl) | `findGenerationPoint` rekent het plan en maakt per kamer/gang een `StructurePiece` met eigen box; plan zit in de structure-start-NBT | vanilla roept alleen raakende pieces aan; `spawn_overrides` met `bounding_box: piece`; plan wordt opgeslagen (geen herberekening); per piece terrain adaptation mogelijk | pieces moeten serialiseerbaar zijn; arena-tempels moeten als "grote piece" mee; 112/128-grens blijft per start |
| **C. Meerdere gekoppelde structures per grens** | `WardenSitePlacement`-achtige placement per sectie (poort, dungeon, arena), alle spots uit één plan-cache | heft de grootte-grens op; secties op eigen terrein; arena-tempels kunnen ongewijzigd blijven | aansluitingen tussen secties moeten exact kloppen; meer placement-code; `/ca warden locate`/kompas moeten weten welk deel |
| **D. Jigsaw met gegenereerde NBT** | engine schrijft `.nbt`-stukken (datagen), vanilla-jigsaw stelt samen | vanilla-gereedschap (pools, processors, `/place`), studio werkt meteen | strijdig met "alles procedureel in Java" voor terrein-aansluiting (besluit 2026-10-23 geldt voor de bouw, NBT als tussenproduct is een nuance); geen pure positiefuncties meer; 128-grens |

Afleiding: A en B kunnen gecombineerd (B binnen één start, A voor de bestaande arena als één module); C is alleen nodig
als de dungeon horizontaal groter moet worden dan ~200 blokken.

Gemeenschappelijk voor alle opties:
- **Plan-cache** per (seed, soort), leeg bij serverstop (patroon `WardenSites.register`, `:32-38`).
- Per kamer een **geneste transform** (kamer-lokaal → tempel-lokaal → wereld) en optioneel spiegelen.
- Een **tijdsbudget** per chunk (voorstel ter bespreking: gemiddeld ≤ 10 ms, max ≤ 50 ms; nu 1–6 / ≤ 38 ms).
- **Features weren in dungeonvolumes:** `TempleTreeMixin`-patroon uitbreiden naar alle `ConfiguredFeature`s met een
  oorsprong in een (3D) dungeonvolume, of alleen naar de schadelijke (meren, geodes, druipsteen).

### L4 — Module-bouwers

- **Nieuw door extractie** uit de vier tempels (zie 2.4). Elke module is een pure functie in kamer-lokale coördinaten
  die **rollen** (L5) aflevert, geen blokken: `Room` (vloer, wanden met diepte, plafond/gewelf), `Corridor`, `Stair`
  (recht, bordes, wenteltrap), `Bridge` (Ontbonden), `Gate`/`Portcullis` (generalisatie van `TempleLayout.Gate`),
  `Shaft` (verticale verbinding/drop), `Arcade`, `Pillar`, `Buttress`, `RadialSeal`, `Colossus`, `Niche`, `Brazier`,
  `ChainSpan`.
- **Samenstelling:** vaste volgorde per chunk, bv. *uitsparen → schil → structuur → detail → licht → verval*; latere
  lagen mogen eerdere overschrijven volgens een voorrangstabel. Een **verbindingen-pass** zet muren/tralies/trappen goed
  (lost een terugkerende handfout op).
- **Opties:**
  - *a. Veldmodules (stijl A/B)*: `cell(x, y, z)` per module. + puur, testbaar. − per blok alle modules in de chunk
    vragen (met index meestal weinig).
  - *b. Schrijvende modules (stijl C)*: module tekent zijn eigen box in een chunk-buffer. + snel; natuurlijke volgorde.
    − volgorde-effecten; testen via een buffer i.p.v. een functie.
  - *c. Chunk-voxelbuffer als tussenlaag* (rollen per blok in een array voor de chunk, daarna palet + schrijven). + CSG,
    verbindingen-pass en validators op dezelfde buffer; zelfde buffer werkt in unit tests. − extra geheugen
    (16 × 16 × hoogte per chunk; klein).

### L5 — Stijlrollen per ring

- **Generalisatie van de Zon-`Cell`** (`sun/SunTempleShape.java:72`, `sun/SunTemple.java:163-184`): een vaste rollenset
  (hoofdsteen, secundair, accent, rand/lijst, vloer, vloer-accent, trap/plaat/muur-varianten, licht, corruptie, puin,
  begroeiing, strata) en per grens een palet. De case study (§4) stelt hetzelfde voor ("rollen met gerichte
  overgangen").
- **Verwering als functie van de positie** (onderaan vuiler, bovenaan verweerd) in plaats van losse spikkels.
- **Tweezijdige paletten** op de grens (de Asgezworene doet dit al: verbrand aan de ringkant, begroeid aan de kloofkant,
  `ashsworn/AshswornTemple.java:136-140`): de dungeon kan van ring N naar ring N+1 "verkleuren" naarmate je de poort
  nadert.
- **Opties:** palet als Java-record (zoals `BlendStyle`) vs. data-driven JSON (datapack). Java: compiletijd-controle,
  past bij huidig. JSON: tweakbaar zonder build, maar blocknamen pas in-game gecontroleerd.

### L6 — Verval, corruptie en blend

- **Hergebruik:** `TempleBlend` voor elke plek waar de dungeon het maaiveld raakt (ingang, ingestorte schacht, poort),
  `crumbled` als vervalmasker, `foundation`/`clearAbove`.
- **Nieuw/gedeeld:** één `DungeonNoise` (vervangt 5 implementaties + `BlendNoise`), één `Strata` (vervangt 3), een
  **vervalveld** per kamer (0 = gaaf, 1 = ruïne; dragende delen blijven het langst), een **corruptieveld** dat naar de
  poort van ring 5 (of naar de "wond" van de dungeon) toeneemt, en een **omhulling** voor ondergrondse kamers (schil van
  N blokken in de lokale rots, aquifer/lava ernaast dichtzetten).
- **Optie seed:** verval/corruptie seed-afhankelijk (zoals Asgezworene) of vast per wereld (zoals de rest). Seed geeft
  variatie maar maakt screenshots en teststops per seed anders.

### L7 — Interactieve elementen en staat

- **Hergebruik:** `WardenArena` voor de bossarena (ongewijzigd), `ArenaSnapshot` voor kamer-resets, het
  `WardenArenas`-patroon (SavedData per level, natuurlijke instanties bij serverstart), de gesyncte "waarden" naar de
  client (geen nieuwe payload nodig voor eenvoudige toestanden), `TEMPORARY_TAG` voor tijdelijke entities.
- **Nieuw:** `DungeonInstance` (SavedData) met **zones** uit het plan: trigger-volumes (binnenkomen/verlaten), deuren
  en shortcuts (open/dicht, als blokwissel zoals de poorten), hendels/knoppen (blokgebruik mag al), sloten met
  sleutelitems, vallen (server-side tick, aankondiging zoals de wachter-aanvallen), encounters, rustpunten.
- **Encounters — opties:**
  - *a. Gescripte spawns* bij triggers (golven, schaal per spelersaantal zoals de wachter-HP, weg bij reset). + past bij
    "Souls"-pacing en multiplayer; eindig. − nieuw systeem; chunk-load en persistentie regelen.
  - *b. Vanilla-spawners* (block entity bij worldgen). + eenvoudig. − oneindig, weinig stuurbaar; canvas heeft nu geen
    block-entity-API.
  - *c. Natuurlijke spawns via `spawn_overrides`* (`bounding_box: piece`, eigen lijst). + nul code. − per structure, niet
    per kamer; lichtafhankelijk; vraagt L3-optie B.
  - *d. Vaste wachters bij worldgen* (`addFreshEntity` in `postProcess`). + staan er gewoon. − worden opgeslagen in
    chunks; reset en schaal lastig.
- **Staat — opties:** per wereld (wie eerst gaat, opent voor iedereen; simpel; past bij gedeelde blokken) of per
  speler (alleen haalbaar voor dingen die geen blokken zijn, zoals een barrière-conditie zoals de grensmuur zelf).
  Reset: nooit, na de boss, of bij een rustpunt.
- **Bescherming:** uitzonderingen nodig voor engine-eigen mechanismen (zuigers die het plan zelf bedient, eigen
  explosies); voorstel: de engine zet blokken rechtstreeks (zoals de gevechten nu) en zuigers/TNT blijven geweigerd.

### L8 — Validatie en fotostudio

- **Hergebruik:** de BFS-loper uit `SunTempleShapeTest` (`:23`) en `ChainedPitLayoutTest` (`:27`), de studio (S0:
  `command/studio/`, contactsheets, `StudioFloors`-doorsneden), de reviewer-agent (case study V4-E).
- **Nieuw:**
  - *Graaftoetsen* (zonder blokken): ingang → arena bereikbaar; elke sleutel vóór zijn slot; shortcuts eenrichting;
    geen doodlopende kamer zonder doel.
  - *Voxeltoetsen* (op de rollenbuffer, zonder Minecraft-bootstrap als L5 rollen gebruikt): loopbaarheid zoals de
    BFS-loper, geen gaten in arena- of kamermuren, minimale schil tussen kamers en buitenwereld, geen zwevende blokken,
    lichtafstand op loopvlakken (als spawns aan gaan).
  - *Wereldtoetsen* (GameTest/dedicated server): tijd per chunk binnen budget, determinisme (zelfde seed → zelfde hash
    van de blokken), geen vloeistoflek na 200 ticks.
  - *Studio-modus voor dungeons:* een commando dat het plan met clip = hele dungeon bouwt (zoals `/ca warden build`), in
    de studiodimensie of in-situ, met doorsneden per verdieping. Nodig omdat `WardenTempleStructure` buiten de
    ring-overworld niets doet.

### Migratiepad (opties)

| Optie | Wat | Voor | Tegen |
|---|---|---|---|
| **M1. Ernaast** | engine nieuw; de vier arena-tempels blijven zoals ze zijn en worden als "arena-module" in het plan opgenomen | geen regressie in getestte gevechten en goedgekeurde beelden | twee bouwstijlen blijven bestaan; duplicatie blijft |
| **M2. Eerst refactoren** | de vier tempels eerst op de engine-bouwstenen zetten, dan dungeons | één vocabulaire; kwaliteit van de engine meteen getoetst op 4 echte gebouwen | groot regressierisico (gevechten lezen de plan-klassen); veel teststops opnieuw |
| **M3. Gefaseerd extraheren** | nu alleen de lage laag delen (ruis, strata, mediaan-hoogte, verbindingen, rollen/palet, voxelbuffer, validators), modules pas bij de eerste dungeon, tempels later | weinig risico, snel nut | tijdelijk half-om-half |

---

## 5. Risico's en haalbaarheid in MC 1.21.1

| Risico | Waarom | Beperking |
|---|---|---|
| Grootte-grens 112–128 | vanilla structure-referenties (8 chunks), jigsaw 128 | verticaal bouwen; of meerdere structure-starts (L3-C) |
| Stilstand bij generatie | generatorvragen per kolom (W3: 40 s); zoekers bij de eerste `spot()`; synchroon chunks genereren | grof raster + cache (bestaat), plan één keer, budgettest per chunk |
| Buurfeatures in dungeonvolumes | features van buurchunks schrijven later nog (alleen bomen geweerd) | mixin-uitbreiding naar 3D-volumes; schil dik genoeg |
| Vloeistoffen ondergronds | aquifers/lava naast kamers, blokken zonder buurupdates | schil dichtzetten; `TempleFluidMixin` dekt alleen instroom in `protect` |
| Licht en spawns | nu staan spawns uit; met encounters/natuurlijke spawns telt elk donker hoekje | lichtregels als rol + validator |
| Grote snapshots | `ArenaSnapshot` = 1 int per blok in SavedData | alleen veranderlijke blokken in restore-boxen; kamers apart |
| Multiplayer-staat | gedeelde blokken → gedeelde deuren/shortcuts | ontwerpkeuze per wereld; per-speler alleen voor niet-blokzaken |
| Chunks tijdens encounters | geen chunk tickets in runtime | tickets voor actieve zones (zoals tests nu forceren) |
| Dedicated server | alle logica server-side; client alleen tekenen | volgt het bestaande patroon (gesyncte waarden, geen client-classes in `temple/`) |
| Kwaliteit van het beeld | case study: vrij 3D-componeren is Claude's zwakte | modules met bouwregels + studio + reviewer-agent; vroeg grond- en topshots naar de gebruiker (memory: gebruiker beoordeelt op aansluiting en grootsheid) |
| Regressie van de vier tempels | gevechten lezen hun plan-klassen | M1 of M3 i.p.v. M2 |

Haalbaarheid (afleiding): niets in het voorstel vraagt iets dat NeoForge 1.21.1 niet kan. De zwaarste nieuwe stukken
zijn L2 (layout), L4 (modules met goede bouwregels) en L7 (encounters + staat). L3-optie A is in dagen te bouwen; B en
C zijn groter maar vanilla-conform.

---

## 6. Open vragen voor de sparring

1. **Waar ligt de dungeon ten opzichte van de tempel?** Eronder (afdalen naar de arena, past in 112), ervoor (tocht naar
   de arena, vraagt meer ruimte of een tweede structure), of rondom (de arena is het hart, vleugels eromheen)?
2. **Wat is "de poort naar de volgende ring"?** Achter de arena (na de boss een gang/trap naar ring N+1), of is de
   dungeon zelf de doorgang door de grensmuur?
3. **Variatie per seed:** vaste dungeon per grens (zoals de tempels), vaste ruggengraat met varianten, of volledig
   gegenereerd?
4. **Ruggengraat (L3):** één piece met index, piece per module, of meerdere structures per grens?
5. **Migratie:** de vier tempels laten staan als arena-module (M1), eerst refactoren (M2), of gefaseerd (M3)?
6. **Mobs:** gescripte encounters, spawners, natuurlijke spawns of vaste wachters? En schaal per spelersaantal zoals de
   wachters?
7. **Staat en reset:** blijven geopende shortcuts/deuren open voor iedereen? Reset de dungeon na de boss, bij een
   rustpunt, of nooit?
8. **Puzzels en bescherming:** mogen zuigers/TNT/redstone van spelers een rol spelen, of bedient alleen de engine de
   mechanismen?
9. **Ondergronds bouwen:** mogen natuurlijke grotten de dungeon doorsnijden (als "ingang/val"), of is de dungeon
   altijd netjes omhuld?
10. **Paletten:** Java-records of data-driven JSON? En verkleurt de dungeon van ring N naar ring N+1?
11. **Studio:** eerst de studio-modus voor dungeons bouwen (zodat elke stap te fotograferen is), of eerst de engine?
12. **Tijdsbudget per chunk:** welke grens accepteren we (voorstel gemiddeld ≤ 10 ms, max ≤ 50 ms)?

---

## Bronnen

Code (`f4-wint` HEAD `d4c16831`, veil uit `f4-w1` `f4a7ec05`):
- `temple/`: `TempleCanvas`, `TempleDesign`, `TempleLayout`, `TempleProtection`, `TempleTreeClearance`, `WardenSite`,
  `WardenSites`, `SiteSpot`, `SpotContext`, `HeightContext`; `blend/*`; `structure/*`; `placeholder/PlaceholderTemple`;
  `sun/*`, `ashsworn/*`, `unbound/*`; `veil/*` (f4-w1).
- `entity/warden/arena/{ArenaSnapshot,WardenArena,WardenArenas}.java`, `entity/warden/WardenDefinition.java`,
  `command/WardenCommand.java`, `mixin/Temple{Tree,Fluid,Dispenser}Mixin.java`, `worldgen/chunk/RingChunkGenerator.java`,
  `registry/ModWardens.java`.
- Worldgen-JSON: `src/main/resources/data/corruptedadventure/worldgen/structure/*_temple.json`,
  `structure_set/*_temple.json`.
- Tests: `src/test/java/.../temple/{sun/SunTempleShapeTest,unbound/ChainedPitLayoutTest,ashsworn/AshswornArenaPlanTest,blend/BlendProfileTest}.java`.

Documenten: `wt/f4-wint/docs/plans/fase-4/W0.md`–`W4.md`, `voorlopig-zegelwachters.md`,
`docs/design/fase-4-zegelwachters-concept.md` (o.a. r. 47: "kort voorhof met de poort, geen vallen of mobs");
hoofdrepo `docs/plans/structures/engine-case-study.md` (§3–§7), `docs/plans/structures/s0-studio.md`.

Meetdata: `wt/f4-wint/build/test/server-wint1.log`, `server-wint2.log` (2026-12-07), eigen telling van de
`WardenTemplePiece`-debugregels en `Can't keep up!`-waarschuwingen.

Vanilla-gedrag (8-chunk structure-referenties, jigsaw-grenzen, werking van `spawn_overrides`/`bounding_box: piece`,
features van buurchunks): eigen kennis van MC 1.21.1, in deze repo alleen bevestigd door het commentaar in
`TempleLayout.java:25` en de case study §4; niet apart geverifieerd tegen de vanilla-bron.
