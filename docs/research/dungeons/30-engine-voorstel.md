# 30 — Voorstel: dungeon-engine voor de zegeltempels (synthese)

Synthese van 2026-12-09. Dit is een voorstel en bevat **geen besluiten**: de ontwerpkeuzes worden met de gebruiker gespard (§7).
Gebaseerd op `00`–`09`, `20`, `21` en `_raw/` in deze map, `docs/design/fase-4-zegelwachters-concept.md` (hieronder
"besluit N") en de code in `wt/f4-wint` (HEAD `d4c16831`, alleen gelezen).

Notatie:
- **[nn §x]** = onderzoeksdocument nn.
- Een codepad = feit uit de code.
- **[geverifieerd]** = door mij in de NeoForge 21.1.252-bron of in de projectcode nagekeken.
- Zonder markering = eigen synthese.

Buiten deze scope valt de stroeve bossanimatie. Dat is een apart spoor ([09], [`_raw/11-*`]).

---

## 1. Samenvatting

1. De engine bouwt per grens één dungeon die aan de bestaande tempel vastzit. De route is: voorhof → dungeon → arena (bestaand) → **uitgang aan de ring N+1-kant**. Alles is procedureel in Java, deterministisch per seed en veilig voor multiplayer.
2. Het hart is een **plan**: een vaste missiegraaf per grens plus een ruimtelijke embedding die zich aan het terrein aanpast. Het plan wordt één keer per (seed, grens) berekend en gecachet. Generator, runtime, bescherming, sfeer en tests lezen allemaal dat ene plan.
3. Worldgen zet alle statische blokken (licht is dan gratis en de hoofdthread blijft vrij). Dat gebeurt via **één extra dungeon-piece** in de bestaande structure-start, binnen ±112. Een **chunk-index** zorgt dat een chunk alleen tekent wat erin ligt.
4. Modules leveren **rollen** in een rollenbuffer per chunk; een palet per grens maakt er blokken van (het patroon van de Zon-tempel). Verval, corruptie en strata zijn gedeelde velden. Een verbindingen-pass zet muren, tralies en trappen goed.
5. Ondergronds werkt een **schil van 2–3 blokken plus een feature-guard**. Carvers, noise-grotten en aquifers lopen allemaal vóór de structure, dus de schil overschrijft ze. Een masker in `RingAquifer` is alleen een escalatie.
6. Runtime: één `SavedData` per dungeon (mechanismen, encounters, haarden, reset) en een controller die alleen tikt als er spelers in de buurt zijn. Sfeer loopt via een gesynct regiopakket. Respawn bij een zegelhaard via NeoForge `PlayerRespawnPositionEvent` [geverifieerd].
7. De vier goedgekeurde tempels blijven het **arena-module**: er komt alleen een aansluitpunt bij. Daardoor is er geen regressie in de geteste gevechten.
8. Validatie in drie lagen (graaf, voxels, wereld). De kijklus bestaat uit een **plankaart-PNG uit unit tests** (seconden) en de bestaande fotostudio (minuten).
9. Bouwplan: D0 sparring → D1–D4 kern grotendeels parallel → D5 **proef op grens 1→2** → teststop → de andere drie grenzen parallel.
10. Eerlijk over de omvang: ~13–15k regels inclusief tests, ruwweg twee keer de huidige tempelcode. De risico's zitten niet in de techniek maar in het **beeld** (3D-componeren), de **embedding in extreem terrein** en de **multiplayer-semantiek**.

---

## 2. Architectuur in lagen

### 2.0 Overzicht

```
  één keer per (seed, grens), gecachet       per chunk, worldgen-threads                     server-tick            client
  L0 Plek ─> L1 Plan (graaf + embedding) ─> L2 index ─> L3 modules ─> rollenbuffer ─> L4 palet ─> TempleCanvas
                    │                                      L5 velden (verval, strata) ┘   (schil, verbindingen-pass)
                    ├─────────────────────────────────────────────────────────> L6 staat + controller ─payload─> L7 sfeer
                    ├─────────────────────────────────────────────────────────> L8 bescherming (index)
                    └─────────────────────────────────────────────────────────> L9 validatie, plankaart, studio
```

Voorgestelde packages (naast `temple/`, dat blijft):
- `dungeon/plan`, `dungeon/gen`, `dungeon/module`, `dungeon/style`, `dungeon/field`;
- `dungeon/runtime`, `dungeon/protect`, `dungeon/net`;
- per grens `dungeon/<grens>` (bv. `dungeon/veil`);
- client-code alleen in `client/dungeon/` (CLAUDE.md §7).

De grens wordt aangeduid met de bestaande `WardenKind`.

### 2.1 L0 — Plek

- **Verantwoordelijkheid:**
  - het anker (= de bestaande tempelplek), de hoogte, de **aansluitpunten** van de tempel (ingang, arenazijpoort, uitgang);
  - een grove terreinpeiling voor de embedding.
- **Classes:**
  ```java
  public record DungeonSite(WardenSite anchor, int originY, Map<String, Port> ports) {}
  public record Port(BlockPos local, Direction facing, int width, int height) {}   // opening in tempelmuur of -vloer
  // TempleDesign (bestaand) krijgt één default-methode; tempels zonder dungeon veranderen niet:
  default Map<String, Port> ports() { return Map.of(); }                            // "entry", "arena", "exit"
  public record TerrainProbe(HeightContext heights, int step) {                     // generator op raster ≥ 8, gecachet
      int surface(int x, int z); int floor(int x, int z); int median(int[][] points);
  }
  ```
- **Hergebruik:**
  - `temple/WardenSites.java` (seed → plek, cache, `keptClear`);
  - `temple/SpotContext.java` (`onBoundary`, `islands()`), `temple/HeightContext.java`, `temple/WardenSite.java` (transform, NBT);
  - als voorbeelden van zoekers: `veil/VeilSiteFinder.java` en `ashsworn/AshswornGorge.java`;
  - `IslandField` (3→4) en `ZoneFracture` (4→5) als pure terreinbronnen [21 §9].
  - Het mediaan-hoogtepatroon (3× geschreven [20 §2.4]) wordt `TerrainProbe.median`.
- **Server/client:** puur en server-side (worldgen-threads). Geen clientimpact. Het kompas (fase 5) blijft het anker gebruiken.

### 2.2 L1 — Plan: graaf + ruimtelijke embedding

- **Verantwoordelijkheid:**
  - De missiegraaf per grens is handontworpen data in Java [03 §5.1, 01 §1.2].
  - De embedding zet knopen om in volumes en kanten in gangen, trappen en schachten. Ze past zich aan het terrein aan via ankers, offsets en generate-and-test met ≤16 sub-seeds in vaste volgorde [03 §2.6].
  - Uitvoer is een onveranderlijk `DungeonPlan` dat ook de mechanismen, encounters, regio's, haarden, `protect`-boxen en `restore`-boxen bevat.
- **Classes:**
  ```java
  public record MissionGraph(List<Node> nodes, List<Edge> edges) {}
  public record Node(String id, NodeRole role, int floor, SizeHint size) {}
  public enum NodeRole { ENTRY, FORECOURT, HUB, HALL, PUZZLE, ENCOUNTER, HEARTH, VISTA, SIDE, ANTECHAMBER, ARENA, EXIT }
  public record Edge(String from, String to, EdgeKind kind, @Nullable String lock, boolean oneWay) {} // CORRIDOR, STAIR, SHAFT, BRIDGE, DROP, DOOR
  public interface DungeonBlueprint {                                   // één per grens
      MissionGraph graph();
      DungeonPlan embed(DungeonSite site, TerrainProbe terrain, RandomSource seeded);
  }
  public record DungeonPlan(int version, DungeonSite site, BoundingBox bounds, List<Room> rooms, List<Passage> passages,
          List<MechanismSpec> mechanisms, List<EncounterSpec> encounters, List<RegionSpec> regions,
          List<HearthSpec> hearths, List<BoundingBox> protect, List<BoundingBox> restore) {}
  public record Room(String node, Shape shape, Transform transform, ModuleSpec module, float decay) {}
  public sealed interface Shape permits Box, Cylinder, Prism, Union { boolean contains(int x, int y, int z); BoundingBox bounds(); }
  public final class DungeonPlans {                                     // patroon WardenSites.SPOTS
      public static DungeonPlan plan(WardenKind kind, long seed, HeightContext heights);
      public static void register(IEventBus bus);                      // vooraf bij serverstart, leeg bij ServerStoppedEvent
  }
  ```
- **Hergebruik:**
  - het patroon "plan-klasse gedeeld door generator, gevecht en tests" (`VeilCloisterLayout`, `AshswornArenaPlan`, `ChainedPitLayout`);
  - de cache-discipline van `WardenSites` (geen `computeIfAbsent`, dubbele berekening mag);
  - het arena-deel blijft `TempleLayout`.
- **Server/client:** puur. De client krijgt nooit het plan, alleen de regio's (L7). Draadveilig omdat het plan onveranderlijk is.

### 2.3 L2 — Generatie-ruggengraat

- **Verantwoordelijkheid:**
  - plan → structure-start → per chunk precies de elementen die die chunk raken;
  - één **rollenbuffer per chunk**, met 1 blok rand zodat de verbindingen over chunkgrenzen kloppen;
  - passes in vaste volgorde: uitsparen → schil → structuur → detail → licht → verval → verbindingen;
  - schrijven via het bestaande canvas;
  - de feature-guard (§3.4).
- **Classes:**
  ```java
  public final class DungeonPiece extends StructurePiece {        // NBT: kind + plan.version; ná het tempelpiece in de start
      @Override public void postProcess(WorldGenLevel level, StructureManager s, ChunkGenerator g, RandomSource r,
                                        BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot);
  }
  public final class ChunkIndex { List<Element> at(ChunkPos chunk); }          // Long2ObjectMap, één keer per plan
  public final class RoleBuffer {                                              // 18 × 18 × h, packed shorts
      void put(int x, int y, int z, Voxel v, int priority); Voxel get(int x, int y, int z);
  }
  public record Voxel(Role role, Form form, Direction facing) {}
  interface Pass { void run(RoleBuffer buffer, PassContext ctx); }             // Carve, Shell, Structure, Detail, Light, Decay, Connect
  ```
- **Hergebruik:**
  - `temple/structure/WardenTempleStructure.java`: de start voegt een tweede piece toe;
  - `WardenSitePlacement.java` en `WardenTemplePiece.java` blijven ongewijzigd (= de arena);
  - `temple/TempleCanvas.java` als schrijflaag (later aangevuld met block entities als V8 dat vraagt);
  - `WardenSite.java`, aangevuld met geneste `Transform` en spiegelen;
  - `mixin/TempleTreeMixin.java` en `temple/TempleTreeClearance.java` als patroon voor de feature-guard;
  - worldgen-JSON blijft gelijk (`terrain_adaptation: none`, `spawn_overrides` met `full`).
- **Server/client:** alleen worldgen. Volgorde: het tempelpiece schrijft eerst, het dungeon-piece daarna (bijvoorbeeld de poortopening). Het dungeon-piece leest nooit wat het tempelpiece schreef; alles is een functie van het plan.

### 2.4 L3 — Module-bouwers

- **Verantwoordelijkheid:** pure functies in module-lokale coördinaten die **rollen** afleveren, geen blokken. De bouwregels uit de case study (muren minstens twee lagen, lijsten 1 uit de gevel, geen vlakke muur langer dan N) zitten hier, zodat het beeld niet van elke dungeon apart afhangt [`docs/plans/structures/engine-case-study.md` §1, §4].
- **Classes:**
  ```java
  public interface Module { BoundingBox bounds(); void emit(RoleBuffer.Sink sink, ModuleContext ctx); }
  public record ModuleContext(Transform transform, DungeonNoise noise, Field decay, DungeonPlan plan) {}
  public record Transform(BlockPos offset, Rotation rotation, boolean mirror) { Transform then(Transform inner); }
  // set: Hall, Vault (gewelf), Corridor, Stair (recht/bordes/wentel), Shaft, Bridge, GateOpening, Portcullis,
  //      Pillar, Arcade, Buttress, RadialSeal, Niche, Brazier, ChainSpan, Colossus
  ```
- **Hergebruik:** de modules worden **herschreven** naar het voorbeeld van wat er staat, niet verplaatst. Als referentie dienen de patronen uit [20 §2.4]:
  - zegelvloer: `veil/VeilCloisterBlocks.java:109`, `sun/SunTempleShape.java:277`;
  - zuil, steunbeer en kolos: `sun/SunTempleShape.java:312, 562, 697`;
  - kolomschrijver (`Sink`): `ashsworn/AshswornShape.java`;
  - kettingen en masten: `unbound/ChainedPitShape.java`.
- **Server/client:** puur. Zonder Minecraft-bootstrap te testen (rollen zijn een enum), net als `SunTempleShapeTest`.

### 2.5 L4 — Stijlpaletten per ring

- **Verantwoordelijkheid:** rol → `BlockState` per grens, met verwering als functie van de positie (onderaan vuiler, bovenaan verweerd). Het palet is **tweezijdig**: het verkleurt van ring N naar ring N+1 richting de uitgang.
- **Classes:**
  ```java
  public enum Role { SHELL, WALL, WALL_TRIM, FLOOR, FLOOR_ACCENT, CEILING, PILLAR, ARCH, STAIR, RAIL, LIGHT, LIGHT_HIDDEN,
                     RUBBLE, SEDIMENT, GROWTH, CORRUPTION, STRATA, FLUID, MECHANISM, PORT, AIR, KEEP }
  public enum Form { FULL, STAIR, SLAB, WALL, PANE, FENCE, CARPET }
  public record Palette(EnumMap<Role, Weighted> roles) { BlockState state(Voxel v, float weather, RandomSource r); }
  public record DungeonStyle(Palette inner, Palette outer, Field towardsExit) {}
  ```
- **Hergebruik:**
  - `sun/SunTemple.java:163-184` (Cell → state) is het model;
  - `blend/BlendStyle.java` (palet als Java-record);
  - de tweezijdigheid van `ashsworn/AshswornTemple.java:136-140`.
- **Server/client:** puur. Java-records geven controle tijdens het compileren (V19).

### 2.6 L5 — Verval, corruptie, strata, blend

- **Verantwoordelijkheid:**
  - Eén gedeelde ruis vervangt 5 implementaties plus `BlendNoise` [20 §2.4]. Eén strata-functie op wereld-y.
  - Een **vervalveld** volgens de regels uit [06 §2.6]: hoog en blootgesteld eerst, dragende delen het langst, puin als kegel eronder, sedimentlijn in lage ruimtes. Het kritieke pad heeft altijd verval 0.
  - Een **corruptieveld** dat naar de uitgang of de "wond" toeneemt.
  - Op elke plek waar de dungeon het maaiveld raakt: blend.
- **Classes:**
  ```java
  public interface Field { float at(int x, int y, int z); }      // 0..1, puur
  // DungeonNoise, Strata, DecayField, CorruptionField, Sediment
  ```
- **Hergebruik:**
  - `blend/TempleBlend.java` (+ `crumbled`, `foundation`, `clearAbove`) voor ingang, uitgang en ingestorte schachten;
  - `blend/Footprint.java`, uit te breiden met aftrekken en doorsnijden;
  - `BlendProfile` en zijn test.
- **Server/client:** puur. Een seed-afhankelijk verval is een optie (V4); de standaard is vast per positie, zodat screenshots vergelijkbaar blijven.

### 2.7 L6 — Interactieve elementen + dungeonstaat

- **Verantwoordelijkheid:**
  - zones (betreden en verlaten), mechanismen (poort, deur, shortcut, instortende vloer, lichtschakelaar);
  - encounters (§3.7), haarden (§3.8);
  - reset per sectie (V10);
  - koppeling met de arena: wekken → bossdeur dicht, winst → uitgang open, rust → reset. Die staat wordt **gelezen** uit `WardenArena`; het geteste gevecht verandert niet.
  - Mechanismen zijn data uit het plan. De engine zet blokken zelf, dus de bescherming zit nooit in de weg (§3.6).
- **Classes:**
  ```java
  public final class Dungeons extends SavedData { static Dungeons of(ServerLevel level); DungeonInstance get(WardenKind kind); }
  public final class DungeonInstance {          // versie, mechanismstaten, encounterstaten, secties, leeg-sinds
      void tick(ServerLevel level, DungeonPlan plan);
  }
  public interface Mechanism { void apply(ServerLevel level, DungeonPlan plan, MechanismSpec spec, byte from, byte to); }
  public final class DungeonController { static void onLevelTick(LevelTickEvent.Post e); } // aanwezigheid elke 20 ticks
  public final class SectionSnapshot { /* ArenaSnapshot, publiek en per sectie */ }
  public record DungeonCheckpoint(WardenKind kind, String hearth) {}  // attachment per speler
  public final class DungeonTickets { /* TicketController, alleen tijdens ACTIVE */ }
  ```
- **Hergebruik:**
  - `entity/warden/arena/WardenArenas.java` (SavedData per level, `ensureNatural`, haken voor login, logout en dood);
  - `ArenaSnapshot.java` (palet + `int[]` + BE-NBT, gespreid herstel, `TEMPORARY_TAG`);
  - `SealPedestalBlock` als model voor engineblokken;
  - `entity/warden/SealProgress` voor de vlag per speler.
- **Server/client:** alles server-side. De client krijgt alleen toestandswaarden (L7) en ziet de blokken en displays die de server zet.

### 2.8 L7 — Sfeer

- **Verantwoordelijkheid:**
  - fog, ambient geluid en deeltjes per regio, gestuurd door staat (bijvoorbeeld: de mist wordt dunner als de lantaarns branden);
  - licht wordt bij worldgen gezet (rol `LIGHT`, verborgen `minecraft:light`), zodat het runtime niets kost [05 §5.1].
  - De client kent de seed niet, dus de server stuurt een regiotabel [05 §5.4].
- **Classes:**
  ```java
  public record RegionSpec(String id, BoundingBox box, FogProfile fog, @Nullable ResourceLocation ambient) {}
  public record DungeonRegionsPayload(WardenKind kind, List<RegionSpec> regions) implements CustomPacketPayload {}
  public record DungeonStatePayload(WardenKind kind, Map<String, Float> values) implements CustomPacketPayload {}
  // client/dungeon/DungeonFog (ViewportEvent.RenderFog, ComputeFogColor), client/dungeon/DungeonAmbience
  ```
- **Hergebruik:**
  - de patronen van `client/entity/lostkeeper/KeeperMistFog`, `client/entity/warden/veil/VeilMistFog`, `.../ashsworn/AshswornFog` en `.../unbound/UnboundPitAtmosphere`;
  - `RingWeather.stateAt` (het muurelement dat naar binnen dringt).
- **Server/client:** registratie van de payload is gemeenschappelijk, rendering alleen in `client/`. Het protocolnummer moet omhoog. `runServer` is verplicht.

### 2.9 L8 — Bescherming

- **Verantwoordelijkheid:**
  - besluit 15 uitbreiden naar de dungeon plus zijn schil;
  - een ruimtelijke index in plaats van "alle arena's × alle boxen";
  - blokkade van enderparels, chorus en endermen (§3.6);
  - optioneel een whitelist om licht te plaatsen (V12).
- **Classes:**
  ```java
  public final class ProtectionIndex { boolean protects(ServerLevel level, BlockPos pos); }  // chunk → boxen (arena + dungeon)
  public final class DungeonTeleportGuard { /* EntityTeleportEvent.EnderPearl, ChorusFruit, EnderEntity */ }
  ```
- **Hergebruik:** `temple/TempleProtection.java`: de events blijven, `isProtected` gaat via de index. Verder `mixin/TempleFluidMixin.java` en `TempleDispenserMixin.java`.
- **Server/client:** alleen server. `EntityTeleportEvent` [geverifieerd in de 21.1.252-bron].

### 2.10 L9 — Validatie, plankaart, studio

- **Verantwoordelijkheid:**
  - **Graaftoetsen:** elk slot heeft een sleutel ervoor, shortcuts zijn eenrichting, er is geen soft-lock en arena en uitgang zijn bereikbaar.
  - **Voxeltoetsen** op de rollenbuffer: de loper uit `SunTempleShapeTest` (stap 1, 2 hoog vrij), de schil is ≥ 2, er zijn geen zwevende blokken, en er is licht op looppaden (alleen voor leesbaarheid, zie §5).
  - **Wereldtoetsen** in GameTests: staat en reset, determinisme-hash, geen vloeistof na 200 ticks.
  - **Plankaart:** een PNG per verdieping, rechtstreeks uit plan en buffer en zonder client. Dat is de snelste kijklus, en Claude en de gebruiker kunnen hem allebei lezen.
  - **Studio:** het plan van de echte overworld-seed in de studiodimensie gebouwd (interieur, doorsneden) en in-situ (aansluiting op het terrein).
- **Classes:**
  ```java
  final class PlanChecks  { static void reachable(MissionGraph g); static void oneWayShortcuts(...); static void noSoftLock(...); }
  final class VoxelChecks { static Path walk(RoleBuffer b, BlockPos from, BlockPos to); static void shell(RoleBuffer b, int min); }
  final class PlanMap     { static BufferedImage floor(DungeonPlan plan, int y); }   // alleen tests/dev
  // /ca dungeon build <kind> [here|studio] | tp <kind> <node> | state <kind> | reset <kind> | map <kind>
  ```
- **Hergebruik:**
  - de tests `SunTempleShapeTest` (BFS) en `ChainedPitLayoutTest`;
  - `command/WardenCommand.java:124-140` (`/ca warden build`, clip = alles);
  - in de hoofdrepo `command/studio/*` (`StudioCommand`, `StudioFloors`, `StudioCamera`);
  - `tools/test/client.sh shot` en de reviewer-agent (case study V4-E).
- **Server/client:** alleen dev en test. De commando's zijn alleen voor OP's en raken de gameplay niet.

---

## 3. De grote keuzes

### 3.1 Ruggengraat

| Optie | Hoe | Voor | Tegen |
|---|---|---|---|
| **A. Eén dungeon-piece + chunk-index** (aanbevolen) | Naast `WardenTemplePiece` één `DungeonPiece` met de dungeon-bounds. `postProcess` vraagt de index naar de elementen van de chunk en vult één rollenbuffer. | Weinig code. **Eén buffer per chunk**, dus voorrang, schil en verbindingen-pass werken over elementgrenzen heen. De kosten per chunk zijn evenredig met de inhoud. Tempels blijven ongewijzigd. | Eén grote box; chunks zonder inhoud kosten één index-lookup (µs). |
| B. Piece per sectie of zaal | Per sectie een eigen piece en box. | Vanilla roept alleen raakende pieces aan. Per piece kunnen `PieceBeardifierModifier` en `spawn_overrides` met `piece`. Opsplitsen naar C is eenvoudig. | Verbindingen en voorrang tussen pieces vragen een eigenaarsregel in het plan. Meer piece-types. Beard en per-piece spawns zijn met de schil-aanpak niet nodig. |
| C. Meerdere gekoppelde starts | Eigen placement per sectie, alle uit één plan-cache. | Heft de grens van ±112 op. | Aansluitingen moeten exact kloppen, meer placement-code, en het kompas moet de delen kennen. |

**Aanbeveling: A.** Maak het plan nu al **start-onafhankelijk** (wereldanker plus een sectie-id per element). Dan zijn B en C later een kleine uitbreiding zonder het plan te herbouwen.

C komt pas in beeld als een grens aantoonbaar buiten ±112 moet. Kandidaten zijn de uitgang van 3→4 naar de voetrivier en de aanloop van 4→5 over de breuk [21 §7].

### 3.2 Dungeon onder de tempel of ernaast

Over binnen ±112: horizontaal is er bij 1→2 ~34 dwars, bij 2→3 vrijwel niets, bij 3→4 ~40–50 en bij 4→5 ~13–27. Verticaal is er overal 100–170 blokken rots [21 §7].

| Grens | Voorstel | Waarom | Uitgang naar N+1 |
|---|---|---|---|
| 1→2 Sluier | **Onder**: krypte/onderkerk onder het klooster, waar de oude bedding liep | Past (105–140 rots). Vanilla-grotten en aquifers zijn de echte toets voor de schil. | Nieuwe as dwars op de geul, trap of tunnel naar de ring 2-oever met uitzicht |
| 2→3 Zon | **Onder of in het massief**, aan de ring 3-kant (dichte rots onder Y 63) | Geen horizontale ruimte. `ring3Seal` levert een gegarandeerd gesloten ondergrond. | De bestaande kloof naar de vulkanen |
| 3→4 Asgezworene | **In de kloofwand en onder de rand**, achter de vallen langs | De sterkste natuurlijke poort [21 §4.3]. Hier is het waterrisico het hoogst. | Kloofmeer of voetrivier (mogelijk C) |
| 4→5 Ontbonden | **Rondom en onder de put**: een spiraal in droge rots | Droog en tunnelvrij. De put is de as. | Over de breuk naar de ring 5-kant |

Alternatief: ervoor, als tweede start (V1b). Dat geeft een langere bovengrondse tocht, maar het is optie C met al zijn kosten.

**Aanbeveling:** onder of in de tempel als standaard, met de afwijkingen per grens uit de tabel.

### 3.3 Migratiepad voor de vier tempels

| Optie | Wat | Voor | Tegen |
|---|---|---|---|
| **M1 + dunne M3** (aanbevolen) | Tempels blijven arena-module. Ze krijgen alleen `ports()` en één opening per aansluiting. De gedeelde lage laag (ruis, strata, mediaanhoogte, rollen, buffer, validators) wordt **nieuw** geschreven voor de engine. | Geen regressie in de getekende en geteste gevechten. De gevechtsklassen blijven hun plan lezen. Snel nut. | Twee bouwstijlen naast elkaar, en de duplicatie in de tempels blijft. |
| M2 eerst refactoren | De vier tempels eerst op engine-modules zetten. | Eén woordenschat. De engine wordt op vier echte gebouwen getoetst. | Groot regressierisico: `VeilCollapse`, `SunArenaChanges`, `AshswornArenaChanges` en `UnboundArenaScript` lezen de plan-klassen. Alle teststops opnieuw. |
| M3 volledig | Lage laag delen, daarna de tempels stap voor stap omzetten. | Op termijn één stijl. | Lang half-om-half. Dit hoort niet in deze fase. |

**Aanbeveling:** M1 + dunne M3. Het omzetten van de tempels gaat op de backlog en hoort niet bij dit plan.

Het enige wat de tempels raakt, is de aansluitopening. Die verandert goedgekeurde beelden een klein beetje, dus voor/na-shots in de studio.

### 3.4 Vloeistof- en carver-masker

Feiten [05 §1.1, §3.1; geverifieerd in de code]:
- Carvers schrijven alleen in hun eigen chunk.
- Per chunk lopen noise, carvers en aquifers vóór `FEATURES`.
- De structure staat in `top_layer_modification`, de laatste decoratiestap.
- Het project stuurt carver-lava onder Y −56 al via `RingAquifer` (`WorldCarverLavaMixin`, `worldgen/chunk/CarverLava.java`) en kent een carving-modus (`RingAquifer.carving`, 42b).

Wat **niet** vóór de structure komt: features van **buurchunks** (meren, geodes, springs, druipsteen). Die kunnen later nog in een dungeonchunk schrijven [20 §1.3].

| Optie | Voor | Tegen |
|---|---|---|
| **1. Schil van 2–3 blokken + feature-guard** (aanbevolen basis) | De structure overschrijft carvergaten, noise-grotten en aquifervloeistof in volume + schil. Vloeistof buiten de schil grenst alleen aan steen en stroomt niet. De mixin slaat features over waarvan de oorsprong binnen volume + 16 ligt. Geen wijziging aan noise of aquifer: perf-neutraal, geen re-entrancy. | Water en grotten blijven direct achter de schil, wat onzichtbaar is zolang die beschermd is. Carver-lava onder Y −56: de dungeon blijft boven Y −50. |
| 2. Masker in `RingAquifer` (geen vloeistof, open ruimte wordt rots, carving geeft `null`, `CarverLava.decides` uitgebreid) | Schone omgeving. Geplande inbraken worden exact. | Het zwaarste worldgen-pad (zone 3→4 meet al 1,90× tegen een budget van 1,75× [BL]). **Re-entrancy:** plan → `getBaseHeight` → noise → aquifer → masker → plan. Dat vraagt een ThreadLocal-guard en maskerspans die nooit het oppervlak raken. |
| 3. `PieceBeardifierModifier` ENCAPSULATE per piece | Vanilla-conform. | Bijdrage ≤ 0,8, mogelijk te zwak tegen de ringdichtheid. Kosten per blok per box. Vraagt `terrain_adaptation ≠ none`. |
| 4. Eigen dichtheidsterm (Twilight Forest-model) | Organische zalen al in de noise. | De grootste ingreep, voor iets wat niet nodig is. |

**Aanbeveling:** 1 als basis (D1/D3). Optie 2 alleen als de metingen in D5/D9 een probleem tonen; 3→4 is de enige serieuze kandidaat. Opties 3 en 4 niet.

"Geplande inbraak" (een grot die in een zijgang uitkomt) betekent bij optie 1: op die plek bewust geen schil.

### 3.5 Bewegende delen

| Optie | MP | Kosten | Oordeel |
|---|---|---|---|
| **Blokwissel + block display** (aanbevolen): staat eerst in `SavedData`, dan echte blokken weg, dan een display die interpoleert (keyframes ≤ 59 ticks), dan blokken op de eindpositie | server-autoritair, client toont alleen | licht alleen bij begin en eind | Poorten, valhekken, instortingen, kettingen en ringen (alleen display) |
| "Verschijnende" platforms in fasen (blokwissel met waarschuwing) | goed | laag | Glitchvloer (4→5), koudlavabrug (3→4) |
| Korte verticale lift in stappen van 1 blok, spelers meeduwen | matig (rubberbanding bij lag) | middel | Alleen als een shortcut echt een lift moet zijn. Liever een trap of val achter een eenrichtingsdeur. |
| Vanilla-zuigers voor de engine | goed | updates per duw | Niet nodig: de engine verschuift zelf. Spelerszuigers blijven geweigerd. |
| Dragende platforms (eigen botsende entity) | slecht zonder Create-achtige collider [05 §4.1] | hoog | Afgeraden |

### 3.6 Bescherming en pearl/chorus

- **Eigen mechanismen** zetten blokken rechtstreeks via `level.setBlock`. Dat vuurt geen speler-events af, dus er is **geen bypass-vlag nodig**. De engine gebruikt geen vanilla-zuigers of TNT [05 §4.3].
- **Index:** `ProtectionIndex` per chunk, gebouwd uit `plan.protect` plus `TempleLayout.protect`. De schil hoort in `protect`, zodat niemand om de poorten heen graaft.
- **Teleports:**

| Optie | Complexiteit | Gevoel |
|---|---|---|
| **Verbod in dungeon + arena**: annuleer `EnderPearl` en `ChorusFruit` als begin- of eindpunt beschermd is; `EnderEntity` idem (aanbevolen) | laag | geen omzeiling, eenvoudig uit te leggen |
| Zone-bewust: binnen dezelfde open zone mag het (zones en staat uit het plan) | middel | minder streng, meer randgevallen |
| Geen blokkade | nul | puzzels en gesloten poorten zijn over te slaan |

- **Elytra:** de dungeon is overdekt, dus niet nodig. Optioneel `stopFallFlying` in het volume.
- **Plaatsen** blijft verboden, tenzij V12 licht toestaat.

### 3.7 Mob-encounters

| Optie | Voor | Tegen |
|---|---|---|
| **Eigen `EncounterNode` volgens het Trial-Spawner-patroon** (aanbevolen) | Trigger bij betreden van de zone met zichtlijn. Spelersaantal = wie tijdens de cyclus in bereik kwam en daalt niet [`_raw/08`]. Eindige golven, mobs getagd en verwijderd bij reset. Staat in `SavedData`, tickets alleen tijdens ACTIVE. Stuurbaar per dungeonstaat. | Nieuw systeem van ~700 regels. |
| Vanilla trial spawner als block entity, geconfigureerd via `TrialSpawnerConfig` (`total_mobs`, `simultaneous_mobs`, `*_added_per_player`, `spawn_potentials`, loot) [geverifieerd] | Spawnen, schalen en visuals bestaan al. | Vanilla-uiterlijk en -geluid. Eigen cooldown los van de dungeonstaat. Lege loot nodig (besluit 8). Het canvas mist block entities. Prima als **wegwerpproef**. |
| `spawn_overrides` per piece (natuurlijk) | Nul code. | Eindeloos, afhankelijk van licht, grind. Botst met "eenmalig per run". |
| Vaste wachters bij worldgen | Staan er gewoon. | Worden in chunks opgeslagen; reset en schaal zijn lastig. |

Schaal: mobaantal +25–33 % en HP +15–25 % per extra speler **in de zone**, alles in de config [08 §3.6]. Welke mobs dat zijn is `mobs`-werk dat nog niet gespard is (V5). Tot dan placeholders.

Omdat `spawn_overrides` (`full`, `[]`) natuurlijke monsters in de hele structure-box al weert, is **duisternis een vrije ontwerpkeuze**. De lichttoets dient alleen de leesbaarheid.

### 3.8 Respawn en checkpoint

| Optie | Complexiteit | MP | Gevoel |
|---|---|---|---|
| **Zegelhaard**: per speler activeren (attachment `DungeonCheckpoint`). Bij dood respawn je bij de laatste haard via `PlayerRespawnPositionEvent.setDimensionTransition`, en het **bedspawnpunt blijft bewaard**; de event heeft daar een vlag voor [geverifieerd]. Vervalt bij het verlaten van de tempel of na een winst. Dood in de arena = "buiten", dus respawn bij de haard en niet terug in het gevecht (besluit 6 blijft). (aanbevolen) | M | per speler, geen gedeelde staat | site of grace; korte terugloop |
| Haard zet het gewone spawnpunt (`setRespawnPosition`) | L | idem | verwarrend: het bed raakt kwijt |
| Dood in de dungeon wordt **uitworp** naar de laatste haard, zonder dood of itemverlies (zoals de putregel) | M | idem | vergevingsgezind, minder spanning |
| Geen checkpoint | 0 | — | frustrerend in een lange dungeon (MC-itemverlies) |

---

## 4. Bouwplan

Uitgangspunten:
- **Proef op één grens vóór de rest.** Per D-stap één categorie (CLAUDE.md §2) en één subagent per stap.
- **Licht testen:** build, `runData`, eigen tests en studio-shots. Determinisme, perf en waterscan alleen bij D3 (heet pad) en de teststops.
- **Parallel** waar de bestanden niet overlappen.
- Voorwaarde: de INT van de vier wachters (`wt/f4-wint`) staat op `main` voordat iets `temple/structure/` raakt.

```
D0 sparring r1 ─┬─> D1 kern (structures) ─┬─> D3 afsluiting (worldgen) ───┐
                ├─> D2 kijklus (infra) ───┤                               ├─> D5 proef 1→2 (structures) ─> D8 teststop ─> D9–D11 per grens (parallel) ─> D12 INT
                └─> D4 runtime (infra) ───┼─> D4b displays (infra) ───────┤        ├ D5b blokken / D5c textures
D0 r2–r3 ───────────────────────────────── ┴─> D7 encounters (mobs) ──────┘        └ D6 sfeer (atmosphere)
```

**D0 — Sparring + proefplaat** (ontwerp, geen code)
- Doel: rondes 1–3 van §7 beantwoorden. Daarna een **plaat voor 1→2** maken (missiegraaf, plattegrond, doorsnede, de route van voorhof tot uitgang) zoals bij de wachters.
- Vastleggen in een nieuw `docs/design/fase-4-zegeltempel-dungeons.md` en de beslissingenlog.
- Afhankelijk van: niets. Parallel: D2 kan na ronde 1 starten. Omvang: S.

**D1 — Engine-kern** (`structures`)
- Levert:
  - L1-records, `DungeonPlans`-cache (vooraf bij serverstart), embedder met generate-and-test;
  - `ChunkIndex`, `DungeonPiece` in de start, `RoleBuffer` met rand, passes (uitsparen, schil, verbindingen);
  - `Role`/`Palette`, `DungeonNoise`/`Strata`, kernmodules (Hall, Vault, Corridor, Stair, Shaft, GateOpening);
  - `TempleDesign.ports()` (default leeg) en `/ca dungeon build`.
- Afhankelijk van: D0 ronde 1 (V1–V4) en V13–V14. Parallel: D2 en D4. Spreek eerst de records af; D1 levert ze in de eerste commit.
- Tests:
  - plan gelijk bij dezelfde seed, ook vanuit 8 threads;
  - index = brute force;
  - loper-BFS op de buffer, graaftoetsen;
  - embed-sweep over 200 seeds (alleen hoogtes);
  - een budgetregel in de debuglog.
- Omvang: L, ~1.800 regels.

**D2 — Kijklus** (`infra`)
- Levert: `PlanMap` (PNG per verdieping, ook als ASCII), studio-doel `dungeon <kind>` (plan van de overworld-seed, gebouwd in de studiodimensie, doorsneden via `StudioFloors`) en een parser in `tools/test/` (gemiddelde en p99 per chunk uit de debugregels).
- Afhankelijk van: de D1-records. Parallel: D1 en D4.
- Test: de plankaart van een testplan in een unit test, één studio-contactsheet. Omvang: M, ~500.

**D3 — Ondergrondse afsluiting** (`worldgen`)
- Levert: `DungeonFeatureGuard` (mixin naar het patroon van `TempleTreeMixin`, oorsprong binnen volume + 16) en een check (waterscan en grotcontact binnen volume + schil) over N seeds.
- **D3b (optioneel, alleen na meting):** `RingAquifer`-masker met ThreadLocal-planguard.
- Afhankelijk van: D1. Parallel: D2, D4, D5.
- Test: unit test voor de guard, één waterscan-run en één perf-meting van de chunkgeneratie (de vergelijking die tot nu toe gebruikt is).
- Omvang: S–M, ~250 (+~400 voor D3b).

**D4 — Runtime-kern** (`infra`)
- Levert:
  - `Dungeons`/`DungeonInstance`, `DungeonController`, zones, `Mechanism` met poort, deur en shortcut (blokwissel);
  - `SectionSnapshot`, `ProtectionIndex` (gebruikt door `TempleProtection`), `DungeonTeleportGuard`;
  - `DungeonCheckpoint` + respawn-handler;
  - payloads (server-kant en registratie), ticket-controller, het lezen van de arenastaat.
  - Placeholderblokken, genoteerd in `docs/backlog.md`.
- Afhankelijk van: D0 ronde 3 (V9–V12) en de D1-records (een stub mag).
- **GameTests:** staatsovergangen, reset na N min leeg, staat na herstart, pearl geannuleerd, engine-schrijven door de bescherming, respawn bij de haard met behoud van het bed. Daarnaast `runServer`.
- Omvang: L, ~1.500.

**D4b — Display-animatie** (`infra`)
- Levert: `MechanismAnimator` (block displays, keyframes).
- Test: dedicated server + 2 clients, met en zonder kunstmatige lag. Omvang: S, ~300. Alleen als de mechanismen van de proef bewegen.

**D5 — Proef 1→2** (`structures`)
- Levert:
  - `VeilDungeonBlueprint` (graaf + embedding onder het klooster), tweezijdig palet ring 1 → ring 2;
  - grensmodules (gewelf van de krypte, lantaarnnissen), verval met sedimentlijn;
  - de aansluitopening in het klooster (voor/na-shots), de uitgang naar de ring 2-oever met blend;
  - plaatsing van de mechanismen, haard, shortcut en regio's.
- Werkwijze: plankaart, dan studio, dan in-situ, met een reviewer-agent. De gebruiker ziet **binnen de eerste dag** grond- en topshots.
- Afhankelijk van: D1. Voor de staat D3 en D4; de geometrie kan eerder.
- Test: GameTest "loop van ingang naar arenapoort met alle mechanismen open", geen vloeistof na 200 ticks, budget.
- Voorstel voor de proefomvang: 6–8 knopen, ~5–8 min.
- Omvang: L, ~1.500–2.000.

**D5b — Dungeonblokken** (`blocks`) en **D5c — Textures** (`textures`)
- Zegelhaard, runetrigger, valhek. Omvang: S elk. Parallel met D5.

**D6 — Sfeer proef** (`atmosphere`)
- `DungeonFog`/`DungeonAmbience`: de mist wordt dichter met de diepte en de lantaarns dunnen hem uit.
- Afhankelijk van: D4 (payload) en D5 (regio's). Test: `runServer` + client. Omvang: S–M, ~300.

**D7 — Encounters** (`mobs`, alleen als V5 ≠ "geen mobs")
- `EncounterNode`, schaal, reset, tickets, placeholder-mobs.
- Test: GameTests (aantallen bij 1 en 2 spelers, reset na leeg). Omvang: M, ~700. Afhankelijk van: D4.

**D8 — Teststop proef** (gebruiker)
- Spelen op een dedicated server, liefst met 2 spelers. Formeel: determinisme, perf, waterscan, budget.
- Daarna een besluit: door naar de andere grenzen, en wat er aan de engine moet veranderen.

**D9–D11 — Grenzen 2→3, 3→4, 4→5** (`structures`, elk met plaat-sparring vooraf)
- Drie parallelle stromen, elk met eigen sub-stappen voor `blocks`, `atmosphere` en `mobs` waar nodig.
- Specifiek per grens:
  - **2→3:** slot-canyon in het massief, zonneschachten.
  - **3→4:** waterkanalen in `restore`-boxen met ingeplande ticks, nissen bij de vallen, en mogelijk optie C plus D3b.
  - **4→5:** spiraal rond de put, kettingspannen met displays, de void-lichtregel als mechaniek.
- Omvang: L elk, ~1.500–2.000.

**D12 — INT + teststop** over alle vier.

Totaal: ~13–15k regels inclusief tests. Tot en met D8 schat ik ~6k. De doorlooptijd hangt vooral af van het aantal review-rondes op het beeld en van de teststops, niet van de code.

---

## 5. Limieten en budgetten

| Onderwerp | Waarde | Soort | Bron |
|---|---|---|---|
| Reikwijdte per structure-start | ±112 van het midden (met beard +12 = 124 < 128) | hard | [05 §1.2], `TempleLayout.MAX_REACH` |
| Verticaal | Y −50 … oppervlak; vloer ≥ 6 boven een spleet- of kloofbodem tenzij bewust open | doel | carver-lava ≤ Y −56 [05 §3.1], [21] |
| Graaf | 6–12 knopen, 1–2 cycli, ≤ 2 gevechtskamers | doel | [01 §2.4], [08 §3.1] |
| Plan berekenen | ≤ 250 ms per grens, eenmalig; ≤ 2.000 hoogtevragen op raster ≥ 8 | doel | les W3 (40 s) [20 §1.5] |
| Worldgen dungeon-piece | mediaan ≤ 5 ms, max ≤ 20 ms per chunk | doel | [05 §7] |
| Worldgen tempel + dungeon | gem. ≤ 10 ms, max ≤ 50 ms per chunk (nu 1–6 / ≤ 38) | doel | [20 §1.5] |
| Chunks per dungeon | ≤ 15 × 15 | volgt uit ±112 | — |
| Uitgesneden volume | ≤ ~150k luchtblokken; schil 2–3 | doel | — |
| Rollenbuffer | 18 × 18 × h (h ≤ 160), ≈ ≤ 100 KB per aanroep | doel | — |
| Controller | 0 als leeg (aanwezigheid elke 20 ticks); ≤ 0,5 ms/tick actief | doel | [05 §7] |
| Blokwijzigingen runtime | ≤ 500 per mechanismewissel; herstel ≤ 2.000/tick (`restoreBlocksPerTick`) | doel | [20 §1.7] |
| Snapshot | alleen veranderlijke boxen, ≤ 100k blokken per dungeon | doel | [20 §5] |
| Entities | mobs tegelijk ≤ 4 solo / ≤ 10 met 4 spelers; ≤ 40 per run; actieve displays ≤ 64 | doel | [08], `_raw/08` |
| Display-interpolatie | 0–59 ticks per keyframe | hard | [05 §4.1] |
| Payloads | regio's ≤ 16 KB (limiet S2C 1 MiB); staatswijziging ≤ 256 B | doel/hard | [05 §5.4] |
| Chunk tickets | alleen ACTIVE secties, ≤ 5 × 5 chunks, vrij bij einde of time-out | doel | [05 §4.4] |
| Simulatieafstand | standaard 10 chunks (±160); daarom mechanismen op staat, niet op ticks | feit | [05 §4.4] |
| Zuiger | 12 blokken per duw (niet gebruikt) | hard | [05 §4.3] |

---

## 6. Risico's

| # | Risico | Kans / impact | Vroeg afvangen in | Maatregel |
|---|---|---|---|---|
| 1 | **Beeld**: 3D-componeren is Claude's zwakte; het blijft een "arena" | hoog / hoog | D0 plaat, D2 plankaart, D5 dag 1 | Bouwregels in de modules, reviewer-agent, studio + in-situ, gebruiker kijkt vroeg |
| 2 | Per chunk het hele ontwerp herberekenen | middel / hoog | D1 budgettest | Chunk-index, één buffer per chunk, parser |
| 3 | Draadveiligheid en re-entrancy van het plan | middel / hoog | D1 test met 8 threads | Onveranderlijk plan, `ConcurrentHashMap` zonder `computeIfAbsent`, vooraf bij serverstart; bij D3b een ThreadLocal-guard |
| 4 | Water, lava of grotten in de dungeon | middel (hoog bij 3→4) | D3 waterscan, D5 sweep | Schil + feature-guard, boven Y −50, masker als escalatie |
| 5 | Perf in zone 3→4 (al boven budget) | middel / middel | D3, D9 meting | Basisoplossing raakt de noise niet |
| 6 | Embedding faalt in extreem terrein (2→3 Y 70 of 132, 4→5 spleten, 3→4 kloof) | hoog / hoog | D1 sweep over 200 seeds | Ankers per grens, ≤ 16 sub-seeds, vaste fallback-geometrie |
| 7 | Regressie in de goedgekeurde tempels | laag / hoog | D1, D5 | Alleen een aansluitopening; GameTests van de wachters blijven groen; voor/na-shots |
| 8 | Soft-locks en multiplayer-staat | middel / hoog | D4 GameTests | Staat = data; idempotente overgangen; nooit reset met spelers binnen; geen onomkeerbare deur zonder terugweg |
| 9 | Pearl/chorus slaan poorten over; bescherming hindert mechanismen | zeker / middel | D4 | Teleport-guard; de engine schrijft direct |
| 10 | Bewegende delen haperen bij lag | middel / middel | D4b | Geen dragende platforms |
| 11 | Chunks ontladen midden in een sequentie | middel / middel | D4, D7 | Staat in `SavedData`, tickets tijdens ACTIVE |
| 12 | Bestaande werelden hebben geen dungeon | zeker / laag | D1 | Versie in de piece-NBT; runtime uit als het niet gegenereerd is; `/ca dungeon build` voor dev |
| 13 | Tempo ("te traag") | hoog / middel | D0 | Proef op één grens, kort, parallel, licht testen |
| 14 | Overlap met andere fasen of scopes (ringmonsters, loot, muur in fase 5) | middel / middel | D0 | Placeholders + backlog; de fase-5-muur niet bouwen |
| 15 | Vanilla-structures (mijnschacht, trial chambers) in ring 1 raken het volume | laag / middel | D5 sweep | De dungeon schrijft als laatste; zo nodig een exclusion-zone |
| 16 | Client-fog zonder seed, of een client-class op de server | laag / hoog | D6 | Regiotabel via payload; `runServer` |

---

## 7. Open vragen voor de sparring

Gededupliceerd uit `01`–`09`, `20` en `21`. Per ronde ≤ 4 vragen (CLAUDE.md §3); de aanbevolen optie staat bovenaan.

- **C** = complexiteit, **MP** = multiplayer-impact, **G** = speelgevoel.
- **Raakt** = eerdere besluiten in `fase-4-zegelwachters-concept.md`.

Vooraf, alleen ter bevestiging: de dungeons vallen onder besluit 10 (tempels naar voren gehaald in fase 4) en zijn dus geen fase 3-werk.

### Ronde 1 — Vorm

**V1 — Waar ligt de dungeon ten opzichte van de tempel?** Raakt: voorlopig "kort voorhof met de poort".
- a. *(aanbevolen)* Onder of in de tempel (§3.2): voorhof → afdaling → dungeon → de arena in → uitgang aan de N+1-kant. C: M, past in één start. MP: neutraal. G: opgevouwen ruimte, Souls-achtig.
- b. Ervoor, bovengronds, als tweede start. C: H. G: kasteeltocht, meer landschap.
- c. Rondom (arena als hart). C: M. Alleen mogelijk bij 3→4 en 4→5.

**V2 — Wat is "de poort naar de volgende ring"?** Raakt: voorlopig "grens openen = vlag"; de muur in fase 5.
- a. *(aanbevolen)* Een doorloop-uitgang achter de arena naar de N+1-kant, met een uitzichtpunt. Opent bij de eerste winst en blijft open voor de hele wereld; de muur van fase 5 blijft het slot per speler. C: M. MP: één gedeelde staat. G: echte overgang plus onthulling.
- b. Een uitgang die per speler passeerbaar is (collision per speler, gesynct). C: H. MP: risico op desync. G: zuiver, maar dubbel met de muur.
- c. Een lift of teleport na de winst. C: L. G: voelt afgeplakt.
- d. Geen fysieke uitgang (zoals nu). C: 0. G: blijft een "arena".

**V3 — Lengte (clear-tijd zonder boss).**
- a. *(aanbevolen)* Kort en groeiend: 1→2 ~5–8 min (6–8 knopen) tot 4→5 ~12–15 min (10–12 knopen). C: M. G: een dungeon zonder sleur.
- b. 8–12 tot 20–25 min [08]. C: H, ongeveer twee keer zoveel bouw. G: legacy dungeon, met het risico op slijtage vóór de boss.
- c. 3–5 min, 3–4 ruimtes. C: L. G: een voorportaal, mogelijk nog steeds "arena".

**V4 — Variatie per seed.**
- a. *(aanbevolen)* Een vaste missiegraaf, en de geometrie past zich per seed aan. C: M. G: authored; de plaat is wat je krijgt.
- b. Een vaste ruggengraat met 1–2 variabele zijtakken. C: M–H. G: per wereld iets anders.
- c. Een grammatica die genereert. C: H. G: risico op generiek.

### Ronde 2 — Inhoud

**V5 — Mobs.** Raakt: voorlopig "geen vallen of mobs". De ringmonsters zijn nog niet gespard.
- a. *(aanbevolen)* 2–4 gescripte encounters per dungeon (§3.7), met placeholders tot de ringmonsters samen met de dungeons ontworpen zijn. C: M. MP: schaal per speler in de zone. G: hinderlagen.
- b. Geen mobs: omgeving, puzzels, geluid. C: L. G: stiller, meer Zelda of Talos.
- c. (a) plus een mini-boss per dungeon, een "echo van de wachter". C: H (`mobs` en `textures` per grens). G: een piek halverwege.

**V6 — Vallen en falen.** Raakt: voorlopig "uitworp naar het voorhof" (4→5).
- a. *(aanbevolen)* Eerlijke vallen: met waarschuwing vooraf en beperkte schade. Een val in een afgrond = uitworp naar de laatste haard, zonder itemverlies. C: M. G: spanning zonder MC-itemstraf.
- b. Echte dood mogelijk. C: L. G: hard, en items terughalen in een beschermde dungeon is lastig.
- c. Alleen tijdverlies. C: L. G: weinig spanning.

**V7 — Zegelsokkels en ritueel.** Raakt: **besluit 4 en 6**.
- a. *(aanbevolen)* Het ritueel blijft in de arena; de dungeon leert de mechaniek die het gevecht toetst [09 §7]. C: L. Het geteste gevecht verandert niet.
- b. De sokkels verspreid over de dungeon, en de vierde wekt de wachter. C: H (trigger in `WardenArena`, sokkelstaat, reset). G: een hub met vier takken.
- c. De arenasokkels blijven, plus een binnenslot met een gimmick-sleutel. C: M.

**V8 — Beloning.** Raakt: **besluit 8**.
- a. *(aanbevolen)* Geen items: de beloning is een shortcut, een uitzicht, verhaalscènes en de poort. C: L.
- b. Kleine consumabele loot in zijkamers. C: M (block entities en loot tables). Afwijking van besluit 8: van de tempel, niet van de wachter.
- c. Per speler eenmalig een vault-achtig kistje. C: M. MP: eerlijk. Afwijking van besluit 8.

### Ronde 3 — Spelers en staat

**V9 — Checkpoint en respawn.** Raakt: **besluit 6** ("dood = buiten"). Opties in §3.8.
- a. *(aanbevolen)* Een zegelhaard, waarbij het bed behouden blijft.
- b. De haard zet het gewone spawnpunt.
- c. Uitworp zonder dood.
- d. Geen checkpoint.

**V10 — Staat en reset.** Raakt: besluit 13.
- a. *(aanbevolen)* Hybride: mechanismen en shortcuts zijn gedeeld en blijvend (wie iets opent, opent het voor iedereen). Encounters en vallen resetten als de dungeon N minuten leeg is of na een gevecht. Nooit een reset met spelers binnen. C: M. MP: robuust. G: helpers zijn snel binnen.
- b. Alles reset na N minuten leeg, ook de shortcuts. C: M. G: helpers lopen alles opnieuw.
- c. Staat per speler. C: H. MP: desync. Afgeraden [01 §2.3].

**V11 — Helpers en herbevechten.**
- a. *(aanbevolen)* Een shortcut van het voorhof naar de drempel van de arena, geopend door de eerste die uitspeelt, voor iedereen. C: L. Past bij V10a.
- b. Per speler geopend. C: H.
- c. Altijd de hele dungeon. C: 0. G: herbevechten wordt een sleur.

**V12 — Mogen spelers iets plaatsen?** Raakt: **besluit 15**; de lichtregel van de void-meter bij 4→5; [09 V10].
- a. *(aanbevolen)* Alleen lichtbronnen (whitelist-tag), die bij een reset weer verdwijnen. Breken blijft verboden. C: L–M. G: duisternis als spel, en de lichtregel bij 4→5 werkt.
- b. Niets. Het licht komt van vaste bronnen en mechanismen. C: 0. G: geregisseerd.
- c. Alles plaatsen, niets breken. C: L. G: risico op dichtbouwen en cheesen.

### Ronde 4 — Techniek (aanbevelingen uit §3; korte bevestiging)

**V13 — Ruggengraat.**
- a. *(aanbevolen)* Eén dungeon-piece met een index (§3.1).
- b. Een piece per sectie.
- c. Gekoppelde starts.

**V14 — Migratie.**
- a. *(aanbevolen)* M1 + dunne M3 (§3.3).
- b. M2.
- c. M3 volledig.

**V15 — Ondergrond.**
- a. *(aanbevolen)* Schil + feature-guard. Natuurlijke grotten raken de dungeon alleen waar het plan een inbraak toestaat (§3.4).
- b. Meteen ook een aquifer-masker. C: H, en het raakt de perf.
- c. Grotten vrij laten. C: L. Risico op water, lava en omzeilen.

**V16 — Bewegende delen.**
- a. *(aanbevolen)* Blokwissel + display, geen dragende platforms (§3.5).
- b. Korte liften in stappen.
- c. Zuigers die de engine bedient.

### Ronde 5 — Techniek en werkwijze

**V17 — Enderparel en chorus.**
- a. *(aanbevolen)* Verbod in dungeon en arena (§3.6).
- b. Zone-bewust.
- c. Geen blokkade.

**V18 — Sfeer.**
- a. *(aanbevolen)* Een regiotabel plus client-fog: fijnmazig, zelf in de hand.
- b. Een eigen dungeonbiome: ambient, muziek en fogkleur gratis, maar per cel van 4×4×4. Het raakt het hete BiomeSource-pad en de surface rules [05 §5.3].

**V19 — Paletten.**
- a. *(aanbevolen)* Java-records, tweezijdig, verkleurend naar de uitgang.
- b. JSON in een datapack: aan te passen zonder build, maar bloknamen worden pas in het spel gecontroleerd.
- c. Eén palet per grens, zonder verkleuring.

**V20 — Proefgrens.**
- a. *(aanbevolen)* 1→2: de eerste dungeon die spelers zien (legt de mal en de lengte vast), de kleinste arena, en vanilla-grotten en aquifers toetsen de schil vroeg. `VeilMistFog` bestaat al. Wacht wel op de merge van de Sluier (INT).
- b. 4→5: droog en voorspelbaar, maar verticaal en met de void, dus een uitzondering en minder representatief.
- c. 3→4: de sterkste poort, maar met het hoogste water- en perf-risico.

### Ronde 6 — Bij de plaat per grens

**V21 — Condities binnen.**
- a. *(aanbevolen)* Alleen de bestaande, door bronnen gedreven regels: hitte bij lava (2→3, 3→4), gif bij gas of gifpoelen, en de lichtregel van de void-meter (4→5) als mechaniek. Geen nieuwe conditieregels.
- b. De dungeon is een schuilplaats.
- c. Een eigen dungeonconditie (`conditions`-werk).

**V22 — Water bij 3→4.**
- a. *(aanbevolen)* Een rotsschil, met nissen en richels achter de vallen alleen als bewuste, geplande openingen. De waterscan is een harde eis.
- b. De dungeon raakt meer en vallen echt; het water staat in `restore`-boxen. C: H.

**V23 — Zicht en drempel.**
- a. *(aanbevolen)* Eerst zien, later bereiken: een venster op de arena en een glimp van ring N+1, plus een eigen drempelvorm per grens (gatehouse, kolossengevel, watergordijn, hemelglasring).
- b. Geen zicht vooraf, wel een verrassing.
- c. Overal dezelfde mistpoort.

**V24 — Tekst en lore.**
- a. *(aanbevolen)* Strikt visueel: één verhaalscène per ruimte plus zegelrunen. Lore-objecten gaan naar de backlog (fase 5).
- b. Een paar leesbare tabletten.

Te bevestigen zonder vraag (aanbeveling):
- Geen retrofit van bestaande werelden: een nieuwe wereld plus `/ca dungeon build` voor dev.
- De budgetten uit §5.
- De kijklus (D2) parallel aan de engine.
- De Nether blijft zonder dungeon (voorlopig besluit).
- Het beschermde gebied = dungeon + schil + tempel. De aanloop buiten de tempel blijft gewoon land [02 V4, 06 V9].
- Klimroutes alleen via gebouwde trappen en richels, minstens 2 breed [06 §6].

---

## 8. Bronnen

- Onderzoek in deze map:
  - `01`–`09`, `20`, `21`;
  - `_raw/08-trial-spawner-fetch.md` en `_raw/11-minecraftwiki-trial-chambers.md` (Trial Spawner-getallen);
  - `_raw/11-twilightforest.md` (progressiebescherming);
  - `_raw/11-cataclysm.md` en `_raw/04-cataclysm-fetch.md` (sleutel uit de dungeon).
- Ontwerp:
  - `docs/design/fase-4-zegelwachters-concept.md` (besluiten 4, 6, 8, 10, 13–15, 17, 18 en de voorlopige punten);
  - `docs/design/02-beslissingenlog.md` (2026-10-23: structure-engine procedureel);
  - `docs/plans/structures/engine-case-study.md` (§1, §4, §7).
- Code (`wt/f4-wint`, `d4c16831`, alleen gelezen):
  - `temple/{TempleDesign,TempleLayout,TempleCanvas,TempleProtection,WardenSite,WardenSites,SpotContext,HeightContext}.java`;
  - `temple/structure/*`;
  - `entity/warden/arena/{WardenArenas,ArenaSnapshot}.java`;
  - `worldgen/chunk/{RingChunkGenerator,RingAquifer,CarverLava,WorldgenWarmup}.java`;
  - `mixin/` (Temple*Mixin, WorldCarverLavaMixin).
- Geverifieerd in `build/moddev/artifacts/neoforge-21.1.252-sources.jar`:
  - `PlayerRespawnPositionEvent` (`setDimensionTransition`, met een vlag die de oude spawn bewaart);
  - `TrialSpawnerConfig` (velden);
  - `EntityTeleportEvent`, `TicketController` + `RegisterTicketControllersEvent`, `PieceBeardifierModifier`.
- Niet geverifieerd en te toetsen in D1/D4:
  - het exacte gedrag van `PlayerRespawnPositionEvent` bij een spawnpunt in een andere dimensie;
  - of features van buurchunks in 1.21.1 echt alleen via hun oorsprong af te vangen zijn: de feature-guard moet dat in D3 aantonen met een seed-sweep.
