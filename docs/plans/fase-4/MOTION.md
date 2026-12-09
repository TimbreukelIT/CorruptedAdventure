# MOTION — bouwplan voor vloeiende bewegingen van de zegelwachters (fase 4)

Plan, 2026-12-09. Synthese van `docs/research/boss-motion/` (m0–m4, 10, 11, `_raw/`) en
`docs/research/dungeons/09-bossgevecht-ontwerp.md` (§11 geverifieerd). Code gelezen in `P:/Projecten/Java/wt/f4-wint` @ `955af72f`
(base + zon + as + ontbonden + sluier). Paden zijn relatief aan `src/main/java/nl/timtoys/corruptedadventure/`, tenzij anders vermeld.
Er is niets gebouwd. Eerst sparren over de open vragen in §5 (CLAUDE.md §3); MB kan daarvóór al starten (§4).

**Scope en commits.** Java = `mobs`; generatoren en `*.animation.json` = `textures`. Nooit in één commit samen. De camera-shake krijgt
een eigen klasse in `client/entity/warden/fx/` (`mobs`). Het samenvoegen met `client/weather/CameraShake` (`atmosphere`, package-private)
gaat naar de backlog.

**Notatie.** Ticks tellen vanaf de trigger op de server. Na MB is de aanvalstransitie 0, dus **cliptijd = servertijd**. Ping vertraagt
trigger en schade evenveel, dus die valt weg. **T** = tell, **L** = lock (draaien en telegraph bevriezen), **A** = actief (schadevenster),
**H** = hitstop (ingebakken in de clip), **R** = herstel/strafvenster tot. De lock valt standaard **7 ticks vóór A**: Mowzie's Wroughtnaut
en Cataclysm's Monstrosity doen 7 t, en DS3 noemt ≥ 340 ms (09 §11.2–11.3).

---

## 1. Diagnose

1. **Rotatie (gedeeld):** de server zet de yaw met sprongen (Sluier onbegrensd, As 180°, `MoveControl` 90°/t). De client rekent `yBodyRot` zelf uit
   (75° speling, 10+10 t naloop). Het lichaam slingert na, en treffergebieden en part-hitboxen wijken tot 75° af van het beeld.
2. **Timing (gedeeld):** transitie 4 op de action-controllers start elke clip 4 t te laat, dus de schade valt vóór het zichtbare contact. De As slaat
   zelfs in cliptijd 4–6 t te vroeg.
3. **Voortbeweging (gedeeld):** de Sluier-walk speelt nooit (velocity 0), de Ontbonden glijdt via `setPos`, en de benen van As en Zon gaan
   1,6–1,9× te snel. Er is geen optrekken of hysterese, en de bob van de As staat omgekeerd.
4. **Keyframes en gewicht (gedeeld):** geen easing per segment (Zon alles catmullrom, Sluier/Ontbonden lineair, As gemengd; zie MB-8),
   anticipatie of overlap. Geen shake, hitstop, hoofdtracking, flinch of gesynct voetgeluid; de secundaire beweging is vaste loops.
5. **Randgevallen (gedeeld):** dood midden in een aanval stopt de clip niet, stun of fase geeft eerst een stop en dan een trigger (pop), en de
   loop-goal van de Zon loopt door tijdens aanvallen.
6. **Per wachter:**
   - Sluier: mantel als paraplu, krans springt 90°, fase-pops, glij-streep bij het verschijnen.
   - Zon: veeg ruimtelijk fout (twist omgekeerd, Euler-flips, punt 3,7 blok hoog), orb 5,4 blok naast de hand, voeten in de vloer.
   - As: 180°-snap, lekkende lagen, glijdt op nat basalt.
   - Ontbonden: hoek van de plaatbaan springt, kettingen weg op t0, de val naar fase 3 glijdt door de vloer, staande clips uit de hangpose.

---

## 2. Stream MB — de gedeelde motion-basis

MB maakt van "elke wachter zijn eigen draaihelper, timingbron en glijder" (m0 §4) één kit. Per wachter blijven alleen de keuzelogica,
de treffergeometrie, de getallen en de clips over.

### 2.0 Overzicht

| # | Onderdeel | Deel | Omvang | Server/client |
|---|---|---|---|---|
| MB-1 | Aanvalsspecificatie + uitvoerder (STARTUP/ACTIVE/RECOVERY) | S | M | server |
| MB-2 | Draai-API, tracking tijdens de tell, lock | S | S–M | server |
| MB-3 | `WardenBodyControl` (lichaam = server-yaw) | S | S | beide (zelfde code) |
| MB-4 | `WardenMoveControl`: optrekken/afremmen, eerst draaien, hysterese, glide | S | M | server |
| MB-5 | Gang aan `limbSwing`/grondsnelheid gekoppeld | S | S | client-logica in een common klasse |
| MB-6 | Loop-goals pauzeren tijdens aanvallen | S | S | server |
| MB-7 | Stop bij dood; geen stop vóór een vervolgclip | S | S | server + client-predicate |
| MB-8 | Animatiekit: controllers, klok (inhalen + geïntegreerde snelheid), easing-regels, contact- en easing-test | S + T | M | common (GeckoLib-animatie) |
| MB-9 | Hoofdtracking (additief) | C | S–M | client |
| MB-10 | CameraShake en hitstop via keyframe-events | C | S–M | client |
| MB-11 | Procedurele secundaire beweging (veren), flinch, y-smoothing | C | M | client |
| MB-T | Generator-bibliotheek `geckoanim.py` + lint + preview | T | M | tools |

Deel S = `wt/f4-mbs`, C = `wt/f4-mbc`, T = `wt/f4-mbt` (zie §4). Omvang: S < ½ dag, M ½–2 dagen, L > 2 dagen.

**Packages (nieuw).**
- `entity/warden/motion/`: common. Alleen entity-code en `software.bernie.geckolib.animation.*`, wat volgens `ClientIsolationTest`
  common-veilig is.
- `client/entity/warden/motion/` en `client/entity/warden/fx/`: alleen client.

### MB-1 — `WardenAttackSpec` + `WardenAttackRunner`

Eén bron voor clip en serverschade, volgens het patroon van Mowzie's `AbilitySection` en Cataclysm's `attackTicks` (11 §1). De schade valt
op server-ticks, nooit op client-keyframes.

```java
package nl.timtoys.corruptedadventure.entity.warden.motion;

/** Eén aanval. Ticks in cliptijd; de runner telt blendIn op (0 voor aanvallen uit stance). */
public record WardenAttackSpec(
        String clip,            // triggerable op de body-controller (MB-8)
        int length,             // cliplengte in ticks; test: gelijk aan animation_length × 20
        int lockTick,           // tracking stopt; standaard activeStart − 7
        int activeStart,        // eerste schadetick = contactframe in de clip ("contact"-marker)
        int activeEnd,          // laatste schadetick (venster; == activeStart voor één tick)
        int recoveryEnd,        // vrij om te lopen/kiezen (≤ length)
        float trackDegPerTick,  // draaisnelheid tijdens STARTUP (vóór de lock)
        int blendIn,            // 0 voor aanvallen; 4 voor onderbrekers (stagger, phase_break, death)
        float interruptDamage)  // een treffer boven deze schade onderbreekt (Mowzie); ≤ 0 = nooit
{
    public AttackSection section(int t) { ... }   // STARTUP → ACTIVE → RECOVERY → DONE, met blendIn verschoven
    public boolean tracking(int t) { return t < lockTick + blendIn; }
    public static WardenAttackSpec of(String clip, int length, int activeStart, int recoveryEnd) { ... } // lock = A − 7
}

public enum AttackSection { STARTUP, ACTIVE, RECOVERY, DONE }

/** Wat een wachter per aanval invult; geometrie en effecten blijven bij de wachter. */
public interface WardenMoves<W extends SealWarden> {
    default void begin(W warden, WardenAttackSpec spec) {}
    default void tell(W warden, int t) {}                         // telegraph per STARTUP-tick (server-particles, geluid)
    default void lock(W warden, float aimYaw) {}                   // telegraph bevriest (glinster, kort geluid)
    void land(W warden, int t, int index);                         // per ACTIVE-tick: het treffergebied van dít moment
    default Vec3 step(W warden, int t) { return Vec3.ZERO; }       // korte root motion in code (lokaal: x opzij, z vooruit)
    default void end(W warden, boolean completed) {}
}

public final class WardenAttackRunner<W extends SealWarden> {
    public WardenAttackRunner(W warden);
    public boolean start(WardenAttackSpec spec, WardenMoves<W> moves, @Nullable LivingEntity target);
    public void tick();                                            // uit SealWarden.tickFight, vóór fightTick
    public void cancel(CancelReason reason, @Nullable String followClip); // STUN, PHASE, DEATH, SLEEP
    public boolean isRunning();
    public int ticks();
    public AttackSection section();
    public float aimYaw();                                         // volgt het doel tot de lock, daarna vast
    @Nullable public WardenAttackSpec current();
}
```

- **Werking.**
  - t0: `triggerAnim(BODY, clip)` en `moveControl.brake()` (planten).
  - STARTUP: volgen via MB-2, `tell(t)`.
  - Op de lock: `lock(aim)`.
  - ACTIVE: `land(t, i)` per tick, met de geometrie van dat moment. Daarmee bouw je een veeg-venster dat het blad volgt (Q2).
  - `step(t)` gaat via `setDeltaMovement` + vanilla `move()`, met `hasImpulse = true`, zodat de positie in dezelfde tick naar de client gaat
    (10 §3). Bij een botsing of buiten de leash wordt de stap afgebroken.
- **Annuleren.**
  - `cancel(STUN|PHASE, followClip)` triggert de vervolgclip direct (blendIn 4). Er gaat geen stop-pakket voorop, dus geen pop (m2 S6).
  - `cancel(DEATH, …)` wordt gebruikt door MB-7.
- **SealWarden.** Krijgt `protected final WardenAttackRunner<?> attacks()`. `breakOffAttacks()` roept `attacks.cancel(...)` aan in plaats van
  goals te stoppen en daarna een losse stop te sturen.
- **Wat de wachters vervangt.** De runner vervangt de tellers en triggers in `AshswornFightGoal.run`, `SunWardenAttackGoal.tick`,
  `VeilFight.tick` en `UnboundAttacks.tick`. De hit-ticks van de Ontbonden verdwijnen uit de config (`sweepHitTicks`, `slamHitTicks`): de config
  stuurt alleen nog pauzes en schade (m0 §3.2).
- **Server/client.** Alleen server. Gebruikt de bestaande trigger-pakketten. Geen nieuwe payload.
- **Tests.**
  - Unit `WardenAttackSpecTest`: secties, blendIn-verschuiving, en `lockTick ≤ activeStart − 6`.
  - GameTest `WardenMotionGameTests.damageLandsOnTheActiveTick`: `DummyWarden` + een testspec met A = 12; de HP van de mock-speler is gelijk
    t/m t11 en lager op t12.
  - GameTest `aStunTriggersTheFollowClipAndDealsNoDamage`.
- **Omvang:** M.

### MB-2 — Draai-API, tracking tijdens de tell, lock ~7 t vóór impact

```java
/** De enige draai-API: yRot naar een doelhoek met begrensde hoeksnelheid en -versnelling (server). */
public final class WardenTurn {
    public WardenTurn(float maxAccelDegPerTick2);
    public float step(float currentYaw, float targetYaw, float maxDegPerTick); // nieuwe yaw; houdt omega bij
    public float omega();                                                      // °/tick, voor turn-clips en tests
    public void stop();
}

// SealWarden
public record TurnRates(float approach, float track, float recovery, float accel) {}
protected abstract TurnRates turnRates();                          // per wachter, eventueel per fase
public final void turnToward(double x, double z, float maxDegPerTick); // het enige pad naar setYRot
```

- Subklassen schrijven nooit meer zelf `setYRot`, `yBodyRot` of `yHeadRot`. Een teksttest `NoDirectYawTest` (zoals `ClientIsolationTest`)
  bewaakt dat over `entity/warden/**` (behalve `motion/`). Na de M-streams staat hij aan, eerst als `@Disabled` met de lijst overtreders.
- Tijdens STARTUP volgt de runner het doel met `spec.trackDegPerTick`. Op `lockTick` bevriest `aimYaw`, en vanaf dan is de yaw vast.
  Het treffergebied en de telegraph gebruiken `aimYaw`. Dat verandert de huidige sluier-regel "richting vast bij de start" (Q1).
- Aanvallen starten pas als |Δyaw| ≤ 20°; daarboven draait hij eerst (vervangt de 180°-snap van de As, `AshswornFightGoal.java:95`).
- **Tests.**
  - Unit `WardenTurnTest`: nooit boven het maximum, versnellingsgrens, wrap-around bij ±180°.
  - GameTest `rotationNeverExceedsTheCap`: doel 150° opzij; |Δyaw| per tick ≤ cap + 0,01.
  - GameTest `aimIsFrozenAfterTheLock`: de mock-speler verplaatst ná L, yaw blijft gelijk.
- **Omvang:** S–M. Alleen server.

### MB-3 — `WardenBodyControl`: de server-yaw is leidend op de client

```java
/** Lichaam = yRot aan beide kanten: geen vanilla-speling van 75° en geen naloop van 10+10 ticks. */
final class WardenBodyControl extends BodyRotationControl {
    WardenBodyControl(Mob mob) { super(mob); }
    @Override public void clientTick() { }            // SealWarden.tickHeadTurn doet het werk
}

// SealWarden
@Override protected BodyRotationControl createBodyControl() { return new WardenBodyControl(this); }
@Override protected float tickHeadTurn(float yRot, float animStep) {
    yBodyRot = getYRot();                              // op de client: de gelerpte server-yaw
    float rel = Mth.clamp(Mth.wrapDegrees(yHeadRot - yBodyRot), -getMaxHeadYRot(), getMaxHeadYRot());
    yHeadRot = yBodyRot + rel;                         // hoofd blijft input voor MB-9
    return animStep;
}
@Override public int getMaxHeadYRot() { return 30; }   // per wachter te overriden
```

- `createBodyControl()` wordt in de `Mob`-constructor aangeroepen, vóór de velden van de subklasse bestaan (10 §3). Daar dus alleen
  constanten; rates en gait leest de code per tick via `turnRates()` en `gait()`.
- Dit is het precedent van `TheLostKeeper.java:179-194` en `TheUnfinished.java:351-355`. Het hoofd wordt hier niet gelijkgezet aan het
  lichaam: het blijft het gesyncte hoofd van de `LookControl`, begrensd tot ±30°. Dat voedt de hoofdtracking (MB-9).
- `updateInterval(2)` voor de As en de Ontbonden (nu de standaard 3; registry, 1 regel per wachter). De Zon staat al op 2 en de Sluier op 1.
  Draaien gaat ≤ 8°/t en de client lerpt over 3 t.
- Bijwerking: treffergebieden, zwakke plekken en part-hitboxen (zon-hart, sluier-kern, ontbonden-slot) kloppen weer met het beeld.
- **Test:** GameTest `bodyFollowsYawEveryTick` (server: `yBodyRot == getYRot()` na elke tick tijdens het draaien). Aan de clientkant een visuele
  check met F3+B: hitbox en model wijzen dezelfde kant op.
- **Omvang:** S. Beide kanten draaien dezelfde code; geen client-klasse.

### MB-4 — `WardenMoveControl`: versnellen, afremmen, eerst draaien, hysterese, glide

```java
public record WardenGait(float walkTurnDeg, int accelTicks, int decelTicks, float turnFirstDeg,
                         double stopRange, double goRange, boolean glide) {}

public class WardenMoveControl extends MoveControl {
    public WardenMoveControl(SealWarden warden);  // leest warden.gait() elke tick (fase-afhankelijk)
    @Override public void tick();                 // snelheid ramp naar doel; yaw via turnToward(walkTurnDeg)
    public double currentSpeed();                 // 0..1 van het attribuut
    public void brake();                          // planten: afremmen in decelTicks
}

/** Hysterese rond de stand-off: stoppen onder stop, pas weer lopen boven go. */
public final class StandOff {
    public StandOff(double stop, double go);
    public boolean wantsToMove(double distance);
}
```

- **Optrekken en afremmen.** Optrekken duurt 10–15 t, afremmen 6–8 t (nu ±3 t door de vanilla-wrijving).
- **Eerst draaien.** Is de hoekfout groter dan `turnFirstDeg`, dan zakt de snelheid naar 0.
- **Glide-modus** (Sluier fase 2, Ontbonden fase 2): beweging via `setDeltaMovement` en vanilla `travel`, zodat velocity, botsingen en
  `limbSwing` kloppen. Dit vervangt `setPos`. De `travel()`-override van de Sluier die de velocity op nul zet, verdwijnt (M1).
  Haken aan bogen: houd de bestaande `onFloor`-clamp aan op de doelpositie.
- **Arena-sturing.** In de open arena stuurt hij direct met `setWantedPosition` en gebruikt hij geen pathfinding voor een romp van 4×12. Dat
  vervangt `moveTo` per tick van de As.
- **Tests.**
  - GameTest `walkerRampsUpAndDown`: na 1 tick < 30 % van de topsnelheid, na `accelTicks` ≥ 90 %.
  - GameTest `standOffHasHysteresis`: doel op 5,5 met stop 5 / go 7, geen wissel in 60 t.
  - Unit `StandOffTest`.
- **Omvang:** M. Alleen server.

### MB-5 — Lopen gekoppeld aan `limbSwing` en grondsnelheid

```java
/** Kiest de gang met hysterese, uit de positiedelta (werkt ook bij glide/setPos), niet uit velocity. */
public final class GaitTracker {                       // common; plain veld op SealWarden, alleen client gebruikt het
    public enum Gait { STILL, WALK, TURN_LEFT, TURN_RIGHT }
    public Gait update(SealWarden w);                  // gebruikt classify(...)
    static Gait classify(Gait prev, float limbSpeed, float yawSpeed); // puur, unit-testbaar
}
```

- **WALK/STILL.** WALK als `walkAnimation.speed() > 0,15`, terug naar STILL onder 0,08. **TURN.** Bij |`yBodyRot − yBodyRotO`| > 1,5°/t
  zonder verplaatsing, zodat er geen draaischijf-effect is.
- Dit repareert direct de sluier-walk: de `limbSwing` komt uit de positiedelta, net als bij `TheLayered.java:975`. `isMoving()` hangt
  daarentegen van velocity af.
- **Snelheid.**
  - De clips worden gemaakt voor de echte grondsnelheid per fase (tabellen in §3). De generator schrijft per walk `STRIDE_SPEED`
    (blokken/tick) weg.
  - Daarbovenop alleen voor walk/turn een speed-handler `clamp(grondsnelheid / STRIDE_SPEED; 0,6; 1,5)`. Grondsnelheid = afgevlakte
    `walkAnimation.speed() / 4`.
  - Dat mag alleen dankzij de **geïntegreerde klok** van `WardenBodyController` (MB-8). Met de standaardklok van GeckoLib springt de cyclus:
    `adjustTick = snelheid × totale verstreken tijd` (m0 §2.3, 10 §2.1).
  - Aanvallen houden snelheid 1, anders verschuiven de tijden.
- **Later (L, optioneel):** procedurele benen op `limbSwing`, zoals bij Mowzie's Elokosa (11 §3). Alleen doen als de clips niet volstaan.
- **Voetstappen.** `playStepSound` in `SealWarden` wordt een no-op. Stap-geluid en stof komen via keyframes op het voetcontact (MB-10).
- **Test:** unit `GaitTrackerTest` over `classify`. **Omvang:** S.

### MB-6 — Loop-goals pauzeren tijdens aanvallen

- `SealWarden.updateControlFlags()`: MOVE, LOOK en JUMP gaan uit zolang `attacks().isRunning()`. Vanilla stopt dan zelf de goals met die flags.
  De runner roept `updateControlFlags()` aan bij start en einde (vanilla doet het maar elke 5 t).
- Dit lost ook de bug van de Zon op: `SunWardenAttackGoal` zonder flags, met een MoveGoal en `MoveControl` die doorlopen (m2 §2.5).
- **Test:** GameTest `noWalkingDuringAnAttack` met een doel op 12 blok. De verplaatsing tijdens STARTUP blijft ≤ de som van `step()` + 0,05.
- **Omvang:** S.

### MB-7 — Stop bij dood, en geen stop vóór een vervolgclip

- `SealWarden.die()`: `attacks.cancel(DEATH, "death")` triggert `death` op de body-controller met blendIn 4. Wie de trigger mist, krijgt de
  death via de predicate (`isDeadOrDying()`).
- De body-controller gebruikt `receiveTriggeredAnimations()`, zodat de predicate een lopende clip kan afbreken bij de dood. Nagaan in 4.9.3
  bij de bouw.
- Stun en fasewissel gebruiken de vervolgclip van MB-1 (`stagger_in`, `phase_break`, `phase_shift_N`) in plaats van stoppen en dan triggeren.
- **Test:** GameTest `deathMidAttackDealsNoMoreDamage`. **Omvang:** S.

### MB-8 — Animatiekit: controller-indeling en easing-conventies

**Controller-indeling** (de vier lagen uit de opdracht):

| Laag | GeckoLib | Inhoud | Transitie |
|---|---|---|---|
| **base + action** | één controller `body` | predicate: statue, awaken, stance, idle, walk, turn, death; triggerable: aanvallen, fase-clips, stagger | dynamisch: **0** bij aanvalsstart, **4** bij onderbrekers, **6–8** terug naar de predicate |
| overlay | 0–2 controllers, **vóór** `body` geregistreerd | alleen bones die `body` nooit keyt: luik (As), hart/guard (Zon), schijf-ambient (Zon) | eigen |
| **head** | procedureel (MB-9) | additief op de `head`-bone | — |
| **procedureel** | `WardenGeoModel.setCustomAnimations` (MB-11) | veren, flinch, orbit, y-smoothing | — |

**Waarom één controller voor base en action.**
- Een getriggerde clip die afloopt, valt terug op de predicate. Die **blendt** vanuit de laatste aanvalspose. Dat lost de pop bij de overdracht
  op (m1 O10).
- Bones die een clip niet keyt, gaan in 5 t naar rust. Daardoor lekken walk-benen niet meer onder een aanval (m3 F5).
- Aanvallen keyen de benen zelf: ze staan geplant in `stance`. Elke aanval begint en eindigt in `stance`.
- Bij GeckoLib wint de **laatst** verwerkte controller per bone (m3 F5). Daarom komt `body` als laatste. De wiki spreekt zichzelf hierover tegen
  (`_raw/10-geckolib-wiki-fetch.md`), dus MB-C bevestigt het met een visuele check vóór de M-streams.

```java
public final class WardenControllers {
    public static final String BODY = "body";
    public static <W extends SealWarden> WardenBodyController<W> body(W warden, int returnBlend,
            Function<W, RawAnimation> predicate, Map<String, RawAnimation> clips, Map<String, Integer> interruptBlend);
    public static <W extends SealWarden> AnimationController<W> overlay(W warden, String name, int blend,
            AnimationController.AnimationStateHandler<W> handler);
}

/** Body-controller: dynamische transitie, keyframe-events naar WardenFx, eigen klok (inhalen + geïntegreerde snelheid). */
public class WardenBodyController<W extends SealWarden> extends AnimationController<W> {
    private int triggerTick = -1;      // client-tickCount bij ontvangst van de trigger
    private int triggerBlend;          // blendIn van die clip
    private double phase, last = Double.NaN;

    @Override public boolean tryTriggerAnimation(String name) {
        triggerBlend = interruptBlend.getOrDefault(name, 0);      // 0 voor aanvallen, 4 voor onderbrekers
        transitionLength(triggerBlend);
        triggerTick = animatable.tickCount;                       // het pakket kan aankomen terwijl het model niet rendert
        return super.tryTriggerAnimation(name);
    }
    // handler: zonder trigger eerst transitionLength(returnBlend), dan de predicate

    @Override protected double adjustTick(double tick) {          // vervangt speed × (tick − tickOffset)
        if (shouldResetTick) {                                    // nieuwe clip (of einde transitie)
            if (getAnimationState() != State.STOPPED) tickOffset = tick;
            shouldResetTick = false; last = tick;
            phase = WardenClock.catchUp(animatable.tickCount, triggerTick, triggerBlend); // 0, of ticks die de server al voor is
            triggerTick = -1;                                     // één keer inhalen; loops en predicate-clips beginnen op 0
            return phase;
        }
        double dt = Double.isNaN(last) ? 0 : Math.max(0, tick - last);  // meerdere frames per tick → dt 0
        last = tick;
        phase += dt * animationSpeedModifier.apply(animatable);         // geïntegreerd: geen fasesprong bij een snelheidswissel
        return phase;
    }
}

/** Puur en unit-testbaar. */
public final class WardenClock {
    /** Cliptijd bij de eerste verwerking: hoeveel ticks de server al in de clip is (≥ 0); 0 als er geen trigger openstaat. */
    public static double catchUp(int now, int triggerTick, int blendIn) { ... }  // max(0, now − triggerTick − blendIn)
}
```

- **Keyframe-handlers.** `setSoundKeyframeHandler`, `setParticleKeyframeHandler` en `setCustomInstructionKeyframeHandler` sturen alles door
  naar `WardenFx.get()` (MB-10). De common klasse noemt zo nooit een client-klasse.
- **Inhalen naar de server-tick: in beeld en buiten beeld** (10 §1.8 en §2.1, 11 §1; feit [GL-jar]).
  - GeckoLib verwerkt controllers alleen vanuit `GeoEntityRenderer.actuallyRender` → `GeoModel.handleAnimations`. Een wachter buiten beeld
    (achter de speler, gecullde frustum) laat zijn clip dus niet lopen. De aanval begint pas op frame 0 als hij in beeld komt, terwijl de
    schade al op de server-tick valt.
  - Daarom telt de klok vanaf de **ontvangst van de trigger** en niet vanaf het eerste render-frame. Bij de eerste verwerking springt de clip
    naar `catchUp(...)` (de server-tick min de blend) en loopt vanaf daar in de pas met de server. Dit is de techniek van Mowzie's
    `adjustTick` en Cataclysm's client-`attackTicks`; de code is eigen.
  - **Aanvallen** hebben al transitie 0, dus geen blend vooraf. **Onderbrekers** (blend 4) blenden eerst 4 t naar frame 0 en springen dan
    naar de inhaalstand. Dat is een kleine sprong, en alleen als de clip buiten beeld begon.
  - **Niet** `process(...)` overriden om de transitie over te slaan. De signatuur noemt `GeoModel` en `GeoBone` (client-packages), en dat
    breekt `ClientIsolationTest`. `adjustTick` en `tryTriggerAnimation` zijn veilig.
  - **Events die overgeslagen worden** (shake, stof) mag de client niet alsnog afvuren. `WardenFxClient` negeert een instructie waarvan de
    keyframe-tijd meer dan 2 t vóór de huidige cliptijd ligt.
  - **Dezelfde klok integreert de snelheid** (`phase += dt × speed`). Daardoor mag de walk een variabele snelheid krijgen zonder fasesprong
    (MB-5). Dat lost de valkuil `adjustTick = speed × totale tijd` op (m0 §2.3, 10 §2.1).
  - **Late kijkers.** Wie de wachter pas midden in een aanval gaat tracken, krijgt geen trigger. Dat blijft een backlogpunt (gesyncte
    clip-id + starttick, dezelfde `catchUp`).
  - **Risico.** `adjustTick`, `tickOffset`, `shouldResetTick` en `animationSpeedModifier` zijn `protected` internals van 4.9.3 [GL-jar].
    GeckoLib staat gepind in `gradle.properties`; houd deze klasse klein en zet er een smoke-check op.
  - **Tests.**
    - Unit `WardenClockTest`: `catchUp` met en zonder blend, nooit negatief.
    - Visuele check in INT-MB: trigger terwijl je wegkijkt, na 10 t omdraaien; de clip staat dan op ≈ t10, niet op t0.

**Easing-conventies.** GeckoLib 4.9.3 leest `easing` en `easingArgs` per key. Die easing geldt voor het segment dat in die key eindigt.
`software.bernie.geckolib.animation.EasingType` is geverifieerd met javap.

**Huidige stand.** Wie had gelijk over catmullrom tegenover lineair? Telling van de keyframes in de JSON's op `f4-wint` (2026-12-09):

| Wachter | Telling | Wie heeft gelijk |
|---|---|---|
| Zon | 1342 × `catmullrom`, 8 × kaal (ambient) | 10 §1.5: de holds schieten door de spline heen |
| Sluier | 1670 × kaal (lineair) | m1 |
| Ontbonden | 479 × kaal (lineair) | m4 |
| Asgezworene | aanvallen, wake, death en `cloak_rise` kaal (374); idle, walk en cloak `catmullrom` (367) | m3 |

10 §1.5 ("alle keys catmullrom") generaliseert vanuit de Zon. m0/m1/m3/m4 kloppen voor hun eigen wachter. Beide leiden tot dezelfde fix:
easing **per segment** volgens de tabel hieronder.

**Regel: alleen bekende easing-namen.**
- GeckoLib 4.9.3 zet de naam naar kleine letters en zoekt hem op in `EasingType.EASING_TYPES`. Een **onbekende naam wordt stil `linear`**
  (`fromString` → `getOrDefault(…, LINEAR)`; 10 §2.2 [GL-jar]). Dat geldt ook voor `"bezier"`, dat de Blockbench GeckoLib-plugin schrijft
  (10 §4.4), en voor elke tikfout.
- Daarom zijn alleen namen uit `EasingType.EASING_TYPES` toegestaan, en geen `bezier`. Bezier-werk uit Blockbench gaat via de gewone
  Bedrock-export, die bezier bakt in gewone keys.
- `anim_lint.py` (MB-T) weigert onbekende namen al bij het genereren.
- **Unit-test `EasingNamesTest` (MB-S).** Leest alle `*.animation.json` van de wachters (en de Nightmares). Elke `easing` en elke `lerp_mode`
  moet in kleine letters een sleutel zijn van `EasingType.EASING_TYPES`. Laadt `EasingType` niet zonder bootstrap, dan geldt een vaste
  lijst van de 34 namen uit 4.9.3 in de test.

**Art direction** (Elden Ring: zwaar, niet speelgoedachtig; 10 §5.1): geen `bounce` en geen `elastic`. `easeOutBack` alleen licht
(`easingArgs` ≤ 0,6), bij herstel of doorzwaai.

| Segment | Easing | Opmerking |
|---|---|---|
| anticipatie / windup | `easeInOutSine` | frame 0 = lichte anticipatiepose (romp 4–6° terug) |
| hold met spanning | bewegende hold: `easeOutQuad` naar de pose, dan `linear` met 1–2° drift of tremor | **geen** catmullrom: die schiet door (m2 §2.3, 10 §1.5) |
| slag naar contact | `easeInExpo` / `easeInCubic` / `easeInQuart` | versnellen in de slag; de kern van "zwaar" |
| impact | `pre`/`post`-paar met een schok van 1–3° | `pre` landt op t − 0,001 s: een harde, bedoelde sprong |
| hitstop | 2 gelijke keys direct na contact | ingebakken, dus server en clip blijven synchroon |
| doorzwaai | `easeOutCubic`; `easeOutBack` (args ≤ 0,6) alleen licht | uitrollen |
| settle / herstel | `easeInOutSine` | terug naar `stance` |
| loops (idle, walk, mantel) | `catmullrom`, met eerste key = laatste key | buur-keys nodig |
| standvoet / zwaaivoet | `linear` / `easeInOutSine` | standvoet met constante grondsnelheid |

**Vuistregels.**
- **Overlap:** body 0, torso +1, schouder +2, onderarm/wapen +3–4 t, secundair +4–8 t.
- **Contactmarker.** Elke aanval heeft een `timeline`-instructie `contact;` op A. Die dient zowel de test als de shake (MB-10).
- **Euler.** Unwrap per bone; rotaties > 60° per segment worden gebakken (GeckoLib interpoleert per as).
- **Voeten op de grond.** Elke translatie of rotatie van `body`/`root` wordt in stance gecompenseerd met been-IK, zodat de voeten op y = 0 blijven
  (m2 §2.7).

**Test `AnimationContactTest` (JUnit, MB-S).** Per wachter-enum met specs wordt de JSON geparsed. Gecontroleerd: de clip bestaat,
`animation_length × 20 == length`, de `contact`-marker staat op `activeStart / 20` (± ½ tick), en `lockTick ≤ activeStart − 6`.
Een kleine tabel van controller → bones in dezelfde test controleert dat geen twee controllers dezelfde bone keyen (10 §5.5).
Zo lopen generator en Java nooit meer uit elkaar (m0 §3.2).

**Omvang:** M (kit S–M, klok S–M, tests S).

### MB-9 — Hoofdtracking (client)

```java
public record WardenRig(String head, float headYawMax, float headPitchMax, float headWeight,
                        List<SpringChain> chains, List<String> flinchBones) {}

public class WardenGeoModel<T extends SealWarden> extends DefaultedEntityGeoModel<T> {   // client/entity/warden/motion
    public WardenGeoModel(ResourceLocation name, WardenRig rig);                         // turnsHead = false
    @Override public void setCustomAnimations(T warden, long instanceId, AnimationState<T> state);
}
```

- **Berekening.** `netHeadYaw` en `headPitch` komen uit `DataTickets.ENTITY_MODEL_DATA`. Ze worden geklemd per rig (±30° yaw, 0–35° omlaag)
  en kritisch gedempt over ~6 t.
- **Waar het hoofd draait.**
  - Bij voorkeur op lege hulpbones `look_neck` (40 %) en `look_head` (60 %) boven `head`, zonder keyframes, met een **absolute** waarde (10 §5.2).
    Ze botsen dan nooit met de keys op `head` en kunnen niet frame na frame oplopen.
  - De bones komen in de geo-generators (`textures`), één per wachter.
  - Zolang ze er niet zijn: additief op `head`, met een reset per frame.
- **Gewicht.** Komt uit de rig, of uit een controller-bone `ctrl_head` (`posX` 0..1, Mowzie-techniek, 11 §3). Tijdens de lock is het gewicht 0:
  het hoofd "zet zich vast" en is zo zelf een telegraph.
- **Niet `turnsHead = true`.** Dat overschrijft de hoofd-keys (m0 §2.5).
- **Status per entity.** `WardenPoseCache` (map op entity-id, opgeruimd bij het verlaten van de wereld), want het baked model is gedeeld
  (`VeilWardenRenderer.java:103`). Additief toepassen en resetten volgens het patroon van `client/entity/lostkeeper/KeeperPose.java:34-52, 81-90`.
- **Omvang:** S–M. Alleen client.

### MB-10 — CameraShake en hitstop via keyframe-events (client)

```java
/** Common hook; server en tests: no-op. De client zet de implementatie bij client-setup. */
public interface WardenFx {
    void instruction(SealWarden warden, String instruction);       // "shake:1.5:16;", "dust:3;", "contact;"
    void sound(SealWarden warden, String soundId, float volume, float pitch);
    void particle(SealWarden warden, String effect, @Nullable String locator);
    default double clockOffset(SealWarden warden) { return 0; }      // hitstop op spelertreffers (optioneel, Q7)
    static WardenFx get() { ... }
    static void set(WardenFx fx) { ... }
}
```

- **Client.**
  - `client/entity/warden/fx/WardenFxClient implements WardenFx` wordt gezet in `CorruptedAdventureClient`.
  - `WardenShake.kick(degrees, radius)` heeft kwadratisch verval in afstand en tijd (Mowzie `EntityCameraShake`, 11 §3), max 2,5°, en luistert
    naar `ViewportEvent.ComputeCameraAngles`. Geschaald met de optie "Screen Effects".
- **Bijwerking.** Het effect valt per kijker exact op zijn eigen beeld van het contact. Er is geen netwerk nodig.
- **Hitstop.**
  - Standaard ingebakken in de clip (2 gelijke keys na contact). Dat is synchroon met de server en vraagt geen code.
  - Het alternatief uit 10 §5.3b/§5.4e is niet gekozen: de server bevriest de timeline, met `DATA_HITSTOP` en de speed-handler op ~0,05.
    Dat werkt alleen met de geïntegreerde klok, en het vraagt een gesynct veld en servercode. Ingebakken geeft hetzelfde beeld en
    dezelfde servertiming.
  - Optioneel (Q7): hitstop op zware spelertreffers via `getTick(Object)` → `tickCount − WardenFx.get().clockOffset(this)`. De client-impl
    rekent de partialTick mee, zodat de klok monotoon blijft. Nadeel: de rest van de clip loopt dan 2–3 t achter op de server. Alleen toestaan in
    RECOVERY en idle, nooit in STARTUP.
- **Test:** unit `FxInstructionTest` (parser). Daarnaast een visuele check. **Omvang:** S–M.

### MB-11 — Procedurele secundaire beweging, flinch en y-smoothing (client)

```java
public record SpringChain(List<String> bones, float stiffness, float damping, float lagPerBone,
                          float yawDrive, float accelDrive, float maxDeg, @Nullable String weightBone) {}
```

- **Veerketen per lijst bones.** Een semi-impliciete Euler-integratie per frame, met partialTick. De keten wordt gevoed door:
  - de yaw-snelheid (`yBodyRot − yBodyRotO`);
  - de lineaire versnelling (tweede verschil van de positie);
  - de verandering van de geanimeerde parent-rotatie.
- De veer telt additief op en wordt per bone begrensd. Het gewicht komt uit een controller-bone (`ctrl_cloth.posX`): een clip als
  `mantle_burst` zet de veren zo uit en daarna weer aan (Mowzie `GeckoDynamicChain` + controller-bones, 11 §3; alleen de techniek).
- **Flinch.** Additief 2–4° torso en hoofd weg van `hurtDir` over `hurtTime` (`NightmareRenderer.java:63-73`). Het onderbreekt de aanval niet.
  Alleen gescripte staggers doen dat (Mowzie-drempel).
- **Y-smoothing.** De model-offset lerpt bij een opstap (≤ 0,25 blok/t), tegen het "poppen" van `STEP_HEIGHT 1.5`.
- **Omvang:** M. Alleen client, geen pakketten, multiplayer-veilig.

### MB-T — Generator-bibliotheek (tools)

> **Vervallen door §5.0 Q8 (alles in Blockbench).** MB-T leverde in plaats daarvan de Blockbench-werkwijze: `.bbmodel`'s in
> `art/blockbench/`, de helper `tools/blockbench/warden_bb.js`, `tools/blockbench/roundtrip_check.py` en de lint
> `tools/textures/anim_lint.py` op de geëxporteerde JSON. Bindend voor M1–M4: **`MOTION-blockbench.md`**. Het plan hieronder is alleen
> nog historie.

- **`tools/textures/geckoanim.py`:**
  - `key(t, v, easing=None)`, `hold(t0, t1, v, tremor=0)`, `loop_catmull(...)`;
  - `unwrap_euler(track)`, `bake_slerp(seg, step=1)`;
  - `contact(t)`, `timeline(t, "shake:1.5:16")`, `sound(t, id)`;
  - `leg_ik(hip_len, shin_len, foot_target)`, `retime(anim, factor)` (voor `*_rage`-varianten), `offset_pose(anim, pose)` (voor `*_sunk`-varianten).
- 10 §5.5 noemt dezelfde bibliotheek `warden_anim_lib.py`, met `snap` (`pre`/`post`), `moving_hold` en `overlap`. Die horen er ook in.
  Kies één naam bij de bouw.
- **`anim_lint.py`** faalt hard bij:
  - een easing-naam die niet in `EasingType.EASING_TYPES` staat (incl. `bezier`), of `bounce`/`elastic`;
  - een Euler-sprong > 90° per segment;
  - een voet < −0,05 of > 0,1 blok in stance-vensters;
  - een ontbrekende `contact`-marker;
  - een lengte die niet klopt met de spec.
- **Preview.** De bestaande `*_preview.py` uitbreiden tot een framestrip per tick rond het contact.
- **Omvang:** M. De M-streams gebruiken hem en breiden hem niet uit (merge-risico, §4).

---

## 3. Streams per wachter (M1–M4)

Elke stream:
- migreert zijn goals naar de runner, de draai-API en de gait;
- herschrijft zijn clips met `geckoanim.py`;
- vult een `WardenRig`.

Lengtes staan in ticks; tussen haakjes de easing van de hoofdslag.

### M1 — De Sluierwachter (grens 1→2, ~9,5 blok)

**Snelle fixes op MB.**
1. `VeilAction` → specs. De impacts staan al in cliptijd, dus met transitie 0 kloppen ze meteen (m1 P2). Locks: veeg L17, stoot L13, flits L23,
   strike L17, slam L17.
2. `VeilFight.face()` → `turnToward`. `TurnRates(approach 6 (fase 3: 8), track 3, recovery 2, accel 1)`. De `facing` ligt vast op de lock, niet
   op t0 (Q1).
3. De `travel()`-nulzetting verdwijnt. Voortbeweging via `WardenMoveControl`: lopen in fase 1/3, glide in fase 2 (Q5).
   `StandOff(4,5; 6,0)`, optrekken in 10 t (fase 3: 6), remmen in 6 t.
4. **Verschijnen.**
   - Op `hidden − 12` wordt hij onzichtbaar verplaatst en gedraaid; de lerp is klaar vóór hij zichtbaar wordt. Op `hidden` wordt hij ontsluierd.
   - Telegraph: een mistkolom (server) + de lantaarngloed 0 → 0,6 (renderer: alleen de GLOW-pass zolang `HIDDEN && actionTicks > hidden − 12`).
5. **Fasewissel als choreografie.**
   - De client houdt `phaseSince` bij via `onSyncedDataUpdated(DATA_PHASE)`.
   - Op t24: staf, lantaarn en zegel worden verborgen en de server-effecten starten.
   - Crack-crossfade over t24–44.
   - De alpha smootht met 0,08/t, ook aan de randen van het sokkellicht.
6. Op het voetstuk smootht y met ≤ 0,25 blok/t, zonder sprong van 1 blok.
7. **Dood.** Alpha 1 → 0 over t60–90 (`easeInQuad`) met mistslippen; daarna weg zonder event 60.
8. **Rig.**
   - Mantel: 24 slippen in 8 ketens × 3 segmenten, met gewicht `ctrl_cloth`.
   - Lantaarn: slinger (~0,9 Hz, demping 0,15).
   - Zegelkrans procedureel: `rotZ += 0,6°/t`. Weg uit de idle- en walk-keys, dus geen 90°-sprong meer.
   - Hoofd: ±25°.

**Animaties.**

| Naam | Lengte | Keyframe-idee (easing) |
|---|---|---|
| `stance` (nieuw) | 80 loop | gevechtshouding, voeten geplant, adem ±2 px; begin- en eindpose van alle aanvallen |
| `walk` (herzien) | 38 loop | benen ±26° (≈ 3,1 blok/stap → 3,2 blok/s); neerkomen −2,5 px op 0/19, passing +1 px; romp ±5° tegen de benen; geen krans-keys (catmullrom) |
| `walk_rage` (nieuw) | 28 loop | benen ±28°, romp 10° voorover, neerkomen −3,5 px, vrije arm ±20°, slippen 2× amplitude (catmullrom) |
| `idle_mist` (nieuw, fase 2) | 80 loop | zweven ±3 px, mantelgolf 8° + lift 10°, hoofd zoekt ±8° (easeInOutSine) |
| `idle_rage` (nieuw, fase 3) | 40 loop | zware adem: romp ±3°, schouders ±1,5 px, zwaard tikt op de grond |
| `turn_l` / `turn_r` (nieuw) | 16 | romp 15° voor, twee korte stapjes (benen ±12°) |
| `sweep` (herzien) | 44 | 0 anticipatie; 0–14 uithalen, gewicht naar achter (easeInOutSine); 14–21 gespannen, tremor 2°; 21–24 slag (easeInExpo); H24–26; 26–29 doorzwaai +58° (easeOutBack); mantel gestaffeld; 30–44 terug naar stance |
| `sweep_rage` | 38 | `retime(sweep, 1/1,15)`, eigen spec |
| `thrust` (herzien) | 36 | 0–12 terugtrekken + halve stap achteruit; 12–18 vasthouden; 18–20 uitval, voorste been naar voren (easeInQuart); H20–22; 22–27 gestrekt; herstel easeInOutSine |
| `flash` (herzien) | 48 | lantaarn omhoog (easeOutCubic), opzwellen (easeInQuad), burst-schaal (easeOutExpo), terugdeinzen; slinger gedempt vlak vóór de burst |
| `dissolve` (herzien) | 20 hold | slippen gestaffeld omhoog, dan zakken (easeInQuad); eindpose = frame 0 van `strike` |
| `strike` (herzien) | 40 | f0 = eindpose van dissolve; oprijzen 0–10 (easeOutCubic); zwaard heffen 10–21; neer 21–24 (easeInExpo); H24–26; herstel |
| `slam` (herzien) | 80 | heffen 0–10 (easeOutCubic); boven het hoofd met tremor 10–22; neer 22–24 (easeInExpo); H24–26; vast + hijgen (romp ±3°, 0,8 Hz) 26–68; afzetten 68–80 |
| `phase_shift_2` (nieuw) | 60 | 0–10 wankelen (easeOutQuad); 10–24 oprichten; 24 sluier scheurt (mantel max, gestaffeld); 44–60 overgang naar `idle_mist` |
| `phase_shift_3` (nieuw) | 60 | 0–12 terugdeinzen, hand naar het zegel; 24 zegel breekt (`seal_plate` schaal → 0 in 2 t, easeInExpo); staf valt 24–36; brul; 44–60 overgang naar `idle_rage` |
| `awaken` (bijgesteld) | 80 hold | mantelburst pas vanaf t44 (= steenburst, transitie 0), piek t52 |

**Choreografie.**

| Fase | Actie | T | L | A | H | R | Opmerking |
|---|---|---|---|---|---|---|---|
| 1 | veeg | 0–14 boog volgt (≤ 3°/t) | 17 glinster op de kling | 24 | 24–26 | 26–44 | stap +0,8 blok in 22–24 (Q3) |
| 1 | stoot | 0–12 baan volgt | 13 | 20 | 20–22 | 27–36 | uitval +2,0 blok in 18–20 |
| 1 | flits | 0–14 lantaarn op, 14–30 opzwellen | — | 30 | — | 36–48 | zichtlijn op A: achter een zuil ben je veilig |
| 1→2 | wissel (60, onkwetsbaar) | 0–10 wankelen, 10–24 oprichten | — | 24 scheuren | — | 44–60 | crack + alpha 24–44, fog vanaf 24 |
| 2 | oplossen → verborgen → slag | dissolve 0–20; hidden 0–40 (28 verplaatsen, 28–40 kolom + gloed) | strike 17 | strike 24 | 24–26 | 26–40, daarna 50 t nablijven | alleen in sokkellicht te raken |
| 2→3 | wissel (60) | 0–12 deinzen, 12–24 opbouw | — | 24 zegel breekt | — | 44–60 | instorting start op t24 (standaard, §5b) |
| 3 | veeg (rage) | 0–12 | 14 | 21 | 21–23 | 23–38 | `walk_rage`, optrekken in 6 t |
| 3 | slam | 0–10 heffen, 10–22 tremor | 17 | 24 | 24–26 | 26–68 (kern laag, hitbox volgt de curve) | 68–80 afzetten; stap +1,0 |

Pauze 24–40 t, willekeurig. Combo's veeg → stoot (fase 2+) en veeg → slam (fase 3) alleen bij Q4 = a.

**Blockbench.** Wint vooral bij de mantelgolf, de timing van de walk en de bogen van de lantaarn. Zonder Blockbench kan het ook:
`geckoanim.py` + `veil_warden_preview.py` (framestrips).

**Omvang:** code M, clips M–L.

### M2 — De Zonnewachter (grens 2→3, ~11 blok)

**Snelle fixes op MB.**
1. `SunWardenAttackGoal` → runner. Claimt MOVE en LOOK (MB-6), wat de bug "loopt door tijdens de aanval" oplost (`SunWardenAttackGoal.java:22`).
2. `SunWardenTimings` → specs. De zwaai krijgt een venster in 3 sectoren (Q2): kant van de glaive op A22, midden 23, overkant 24.
3. **Orb uit de hand** op het loslaatframe: offset ≈ (4,6 opzij, 5,6 hoog, 4,4 vooruit). De generator schrijft hem weg als constante; een test
   vergelijkt Java en generator (`SunAttacks.java:154-155`).
4. **Geluid op het beeld** via sound-keyframes: kraak/inademing op 0, zwiep op A−3, klap op A. Het golem-geluid op t0 verdwijnt
   (`SunAttacks.java:67`).
5. **Stun.** `stagger_in` (blendIn 4) wordt direct getriggerd, dan knielen en `rise` (20 t). `mayAttack` blijft nog 20 t dicht als strafvenster.
6. **Duinen sparen de voetafdruk** (r ≈ 2,5). Geen verticale stapjes van 1/8 blok meer (`SunArenaChanges.java:107-122`).
7. **Fasewissel.** De textuur en de schijf wisselen op het breukframe (`phaseSince` 22 resp. 18). De schijfscherven vliegen weg in de clip.
8. **Rig.**
   - Hoofd ±30° yaw, 0–35° omlaag. In melee staan de ogen 58–69° boven de blik, dus de pitch telt (m2 §5).
   - Mantel: 5 ketens × 2 segmenten. Scherven: lichte bob.
   - Schijfrotatie procedureel, met een geaccumuleerde hoek en ×3 tijdens `storm_call`, in plaats van een snellere AMBIENT-clip. Die
     zou springen door `adjustTick`.
9. **Generator v2** (met MB-T), specifiek voor de Zon:
   - de tekenfout van de torso-twist in de veeg eerst in-game bevestigen met `/tick freeze` + `/tick step` (m2 §6), dan omdraaien;
   - Euler-unwrap;
   - IK voor de voeten bij `body`-translaties;
   - overlap body → torso → schouder → onderarm → glaive (0/1/2/3/4 t);
   - de onderarmen "ademen" mee.

**Animaties.**

| Naam | Lengte | Keyframe-idee (easing) |
|---|---|---|
| `stance` | 80 loop | glaivevoet geplant, onderarmen gekruist en ademend ±3° |
| `walk` (nieuw) | 60 loop | stand 60 % / zwaai 40 %; bekken laagst bij contact (≈ −6 px); zwaaivoet 0,6–0,8 blok los; bekkenrol 3°; torso ±5° tegen; bovenarmen ±8°, onderarmen ±3° met 2 t vertraging; stap ≈ 2,5 blok bij 2,1 blok/s; stap-geluid + stof op de contacten |
| `turn_l` / `turn_r` | 16 | voet op 0–4, draai 4–10, neerzetten op 10 + dreun |
| `sweep` (nieuw) | 48 | 0–6 planten; 6–14 laag naar achter, twist naar de glaive-kant; 14–20 hold; 20–25 slag: heup 20, torso 21, schouder 22, glaive 23 (easeInQuart); punt ≤ 1,5 blok op contact (Q6); 25–34 sleep door het zand (easeOutBack); 40–48 terug in de wacht |
| `sweep_return` | 30 | backhand vanuit de doorzwaai-pose (alleen fase 2+, Q4) |
| `throw` (nieuw) | 40 | 0–8 zand scheppen; 8–14 orb groeit 1 → 1,6; 14–18 hold; 19 los (orb-schaal 0 op 19) |
| `spikes` (nieuw) | 44 | 0–12 tweehandig heffen (silhouet); 12–18 knieën in (IK); 20 klap met `pre`/`post`-schok, natril 20–24 (easeOutCubic, 2° tremor); 26–34 glaive uit de grond; 34–44 rechten |
| `storm_call` | 60 | hoofd 30° achterover, dan vooruit; onderarmen synchroon met de guard |
| `stagger_in` | 14 | weg van de golf, één stap achteruit, op 14 op één knie (= frame 0 van `stunned`) |
| `rise` | 20 | glaive als kruk 0–6, opduwen 6–16, settle 16–20 (easeOutBack) |
| `phase_2` "duinbreuk" | 60 | stagger 0–8 (blendIn 4); knie 8–22; glaive in de vloer op 22; opstaan 40–60, brul op 44 |
| `phase_3` "zonnebreuk" | 60 | grijpt naar de schijf 0–10; breuk 10–18, scherven schaal → 0 op 18; armen gespreid 18–40; brul 40–60 |
| `rear_strike` | 36 | alleen bij Q4 = a: hoofd draait 0–6, backhand met onderarm/glaivevoet, klap op 14 |
| `lunge_sweep` | 50 | alleen fase 3 en bij Q3 = a: hurken 0–16, uitval 16–22 met 4 blok in code |

**Choreografie** (fase 1 tempo 1,0; fase 2 tells −15 %; fase 3 tells ≥ 12 t).

| Fase | Actie | T | L | A | H | R |
|---|---|---|---|---|---|---|
| 1 | zwaai | 0–6 planten + draaistap, 6–14 achter, 14–20 hold (inademing op 16) | 15 | 22–24 (3 sectoren) | 25–26 | 34–48 |
| 1 | zandvuist | 0–8 schep, 8–14 groeien, 14–18 hold | 12 | 19 | — | 20–38 |
| 1 | zandpieken | 0–12 heffen (borrelen vanaf 0), 12–18 knieën | 13 (plek vast) | 20 | 20–22 | 26–44 |
| 1→2 | duinbreuk (60) | 0–22 | — | 22 (textuur p2, duinen starten) | — | 40–60 |
| 2 | zwaai (+ terugslag) | 0–15 | 10 | 17–19 | 20–21 | 31–48; combo: `sweep_return` 22–28 tell, A28–31, R31–52 |
| 2 | stormroep | 0–16 armen op (hart open op 4), 16–30 zwellen | 23 | 30–33 windstoot | — | 33–60 hart open (strafvenster) |
| 2 | dauwgolf-stun | `stagger_in` 0–14 | — | — | — | 14–80 knielen (hart laag), 80–100 `rise` |
| 2→3 | zonnebreuk (60) | 0–10 | — | 18 (ogen wit, flits) | — | 40–60 |
| 3 | zwaai | 0–14 | 7 | 14–16 | 17 | 19–40 |
| 3 | uitval-zwaai | 0–16 hurken | 9 | 16–22 | — | 22–50 |

Pauze: fase 1 10–25 t, fase 3 5–15 t.

**Blockbench.** Vier armen met overlap en de boog van de veeg zijn visueel werk. Zonder Blockbench kan het met de FK in
`sun_warden_model.py` + de framestrip, en de lint meet boog en hoogte van de punt op het contactframe.

**Omvang:** code M, clips L (veel clips, en de veeg moet ruimtelijk opnieuw).

### M3 — De Asgezworene (grens 3→4, ~11 blok)

**Snelle fixes op MB.**
1. `AshswornAttack` → specs met de nieuwe contactframes. De veeg is voortschrijdend in sectoren (Q2). De slam wordt optioneel een lopende
   schokgolf (r 3 → 11 in 6 t, Q2).
2. **Geen 180°-snap** meer: aanvallen alleen bij |Δyaw| ≤ 20°, anders eerst `turn_l`/`turn_r` (`AshswornFightGoal.java:95`).
3. **Sturing.** Directe sturing (`setWantedPosition`) in plaats van `moveTo` per tick. `StandOff(5; 7)`. In de pauze stalkt hij op 0,4×.
4. **`wet_basalt`** krijgt een eigen blokklasse met `getFriction(…, entity)`: 0,6 voor een `SealWarden`, 0,95 voor de rest. Hij glijdt zelf niet,
   de spelers wel (m3 P7; registratie in `ModAshsworn`).
5. **Lagen.**
   - Clips keyen ook `shin_*`, `root`, `waist`, `tassets`, `chain` en `jug`.
   - De `cloak`-controller wordt een veer (MB-11); `cloak_rise` blijft overlay.
   - Er komt een `hatch_close`.
6. **Sintels uit het zwaard** tijdens de zwaai: particle-keyframes op een locator in het zwaard (client).
7. **Rig.**
   - Hoofd met gewicht 0,5: de witte ogen vinden je, de koning blijft statig.
   - Mantel: 6 slippen × 2.
   - Kruik en ketting als slinger.

**Animaties** (m3 §3a, omgerekend naar transitie 0).

| Naam | Lengte | Keyframe-idee (easing) |
|---|---|---|
| `walk` (herbouw) | 72 loop | benen ±20° → 3,42 blok/stap = 1,9 blok/s; contact op 0/36: `root.y = −80·(1−cos θ)` ≈ −4,8 px, dip −1,5 px na contact (easeOutQuad), +1 px bij het passeren; stand linear, zwaai easeInOutSine met knie 35°; torso-rol ±3°; zwaard 4 t en kruik 6 t vertraagd; stap-geluid + `shake:0.3` op de contacten |
| `walk_p3` | 64 loop | voorover (torso +10°), zwaard sleept met vonken, cadans 1,15× |
| `stance` | 80 loop | voeten op schouderbreedte (±6°), geen bob, adem op de torso |
| `turn_l` / `turn_r` | 20 | om en om een voet op (knie 30°, 5 t), neerzetten met dip −2 px; torso 2 t voor |
| `sweep` | 56 | 0–6 gewicht achter; 6–20 aanhalen naar +70° (easeInOutSine); 20–26 trillende hold, gloed; 26–32 zwaai +70 → −75 (easeInQuad → easeOutBack op 32); 32–38 uitzwaai op de draaivoet; 38–56 settle |
| `slam` | 84 | 0–6 crouch; 6–24 heffen (easeOutCubic); 24–30 apex-tremor, vonken; 30–33 slag (easeInExpo); 33 contact met `pre`/`post` op de waist; H33–36; rebound 36–42 (easeOutBack); vast + twee rukken 42–66; uittrekken 66–84 |
| `grab` | 46 | 0–5 indraaien; 5–20 reiken (easeOutQuad); 20–24 vuist dicht (`step`); 24 ruk (easeInBack); 24–32 binnenhalen; 32–46 herstel |
| `grab_to_slam` | 12 | van de eindpose van de grab naar de apex-aanloop van de slam (Q4) |
| `backhand` | 44 | alleen fase 2+, alleen bij Q4 = a; terugzwaai voor wie achter hem staat |
| `phase_break` | 10 | terugdeinzen, start vanuit elke pose (blendIn 4) |
| `plant` | 65 | tweehandig heffen (easeOutCubic), hold, slag op 29 (easeInExpo) met `pre`/`post`, `shake:2`; knielen; 50–65 opstaan |
| `roar` | 56 | hand naar de borst; oprichten (easeOutBack); brul met afnemende tremor (ruis ±3° → ±1°); zakken in de `walk_p3`-houding |
| `hatch_close` | 8 | deuren dicht met overshoot (easeOutBack) |
| `death` (bijgesteld) | 100 hold | start met `phase_break`; daarna de bestaande knieval; mantel zakt via de veer |

**Choreografie.**

| Fase | Actie | T | L | A | H | R |
|---|---|---|---|---|---|---|
| alle | veeg | 0–6 gewicht, 6–20 aanhalen (track ≤ 3°/t), geluid op 0 | 20 | 27 rechts / 29 midden / 31 links | 32 overshoot | 38–56 |
| alle | slam | 0–6 crouch, 6–24 heffen, cirkel vanaf 6 | 26 | 33 (+ schokgolf 33–39 bij Q2 = a) | 33–36 | 42–66 vast, zegelhart open vanaf 33 |
| alle | grab | 0–20 reiken, lijn-telegraph (track ≤ 2°/t) | 17 | 24 ruk | — | 32–46, of `grab_to_slam` 32–44 + slam vanaf de apex (≥ 15 t tell na de landing) |
| 1→2 | `phase_break` + `plant` (≈ 75) | 10–40 heffen, kanaal-telegraph | — | 39 contact: kanalen openen als golf (10 t), shake 2° | — | 60–75 opstaan |
| 2→3 | `phase_break` + `roar` (≈ 66) | 10–22 oprichten | — | 30 waterpoort breekt (piek van de brul) | — | 46–66 |
| 3 | strings van max. 3 | tells nooit < 16 t (stoom) | | | | pauze 15–20 t |

Fase 1: pauze 30–40 t met stalken. Fase 2: pauze 25–30 t, combo's (Q4); in lava ~0,9× gang met lavaspatten op het contact.

**Blockbench.** De vijf grote aanvallen zijn timingwerk (m3 §3a). De walk, stance, turn en de overlays zijn formules en blijven in de
generator. Zonder Blockbench kan alles in `ashsworn_animations.py` met de framestrip.

**Omvang:** code M, clips L.

### M4 — De Ontbonden Wachter (grens 4→5, ~11 blok)

**Snelle fixes op MB.**
1. `UnboundAttacks` → specs. De config-hit-ticks verdwijnen; de config houdt alleen pauzes en schade.
2. `TurnRates(approach 3,5, track 8, recovery 2, accel 0,5)`. `faceNow` wordt maximaal 12°/t, alleen bij de start. De plaatworp krijgt een lock
   7 t vóór het loslaten.
3. **Fase 2.** Glide via `WardenMoveControl` (Q5), `StandOff(4,5; 7,0)`. Valt een stap buiten `WALK_REACH`, dan stopt hij in plaats van langs de
   rand te schuiven.
4. **Plaatbaan** (renderer):
   - de hoek wordt geaccumuleerd in wereldruimte, min `yBodyRot`, en draait dus niet mee met het lichaam;
   - snelheid en spreiding versoepelen over 20 t;
   - tijdens `unbind` wordt de schaal niet overschreven (`UnboundWardenRenderer.java:59-75`).
5. **Kettingen** worden pas verborgen bij `phaseSince ≥ 30` (de snap).
6. **De val naar fase 3** volgt de clip op de server: terugstappen, naar de rand, verticaal vallen (ease-in), grijpen op t32. Aanvallen pas na
   aankomst, niet al tijdens het glijden.
7. **`*_sunk`-varianten** worden gegenereerd (`offset_pose`); de server kiest de naam op fase. De mantelgolf start bij hem (aan de rand), niet
   in het midden.
8. **Slag in fase 3** binnen een kegel van ±50° rond de arena-`facing`. Het merkteken wordt naar die kegel geklemd (§5b).
9. **Plaatworp vanuit de hand.** Bone `held_plate`; de dichtstbijzijnde baanplaat krimpt naar 0. De entity spawnt op de handpositie, op het frame
   van de worp.
10. **Flinch-overlay** `react` op bones die de acties niet raken (borstplaten, slot, kroon), bij dubbele treffers, maximaal 1 per 10 t.
11. **Platforms vallen** gespreid over 6–10 t als FallingBlocks, van de verankering naar binnen; de buitenrand zakt al in de laatste 20 t (§5b).
12. **Rig.**
    - 4 lijfkettingen als veren met spanning (±2–3°).
    - Mantel.
    - Hoofd ±25°.

**Animaties.**

| Naam | Lengte | Keyframe-idee (easing) |
|---|---|---|
| `idle` (herzien) | 100 loop | kettingen ±2–3° op periodes 100/50/33 t, gespannen trekken (catmullrom) |
| `drift` (fase 2, bij Q5 = a) | 60 loop | benen hangen (dij −8°/+4°, scheen 12–18°), heup-bob ±3 px; voorover leunen in de looprichting komt procedureel uit de snelheid; mantel sleept 8–14° |
| `walk` (alleen bij Q5 = b) | 96 loop | contact 0/48 (been ±22°, heupen −3 px), torso-tegentwist ±6°, voetstappen + lichte shake |
| `sweep` (herzien) | 48 | 0–18 opbouw, torso +46°, heupen +15°, gewicht op het achterbeen (easeInOutSine); 18–25 hold + tremor; 25–28 slag (easeInQuart); 28 contact: voorknie 20°; 28–36 doorzwaai −42° (easeOutBack); 36–48 herstel, mantel +2–3 t |
| `chain_throw` (herzien) | 48 | 0–14 indraaien; 14–20 lock-pose + tremor; 20 worp; 26–38 terugrukken (maakt het trekken zichtbaar); 38–48 herstel |
| `mantle_sweep` | 60 | 0–24 verzamelen (mantel zwelt, heupen +2 px); 24–30 anticipatie-dip; 30 worp |
| `plate_throw` (herzien) | 40 | 0–10 hand in de baan; 10 `held_plate` 0 → 1; 10–16 naar de hand; 16–20 windup; 20 worp, `held_plate` → 0 |
| `slam` (fase 3) | 56 | 0–20 zwaard omhoog; 20–28 tremor; 28–30 neer (easeInExpo); 30 contact; 30–42 zwaard blijft steken; 42–56 herstel |
| `unbind` (herzien) | 60 | 0–8 stagger (blendIn 4); 8–28 spanning (ketting-schaal Y 1,08, jitter loopt op); 30 snap (kettingen zwiepen ±50–70° en schaal → 0 vóór 35, easeInExpo); 30–40 hol + brul; 52–60 settle in de fase-2-houding; `shake:2` op 30 |
| `sink` (herzien) | 60 | 0–10 wankelen; 10–20 twee stappen naar de rand; 20–32 val (armen op, easeInQuad); 32 grijp (shake, stof); 32–60 settle in SUNK; helm splijt 40–48 |
| `*_sunk` | 48/60/40 | gegenereerd uit de staande versie + SUNK-offset; eerste en laatste frame = `idle_sunk` |
| `flinch` (controller `react`) | 8 | platen +2 px naar buiten, kroon 4°, gloed-puls |
| `roar` (gevechtsstart) | 30 | borst open, armen gespreid; `shake:1` |
| `turn_l` / `turn_r` | 24 | voetverzet bij > 45° yaw-verschil in fase 1 |

**Choreografie.**

| Fase | Actie | T | L | A | H | R |
|---|---|---|---|---|---|---|
| 1 | zwaardboog | 0–18 opbouw, boog vanaf 6, geluid op 0 + "trek" op 14 | 21 (kettingen klinken) | 28 | 28–30 | 36–48 |
| 1 | kettingworp | 0–14 indraaien (track ≤ 8°/t) | 13, richtlijn licht op | 20 worp, 23 trek bij een treffer | — | 26–48 |
| 1 | mantelgolf | 0–24 verzamelen, 24–30 dip | — (golf vanuit hem) | 30, golf 30–61 (springen kan) | — | 40–60 |
| 1→2 | ontbinden (60) | 0–28 | — | 30 snap | — | 52–60 |
| 2 | plaatworp | 0–10 hand in de baan, 10–16 naar de hand | 13 | 20 vanuit de hand | — | 20–40; plaat groeit terug na 60 t |
| 2→3 | val (60) | 0–20 naar de rand | — | 32 grijp | — | 32–60; daarna pas aanvallen |
| 3 | slag uit de put | 0–20 zwaard op, merkteken volgt (kegel ±50°) | 23 merkteken wit | 30 | 30–32 | 30–42 zwaard vast (beste kans op het slot), 42–56 |

Pauze 24–40 t, willekeurig (nu vast 30).

**Blockbench.** Wint het meest bij `drift`, `unbind` en `sink`: veel bones, timing op gevoel (m4 §3.2). Zonder Blockbench kan het met
`unbound_warden_preview.py` en de framestrip. De zichtbare ketting bij de kettingworp (cosmetische entity of client-render) staat **niet** in
M4 maar op de backlog (M, nieuwe render).

**Omvang:** code M, clips L.

---

## 4. Volgorde, parallelisatie, merge-risico's en testaanpak

**Volgorde.**
0. **Voorwaarde.** `w-int2` rondt `f4/warden-int` af (incl. sluier) en main merget. De sparring over §5 kan tegelijk lopen. MB hangt
   niet van de antwoorden af; alleen getallen (draaisnelheden, standaarden) staan in de config.
1. **MB in drie parallelle worktrees.** De eerste commit van MB-S zet de interfaces vast (`WardenFx`, `WardenRig`, de signaturen van
   `WardenControllers`, ~1 uur). MB-C en MB-T starten vanaf die commit.
   - **MB-S** `wt/f4-mbs`, branch `f4/motion-base`: MB-1 t/m MB-8 (common).
     - Kit, `AnimationContactTest` en de GameTests `WardenMotionGameTests`.
     - Minimale migratie van alle vier wachters: body-control, `updateInterval`, transitie 0 op de huidige action-controllers, en dood/stun via
       de runner-API. Dat is een directe winst voor alle vier, al vóór M1–M4.
   - **MB-C** `wt/f4-mbc`, branch `f4/motion-client`: MB-9 t/m MB-11, `WardenFxClient`, `WardenShake`, `WardenGeoModel`, `WardenPoseCache`.
   - **MB-T** `wt/f4-mbt`, branch `f4/motion-tools`: `geckoanim.py`, `anim_lint.py`, de framestrip-preview.
   - **Merge** S → T → C in `f4/motion-base`, gevolgd door een korte **INT-MB**:
     - `build`, `runData`, de unit-tests, de wachter-GameTests;
     - `runServer`-smoke (geen client-class);
     - één client-blik per wachter (F3+B, `/tick freeze`);
     - de inhaal-check: een aanval triggeren terwijl je wegkijkt, na 10 t omdraaien, en zien dat de clip op ≈ t10 staat;
     - de controllervolgorde (laatste wint) visueel bevestigen.
     
     Proefwachter voor deze checks is de Zon: hij heeft de meeste gebreken en de meeste bones (10 §5.7).
2. **M1–M4 parallel** vanaf `f4/motion-base`, in `wt/f4-m1..m4`, branches `f4/motion-veil|sun|ash|unbound`. Commits per categorie:
   `mobs:` voor Java, `textures:` voor generator en JSON.
3. **INT-M.**
   - Vier merges.
   - `build` + `runData` + GameTests 2×.
   - `runServer` + 2 clients (één met latency), een opname per wachter.
   - Daarna main.

**Merge-risico's (gedeelde bestanden).**

| Bestand | Wie | Risico | Afspraak |
|---|---|---|---|
| `entity/warden/SealWarden.java` | MB-S | hoog | M-streams wijzigen hem **niet**, alleen overrides en hooks. Is er toch iets nodig, dan een bericht aan main (die beslist en zet het in MB) |
| `client/entity/warden/SealWardenRenderer.java`, `WardenGeoModel` | MB-C | middel | rig en renderer per wachter in de eigen renderer-file |
| `config/WardensConfig.java` + de config per wachter (snelheden, `TurnRates`, `WardenGait`) | alle | middel | elke wachter een eigen blok; union |
| `tools/textures/geckoanim.py` | MB-T | middel | M-streams gebruiken hem alleen. Een uitbreiding gaat via een bericht aan main, of lokaal in de eigen generator |
| `registry/ModSounds`, sound-datagen, `en_us`/`nl_nl` (nieuwe stap-, zwiep- en klapgeluiden) | M1–M4 | middel | eigen blok per wachter; na de merge `runData` en de output committen |
| `registry/Mod*Warden` (`updateInterval`) | MB-S | laag | MB doet alle vier |
| `client/CorruptedAdventureClient.java` | MB-C | laag | één regel `WardenFx.set(...)` |
| `CODEBASE.md`, `02-beslissingenlog.md`, `voorlopig-zegelwachters.md`, `docs/backlog.md` | alle | hoog (tekst) | per stream een eigen kopje; union |
| GameTest-batches | alle | laag | eigen batchnaam `motion_<wachter>` |
| `PROTOCOL_VERSION` | — | geen | geen nieuwe payloads verwacht; als het toch moet, bumpt INT |

**Testaanpak (licht, geen perf).**
- **Per stream:** `compileJava`, de eigen unit-tests en GameTests, `runData` als datagen geraakt is, en `anim_lint.py` over de eigen clips.
  Niet de hele suite (les uit de vorige stream: ~4 CPU-min, 10+ min bij 5 streams).
- **Per wachter een visuele check** met `/tick freeze` + `/tick step` op T, L, A en R van de hoofdaanval: 4 screenshots + F3+B
  (kijkrichting = hitbox). Daarnaast een korte opname van de veeg/slam en van een fasewissel (agent of gebruiker).
- **INT-M** draait de volledige build, GameTests 2×, `runServer` en een 2-clienttest (CLAUDE.md §8).

**Schatting.**

| Stream | Omvang |
|---|---|
| MB-S | ~3 dagen |
| MB-C | ~2–3 dagen |
| MB-T | ~1–2 dagen |
| M1 | 3–4 dagen |
| M2 | 4–5 dagen |
| M3 | 4–5 dagen |
| M4 | 4–5 dagen |
| INT-MB + INT-M | elk ~½–1 dag |

Met parallellisatie is de doorlooptijd ~2 weken. Eigen inschatting, niet gemeten.

---

## 5. Open vragen voor de gebruiker

### 5.0 Antwoorden gebruiker (2026-12-09) — leidend
- Q1 Draaien: **b — middel 8–10°/t met lock** (lock 7 t vóór impact; tijdens de tell volgen ≤ 8°/t). Rugaanval vanaf fase 2 blijft (Q4).
- Q2 Schade: **a — venster dat het blad volgt** (3–5 sectoren over 3–5 t; slam Asgezworene = schokgolf r 3→11 in 6 t).
- Q3 Root motion: **a — korte stappen in code** op vaste ticks, binnen leash, afbreken bij botsing.
- Q4 Ritme: **a — opbouwend**: fase 1 los (pauze 24–40 t), fase 2 strings van 2, fase 3 max 3; één rugaanval vanaf fase 2; strafvenster ≥ 15 t, na slam ~1,5 s.
- Q5 Zweven: **a — thematische mix** (Sluier loopt f1/f3, zweeft f2; Ontbonden zweeft f2 `drift`).
- Q6 Glaive: **a — laag maaien** (punt ≤ 1,5 blok bij contact).
- Q7 Shake/hitstop: **a — subtiel** (≤ ~2°, binnen ~16 blok, hitstop 2 t ingebakken, volgt "Screen Effects").
- Q8 Animatiebron: **c — alles in Blockbench.** Gevolgen voor de uitvoering:
  - Blockbench (met MCP-plugin) moet draaien tijdens M1–M4; één Blockbench-instantie → animatiewerk per wachter **na elkaar**, niet parallel
    (code-werk van M1–M4 kan wel parallel).
  - De `.bbmodel` wordt de bron; geëxporteerde GeckoLib-JSON wordt gecommit. Lint/timingtest blijven, maar lezen de **geëxporteerde JSON**
    (toegestane easing-namen, contact-markers via instruction-keyframes `contact`), zodat de koppeling met de server-ticks bewaakt blijft.
  - Geen `bezier`-easing (wordt stil lineair in GeckoLib 4.9.3); alleen EasingType-namen.
  - Bestaande generatorscripts: eenmalig de huidige clips importeren in Blockbench als startpunt, daarna niet meer gebruiken voor wachters.
- 5b-standaarden: aangenomen zoals voorgesteld.
- **Blockbench-MCP werkt (2026-12-09):** Blockbench 5.2.4 + MCP-plugin 1.10.1 op localhost:3000. `geckolib_list_easings` geeft 32
  namen (linear, step, ease{In,Out,InOut}{Quad,Cubic,Quart,Quint,Sine,Expo,Circ,Back,Elastic,Bounce}); Back/Elastic/Bounce/step nemen
  `easingArgs`. Let op: **een easing geldt voor het segment dat op die keyframe aankomt**, en **GeckoLib negeert easing op keyframes
  waarvan de interpolatie niet `linear` is** (catmullrom-keys dus géén easing). Lint: elke key met easing moet `linear` zijn; MB-lint
  checkt de namen tegen deze lijst én tegen `EasingType` in de 4.9.3-jar (bij verschil wint de jar).

Ontdubbeld uit m0–m4 en 09. Max. 4 per AskUserQuestion-ronde, dus twee rondes.

**Q1 — Draaien en vastleggen.** Hoe traag draaien de reuzen, en volgen ze je tijdens de tell?
- **a (aanbevolen)** Langzame reus met lock. Lopend 4–6°/t, stilstaand 3–4°/t, volgen tijdens de tell ≤ 3°/t, lock 7 t vóór de impact.
  *Gevolg:* Souls-gevoel, leesbaar en eerlijk. Om hem heen lopen wordt sterk, dus elke wachter krijgt later een rugdekking (Q4).
  De sluier-regel "richting vast bij de start" vervalt.
- **b** Middel: 8–10°/t met dezelfde lock. *Gevolg:* minder rug-exploit, wel minder gewicht.
- **c** Richting vast bij de start (huidig), alleen de draaicap en de body-fix. *Gevolg:* maximaal voorspelbaar, maar robotisch; zijstappen ontwijkt alles.

**Q2 — Schade: moment en vorm.**
- **a (aanbevolen)** Op het contactframe, als venster dat het blad volgt: een veeg in 3–5 sectoren over 3–5 t. De slam van de Asgezworene wordt
  een lopende schokgolf (r 3 → 11 in 6 t). *Gevolg:* wat je ziet raakt je; springen en wegstappen op het oog werkt. Per aanval wat servercode (S).
- **b** Contactframe + 1 tick buffer, de hele boog in één tick. *Gevolg:* goedkoopst en iets vergevingsgezinder, maar je kunt nog geraakt
  worden door een deel van de boog dat het blad nog niet bereikte.
- **c** Exact het contactframe, één tick. *Gevolg:* het strakst; ping voelt strenger.

**Q3 — Root motion** (de wachter verplaatst zich in een aanval).
- **a (aanbevolen)** Korte stappen in code op vaste ticks: stoot +2, veeg +0,8–1,2, slam +1, uitval van de Zon 4 blok in fase 3. Binnen de leash,
  afgebroken bij een botsing. *Gevolg:* gewicht en bereik zichtbaar; de bereiken en telegraphs moeten opnieuw getuned worden (S–M per wachter).
- **b** Geen root motion. *Gevolg:* geen risico, maar het blijft "op rails".
- **c** Ruime lunges, ook over de arenarand of leash. *Gevolg:* spectaculair, met risico op vastlopen en verrassende treffers.

**Q4 — Ritme: combo's, rugaanval en strafvensters.**
- **a (aanbevolen)**
  - Fase 1: losse aanvallen met een variabele pauze (24–40 t).
  - Vanaf fase 2: vaste strings van 2 (veeg → stoot, zwaai → terugslag, grab → slam, boog → ketting); fase 3: max. 3.
  - Eén rugaanval per wachter vanaf fase 2.
  - Strafvenster ≥ 15 t, na de slam ~1,5 s.
  - *Gevolg:* vloeiender, en de baas leert het je (Wroughtnaut-escalatie). 1–3 extra clips per wachter. Het gevecht duurt iets langer.
- **b** Alleen losse aanvallen met een variabele pauze. *Gevolg:* minder werk en statig, maar repetitief; de rug blijft een exploit bij Q1 = a.
- **c** Combo's al vanaf fase 1. *Gevolg:* meer druk, minder opbouw.

**Q5 — Zweven of lopen.**
- **a (aanbevolen)**
  - Sluier: loopt in fase 1 en 3 (in fase 3 om de ingestorte strook heen) en zweeft in fase 2 (`idle_mist`).
  - Ontbonden: zweeft in fase 2 (`drift`).
  - *Gevolg:* thematisch sterk, glijden wordt bewust. `drift` is goedkoper dan een loopcyclus en past bij de lage zwaartekracht.
- **b** Beide lopen, ook de Ontbonden in fase 2 met zware stappen en shake. *Gevolg:* meer gewicht, M extra werk; voelt vreemd bij lage zwaartekracht.
- **c** Beide zweven altijd. *Gevolg:* het goedkoopst, maar de Sluier verliest zijn ridder-gewicht.

**Q6 — De glaivezwaai van de Zonnewachter.**
- **a (aanbevolen)** Laag maaien, met de punt ≤ 1,5 blok op het contact. Te overspringen met een sprint-jump; past bij de vlammenboog op de vloer.
- **b** Hoog (borst/hoofd). Alleen wegstappen of schild. *Gevolg:* sterk silhouet, maar minder opties en past slecht bij de vloerboog.
- **c** Per fase: laag in fase 1–2, een hoge uitval in fase 3. *Gevolg:* afwisseling, wel een extra clip.

**Q7 — Camera-shake en hitstop.**
- **a (aanbevolen)** Subtiel: max. ~1,5–2° bij zware boss-inslagen en fasewissels binnen ~16 blok. Hitstop van 2 t ingebakken in de clips.
  Volgt de optie "Screen Effects". *Gevolg:* gewicht zonder misselijkheid; puur client, geen netwerk, synchroon met de server.
- **b** Als a, plus hitstop van 2–3 t op zware spelertreffers via de animatieklok. *Gevolg:* meer "crunch"; de clip loopt daarna 2–3 t achter
  (alleen in herstel toegestaan).
- **c** Geen shake en geen hitstop. *Gevolg:* niets extra; de inslagen blijven vlak.

**Q8 — Bron van de animaties.**
- **a (aanbevolen)** De Python-generator v2 blijft de bron (easing, unwrap, IK, lint, contactmarker). Blockbench dient als kijkdoos en voor
  finetuning: per clip een handgemaakt fragment dat de generator samenvoegt. *Gevolg:* reproduceerbaar, de test bewaakt de timing, en een
  offline MCP blokkeert niets.
- **b** Aanvallen met de hand in Blockbench, loops en formules in de generator. Alleen de easing-types van de plugin, geen bezier (wordt
  stil lineair), of bezier bakken via de Bedrock-export. *Gevolg:* fijner gevoel, maar twee bronnen met export-discipline,
  en afhankelijk van Blockbench (de MCP is nu offline).
- **c** Alles in Blockbench. *Gevolg:* de meeste artistieke controle, maar je verliest de koppeling met lint en test, en het is traag zonder MCP.

### 5b. Voorgestelde standaarden zonder aparte vraag (zeg het als je het anders wilt)

- **Hoofd volgt de speler** bij alle vier (±25–30°). Bij de Asgezworene met half gewicht (statig). Tijdens de lock staat het vast.
- **Loopsnelheid.** De Asgezworene houdt ~1,9 blok/s: de walk wordt erop afgestemd, niet de snelheid erop.
- **Sluier.** De instorting begint op t24 van de wissel (als hij weer beweegt). De verschijn-telegraph duurt 12 t.
- **Ontbonden.**
  - Geworpen platen groeien na 60 t terug.
  - De slag in fase 3 valt binnen een kegel van ±50°, met het merkteken geklemd.
  - Platforms vallen gespreid als FallingBlocks; BlockDisplay-kanteling komt later.
- **Zon.** Eerst hoofdtracking + "buig-momenten" in de clips. Een groter helmmodel gaat naar de backlog (`textures`).
- **Treffers.** Een treffer onderbreekt een aanval nooit (alleen een additieve flinch). Alleen gescripte staggers (dauwgolf, fasedrempel) breken af.

**Naar `docs/backlog.md`** (buiten deze scope):
- `client/weather/CameraShake` samenvoegen met `WardenShake` (`atmosphere`).
- Zichtbare ketting bij de kettingworp van de Ontbonden (M).
- Particle-vloed `UnboundEffects` (één pakket per punt, `force=true`): een tussenstap met dubbele puntafstand, of een eigen payload.
- Late kijkers die een lopende clip missen: een gesyncte clip-id + starttick, met dezelfde `WardenClock.catchUp` (MB-8).
- De helm van de Zon groter, plus de hoofden van de tempelkolossen (`structures`).

---

## 6. Licentie

Mowzie's Mobs is "All Rights Reserved", ook voor ideeën en code, behalve de LLibrary-packages (11). GitHub toont "NOASSERTION" (10 §4.1);
in beide gevallen geldt: niet overnemen. L_Ender's Cataclysm is CC BY-NC-ND 4.0: de code inzien mag, porten niet.
**We nemen alleen technieken over en kopiëren geen code, structuur of namen.**

Technieken die we overnemen:
- de server telt aanvalssecties;
- transitie 0 bij de start;
- lock ~7 t vóór de impact;
- veerketens en controller-bones;
- camera-shake met afstandsverval;
- een hurt-drempel.

Alle klassen hierboven worden vanaf nul geschreven op de API's van vanilla, NeoForge en GeckoLib. Bij de review
geldt: geen bestandsnamen, methodenamen of commentaar overnemen uit `MowziesMobs-Public` of `new1.20.1`.

## 4b. Interface-commit MB-S (7eed1763 op f4/motion-base) — afwijkingen en afspraken voor MB-C/MB-T
Alles in common `entity/warden/motion/`.
- `WardenFx`: `instruction(SealWarden, WardenInstruction)` krijgt één geparst token; `sound(w, id, vol, pitch)` ("id|vol|pitch" al in common
  geparst); `particle(w, effect, locator|null)`; `clockOffset` default 0; `get()`/`set()` + `NONE`. MB-C zet `WardenFx.set(...)` in
  `CorruptedAdventureClient`.
- Verouderde events (keyframe > 2 t vóór cliptijd na catch-up) filtert de common controller (`WardenClock.isStale`); MB-C hoeft dat niet.
- **Contact-conventie** (`WardenInstruction`): timeline-keyframe, tokens gescheiden door `;` of newline, args met `:`. Tokens: `contact`
  (precies één per aanval, op `activeStart` = eerste schadetick), `shake:<graden>:<radius>`, `dust:<n>`. Kleine letters; onbekende negeert
  de client. `parseAll`/`hasContact`/`floatArg` beschikbaar voor lint en tests.
- `WardenRig(head, headYawMax, headPitchMax, headWeight, chains, flinchBones)` + `SpringChain` volgens MB-9/MB-11. Botconstanten
  `look_neck`, `look_head`, `ctrl_head`, `ctrl_cloth`.
- `WardenControllers.body(...)` volgens spec; plus `action(warden, name, clips, interruptBlend)`, `overlay(...)`, `routeEvents(controller)`;
  constanten `BODY="body"`, `DEATH="death"`, `INTERRUPT_BLEND=4`.
- `WardenBodyController` overschrijft alleen `adjustTick`, `tryTriggerAnimation` + state-handler-wrapper; catch-up alleen bij RUNNING-reset
  van de getriggerde clip; dood stopt een lopende trigger.
- `WardenAttackSpec` met `window/lock/track/blend/interruptedBy` en `of(clip, len, A, R)` (lock = A−7, track 8°/t).
- Op `SealWarden`: runner `attackRunner()` met `start(self, spec, moves, target)` (tick 0 in `start`); `turnToYaw(yaw, max)`,
  `turnToward(x, z, max)`; `attackController()` (default "body"); `turnRates()` (STANDARD 9/8/6, accel 2,5); hook `interruptClip(CancelReason)`.
