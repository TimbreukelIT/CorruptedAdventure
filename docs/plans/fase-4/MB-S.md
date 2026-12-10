# MB-S — gedeelde motion-basis van de zegelwachters (2026-12-09)

Scope: `mobs`. Worktree `P:/Projecten/Java/wt/f4-mbs`, branch `f4/motion-base`, stroom `mbs` (n = 121), basis main
`00ed9707`. Bouwplan: `MOTION.md` §2 MB-1 t/m MB-8 en §4. Leidend zijn de antwoorden van de gebruiker in §5.0.

## Commits
| Commit | Wat |
|---|---|
| 7eed1763 | Interface-commit: `WardenFx`, `WardenRig`/`SpringChain`, `WardenControllers`/`WardenBodyController`, `WardenClock`, `WardenInstruction` (contact-conventie), `WardenAttackSpec`/`AttackSection`/`WardenMoves`/`WardenAttackRunner`/`CancelReason`, `WardenTurn`/`TurnRates`; SealWarden-haken |
| (zie git log) | MB-1 t/m MB-8: body control, move control, gait, config, unit tests en GameTests |
| (zie git log) | Minimale migratie van de vier wachters |

## Gebouwd (common, `entity/warden/motion/`)
- **MB-1** `WardenAttackSpec` + `WardenAttackRunner`.
  - Tick 0 draait in `start` zelf. `tick()` vanuit `SealWarden.tickFight` slaat de starttick over, dus vanuit een goal of
    vanuit `fightTick` valt de schade op dezelfde servertick.
  - Root motion: lokaal x = links, z = vooruit, ten opzichte van de aim. Gaat via `move()` met botsingen; buiten de arena
    gaat hij terug en stopt.
  - `cancel(reden, vervolgclip)` triggert de vervolgclip direct. `SealWarden.breakOffAttacks` stopt eerst de goals en
    triggert daarna, zodat een stop-pakket van een goal de vervolgclip nooit stopt.
  - `hurtBy` breekt alleen af als `interruptDamage > 0`; standaard nooit (5b).
- **MB-2** `WardenTurn`: begrensde hoeksnelheid en -versnelling, en een discrete remweg, dus geen overshoot.
  - `SealWarden.turnToYaw` / `turnToward` is het enige draaipad.
  - `NoDirectYawTest` laat geen nieuwe overtreders toe. De vier bestaande staan op de lijst tot hun M-stroom ze omzet; de
    strikte variant staat `@Disabled`.
- **MB-3** `WardenBodyControl` (no-op) + `SealWarden.tickHeadTurn`: body = yaw aan beide kanten, hoofd ±30°
  (`getMaxHeadYRot`).
  - Hoofdlock (wens MB-C, goedgekeurd door main): van de lock tot en met het einde van ACTIVE zet de runner
    `yHeadRot = yBodyRot` en houdt hij `xRot` op de waarde bij de lock. Clients kennen de lock niet; zo zet het hoofd
    zich via de server-`yHeadRot` overal vast.
  - Dit gebeurt in de eigen tick van de runner. Ook in `tickHeadTurn` (na de look control) als de aanval die tick al
    liep, zodat een start of lock vanuit een goal dezelfde tick vastzit.
- **MB-4** `WardenMoveControl` + `WardenGait` + `StandOff`.
  - Optrekken en afremmen gaan lineair in de bereikte snelheid. De vanilla-duw groeit met speed², daarom krijgt
    `setSpeed` de wortel van de fractie.
  - Bij een koersfout > `turnFirstDeg` (60°) draait hij eerst.
  - Glide gaat via velocity.
  - `brake()` plant direct, zonder naglijden. Zo blijft de tell exact (MB-6-test ≤ 0,05 blok).
  - Opt-in via `useWardenMoveControl()` in de constructor; de dummy gebruikt hem al.
- **MB-5** `GaitTracker` (STILL/WALK/TURN_LEFT/TURN_RIGHT met hysterese): wordt elke clienttick bijgewerkt, maar nog door
  geen predicate gebruikt. Stapgeluid: hook `stepsFromClips()`, standaard false (vanilla-stap blijft tot de clips
  keyframes hebben).
- **MB-6** `updateControlFlags` zet MOVE/LOOK/JUMP uit zolang `attackRunner().isRunning()`. Let op voor M1–M4: een goal
  dat zelf MOVE of LOOK claimt en een runner-aanval start, wordt door vanilla gestopt. De aanval loopt door, want de
  runner is niet van de goal.
- **MB-7** `SealWarden.die` → `cancel(DEATH, interruptClip(DEATH))`. Elke `WardenBodyController` stopt bij de dood een
  lopende trigger (behalve de death-clip) via `receiveTriggeredAnimations`.
- **MB-8** `WardenControllers` (`body`, `action`, `overlay`, `routeEvents`) en `WardenBodyController`:
  - transitie 0 voor aanvallen, blend 4 voor onderbrekers;
  - catch-up alleen bij de RUNNING-reset van de getriggerde clip;
  - geïntegreerde snelheid;
  - verouderde events na een catch-up (> 2 t) worden niet doorgegeven.
- **Config** `[wardens.<wachter>]`: `turnApproach/Track/Recovery/Accel` (9/8/6/2,5), `walkAccelTicks` 12,
  `walkDecelTicks` 7, `standOffStop/Go` 5/7. `SealWarden.turnRates()`/`gait()` lezen ze; een wachter mag per fase
  overriden.

## Minimale migratie (alle vier)
- Body control (MB-3) via SealWarden.
- `updateInterval(2)` voor de Asgezworene en de Ontbonden.
- De action-controllers worden `WardenControllers.action`:
  - aanvallen met transitie 0;
  - fase-clips (plant/roar, roar, unbind/sink, phase_shift) en de slump met 4;
  - plus catch-up en stop bij de dood.
- `attackController()` per wachter.
- Sluier: de slump komt via `interruptClip(DEATH)` (SealWarden.die), niet meer uit de eigen `die`.

## Voorlopig (bevestigen bij de teststop)
1. TurnRates-standaard 9/8/6 °/t, versnelling 2,5 °/t² (Q1 = b); gait: optrekken 12 t, afremmen 7 t, eerst draaien boven 60°.
2. `brake()` bij een aanvalsstart plant direct (geen 6–8 t afremmen): de tell staat stil, root motion komt uit de spec.
3. De slam van de Ontbonden houdt blend 4. Hij start vanuit de SUNK-pose, die nog niet aansluit op frame 0 (m0 §2.2); M4
   maakt `*_sunk`-varianten en zet hem op 0.
4. Vanilla-stapgeluid blijft aan tot een wachter `stepsFromClips()` aanzet (MB-5 wilde een no-op, maar dan is het stil
   tot M1–M4 keyframes hebben).

## Tests
- Unit (`entity/warden/motion/`):
  - `WardenAttackSpecTest`, `WardenTurnTest`, `StandOffTest`, `GaitTrackerTest`;
  - `WardenClockTest` (incl. de instructie-parser);
  - `EasingNamesTest`: 34 namen, gelijk aan de jar;
  - `AnimationContactTest`: checker + fixture; de lijst `WARDENS` vullen M1–M4;
  - `NoDirectYawTest`.
- GameTests `gametest/WardenMotionGameTests`: 10 tests, elk in een eigen batch `motion_base_*`, met een eigen stenen hof op
  +40 die na afloop weer weg is.
  - Tests: `damageLandsOnTheActiveTick`, `aStunTriggersTheFollowClipAndDealsNoDamage`, `deathMidAttackDealsNoMoreDamage`,
    `rotationNeverExceedsTheCap`, `aimIsFrozenAfterTheLock`, `bodyFollowsYawEveryTick`,
    `theHeadHoldsOnTheBodyFromTheLockThroughTheBlow`, `walkerRampsUpAndDown`,
    `standOffHasHysteresis`, `noWalkingDuringAnAttack`.
  - `DummyWarden` onthoudt zijn getriggerde clips en gebruikt `WardenMoveControl`.
- Uitslagen: zie "Log". Schadetests slaan een stil varken: een verse testspeler is 60 ticks onkwetsbaar.

## Voor MB-C / MB-T / M1–M4
- `WardenFx.instruction` krijgt één geparst token (`WardenInstruction`). Sound `id|vol|pitch` is al geparst. Verouderde
  events filtert de common controller.
- Contact-marker: timeline-keyframe `contact` (precies één per aanval, op `activeStart`). Verder `shake:<graden>:<radius>`
  en `dust:<n>`.
  - Werkwijze: alles op één regel.
  - Een Blockbench-lijst (`"[contact;, shake:1.5:16;]"` na GeckoLib) wordt ook goed gelezen: `parseAll` haalt de haken
    weg en splitst ook op `,`.
- De animatie-JSON's zijn op deze branch niet aangeraakt. MB-T exporteert ze opnieuw op `f4/motion-tools`.
- `anim_lint.py` (MB-T, vanaf 71a48a2d) leest de specs ook uit `AnimationContactTest.WARDENS`.
  - Houd `file` daar een string-literal of een `static final String`.
  - Staat dezelfde clip ook met andere getallen in de code, dan geeft de lint een melding en gebruikt hij de spec uit de
    code.
- Een wachter met de MB-8-indeling: `WardenControllers.body(...)` als laatste registreren, `attackController()` laten op
  `"body"`, `interruptClip` per reden overriden en de specs in `AnimationContactTest.WARDENS` zetten.

## Log
- 18:20 interface-commit 7eed1763, gemeld aan main.
- 18:40 unit tests + `ClientIsolationTest` groen. `WardenTurnTest` ving een overshoot over de ±180-grens; opgelost met
  een discrete remweg en een rand-veilige "niet voorbij het doel"-check.
- 18:44 GameTests 151: alleen `damageLandsOnTheActiveTick` rood. Oorzaak: spawn-bescherming van de testspeler; nu een
  varken.
- 18:48 compileJava + 60 unit tests (`entity.warden.*`, `*Config*`, `ClientIsolationTest`) groen. GameTests 151: alle 9
  `motion_base_*` en alle bestaande wachtertests groen. Alleen de bekende flaky `nexttobigwateritrisesoutofit` (De
  Verloren Hoeder, WINT.md) is rood.
- 18:50–18:57 visuele check: dedicated server `mbs` (vers, seed 20260930) + client 1, Zonnewachter gewekt, F3+B,
  `/tick freeze` + `/tick step` 6/20/8. Zes shots in `build/test/shots/mbs-report/`: statue, ontwaakt, lopend en
  windup. Het lijf staat steeds gelijk met de kijkrichting, model en hitbox draaien samen, de windup is zichtbaar. Geen
  excepties in de server- en clientlog.
- 18:58 `/code-review low 00ed9707..f4/motion-base`: geen bevindingen.
- 19:10 hoofdlock + `parseAll` voor de lijstvorm (MB-T). Eerste GameTest-run: het hoofd bleef één tick te lang vast,
  omdat `tickHeadTurn` vóór de runner-tick loopt. Opgelost: die hook houdt alleen vast als de runner die tick al liep.
  Daarna unit tests groen en GameTests 152/152 groen.
