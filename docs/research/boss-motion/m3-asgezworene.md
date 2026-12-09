# M3 — De Asgezworene (`ashsworn`): waarom de motion stroef voelt, en hoe het vloeiend wordt

Onderzoek 2026-12-09, alleen lezen. Code: worktree `P:/Projecten/Java/wt/f4-wint` (integratie-branch). Paden hieronder zijn
relatief aan `src/main/java/nl/timtoys/corruptedadventure/` tenzij anders vermeld. Regelnummers zijn van de worktree op
2026-12-09. Categorie van de vervolgwerk: `mobs` (met kleine raakvlakken naar `atmosphere`, zie §5).

## Samenvatting

1. **Schade komt vóór het beeld.** Elke klap landt server-side 4–10 ticks vóórdat het zwaard of de hand in beeld contact maakt:
   de `actions`-controller heeft 4 ticks transitie (GeckoLib start de animatie pas daarna) én de `hitTick`'s liggen al vóór het
   contactframe. De sweep raakt terwijl het zwaard nog achter hem hangt; de slam raakt voordat het zwaard de vloer raakt.
2. **Draaien is een draaitafel.** Bij het begin van een aanval draait de server hem in 1 tick tot 180° (`turnTo(aim, 180)`), lopend
   90°/tick (vanilla `MoveControl`). De lichaamsrichting wordt niet gesynct; de client rekent hem zelf uit met vanilla
   `BodyRotationControl`, die tot 75° achterloopt en pas na 10–20 ticks bijdraait. Model en vlammen-telegraaf wijzen dan verschillend.
3. **De loopcyclus zweeft en glijdt.** Bij elk voetcontact hangen beide voeten ~0,66 blok boven de vloer (heup-bob staat in
   tegenfase en er is geen compensatie voor de beenhoek), en de pas suggereert ~3,65 blok/s terwijl hij ~1,9 blok/s loopt.
4. **Alle aanvalskeyframes zijn lineair**, zonder anticipation, overshoot of settle. De slam bevriest 0,85 s, en elke aanval keert
   terug naar exact dezelfde rustpose.
5. **De lagen lekken.** Aanvallen keyen maar een deel van de botten (walk/idle lopen door op scheenbenen, wortel, tassets, kruik).
   De mantel kan nooit meezwiepen. Doodgaan stopt de lopende aanval niet, en een fasewissel breekt een zwaai af via een bone-reset.
6. **Geen gewicht in de verplaatsing:** geen optrekken of afremmen, geen hysterese bij de stand-off (lopen en staan wisselen
   elkaar af), aanvallen starten midden in een pas, en in fase 3 glijdt hij zelf over het natte basalt (friction 0,95).
7. **Verbetering in 3 lagen:** (A) één bron voor timing plus voortschrijdende hitboxen (S). (B) Een deterministisch draaisysteem,
   gedeeld in `SealWarden` (M). (C) Animaties opnieuw opgebouwd met easing, gewichtscompensatie in de walk, keyframe-geluiden en
   -shake en mantelreactie (M–L), vooral client-side. Choreografie per aanval in ticks in §4.

## 0. Bronnen en werkwijze

- **Projectcode** (feit): `entity/warden/ashsworn/*`, `entity/warden/SealWarden.java`, `client/entity/warden/ashsworn/*`,
  `client/entity/warden/SealWardenRenderer.java`, `registry/ModAshsworn.java`, `config/AshswornConfig.java`,
  `config/WardensConfig.java`, generator `tools/textures/ashsworn_animations.py`, `assets/.../animations/entity/ashsworn.animation.json`,
  `assets/.../geo/entity/ashsworn.geo.json`.
- **Vanilla 1.21.1** (feit, uit `build/moddev/artifacts/neoforge-21.1.252-sources.jar`): `Mob.setSpeed` → `setZza(speed)`
  (Mob.java:557–560); `Mob.tickHeadTurn` → `bodyRotationControl.clientTick()` (Mob.java:378–381); `getMaxHeadYRot()` = 75
  (Mob.java:825); `BodyRotationControl.clientTick` (stabiele kop 15°, 10 ticks wachten, 10 ticks bijdraaien); `MoveControl`
  `rotlerp(yRot, target, 90)` (MoveControl.java:99); `xxa/zza *= 0.98` (LivingEntity.java:2806); `Entity.nextStep()` =
  `moveDist + 1` met `moveDist += afstand·0.6` (Entity.java:701–712, 1011); NeoForge `IBlockExtension.getFriction(state, level, pos, entity)`.
- **GeckoLib 4.9.3** (feit, bytecode met `javap` uit de Gradle-cache):
  - `AnimationController.process`: zolang de controller `TRANSITIONING` is en `tick < transitionLength` loopt de animatie niet.
    Daarna `RUNNING` met tick-reset, dus de animatie begint pas ná de transitie.
  - `GeoAnimatable.getBoneResetTime()` is standaard 5,0 ticks.
  - `GeoEntityRenderer`: `isMoving = (|vx|+|vz|)/2 ≥ motionThreshold && limbSwingAmount ≠ 0`.
  - Keyframe-JSON kent `easing`, `easingArgs`, `lerp_mode`, `pre`/`post`, `sound_effects`, `particle_effects` en `timeline`.
    Easings zijn onder andere `easeInBack/OutBack/InOutBack`, `easeIn/Out…Quad/Cubic/Expo/Sine/Circ`, `Elastic`, `Bounce`, `step` en `catmullrom`.
  - Controller-API: `setAnimationSpeedHandler`, `setSoundKeyframeHandler`, `setParticleKeyframeHandler`,
    `setCustomInstructionKeyframeHandler`, `receiveTriggeredAnimations`.
- Algemene bronnen (achtergrond, niet geciteerd): GeckoLib-wiki https://github.com/bernie-g/geckolib/wiki, easingcurves
  https://easings.net.
- Bekeken: plaat `docs/design/img/zegelwachter-grens3-4-de-asgezworene.png` en de screenshots `build/test/shots/wint-report/ashsworn-p1-a.png`,
  `-p2-a.png` en `-p3-a.png`. Het zijn stilstaande beelden, dus ze zeggen weinig over motion. Wel zichtbaar: het zwaard (~7 blok) en
  de 6 mantelslippen zijn de grootste silhouetdelen, en dus de delen waar stroefheid het eerst opvalt.
- **Afleiding** is overal als zodanig gemarkeerd. De getallen voor snelheid en voetglijden zijn berekend, niet gemeten: meet ze
  in-game na (F3, of een GameTest die `position()` per tick logt).

## 1. Bewegings- en aanvalsinventaris

Model: heuppivot op y=80 px, dus **beenlengte L = 5,0 blok**. Totale hoogte ~193 px (~12 blok). Hitbox 3,5 × 11
(`registry/ModAshsworn.java:30`). Config: snelheid 0,21, schade 18, HP 1000 (`config/WardensConfig.java:35`).

Controllers (`AshswornWarden.java:241–268`), in registratievolgorde. Bij GeckoLib wint de laatste controller per bot.

| Controller | Transitie | Inhoud |
|---|---|---|
| `body` | 6 ticks | sleep / awaken / idle / walk / death |
| `actions` | 4 ticks | triggerbaar: sweep, slam, grab, plant, roar |
| `cloak` | 10 ticks | cloak / cloak_wild / cloak_rise |
| `hatch` | 4 ticks | hatch_open |

### 1a. Inventaris

| Beweging / aanval | Trigger (server) | Animatie | Duur | Sync en timing | Bestand:regel |
|---|---|---|---|---|---|
| Slaap → ontwaken | arena vult 4e sokkel → `awaken()`, `WAKING` 80 t | `sleep` (loop) → `awaken` (hold) + `cloak_rise` | 4,0 s (+6 t transitie) | via `DATA_STATE`; animatie loopt 6 t achter op de server | `SealWarden.java:197–205`; `AshswornWarden.java:40,243–252` |
| Idle | `ACTIVE` en `!isMoving` | `idle` 4,0 s loop, catmullrom | — | client-afgeleid | `ashsworn_animations.py:86–96` |
| Naderen / lopen | `FightGoal.tick`: afstand > `STAND_OFF` 5 → `moveTo(target, 1.0)` elke tick | `walk` 2,4 s loop, catmullrom, vaste afspeelsnelheid | — | `isMoving` uit de client-velocity; geen hysterese | `AshswornFightGoal.java:72–79`; `ashsworn_animations.py:99–116` |
| Draaien stilstaand | afstand ≤ 5 → `turnTo(target, 6°/t)` + `LookControl.setLookAt(10°/t)` | geen (idle) | — | lichaamshoek niet gesynct; de client rekent zelf (§1b-F2) | `AshswornFightGoal.java:72,77–78,122–128` |
| Draaien lopend | vanilla `MoveControl` | walk | — | 90°/tick, client-lerp over 3 t | MoveControl.java:99 |
| Aanvalsstart | `pause` 0 en afstand ≤ 9 → sweep 60 % / slam 40 %; > 9 en ≤ 40 → grab | — | — | **snapt de body tot 180° in 1 tick**; `aim` ligt vast op t0 | `AshswornFightGoal.java:83–97` |
| **Sweep** | zie hierboven | `sweep` 2,4 s: aanhalen 0–0,9, hold –1,2, zwaai 1,2–1,6, uitzwaai –1,9, herstel –2,4 (lineair) | 48 t | server-hit t26; visueel contact (blad door het midden) ≈ t32 → **6 t te vroeg**, hele boog ±105° tegelijk | `AshswornAttack.java:16`; `AshswornStrikes.java:29–64,74–95`; py:119–132 |
| **Slam** | idem (40 %) | `slam` 3,0 s: heffen 0–1,1, hold –1,4, slag 1,4–1,55 (3 t), bevroren –2,4, terug –3,0 | 60 t | server-hit t30; contact visueel t35 → **5 t te vroeg**; zegelhart opent ook op t30 | `AshswornAttack.java:18`; `AshswornStrikes.java:97–121`; py:135–152 |
| **Grab** | > 9 blok, `grabCooldown` 0 | `grab` 2,0 s: reiken 0–0,9, hold –1,2, trekken 1,2–1,5, terug –2,0 | 40 t | server-pull t24; ruk visueel t28–34 → **4–10 t te vroeg**; daarna `pause` 8 | `AshswornAttack.java:20`; `AshswornStrikes.java:123–148`; `AshswornFightGoal.java:111–114`; py:155–165 |
| **Plant** (fase 1→2) | `checkPhase` → `breakOffAttacks` → `onPhaseStart(2)` | `plant` 3,0 s, contact 1,5 s | 60 t (onkwetsbaar) | kanalen open op `changeTick` 30 (29 t na de trigger); contact visueel t34 → **~5 t te vroeg** | `AshswornWarden.java:42–43,151–155,174–181`; py:168–184 |
| **Roar** (fase 2→3) | idem, fase 3 | `roar` 3,0 s, schud 0,8–2,2 s (blokgolf ±3°, 10 Hz) | 60 t | vloed op `changeTick` 30; geen contactmoment, sync oké | `AshswornWarden.java:182–186`; py:187–197 |
| Zegelhart | `openSeal` na een slam; fase 3 permanent | `hatch_open` 0,5 s hold; sluiten = bone-reset 5 t | — | `DATA_SEAL_OPEN`; opent 5 t vóór het zwaardcontact | `AshswornWarden.java:89–95,266–267`; py:237–243 |
| Mantel | state/fase | `cloak` 4 s / `cloak_wild` 2 s sinus, 6 slippen + staarten | — | reageert niet op draaien, zwaaien of stoppen; `cloak` wint altijd van `actions` | `AshswornWarden.java:259–265`; py:217–224 |
| Kruik + ketting | alleen in idle/walk | sinus met fase-lag | — | aanvallen keyen ze niet → tijdens een zwaai wiegt de kruik rustig door | py:94–95, 110–111 |
| Sintels | client `tick()` elke 4 t | LAVA/SMOKE op willekeurige plek in het lichaam | — | niet gekoppeld aan zwaard of beweging | `AshswornWarden.java:229–239` |
| Dood | `isDeadOrDying` | `death` 5,0 s hold | 100 t | de lopende `actions`-animatie wordt **niet** gestopt en overschrijft torso, armen en benen tot ze afloopt | `SealWarden.java:378–389`; `AshswornWarden.java:244–245` |
| Fase 3: nat basalt | vloed legt `wet_basalt` (friction 0,95) | — | — | hij glijdt zelf mee (§1b-F8) | `registry/ModAshsworn.java:36`; `AshswornArenaChanges.java:121–138` |

### 1b. Mechanismen achter de inventaris

**F1 — Animatieklok tegenover serverklok (feit).** `triggerAnim` gaat op server-tick 0 naar de watchers (`SealWarden.java:569–576`).
De client blendt eerst `transitionLength` = 4 ticks naar het eerste frame en start dan pas de animatie op t=0. Visueel moment =
server-tick + 4. Pakketlatentie geldt voor trigger en schade gelijk, dus die valt weg. Wat overblijft is de structurele fout:

| Aanval | Contactframe in de animatie | Visueel (server-ticks) | Server-effect | Te vroeg |
|---|---|---|---|---|
| sweep | blad door het midden ≈ 1,41 s (torso 68° → −62° lineair tussen 1,2 en 1,6) | t32 | t26 (anim toont dan 1,1 s, nog in de hold) | 6 t |
| slam | 1,55 s | t35 | t30 | 5 t |
| grab | ruk 1,2–1,5 s | t28–34 | t24 | 4–10 t |
| plant | 1,5 s | t34 | t29 | 5 t |

De docstring van de generator noemt nog een niet-bestaande `AshswornTimings` (`ashsworn_animations.py:6`) en "sweep cuts from 1.3 s".
Op 1,3 s staat de torso nog op +35°: de linkerkant van de boog wordt dus geraakt voordat het blad er is, ook zonder transitie.

**F2 — Lichaamsrichting (feit, vanilla-code).** Alleen `yRot` (move-pakket, elke 3 t, 3 t lerp) en `yHeadRot` worden gesynct;
`yBodyRot` niet. `turnTo()` zet `yBodyRot` dus alleen op de server. Op de client bepaalt `Mob.tickHeadTurn` →
`BodyRotationControl.clientTick()` de body:
- lopend: body = yRot. Dat geeft swivels tot 90°/tick, over 3 ticks gelerpt.
- stilstaand: body blijft binnen 75° van de kop zolang de kop draait. Is de kop 10 ticks stil, dan sluit de rest zich in 10 ticks.

*Afleiding:* bij een snap van 120° aan het begin van een aanval draait het model ~45° in 3 ticks, staat ~10 ticks 75° scheef en
draait de laatste 75° tussen t13 en t23 met stilstaande benen. De vlammenboog van de telegraaf (`AshswornStrikes.java:43–48`) en
de schadeboog gebruiken de server-body. Tot ~t23 wijzen boog en model dus verschillend. Bij continu draaien op de stand-off
(6°/t) blijft het model ~75° achter de echte kijkrichting hangen. Omdat `turnsHead=false` (`AshswornRenderer.java:28`) laat
ook de kop niet zien waar hij kijkt.

**F3 — Werkelijke loopsnelheid (afleiding uit vanilla-code).** `Mob.setSpeed(s)` zet `zza = s`. Met `zza·0,98` als input en
`moveRelative(s, input)` wordt de versnelling `0,98·s²` per tick. De dempingsfactor is 0,6·0,91 = 0,546 per tick, dus de
evenwichtssnelheid is `0,98·s²/0,454` ≈ **43,2·s² blok/s**. Bij s = 0,21 is dat **≈1,90 blok/s** (een zombie haalt met 0,23 ≈2,3).

**F4 — Geometrie van de loopcyclus (afleiding uit de geo/animatie).**
- Benen ±26° (`py:114`). Stap = 2·L·sin 26° = 4,38 blok, en 2 stappen per 2,4 s geven een "animatiesnelheid" van **3,65 blok/s**.
  Dat is 1,9× de echte snelheid, dus de standvoet schuift ~1,75 blok/s achteruit over de vloer (moonwalk).
- De heup-bob `root.y = +2,5·|sin|` (`py:102`) is maximaal bij maximale spreiding, precies in tegenfase. Een gestrekt been
  onder 26° tilt de voet bovendien L·(1−cos 26°) = 8,1 px op.
  - Op het contactmoment hangen **beide voeten ~10,6 px (0,66 blok) boven de vloer**.
  - Alleen bij de passing-pose raakt een voet de grond.
  - Gevolg: een huppelende, gewichtloze gang.
- De standfase is een sinus. Ook bij de juiste gemiddelde snelheid glijdt de voet dan aan begin en eind van de stand.
- De afspeelsnelheid hangt niet af van de echte snelheid (geen `setAnimationSpeedHandler`).

**F5 — Laagvolgorde (feit).** Per bot en kanaal overschrijft de laatst verwerkte controller.
- `actions` keyt in de sweep geen `shin_*`, `root`, `waist`, `tassets`, `chain` of `jug` (`py:121–131`). Die blijven idle/walk volgen.
  Begint een aanval terwijl de client nog `isMoving` ziet, dan buigen de scheenbenen en bobt de wortel onder de zwaai.
- `cloak` staat ná `actions`: mantelkeys in een aanval hebben dus nooit effect.

**F6 — Bone-reset (feit).** Wat geen controller meer animeert, keert in 5 ticks lineair terug naar de rustpose. Dat gebeurt bij
`stopTriggeredAnim` (fasewissel midden in een zwaai, `SealWarden.java:156–164,298`) en bij het sluiten van het zegelhart.

**F7 — Easing (feit).** Alle aanvalskeys zijn kale arrays (`keys()` in `py:25`), dus lineair. Alleen idle/walk/cloak gebruiken
`catmullrom`. Er zijn geen `sound_effects`, `particle_effects` of `timeline`-keys: alle geluiden en vonken zijn server-getimed en
erven dus de fout uit F1.

**F8 — Nat basalt (afleiding).** Friction 0,95 geldt ook voor hem.
- Evenwichtssnelheid ≈1,6 blok/s, demping 0,8645 per tick.
- Na `navigation.stop()` glijdt hij nog ~0,5 blok door, ~19 ticks lang.
- GeckoLib ziet hem ~7 ticks langer als "moving" (walk-botten onder de aanval) en de standvoeten glijden zichtbaar.
- Draait hij tijdens het glijden, dan wijst de body (= yRot, want "moving") een andere kant op dan de beweging.

## 2. Oorzaken van stroefheid, gerangschikt op impact

| # | Oorzaak | Waarom het stroef voelt | Bewijs |
|---|---|---|---|
| 1 | **Effect vóór beeld** (F1): 4–10 t te vroeg bij alle contactaanvallen, plus de hele sweepboog tegelijk | De speler wordt geraakt door een zwaard dat nog achter hem hangt; springen op de visuele slam is te laat. Voelt oneerlijk en "los". | `AshswornAttack.java:16–20`; `AshswornWarden.java:253`; py:119–152 |
| 2 | **Draaitafel en desync van de body** (F2): snap van 180°/t, lopend 90°/t, de client-body loopt tot 75° achter en draait later bij met stilstaande benen | Een 11-blok koning die zonder voetwerk ronddraait leest als een beeld op een draaischijf. Telegraafboog en model kloppen niet. | `AshswornFightGoal.java:72–78,95,103,122–128`; MoveControl.java:99; BodyRotationControl |
| 3 | **Zwevende, glijdende walk** (F3, F4): voeten 0,66 blok in de lucht bij contact, stride 1,9× te groot, vaste afspeelsnelheid | Hij loopt het grootste deel van het gevecht; elke stap ondermijnt het gewicht. | py:99–116; geo leg pivot y=80 |
| 4 | **Lineaire keys zonder gewichtsprincipes**: geen crouch vóór de heffing, geen ease-in naar contact, geen overshoot of settle, bevroren holds (slam 1,55–2,4 s), elke aanval eindigt in exact de rustpose | Robotisch en mechanisch, geen massa. | py:119–197 |
| 5 | **Lekkende lagen** (F5, F6): walk onder aanvallen, mantel kan niet reageren, dood mengt met de aanval, fasewissel geeft een bone-reset-plop | Losse ledematen en ploppen op de belangrijkste momenten (fasewissel, dood). | `AshswornWarden.java:241–268`; `SealWarden.java:156–164,378–389` |
| 6 | **Locomotie zonder gewicht**: direct op topsnelheid, stand-off zonder hysterese (lopen en staan flipperen rond 5 blok), aanval start midden in de pas (4 t blend van spreidstand naar rustpose), 25 t pauze stilstaan en draaien, fase 3 glijden (F8) | Stotterend; hij "rijdt" in plaats van te lopen. | `AshswornFightGoal.java:17,74–88`; `ModAshsworn.java:36` |
| 7 | **Geen gewichtsfeedback**: vanilla stapgeluid elke 1,67 blok (niet op zijn ~3,4 blok-pas), geen camera-shake bij slam of plant, sintels niet aan het zwaard, kop volgt de speler niet, zegelhart opent vóór de slag | Het ontbreken van impact maakt ook goede animaties vlak. | Entity.java:1011; `AshswornWarden.java:229–239`; `AshswornRenderer.java:28` |

## 3. Verbeterplannen

Omvang: **S** < ½ dag, **M** ½–2 dagen, **L** > 2 dagen. "Gedeeld" betekent: hoort in `SealWarden`, dus geldt voor alle 4
wachters (afstemmen met de andere M-onderzoeken).

| Plan | Wat | Waar | Omvang | Server/client |
|---|---|---|---|---|
| **P1** | Eén bron voor timing: per aanval `contactSeconds` in `AshswornAttack`, `hitTick = round(contact·20) + ACTION_BLEND`; `ACTION_BLEND` = transitie van `actions` (voorstel 3). Plant/roar idem. Generator leest dezelfde constanten (of een GameTest parseert de JSON en controleert contactframe = hitTick − blend). Docstring repareren. | `AshswornAttack`, `AshswornWarden:42–43,253`, py | S | server + JSON |
| **P2** | Voortschrijdende sweep: schade per tick over de sector die het blad die tick passeert (t30 rechts, t32 midden, t34 links) i.p.v. ±105° tegelijk; telegraaf met dezelfde sectoren. | `AshswornStrikes.sweep` | S | server |
| **P3** | Deterministisch draaisysteem (**gedeeld**): `tickHeadTurn` → `yBodyRot = getYRot()` op beide kanten (precedent: `TheLostKeeper.java:180–193`); eigen `MoveControl` met draaicap (≈5°/t lopend); `turnTo` begrenst alleen `yRot` (≈4°/t stilstaand); aanval start pas bij |Δyaw| ≤ 20°, anders eerst draaien; tracking tijdens de wind-up tot een commit-tick, daarna vast. | `SealWarden`, `AshswornFightGoal:90–128` | M | server; client volgt automatisch via de gesyncte yRot |
| **P4** | Draaien met voetwerk: `body`-predicate kiest `turn_step` (of `walk` op 0,6×) als |yBodyRot − yBodyRotO| > 0,5°/t en hij niet verplaatst. | `AshswornWarden.registerControllers` | S | client |
| **P5** | Nieuwe walk (zie tabel hieronder): cyclus en amplitude passend bij 1,9 blok/s, wortelcompensatie −L·(1−cos θ), gewichtsdip na contact, lineaire stand met geëasede zwaai, gewichtsverplaatsing. Plus `setAnimationSpeedHandler(clamp(v/1,9; 0,5; 1,3))`. Plus `sound_effects` op de voetcontacten met de vanilla stapgeluiden uit (`playStepSound` no-op). | py `walk()`; controller | M | client (geluid-mute server) |
| **P6** | Locomotie: optrekken in 10 t (speedModifier 0,3 → 1,0), afremmen bij aankomst, hysterese stop < 5 / start > 7, 6 t remmen en voeten planten vóór een aanval, in de pauze "stalken" (langzaam zijwaarts of schuin vooruit op 0,4×), `moveTo` niet elke tick. | `AshswornFightGoal` | M | server |
| **P7** | Fase 3 niet zelf glijden: `wet_basalt` als eigen block-klasse met `getFriction(…, entity)` = 0,6 voor een `SealWarden`, 0,95 voor de rest. | `registry/ModAshsworn.java:36` + nieuwe klasse | S | server (+ client-predictie gelijk) |
| **P8** | Aanvallen opnieuw (zie animatietabel): easing, anticipation, overshoot, settle; **alle** beenbotten + `root`/`waist`/`tassets`/`chain`/`jug` keyen; `pre`/`post` voor harde impactframes; `sound_effects` en `particle_effects` op contact (synchroon met beeld). | py + JSON | M per 2 aanvallen, L totaal | client |
| **P9** | Laagreparaties: `body` speelt `stance` (zonder bob, voeten geplant) zolang `actions` een triggered animatie draait (`getAnimatableInstanceCache().getManagerForId(id).getAnimationControllers().get("actions").isPlayingTriggeredAnimation()`); `die()` stopt `actions` (**gedeeld**) of `actions.receiveTriggeredAnimations()` met predicate `isDeadOrDying ? STOP : CONTINUE`; fasewissel speelt eerst `phase_break` (transitie 2) i.p.v. stop + reset; `hatch_close`-animatie; eventueel `getBoneResetTime()` 8. | `AshswornWarden`, `SealWarden.die` | S | client (+1 regel server) |
| **P10** | Secundaire beweging: op de `cloak`-controller triggerbare overlays (`cloak_whip_l/_r`, `cloak_slam`) die met de aanval meegestuurd worden; óf een procedurele veer in een eigen `GeoModel.setCustomAnimations` (lag op body-yaw-snelheid, torsodraai en velocity, demping ~0,85). Kruik en ketting met fase-lag in alle aanvallen. Sintels uit het zwaard tijdens de zwaai (bone met tracking matrices, `particle_effects`). | client-renderer/model, py | M | client |
| **P11** | Kop op de speler: `turnsHead=true`, begrensd op ±30° en ×0,5, uit na de commit. De witte ogen "vinden" je. | `AshswornRenderer:28` / custom model | S | client |
| **P12** | Impactfeedback via de keyframe-`timeline` (client-side, exact synchroon): camera-shake bij slam/plant (≤16 blok, ~1,5–2°) en lichte shake per voetstap (≤10 blok, ~0,3°). Hergebruik `client/weather/CameraShake` via een kleine publieke API; handler via een common→client-hook, zodat de entity-klasse geen client-klasse raakt. | client + hook | S–M | client (categorie-raakvlak `atmosphere`) |
| **P13** *(sparren)* | Slam als lopende schokgolf: de schadering groeit 3 → 11 blok over ~6 t (r = 3 + 1,4·(t−contact)), zodat springen getimed wordt op de golf die bij je aankomt. | `AshswornStrikes.slam` | S–M | server |

### 3a. Nieuwe of aangepaste animaties

`B` = 3 ticks `actions`-blend; animatietijd 0 = server-tick 3. Tijden in seconden animatietijd; "E:" = easing naar die key.

| Naam | Lengte | Controller | Keyframe-idee |
|---|---|---|---|
| `walk` (herbouw) | 3,6 s loop | body | ±20° benen (stap 3,42 blok → 1,9 blok/s). Contact op 0 en 1,8 s: voorste hiel, knie 5° gebogen; `root.y = −80·(1−cos θ_stand)` (≈ −4,8 px bij contact), extra dip −1,5 px op contact+0,15 s (E: easeOutQuad), +1 px op de passing (1,0 en 2,8 s). Stand lineair, zwaai: E easeInOutSine met knie 35°. Torso-rol ±3° naar het standbeen, waist x ±2 px, zwaard sleept met 0,2 s lag, kruik met 0,3 s lag en een grotere zwaai. `sound_effects` op 0 en 1,8 s (zware stap). `timeline` "shake:0.3" op dezelfde momenten. |
| `walk_p3` | 3,2 s loop | body | Zelfde rig, voorover gebogen (torso +10°), zwaard sleept over de vloer (vonken via `particle_effects`), cadans 1,15×. |
| `turn_step` | 1,0 s loop | body | Om en om een voet optillen (knie 30°, 0,25 s), neerzetten met dip −2 px; torso loopt 0,1 s vóór de voeten uit (de kop leidt). |
| `stance` | 4,0 s loop | body | Gevechtshouding: voeten op schouderbreedte (benen ±6°), geen bob, ademhaling op de torso; startpose van alle aanvallen. |
| `sweep` | 2,8 s | actions | 0–0,3: gewicht naar achter (linker voet terug, knieën 10°, torso −8° tegendraai). –1,0: aanhalen naar torso +70° (E easeInOutSine), zwaard achter-omhoog. –1,3: trillende hold (±1°, 0,1 s). –1,6: zwaai +70 → 0 (E easeInQuad) → −75° op 1,6 (E easeOutBack). –1,9: uitzwaai met pivotvoet. –2,8: settle (E easeInOutSine). Mantel via `cloak_whip_l`. |
| `slam` | 4,2 s | actions | 0–0,3: crouch (waist −4 px). –1,2: heffen boven de kroon (E easeOutCubic). –1,5: apex-trilling, vonken verzamelen. 1,5→1,65: slag (E easeInExpo). Contact 1,65 met `pre` −6 / `post` −10 px op de waist; impact-hold tot 1,8; rebound 1,8–2,1 (E easeOutBack). 2,1–3,3: vast, twee rukken aan het zwaard (±3°). 3,3–4,2: uittrekken, torso eerst omhoog (E easeInOutQuad). |
| `grab` | 2,3 s | actions | 0–0,25: indraaien. –1,0: reiken (E easeOutQuad), hand open. –1,2: vuist dicht (3 t, `step`-achtig). Ruk 1,2–1,4 (E easeInBack). –1,75: binnenhalen met torso terug. –2,3: herstel, of direct `grab_to_slam`. |
| `grab_to_slam` *(optioneel)* | 0,6 s | actions | Overbrugging van de eindpose van de grab naar de apex-aanloop van de slam, zonder terug naar rust. |
| `backhand` *(sparren)* | 2,2 s | actions | Fase 2+: terugzwaai na de sweep voor wie achter hem staat; vervangt de 180°-snap. |
| `phase_break` | 0,5 s | actions | Terugdeinzen bij een HP-drempel: stap achteruit, zwaardarm zakt, kop omlaag. Start vanuit elke pose (transitie 2). |
| `plant` | 3,6 s | actions | Na `phase_break`: tweehandig heffen (E easeOutCubic), hold, slag (E easeInExpo) op 1,8 s met `pre`/`post` op de waist, knielen; 2,9–3,6 opstaan. `timeline` "shake:2". |
| `roar` | 3,3 s | actions | 0–0,5: hand naar de borst (het zegel scheurt), torso krom. –1,0: oprichten, armen wijd (E easeOutBack). –2,3: brul met afnemende tremor (ruis ±3° → ±1°, geen blokgolf). –3,3: zakken in de `walk_p3`-houding. |
| `hatch_close` | 0,4 s | hatch | Deuren dicht met een kleine overshoot (E easeOutBack), hart krimpt. |
| `cloak_whip_l/_r` | 1,2 s | cloak (trigger) | Slippen 6 → 1 met 0,05 s faseverschil per slip, uitslag 35° tegen de draairichting, gedempte naslinger (2 halve golven). |
| `cloak_slam` | 1,5 s | cloak (trigger) | Slippen eerst omhoog (impact), dan neervallend met een easeOutBounce-achtige settle. |
| `death` (bijstellen) | 5,0 s hold | body | Start met `phase_break` en gebruikt dan de bestaande knieval. Mantel krijgt een eigen "zak in elkaar"-hold i.p.v. STOP. |

**Code of Blockbench?** De walk, turn_step, cloak-overlays en stance zijn procedureel en formulematig (cos-compensatie,
faseverschillen); die horen in de bestaande generator (`py`). Breid `keys()` uit met een optioneel `easing` en `pre`/`post`.
De vijf grote aanvallen zijn timingwerk, dus het best met de hand in Blockbench (GeckoLib-plugin) te finetunen. Kies wel één bron:
- óf de generator voegt een met de hand gemaakt `ashsworn_attacks`-fragment samen in de uitvoer-JSON;
- óf de aanvallen worden ook in Python gekeyd en gecontroleerd met de bestaande `--preview` (uitbreiden naar een framestrip per tick rond contact).

Let op: de Blockbench-MCP-server reageerde in deze sessie niet (ECONNREFUSED).

## 4. Ideale choreografie per fase (in server-ticks na de trigger, met B = 3)

Vuistregels:
- **Telegraaf**: grote klappen ≥ 20 t zichtbaar, met geluid vanaf de eerste tick (in de aswolk is geluid de echte telegraaf).
- **Commit**: tracking stopt 6–8 t vóór contact.
- **Actie**: 3–6 t.
- **Herstel**: punish window van ≥ 15 t, ≥ 30 t na de slam (dan staat het zegelhart open).
- **Bewegen**: lopend draait hij ≤ 5°/t, stilstaand ≤ 4°/t, en altijd met voetwerk.
- **Voorbereiding**: 6 t remmen en planten vóór elke aanval.

### Sweep (meest gebruikte aanval)

| T | Animatie | Server |
|---|---|---|
| 0–3 | blend vanuit `stance` | geluid "aanhalen" (client-keyframe op 0) |
| 3–9 | gewicht naar achter | boog-telegraaf start (sectorpunten) |
| 9–23 | aanhalen (easeInOutSine) | tracking ≤ 3°/t |
| 23–29 | trillende hold, gloed op het blad | **commit T23** (tracking 0) |
| 29–35 | zwaai, overshoot op T35 | schade rechts T30, midden T32, links T34 (P2) |
| 35–41 | uitzwaai, `cloak_whip`, kruik zwaait uit | — |
| 41–59 | settle | punish window ~18 t; volgende aanval op zijn vroegst T59 + pauze |

### Slam

| T | Animatie | Server |
|---|---|---|
| 0–9 | blend + crouch | geluid "laden" |
| 9–27 | heffen | cirkel-telegraaf start |
| 27–33 | apex-trilling, vonken | commit T27 |
| 33–36 | slag | — |
| **36** | contact (`pre`/`post`) | schade (onGround) of start van de schokgolf (P13), zegelhart open, shake 1,5° via de timeline, puinring |
| 36–39 | impact-hold | — |
| 39–45 | rebound | — |
| 45–69 | vast, twee rukken | punish window, zegelhart open (`sealOpenTicks` vanaf T36) |
| 69–87 | uittrekken | lopen mag vanaf ~T80 (de body blendt met 6 t) |

### Grab (+ vervolg)

| T | Animatie | Server |
|---|---|---|
| 0–8 | blend + indraaien | geluid "as zuigt" |
| 8–23 | reiken | lijn-telegraaf, tracking ≤ 2°/t |
| 23–27 | vuist dicht | commit T23 |
| **27** | ruk | pull (`setDeltaMovement`) |
| 27–35 | binnenhalen | — |
| 35–49 | herstel, óf `grab_to_slam` (T35–47) en de slam begint vanaf zijn apex | Zonder vervolg: pauze 8. Een binnengetrokken speler landt enkele ticks na de ruk vóór hem (afleiding, niet gemeten): de vervolgslam moet daarna nog ≥ 15 t telegraaf hebben. |

### Fase 1 — de aswolk (100–66 %)
- **Tempo:** pauze tussen aanvallen 30–40 t, met stalken en zijwaartse stappen. Losse aanvallen, plus de combo grab → slam.
- **Zicht:** de vorm is op ~20 blok zichtbaar, dus elke telegraaf heeft een **geluid** op T0 (client-keyframe) en een gloed op het
  zwaard (emissive pulse via een `timeline`-instructie of een glowmask-overlay).
- **Walk:** `walk` op 1,0×.

### Wissel naar fase 2 — plant (≈ 75 t, onkwetsbaar)

| T | Animatie | Server |
|---|---|---|
| 0–10 | `phase_break` | lopende aanval netjes afgebroken (geen bone-reset) |
| 10–30 | tweehandig heffen | kanaal-telegraaf (bestaande `warnChannels`) |
| 30–36 | hold | — |
| 36–39 | slag | — |
| **39** | contact | kanalen openen als golf van midden naar buiten over 10 t, shake 2°, lavaspatten |
| 39–60 | knielen, lavagloed stijgt | — |
| 60–75 | opstaan, `cloak_wild` start | — |

### Fase 2 — lavakanalen (66–33 %)
- **Tempo:** pauze 25–30 t; combo's sweep → backhand (optioneel) en grab → slam.
- **Lava:** door lava waadt hij met zwaardere stappen (lavaspat-`particle_effects` op het contact, ~0,9× afspeelsnelheid).
  `canStandOnFluid` laat hem ~1/8 blok zakken; dat is acceptabel als de spat het verkoopt.
- **Sweep:** laat een vonkenspoor achter (sintels uit het zwaard).

### Wissel naar fase 3 — roar (≈ 66 t)

| T | Animatie | Server |
|---|---|---|
| 0–10 | `phase_break` + hand naar de borst | — |
| 10–22 | oprichten | — |
| 22–46 | brul met afnemende tremor | shake 1° → 0 |
| **30** | — | waterpoort breekt (bestaand, synchroon met de piek van de brul) |
| 46–66 | zakken in de enraged-houding | — |

### Fase 3 — het water breekt in (33–0 %)
- **Gedrag:** zegelhart permanent open, `walk_p3` op 1,15×, pauze 15–20 t, strings van maximaal drie aanvallen (sweep → backhand → slam).
- **Telegraaf:** **nooit korter dan 16 t** (stoom beperkt het zicht).
- **Glijden:** hij glijdt niet (P7); de spelers wel. Dat contrast verkoopt zijn gewicht juist.

## 5. Risico's en haalbaarheid in 1.21.1

- **P3 raakt alle vier de wachters.** Nu hangt hun lichaamsrichting af van vanilla-lag. Een gedeelde fix is beter, maar test dan
  ook de andere bazen (de Sluierwachter en de Zonnewachter met hun eigen goals).
- **Client-keyframe-events zijn alleen client-side.** Ze zijn per kijker synchroon met diens beeld, en dat is precies wat we willen.
  Schade blijft server-side: P1 is daarom de voorwaarde voor alles.
- De handlers worden in `registerControllers` (common klasse) gezet. Ze mogen geen client-klassen raken: gebruik een statische
  hook die de client-package bij client-setup vult (§7 van CLAUDE.md).
- **`setAnimationSpeedHandler`** leest de client-velocity. Die komt van pakketten (`updateInterval` 3) en kan haperen. Neem een
  afgevlakte `walkAnimation.speed()` of het gemiddelde van de positie-delta over 3 ticks.
- **Camera-shake hergebruiken** (`client/weather/CameraShake` is package-private, categorie `atmosphere`): volgens §2 van
  CLAUDE.md is dat een andere categorie. Een minimale publieke API of een eigen kleine shake in `client/entity/warden/` voorkomt dat.
- **Langere aanvallen (slam 87 t)** verlagen de druk. Compenseer met kortere pauzes en combo's, niet met kortere telegrafen. De
  balans hoort bij de teststop.
- Al het animatiewerk is te verifiëren zonder Minecraft (de generator-preview). Het draaisysteem en de timing vragen wél een
  `runClient` + `runServer`-test (§8), bij voorkeur met een tweede client met latency.

## 6. Open vragen voor de sparring

1. Mag de sweep een **voortschrijdende boog** worden (P2), en de slam een **lopende schokgolf** (P13)? Beide maken springen en
   dodgen leesbaarder, maar veranderen het gevecht licht.
2. **Loopsnelheid:** houden we ~1,9 blok/s (statig, cyclus 3,6 s), of mag hij sneller (0,23 → 2,3 blok/s)?
3. **Combo's en een `backhand`** (fase 2+) erbij, of alleen losse aanvallen met betere timing?
4. **Langere herstelvensters** (slam ~2,5 s vast met open zegelhart): akkoord, of moet de duur van het gevecht gelijk blijven?
5. **Kop die de speler volgt** (P11): de witte ogen die je zoeken, of blijft de koning frontaal en statig?
6. **Animatie-workflow:** de aanvallen met de hand in Blockbench (fijnere timing, maar twee bronnen), of alles in de Python-generator?
