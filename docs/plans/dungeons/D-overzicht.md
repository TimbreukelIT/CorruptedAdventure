# D — overzicht: dungeon-engine + proef De Onderkerk (1→2)

> **Antwoord gebruiker 2026-12-09:** alle VRAAG-punten in D-overzicht en D1–D8 → **de aanbevolen optie** (expliciet bevestigd:
> zijloot eenmalig per wereld, miniboss eenmalig per wereld, glimp van ring 2 via torenvenster aan de −x-kant). Bouwagents behandelen
> de aanbevolen opties als besluit; nieuwe vragen die tijdens de bouw opduiken gaan via de hoofdsessie naar de gebruiker.


Plan, 2026-12-09. Niets gebouwd. Bron van waarheid: `docs/design/fase-4-zegelwachters-concept.md` §"Zegeldungeons", **besluiten
26–38**. Techniek volgens `docs/research/dungeons/30-engine-voorstel.md` (§2 lagen, §3 keuzes, §5 budgetten), proef volgens
`31-concepten-grens-1-2.md` concept A (+ klok als waarschuwingstaal, + lage eigen rug onder de uitzichtboog). Code gelezen in
`P:/Projecten/Java/wt/f4-wint` @ `955af72f` (base + zon + as + ontbonden + sluier). Paden relatief aan
`src/main/java/nl/timtoys/corruptedadventure/`, tenzij anders vermeld. Omvang: S < ½ dag, M ½–2 dagen, L > 2 dagen.

## 1. Voorwaarde
- `f4/warden-int` (INT van de vier wachters) staat op `main`. Alle D-branches starten pas daarna; D1 en D5 wijzigen
  `temple/**`, dat op `f4-wint` nog in beweging is.
- Agentregels: main kopieert `build/agent-rules-wardens.md` naar `build/agent-rules-dungeons.md` met de tabel van §3 hieronder.
  Wijziging t.o.v. de wachterregels: **max. 2 slots per agent** (`tools/test/slots.sh run -n …`), en de testset per stap uit het
  eigen planbestand.
- Voorlopige keuzes (bouwen met de aanbevolen optie, bevestigen bij de teststop): `docs/plans/dungeons/voorlopig-dungeons.md`,
  elke stroom een eigen kopje.

## 2. Stappen

| Stap | Wat | Categorie | Worktree (`P:/Projecten/Java/wt/`) | Branch | Omvang | Start na |
|---|---|---|---|---|---|---|
| D1·0 | contract: records, interfaces, stubs (2 commits: `structures:` plan/gen/style/module + commandostubs; `infra:` runtime-interfaces + payloadrecords) | `structures` / `infra` | `f4-d1` | `f4/dungeon-core` | S (1–2 u) | voorwaarde |
| D1 | engine-kern: plan, index, piece, rollenbuffer, passes, kernmodules | `structures` | `f4-d1` | `f4/dungeon-core` | L ~1.800 r | D1·0 |
| D2 | kijklus: plankaart, studio-doel, chunkparser | `infra` | `f4-d2` | `f4/dungeon-view` | M ~500 r | D1·0 op main |
| D3 | ondergrond: feature-guard, scan | `worldgen` | `f4-d3` | `f4/dungeon-ground` | S–M ~300 r | D1·0 op main |
| D4 | runtime-kern: staat, mechanismen, bescherming, haard, sync | `infra` | `f4-d4` | `f4/dungeon-runtime` | L ~1.500 r | D1·0 op main |
| D4b | display-animatie van mechanismen | `infra` | `f4-d4b` | `f4/dungeon-displays` | S ~300 r | D4 in INT-E |
| D5 | proef De Onderkerk: blueprint, modules, palet, Veil-systeem | `structures` | `f4-d5` | `f4/dungeon-veil` | L ~2.000 r | D1 in INT-E |
| D5b | dungeonblokken: haard, sluierlamp, mistbarrière, tag, loot | `blocks` | `f4-d5b` | `f4/dungeon-blocks` | S–M ~400 r | D1·0 op main |
| D5c | textures en modellen van de D5b-blokken | `textures` | `f4-d5c` | `f4/dungeon-textures` | S | D5b in INT-E |
| D6 | sfeer: regiofog, ambient, mistdeeltjes (client) | `atmosphere` | `f4-d6` | `f4/dungeon-atmosphere` | S–M ~400 r | D4 in INT-E |
| D7 | encounters, mistgeboren-regel, miniboss-placeholder | `mobs` | `f4-d7` | `f4/dungeon-encounters` | M–L ~1.000 r | D4 + D5b in INT-E |
| D8 | INT-P + formele checks + teststop gebruiker | — | `f4-dint` | `f4/dungeon-int` | M | alles |

Splitsing per categorie (CLAUDE.md §2): engine (`structures`) los van runtime (`infra`), afsluiting (`worldgen`), blokken
(`blocks`), textures, sfeer (`atmosphere`) en vijanden (`mobs`). Een stroom commit alleen in zijn eigen categorie.

## 3. Volgorde en parallelle groepen

```
voorwaarde: f4/warden-int op main
  └─ D1·0 contract (f4-d1, eerste commit) ──> main merget direct naar main (compileert, geen gedrag)
       ├─ Golf 1 (parallel, vanaf main@contract):  D1 · D2 · D3 · D4 · D5b
       │     └─ INT-E (f4-dint, branch f4/dungeon-int vanaf main): merge D1 → D4 → D3 → D5b → D2, licht testen
       ├─ Golf 2 (parallel, vanaf f4/dungeon-int):   D5 · D4b · D5c · D6 · D7
       │     (D5 mag al starten zodra D1 in f4/dungeon-int zit)
       └─ D8 INT-P (f4-dint): merge D5 → D4b → D5c → D7 → D6, volle build + formele checks → main → teststop
```
- **Golf 1** raakt geen gedeelde packages: elk werkt in eigen packages tegen het contract (§4). D2 tekent met `SampleBlueprint`,
  D3 test met de dev-schakelaar `devSample` (D1), D4 test met handgemaakte `DungeonPlan`-records.
- **Golf 2** werkt op de echte engine. D6 en D7 testen eerst met de sample-dungeon en een testregio; de koppeling aan de
  Onderkerk volgt in D8.
- Gelijktijdig: maximaal 10 agents; elk max. 2 slots.

## 4. Contract (D1·0) — vooraf afgesproken interfaces

D1 levert dit in zijn **eerste commit**, met lege of stub-implementaties die compileren; main merget die commit naar `main`
voordat golf 1 start. Na D1·0 wijzigt alleen de eigenaar (§5) een signatuur, en alleen na een bericht aan main.

```java
// dungeon/plan — eigenaar D1. Alle coördinaten LOKAAL t.o.v. de tempelsite (zoals TempleLayout); runtime rekent via site().world(..)
public record Port(BlockPos local, Direction facing, int width, int height) {}
public record DungeonSite(WardenKind kind, WardenSite anchor, Map<String, Port> ports) {}   // "entry", "arena", "exit"
public interface TerrainProbe { int surface(int x, int z); int floor(int x, int z); }        // lokale kolom → lokale y
public interface DungeonBlueprint { int version(); MissionGraph graph(); DungeonPlan embed(DungeonSite site, TerrainProbe t, long seed); }
public final class DungeonBlueprints { static void register(WardenKind k, DungeonBlueprint b); static Optional<DungeonBlueprint> of(WardenKind k); }
public record DungeonPlan(int version, WardenKind kind, WardenSite site, BoundingBox bounds, List<Element> elements,
        List<SectionSpec> sections, List<MechanismSpec> mechanisms, List<EncounterSpec> encounters, List<RegionSpec> regions,
        List<HearthSpec> hearths, List<BoundingBox> protect, List<BoundingBox> catchVolumes, Map<String, BlockPos> marks) {}
public record Element(String id, String node, Shape shape, Module module, int priority, boolean surface) {}
public record SectionSpec(String id, List<BoundingBox> zone, List<BoundingBox> restore) {}           // eenheid van reset
public record MechanismSpec(String id, String type, String section, BoundingBox box, Direction facing,
        List<String> opensWhen, boolean permanent, Map<String, String> args) {}                       // type → Mechanisms-registry
public record EncounterSpec(String id, String section, BoundingBox trigger, List<BlockPos> spawns, String roster,
        int waves, @Nullable String setsFlag, boolean once) {}
public record RegionSpec(String id, BoundingBox box, String fog, float density, @Nullable ResourceLocation ambient) {}
public record HearthSpec(String id, BlockPos block, BlockPos respawn, float yaw, BoundingBox activate) {}
public final class DungeonPlans {                                      // impl D1; cache zoals WardenSites.SPOTS
    static Optional<DungeonPlan> plan(WardenKind k, long seed, HeightContext h); static Optional<DungeonPlan> plan(WardenKind k, ServerLevel overworld);
    static List<BoundingBox> guardVolumes(long seed);                  // wereld-AABB's van ondergrondse elementen + schil (D3)
}
// dungeon/style + dungeon/gen — eigenaar D1
public enum Role { SHELL, WALL, WALL_TRIM, FLOOR, FLOOR_ACCENT, CEILING, PILLAR, ARCH, STAIR, RAIL, LIGHT, LIGHT_HIDDEN,
                   RUBBLE, SEDIMENT, GROWTH, CORRUPTION, STRATA, FLUID, MECHANISM, PORT, AIR, KEEP }
public enum Form { FULL, STAIR, SLAB, WALL, PANE, FENCE, CARPET }
public record Voxel(Role role, Form form, Direction facing) {}
public interface Module { BoundingBox bounds(); void emit(RoleBuffer.Sink sink, ModuleContext ctx); }
// dungeon/runtime — eigenaar D4 (D1·0 levert alleen deze signaturen; DungeonSignals.fire is tot D4 een no-op)
public interface DungeonContext { ServerLevel level(); DungeonPlan plan(); boolean flag(String id); void setFlag(String id, boolean on, boolean permanent);
    float value(String key); void setValue(String key, float v); List<ServerPlayer> playersIn(String section); int peakPlayers(String section); void holdChunks(String owner, boolean hold); }
public interface DungeonSystem { String id(); default void tick(DungeonContext c) {} default void onFlag(DungeonContext c, String flag, boolean on) {}
    default void onSignal(DungeonContext c, BlockPos pos, String signal, @Nullable ServerPlayer by) {} default void reset(DungeonContext c, String section) {}
    default CompoundTag save() { return new CompoundTag(); } default void load(CompoundTag tag) {} }
public final class DungeonSystems { static void register(WardenKind k, Supplier<DungeonSystem> f); static void registerForAll(Supplier<DungeonSystem> f); }
public interface Mechanism { void apply(ServerLevel level, DungeonPlan plan, MechanismSpec spec, boolean open, boolean instant); }
public final class Mechanisms { static void register(String type, Mechanism m); }
public final class DungeonSignals { static void fire(ServerLevel level, BlockPos pos, String signal, @Nullable ServerPlayer by); } // blokken → runtime
// network — records + codecs in D1·0; registratie, versie-bump en verzenden D4; client-handler D6
public record DungeonRegionsPayload(WardenKind kind, List<Region> regions) implements CustomPacketPayload {
    public record Region(String id, BoundingBox worldBox, String fog, float density, Optional<ResourceLocation> ambient) {} }
public record DungeonStatePayload(WardenKind kind, Map<String, Float> values) implements CustomPacketPayload {}
// command/dungeon — DungeonCommand (aggregator, 1 regel in CaCommand) met lege builders per eigenaar:
//   DungeonBuildCommand (D1) · DungeonMapCommand (D2) · DungeonScanCommand (D3) · DungeonStateCommand (D4)
```
Afspraken over vlaggen (strings, gedeeld door D4/D5/D7): `arena.fight`, `arena.won` (permanent), `arena.idle`, waarde
`arena.phase`; `lever.<id>`, `zone.<id>`, `encounter.<id>.cleared`, `miniboss.<id>.dead`; transient = staat die bij een
sectie-reset terugvalt.

## 5. Eigendom van bestanden en gedeelde bestanden

| Pad | Eigenaar | Anderen |
|---|---|---|
| `dungeon/{plan,gen,module,style,sample}/**`, `dungeon/field/{Field,DungeonNoise,Strata}` | D1 | lezen |
| `dungeon/dev/**`, `command/studio/**` (dungeon-doel), `tools/structures/studio.sh`, `tools/test/py/dungeon_chunks.py` | D2 | — |
| `worldgen/dungeon/**`, `mixin/DungeonFeatureGuardMixin`, `tools/test/dungeon-scan.sh` | D3 | — |
| `dungeon/runtime/**`, `dungeon/protect/**`, `config/DungeonConfig` | D4 (D4b: `dungeon/runtime/anim/**`) | — |
| `dungeon/veil/**`, `dungeon/field/{DecayField,CorruptionField,Sediment}` | D5 | — |
| `block/dungeon/**`, loot table `chests/veil_ossuary`, tag `dungeon_light_sources` | D5b | D5c: textures/modellen |
| `client/dungeon/**` | D6 | — |
| `dungeon/encounter/**`, `entity/dungeon/**`, `config/DungeonEncounterConfig` | D7 | — |

| Gedeeld bestand | Wie | Afspraak |
|---|---|---|
| `temple/TempleDesign`, `temple/structure/WardenTempleStructure`, `TempleCanvas`, `WardenSites` | D1 | klein: `ports()`, tweede piece, `lootChest`, `sampled` public |
| `temple/veil/VeilCloisterDesign` | D5 | `ports()`, derde poort (Sluierpoort), evt. uitworppunt (VRAAG D5) |
| `temple/TempleProtection`, `entity/warden/arena/ArenaSnapshot` | D4 | `isProtected` via `DungeonProtection`; snapshot alleen `public` |
| `network/ModNetwork` + `PROTOCOL_VERSION` | D4 | 2 regels; versie +1 (15 → 16, of de eerstvolgende vrije op main bij INT-E) |
| `registry/ModAttachments`, `registry/ModBlocks`, `ServerConfig`, `CommonConfig`, datagen-providers, `en_us`/`nl_nl` | D4, D5b, D7, D1 | eigen blok met kopcommentaar; union bij merge |
| `CorruptedAdventure`, `client/CorruptedAdventureClient`, `corruptedadventure.common.mixins.json` | D1, D3, D4, D5, D6, D7 | één regel per stroom onder het kopje "dungeons" |
| `CODEBASE.md`, `02-beslissingenlog.md`, `docs/backlog.md`, `voorlopig-dungeons.md` | allen | eigen kopje per stroom; union |
| GameTest-batches | allen | batchnaam `dungeon_<stap>` |

## 6. Merge-volgorde
1. **D1·0** → `main` (main zelf, na `compileJava` + `ClientIsolationTest`).
2. **INT-E** in `f4/dungeon-int` vanaf main, zodra de stromen klaar zijn: D1 → D4 → D3 → D5b → D2. Na elke merge `compileJava`
   + de eigen tests van die stap; na de laatste: `runData` (geen diff), volle `build` één keer, `runServer`-smoke. Main beslist of
   INT-E al naar `main` gaat (aanbevolen: ja, het verandert niets zonder blueprint en zonder `devSample`).
3. Golf 2 branches vanaf `f4/dungeon-int` (of main na INT-E).
4. **D8**: D5 → D4b → D5c → D7 → D6 in `f4/dungeon-int`; zie `D8.md`.

## 7. Testaanpak (licht, per stap)
- Per stroom: `compileJava`, de eigen unit-tests en GameTests (`--tests '*dungeon*' --tests '*ClientIsolationTest'`), `runData`
  alleen bij datagen. Geen volle `build`, geen perf/det/waterscan per stroom (uitzondering: D3 meet één keer, D1 logt budget).
- Visueel: plankaart-PNG's (seconden) eerst, studio-contactsheet daarna, in-situ als laatste. Hooguit ~8 shots per stroom in
  `build/test/shots/<stap>-report/`; paden direct aan main melden (besluit 16: previews zodra iets klaar is).
- Formele checks (determinisme, perf, waterscan, embed-sweep) alleen in D8.

## 8. Open punten op overzichtsniveau
- **VRAAG:** Eerst een proefplaat voor De Onderkerk (zoals bij de wachters), vóór D5 de details bouwt?
  - a. *(aanbevolen)* Ja, maar licht: D5 begint met de plankaart (missiegraaf, plattegrond per verdieping, doorsneden) uit D2
    plus één concept-render; de gebruiker keurt die op dag 1 goed, de bouw loopt intussen door. Risico "beeld" (30 §6 #1) vroeg af.
  - b. Een volledige plaat zoals de wachterplaten vóór D5. Langzamer (~½ dag), sterkste houvast.
  - c. Geen plaat; direct in-situ shots.
- **VRAAG:** Mag INT-E (engine zonder blueprint) al naar `main`, vóór de proef af is?
  - a. *(aanbevolen)* Ja: zonder geregistreerde blueprint verandert worldgen niets; golf 2 en andere stromen bouwen op main.
  - b. Nee, alles pas na D8 naar main (langer leven op een INT-branch, meer merge-werk met andere stromen).

## 9. Schatting
~7.000–8.000 regels incl. tests tot en met D8 (30 §4 schatte ~6k; de mistgeboren-regel, de miniboss-placeholder en de
Veil-mechanismen komen erbij). Doorlooptijd hangt aan de beeldrondes van D5 en de teststop, niet aan de code.

## 4b. Aanvullingen op het contract door D1·0 (90b225a0 + 528469bf, op main)
- `Form` heeft extra `STAIR_TOP`, `SLAB_TOP` (omgekeerde trap / bovenste slab voor lijsten en gewelven).
- `RoleBuffer.View { Voxel get(x,y,z) }`; `Sink extends View` + `put(...)`. Niets gezet = `Voxel.KEEP`. RoleBuffer zelf is nog een stub (D1).
- `ModuleContext` (final class): `plan()`, `area()` (lokale box die de sink nu houdt), `priority()`, `random(x,y,z)` (per lokale positie).
  `Transform(offset, rotation, mirror)` met `apply/invert/then`.
- `DungeonPresence.isGenerated(overworld, kind)` bestaat als stub (false tot D1), zodat D4 ertegen kan bouwen.
- Lookups voor D4: `Mechanisms.of(type)`, `DungeonSystems.create(kind)`.
- `Shape.Prism` = schuin oplopende tunnel (start, along, length, width, height, rise). Marks: `node.<id>` = sta-plek van een knoop
  (D2-graafkaart, `/ca dungeon tp`).
- Commandobouwers: elke stroom vult `static void attach(LiteralArgumentBuilder<CommandSourceStack> root)` in zijn eigen klasse in
  `command/dungeon/`.
