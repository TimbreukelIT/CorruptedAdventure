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
- [ ] Drie motions werken op de sample; instant-pad ongewijzigd; GameTests groen; `runServer` + 2 clients gezien.
- [ ] `CODEBASE.md` regel bij "Dungeon-runtime"; `/code-review` (low); commits `infra: …`.

## 6. Open ontwerpvragen
Geen; snelheden en afstanden staan in de spec-args en worden in D5 per mechanisme gekozen (getallen, geen ontwerpkeuze).

## 7. Afhankelijkheden en omvang
Na D4 (in `f4/dungeon-int`). Parallel met D5/D5c/D6/D7. D5 schrijft `anim`-args; zonder D4b werkt alles instant.
Omvang **S**, ~300 regels.
