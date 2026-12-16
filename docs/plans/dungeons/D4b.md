# D4b — display-animatie van mechanismen

Scope: `infra`. Worktree `P:/Projecten/Java/wt/f4-d4b`, branch `f4/dungeon-displays`, vanaf `f4/dungeon-int` met D4.
Bron: besluit 37 ("bewegende delen = blokwissel + display-animatie, geen dragende platforms"); `30-engine-voorstel.md` §3.5;
`05-mc-technisch.md` §4.1–4.2 (interpolatie 0–59 ticks, lineair, client-side).

## 1. Doel en scope
De `swap`-mechanismen van D4 bewegen zichtbaar in plaats van te "knippen": valhek omhoog, mistpoort lost op, Sluierpoort
schuift open. Volgorde altijd: **staat eerst in `SavedData`** → echte blokken weg (openen) → block displays interpoleren in
keyframes van 4–10 ticks (≤ 59) → displays weg. Sluiten omgekeerd: displays komen, daarna de echte blokken. Geen botsing op
displays, nooit iets waar spelers op staan. Zonder `anim` in de spec blijft het instant (D4-gedrag).

## 2. Bestanden en classes
```java
// dungeon/runtime/anim/
public final class MechanismAnimator {
    static void play(ServerLevel level, BoundingBox worldBox, Map<BlockPos, BlockState> blocks, Motion motion, boolean opening);
}
public sealed interface Motion permits Motion.Slide, Motion.Dissolve, Motion.Sink {
    record Slide(Vec3 offset, int ticks) implements Motion {}        // valhek: omhoog, 2–4 keyframes
    record Dissolve(int ticks) implements Motion {}                  // mistbarrière: schaal → 0 + deeltjes
    record Sink(int depth, int ticks) implements Motion {}           // deur zakt in de vloer
}
final class DisplayTrack   // tagt displays (TEMPORARY_TAG van ArenaSnapshot), keyframes via teleport_duration/interpolation; opruimen
                           // na de laatste keyframe én bij laden (verweesde displays weg), zodat een herstart midden in een animatie niets achterlaat
```
- **Wijzigt:** `dungeon/runtime/mech/SwapMechanism` leest `args.anim` (`slide:0,5,0:40`, `dissolve:30`, `sink:6:30`) en roept de
  animator aan; `instant` (laden, reset) slaat de animatie over.
- Budget: actieve displays ≤ 64 per dungeon; één pakket per segment; licht alleen bij begin en eind.
- Hergebruik: `ArenaSnapshot.TEMPORARY_TAG` (opruimen bij restore), vanilla `Display.BlockDisplay`.

## 3. Client/server-impact
Server spawnt vanilla block displays; de client interpoleert zelf. Geen eigen payloads, geen client-code, geen protocol-bump.

## 4. Tests
- GameTest `DungeonDisplayGameTests` (batch `dungeon_d4b`): openen → na afloop 0 displays met de tag, blokken = lucht; sluiten → blokken
  terug, 0 displays; herladen midden in een animatie → geen verweesde displays, eindstaat klopt.
- Handmatig: dedicated server + 2 clients, valhek van de sample openen/sluiten, één keer met `/tick rate 10` als lag-simulatie:
  geen hapering die de eindstaat verandert. 2–3 shots of een korte opname in `build/test/shots/d4b-report/`.

## 5. Definition of done
- [x] Drie motions werken op de sample; instant-pad ongewijzigd; GameTests groen; `runServer` + ~~2~~ 1 client gezien (zie §8).
- [x] `CODEBASE.md` regel bij "Dungeon-runtime"; `/code-review` (low) `ac5c869c..bb2690c1`: geen bevindingen; commits `infra: …`.

## 6. Open ontwerpvragen
Geen; snelheden en afstanden staan in de spec-args en worden in D5 per mechanisme gekozen (getallen, geen ontwerpkeuze).

## 7. Afhankelijkheden en omvang
Na D4 (in `f4/dungeon-int`). Parallel met D5/D5c/D6/D7. D5 schrijft `anim`-args; zonder D4b werkt alles instant.
Omvang **S**, ~300 regels.

## 8. Voortgang (D4b, 2026-12-10)
Gebouwd op `ac5c869c` (`f4/dungeon-int` na INT-E) in `f4/dungeon-displays`. Kaart: `CODEBASE.md` "Dungeon-runtime (D4)" →
punt **displays (D4b)**. Besluiten: §9; nog voorlopig: `voorlopig-dungeons.md` §D4b (geen eigen eindgeluid).
- **`dungeon/runtime/anim/`:** `Motion` (sealed: `Slide(offset, ticks)`, `Dissolve(ticks)`, `Sink(depth, ticks)`; `parse` van
  `slide:x,y,z:ticks` / `dissolve:ticks` / `sink:depth:ticks`, ticks 8–200, afstand ≤ 16; `ease` en `pose(away)` als
  display-transformatie; `rotated` met de site mee; `keyframes(ticks)` = minstens 2, elk ≤ 10 ticks). `DisplayTrack` (één box in
  beweging: een block display per bewegend blok, getagd `corruptedadventure.dungeon_display` + `ArenaSnapshot.TEMPORARY_TAG`;
  2 ticks aanloop (de client kent eerst de beginpose), keyframes via `transformation` + `interpolation_duration` +
  `start_interpolation` (geforceerd), na de laatste de settle (sluiten: de echte blokken) en een tick later de displays weg).
  `MechanismAnimator` (`play`, `isPlaying`, `stop`, `active`, `forget` (tests); tikt op `LevelTickEvent.Post`, stilgezet bij
  `/tick freeze`; budget per dungeon (`owner` = `plan.site()`) `[dungeons] maxActiveDisplays` 64, daarboven instant).
- **Afwijking van §2 (technisch):** transformatie-interpolatie i.p.v. teleport: de entity blijft op zijn blok, dus licht van de
  geopende opening en hij mag de muur/vloer in (daar verborgen). `play` krijgt `owner` (budget) en `settle` (sluiten).
- **Verweesde displays** (herstart of chunk-unload midden in een animatie): `EntityJoinLevelEvent` weigert een getagde display
  die niet bij een lopende track hoort (ook bij laden van schijf), en `stop(box)` ruimt ze op als het mechanisme na het laden
  instant opnieuw wordt toegepast.
- **`SwapMechanism`:** leest `args.anim`; openen = blokken meteen weg + displays van wat er stond gaan weg; sluiten = displays
  van de gesloten vorm (tralies al verbonden, als `updateFromNeighbourShapes` met de rest van de poort al op zijn plek) komen,
  de echte blokken + wegduwen aan het eind. `instant` (laden, reset) stopt een lopende animatie en zet de eindstaat. Zelfde
  richting nog bezig = niets nieuws. Slechte `anim` = instant + één waarschuwing.
- **AT:** `Display.setTransformation`, `setTransformationInterpolationDuration`, `setTransformationInterpolationDelay`,
  `Display$BlockDisplay.setBlockState` public.
- **Dev:** `/ca dungeon anim <dungeon> <mechanism> open|close [motion]` (`DungeonAnimCommand`): beweegt een swap met zijn eigen
  of een opgegeven `anim`, zonder vlaggen (ook het sluiten van permanente poorten van de sample); bij herladen gelden de vlaggen.
- **Tests (2026-12-10):** unit `MotionTest` (6: vormen lezen/weigeren, keyframes 8–200 ticks ≥ 2 van 4–10 ticks, curves
  0→1 zonder terug, poses, draaien als `BlockPos.rotate`), `FlagLogicTest`, `ClientIsolationTest` groen. GameTests
  `DungeonDisplayGameTests`: `dungeon_d4b` (drie poorten slide/sink/dissolve open en dicht: gat meteen leeg, 9 displays per
  poort, daarna 0; sluiten: eerst displays, tralies aan het eind; herstart midden in openen én sluiten: verweesde displays
  weg, eindstaat volgens de vlag, een verweesde display komt het level niet in) en `dungeon_d4b_budget` (budget 8 < 9:
  instant, 0 displays). Volle suite `runGameTestServer` 2× : 171 tests, 170 groen, alleen de bekende flaky
  `nexttobigwateritrisesoutofit` (backlog); alle `dungeon_d4*` groen.
- **Handmatig (dedicated server + 1 client, `[dungeons] devSample = "the_veil_warden"`, sample-`exit_gate` via
  `/ca dungeon anim`):** slide/dissolve/sink open en dicht; `/tick rate 10` → eindstaat klopt, 0 displays; echte herstart
  midden in een animatie (`save-all flush`, stop, start, chunk geforceload) → 0 displays terug van schijf. Shots
  `build/test/shots/d4b-report/` 1–6 (dicht, slide open, slide dicht, dissolve, sink, weer dicht = 1).
- **Niet gedaan:** tweede client (slotregel: één clientsessie); vanilla displays zijn per speler niets anders, de
  2-clientcheck valt in D8/de teststop.
- **Kanttekeningen:** een richting omdraaien midden in de beweging springt visueel (backlog); bij een dichte (opake) poort
  rendert de display de laatste tick vóór hij weg is donker (licht op zijn blokpositie). Gerichte GameTests met mockspeler
  werken niet op `runServer` (backlog).

## 9. Besluiten (gebruiker, 2026-12-10)
- `dissolve`: vanilla `cloud`-wolkjes, traag, bij de start en elke keyframe (≤ 48 per keer, over de box). `Motion.Dissolve`.
- Bewegingscurve: `slide` smoothstep (zwaar aan en uit), `sink` t² (versnelt omlaag; sluiten loopt dezelfde curve omgekeerd:
  komt traag los en slaat dicht), `dissolve` lineair; keyframes van ≤ 10 ticks (minstens 2), lineair daartussen op de client.
  `Motion.ease`.
- Tijdens een sluitanimatie is het gat nog open: spelers en mobs mogen er tot de settle door glippen (de vlag zegt al dicht,
  de echte blokken komen aan het eind; `pushOut` duwt dan alleen spelers weg). Bewust zo gelaten (review D8, punt 3): een
  poort die een arena afsluit of water tegenhoudt krijgt dan geen anim of een korte duur.
