# M0 — Bewegingen van de zegelwachters: de gedeelde basis (2026-12-09)

Onderzoek naar waarom de bossgevechten stroef aanvoelen, toegespitst op wat alle vier de wachters delen (`SealWarden`,
`SealWardenRenderer`, het GeckoLib-patroon met controllers, vanilla-besturing). Gelezen in `P:/Projecten/Java/wt/f4-wint`
(stand `955af72f`, de sluierwachter net ingemerged). Er is geen code gewijzigd en er is niets gestart.

**Bronnen in dit document.** *Feit* = met bestand:regel uit de repo, of nagekeken in de lokale bronnen:
`neoforge-21.1.252-sources.jar` (vanilla 1.21.1) en `geckolib-neoforge-1.21.1-4.9.3.jar` (javap/bytecode).
*Afleiding* = mijn eigen berekening of interpretatie; die staat er telkens bij.

---

## Samenvatting

1. **De lichaamsrotatie is de grootste bron van stroefheid.** De server zet de yaw met vier verschillende handgeschreven
   helpers. Die snappen: de sluierwachter draait onbeperkt, de Asgezworene tot 180° bij een aanvalsstart. Vanilla's
   `MoveControl` draait er nog 90°/tick bovenop. Op de client rekent vanilla `BodyRotationControl` de lichaamsyaw
   opnieuw uit, met 75° speling en een vertraging van 10+10 ticks. Gevolg: het lichaam slingert eerst te laat en schuift
   daarna na. Ook wijzen de treffers en hitboxen van de server (Zon-hart, Sluier-kern) niet dezelfde kant op als het beeld.
2. **Aanvallen raken vóór het zichtbare contact.** GeckoLib speelt een getriggerde animatie pas af ná de transitie (4 ticks).
   De serverschade staat op het frame van de animatie. Daardoor valt de schade 4 ticks plus ping (±200–350 ms) te vroeg.
   Bij de veeg van de Asgezworene komt de schade zelfs vóórdat de zichtbare slag begint.
3. **Voortbeweging en animatie sluiten niet op elkaar aan.** De walk van de sluierwachter speelt nooit: velocity is altijd 0
   en GeckoLib's `isMoving` hangt van velocity af. De Ontbonden Wachter heeft geen walk en glijdt via `setPos`.
   De Asgezworene en de Zon wandelen 1,6–1,9× te snel voor hun grondsnelheid, dus hun voeten glijden. Bij de Asgezworene
   staat de lichaamsbob omgekeerd: in de spreidstand zweven beide voeten ±0,66 blok boven de grond.
4. **De animaties zelf** (Python-generatoren) hebben meestal lineaire keys zonder easing, weinig keyframes en een vrijwel
   statische idle. Er zit geen anticipatie of doorzwaai in.
5. **Gewicht en feedback ontbreken:** geen camera-shake bij inslagen, geen hitstop, geen hoofd dat je volgt, geen reactie
   op treffers, vanilla-voetstappen, en secundaire beweging die niet reageert op draaien of stoppen.
6. **Randgevallen:** sterven midden in een aanval geeft een snap. De aanvalsgoal van de Zon "staat stil", maar loopt in
   werkelijkheid door. Bij het verschijnen van de Sluier zie je een glij-streep.
7. **De Nightmares** lossen een deel al op, telkens per entity en niet gedeeld: body = yRot (Lost Keeper), beweging uit de
   positiedelta (Layered), procedurele sway (NightmareRenderer).

---

## 1. Hoe de basis nu werkt

### 1.1 Server: `SealWarden`

- `SealWarden extends Monster implements GeoEntity` (`entity/warden/SealWarden.java:60`). Gesyncte staat: `DATA_STATE`,
  `DATA_PHASE` en `DATA_STUNNED` (`:65-70`).
- Toestandsmachine SLEEPING → WAKING → ACTIVE in `tick()` (`:234-254`). `tickFight()` (`:272-289`) houdt bij: stun-timer,
  fasecheck, `applyConfig` (elke 20 ticks), uit de arena gelopen en de hook `fightTick`.
- Fasewissel (`checkPhase`, `:292-303`): `breakOffAttacks()` stopt alle goals en de navigatie (`:156-164`), daarna komen
  `transitionTicks` en de hook `onPhaseStart`. Tijdens de wissel is hij immuun en immobiel (`:343`, `:464-471`).
- Poorten: `mayAttack()` (`:142-144`). `updateControlFlags()` zet MOVE/LOOK/JUMP uit bij slaap, stun en wissel (`:166-174`).
- De basis heeft alleen `WardenTargetGoal` (`:105-107`): het dichtstbijzijnde doelwit, elke 40 ticks opnieuw bekeken
  (`WardenTargetGoal.java:14,37-49`).
- Besturing: **geen eigen** `MoveControl`, `BodyRotationControl`, `LookControl` of navigatie. Alles is vanilla.
  Attributen (`:93-102`): `STEP_HEIGHT 1.5`, `KNOCKBACK_RESISTANCE 1.0`. Snelheden per wachter: sluier 0,23, zon 0,22,
  as 0,21, ontbonden 0,22 (`config/WardensConfig.java:30-37`).
- Animatie: de basis levert alleen de cache en het doorsturen van `triggerAnim`/`stopTriggeredAnim` naar watchers met
  GeckoLib-kanaal (`:568-594`). Controllers, timing en draailogica zitten per wachter.
- Dood: `die()` meldt de overwinning aan de arena (`:378-389`). `tickDeath()` verwijdert de entity na `deathTicks()`
  (`:391-398`). Een lopende getriggerde animatie wordt **niet** gestopt.

### 1.2 Client: `SealWardenRenderer`

- `GeoEntityRenderer` met `DefaultedEntityGeoModel(name, turnsHead)` (`client/entity/warden/SealWardenRenderer.java:24-25`).
  **Alle vier** geven `turnsHead = false` door (`AshswornRenderer:28`, `SunWardenRenderer:30`, `UnboundWardenRenderer:29`,
  `VeilWardenRenderer:41`).
- Glowmask-laag die uit staat in slaap (`:26-36`). Geen vanilla-doodsrol (`:41-43`). Rode flits bij een treffer
  (`:46-48`). Verder geen procedurele beweging.

### 1.3 Het gedeelde controllerpatroon (per wachter overgenomen)

| Controller | Inhoud | transitionLength (ticks) |
|---|---|---|
| `body`/`main` | loop per staat: statue/sleep → awaken (hold) → idle/walk (`isMoving`) → death (hold) | 6 (as, zon), 8 (ontbonden, sluier) |
| `action`/`attack` | handler geeft altijd `STOP`; alleen `triggerableAnim` | 4 (alle vier) |
| extra lagen | cape (as, 10), luik (as, 4), guard (zon, 8), ambient (zon, 0) | — |

Bronnen: `AshswornWarden.java:243-267`, `SunWarden.java:380-389`, `UnboundWarden.java:430-448` en
`TheVeilWarden.java:319-335`.

### 1.4 Per wachter: hoe beweging en timing nu lopen

| Wachter | Voortbeweging | Draaien (server) | Speelt de walk? | Bron hit-timing | `updateInterval` |
|---|---|---|---|---|---|
| Sluier | `setPos`-glijden, 0,161 blok/tick (`VeilFight.java:284-290`) | `face()` zonder limiet, elke tick (`:108-110,300-305`) | **nee** (zie §2.3) | `VeilAction` (`VeilAction.java:11-23`) | 1 (`ModVeilWarden.java:25`) |
| Zon | `MoveControl.setWantedPosition` (`SunWardenMoveGoal.java:46-48`) | `faceTowards`: 30° bij de start, 8° in de windup (`SunWarden.java:202,213-219`; `SunWardenAttackGoal.java:63`), plus MoveControl 90° | ja, 2,4 s | `SunWardenTimings.java:5-17` | 2 (`SunWardenContent.java:40`) |
| Asgezworene | `navigation.moveTo(target)` elke tick (`AshswornFightGoal.java:74-75`) | `turnTo`: 6°/tick, **180° bij de start**, 4° tijdens de aanval (`:78,95,103,122-128`), plus MoveControl 90° | ja, 2,4 s | `AshswornAttack.java:6-10` | 3 (default, `ModAshsworn.java:29-30`) |
| Ontbonden | fase 2: `setPos` 0,077 blok/tick (`UnboundWarden.java:338-347`); fase 3: `setPos` naar de zakplek (`:316-322`) | `turnTo` 3,5°/tick, `faceNow` 40° (`:61,353-365`) | **heeft geen walk** | config `sweepHitTicks`/`slamHitTicks` (`UnboundAttacks.java:175,290`) | 3 (default, `ModUnboundWarden.java:30-31`) |

---

## 2. Oorzaken van stroefheid, gerangschikt op impact

### 2.1 Lichaamsrotatie: snappen op de server, een eigen lichaam op de client (impact: zeer hoog)

**Feiten**

- Vanilla `MoveControl` zet bij elke beweging `setYRot(rotlerp(yRot, doel, 90.0F))`. Dat is tot 90° per tick
  (`MoveControl.java:98-99`). De Asgezworene (navigatie) en de Zon (`setWantedPosition`) lopen hierdoorheen.
- De draaihelpers per wachter schrijven `setYRot`, `yBodyRot` en `yHeadRot` direct, elk met hun eigen limiet:
  - Sluier: onbeperkt (`VeilFight.java:300-305`).
  - Asgezworene: 180° in één tick bij de aanvalsstart (`AshswornFightGoal.java:95`).
  - Zon: 30° (`SunWarden.java:202`).
  - Ontbonden: 40° (`UnboundWarden.java:361-365`).
- `yBodyRot` wordt **niet gesynct**. De client rekent hem zelf uit in `Mob.tickHeadTurn` → `bodyRotationControl.clientTick()`
  (`Mob.java:378-379`). Daar geldt:
  - in beweging: `yBodyRot = yRot`;
  - stilstaand: het lichaam volgt het **hoofd** pas zodra dat meer dan `getMaxHeadYRot()` = **75°** afwijkt
    (`Mob.java:825-827`), en trekt pas bij na **10 ticks** stilstand van het hoofd, over nog eens 10 ticks
    (`BodyRotationControl.clientTick`, `rotateHeadTowardsFront`).
- yRot en het hoofd komen elke `updateInterval` ticks binnen en worden over 3 ticks geïnterpoleerd
  (`ClientPacketListener.java:632,653`; `ServerEntity.java:121`; default interval 3, `EntityType.java:1257`).
- De server gebruikt zijn eigen `yBodyRot` voor:
  - treffergebieden: `AshswornStrikes.java:80,155`, `SunAttacks.java:119,129,154`, `UnboundWarden.java:367-370`;
  - zwakke plekken: `AshswornWarden.java:109`;
  - part-hitboxen: Zon-hart `SunWarden.java:298-303`, Sluier-kern `TheVeilWarden.java:281-288`.
- De Lost Keeper (Nightmare) omzeilt dit al: lege `BodyRotationControl` en `tickHeadTurn` → `yBodyRot = yHeadRot = yRot`
  aan beide kanten (`TheLostKeeper.java:179-194`).

**Afleiding: wat je in beeld ziet**

- Een stilstaande wachter die naar je toe draait (alle aanvallen): het lichaam blijft tot 75° achter op de werkelijke
  richting. Na het draaien drijft het nog ±1 s na.
- Neem de 180°-snap van de Asgezworene: hoofd en yRot springen (over 3 ticks geïnterpoleerd), het lichaam zwiept ±105°
  mee, staat dan 10 ticks stil en schuift de laatste 75° daarna over 10 ticks bij.
- In beweging (MoveControl) volgt het lichaam yRot meteen. Bij een speler die om hem heen loopt draait het lichaam dus
  met sprongen tot 90°/tick, verzacht tot 3-tick-hellingen.
- **Fairness.** Waar het zwaard visueel heen wijst, is niet waar de server het treffergebied of de part-hitbox legt (tot 75°
  verschil). Gevolg: "ik werd geraakt vanaf de verkeerde kant", en slagen op het hart of de kern die niet tellen omdat
  de server de part ergens anders heeft staan.
- Draaien op de plek gebeurt in de idle-pose. Een reus van 11 blokken die met geplante voeten ronddraait ziet eruit als een
  **draaischijf**. Een draai-animatie of voetstap-shuffle bestaat niet.

### 2.2 Aanvalstiming: de schade valt vóór het zichtbare contact (impact: zeer hoog)

**Feiten**

- GeckoLib 4.9.3, `AnimationController.process`: zolang de staat TRANSITIONING is, interpoleert hij naar de *eerste* keyframe.
  Pas als `adjustedTick >= transitionLength` gaat hij naar RUNNING, met `shouldResetTick`: de animatie begint dan op 0
  (bytecode, `process` offset 13–51).
- De action-controllers hebben `transitionLength 4`. De serverteller begint bij `triggerAnim`.
- Hit-ticks per wachter: Asgezworene veeg 26 / slam 30 / grip 24 (`AshswornAttack.java:6-10`), Zon veeg 24 / spikes 20
  (`SunWardenTimings.java:10-15`), Sluier 20–30 (`VeilAction.java:11-23`).
- Keyframes van de veeg van de Asgezworene: de slag zelf loopt van t=24 naar t=32 (torso 68° → −62°). De slam raakt de
  grond tussen t=28 en t=31 (`ashsworn.animation.json`; generator `tools/textures/ashsworn_animations.py:119-133`). De
  generator noemt tick 26 en tick 30 als contact (`:5-7`).
- De Ontbonden Wachter en de Hollow halen hun hit-tick uit de **config** (`UnboundAttacks.java:175,290`;
  `HollowSlamGoal.java:86`). De animatielengte ligt vast in JSON, dus een configwijziging verschuift de schade ten opzichte
  van het beeld.

**Afleiding**

- Zichtbaar contact = hit-tick + 4 (transitie) + 1–3 ticks ping. De veeg van de Asgezworene: schade op 26, de zichtbare slag
  begint op ±28–31. **De schade valt dus vóór de zichtbare zwaai.**
- De Zon-veeg (schade 24, slag zichtbaar 25–32) en de Zon-spikes (schade 20, impact zichtbaar ±22–25) laten hetzelfde zien.
- Ontwijken op het oog voelt hierdoor oneerlijk en "plakkerig". Dat is de kern van een stroef gevecht.
- Gunstig: alle aanvallen beginnen en eindigen al in de idle-pose. Gemeten: verschil met idle frame 0 < 3° bij alle vier,
  behalve de fase-3-poses van de Ontbonden Wachter. Een transitie van 0–1 tick geeft daardoor nauwelijks een snap (§3.2).

### 2.3 Voortbeweging en animatie lopen uit elkaar (impact: hoog)

**Feiten**

- GeckoLib 4.9.3, `GeoEntityRenderer.actuallyRender`: `isMoving = (|vx|+|vz|)/2 >= 0.015 && limbSwingAmount != 0`
  (bytecode offset 412–480; drempel `GeoRenderer.getMotionAnimThreshold` = 0.015).
- **Sluier:** `travel()` zet de velocity elke tick op nul (`TheVeilWarden.java:157-162`). `travel` draait ook op de client
  (`LivingEntity.aiStep`, aanroep op `LivingEntity.java:2821` zonder side-check). Zijn walk van 2,4 s met 244 keys
  (`the_veil_warden.animation.json`) **speelt dus nooit**. Hij glijdt in idle-pose met 0,161 blok/tick (3,2 blok/s;
  `VeilFight.java:284-290`).
- **Ontbonden:** er bestaat geen walk-animatie (`unbound_warden.animation.json`). Hij glijdt via `setPos` en zet zijn
  velocity op nul (`UnboundWarden.java:320-330`).
- **Asgezworene en Zon:** de walk speelt op 1× snelheid (er is geen `setAnimationSpeed`).
- Vanilla mob-snelheid: `setSpeed` zet `zza = snelheid` (`Mob.java:557-560`). `aiStep` vermenigvuldigt met 0,98, en
  `moveRelative` vermenigvuldigt nogmaals met de snelheid (`LivingEntity.java:2384,2428-2430`).
- GeckoLib `adjustTick = speedModifier × (tick − tickOffset)` (bytecode). Een snelheid die tijdens het afspelen verandert,
  schaalt dus de hele verstreken tijd mee: de cyclus **springt**.

**Afleiding: voetglijden (stapberekening)**

Rekenregel: lichaamsweg per cyclus = 4·L·sin θ (L = beenlengte, θ = zwaai). Vanilla grondsnelheid ≈ 0,98·s²/0,454 blok/tick.

| Wachter | L (geo) | θ | Cyclus | Nodig | Werkelijk | Te snel |
|---|---|---|---|---|---|---|
| Asgezworene | 80 px = 5 blok | 26° | 2,4 s | 3,65 blok/s | 0,21 → 1,90 blok/s | **1,9×** |
| Zon | 78 px | 24° | 2,4 s | 3,3 blok/s | 0,22 → 2,09 blok/s | **1,6×** |

De geplante voet schuift dus 1,2–1,75 blok/s achteruit over de grond (moonwalk/loopband).

**Afleiding: omgekeerde bob bij de Asgezworene**

- `root.y = 2.5·|sin|` is maximaal precies in de spreidstand (`ashsworn_animations.py:102`). Met beide benen gestrekt op ±26°
  zweven de voeten 80+2,5−80·cos 26° ≈ 10,6 px ≈ **0,66 blok** boven de grond.
- Een echte gang zakt juist in de spreidstand. De Zon doet dit wel goed (`sun_warden_animations.py:154`), maar zakt te weinig
  (voeten ±0,3 blok in de lucht).

**Andere hapering**

- Vanilla `MoveControl` geeft meteen volle snelheid. Optrekken en afremmen duren ±3 ticks (wrijving 0,546/tick). Voor een
  reus van 11 blokken voelt dat gewichtloos en houterig.
- Idle en walk wisselen rond harde drempels zonder hysterese: `STAND_OFF 5` (`AshswornFightGoal.java:74`) en
  `REACH 6`/`> 4.0` (`SunWardenMoveGoal.java:46`). Elke wissel blendt 6 ticks en start de walk-cyclus opnieuw op 0.
- De Asgezworene vraagt elke tick een pad naar zijn doel op (`AshswornFightGoal.java:75`). Met een hitbox van 3,5×11 rekent de
  vanilla-pathfinder met een romp van 4×12 nodes; bij zuilen en bogen faalt of zigzagt dat. In open arena's valt dat mee.

### 2.4 Keyframes: lineair, schaars, zonder easing (impact: hoog, vooral gevoel)

**Feiten** (telling via script over de JSON's)

- Asgezworene: alle aanvallen en de dood `plain` (lineair). Alleen idle, walk en cape zijn `catmullrom`.
- Ontbonden en Sluier: **alles** lineair.
- Zon: alles `catmullrom`.
- Nergens een `easing`-veld. Aanvallen hebben 4–7 keys per kanaal.
- De walk-benen van de Sluier hebben 2 keys per cyclus: een pendel met constante hoeksnelheid en een harde omkeer.
- De idle van de Zon: 3 bones, ±1 px bob, ±1–2°. Op een figuur van 11 blokken zie je dat niet (`sun_warden.animation.json`).
- De animaties komen uit Python-generatoren met keys die met de hand zijn ingetypt (`tools/textures/*_animations.py`),
  niet uit Blockbench.
- De Nightmares hebben hetzelfde: de Hollow is volledig lineair.

**Afleiding**

- Lineaire interpolatie tussen weinig keys geeft constante snelheden met knikken op elke key. Dat leest als robotisch.
- De slagen hebben geen versnelling (ease-in), geen doorzwaai of overshoot na het contact, en geen overlap tussen bones:
  torso, arm en zwaard bewegen tegelijk en even snel.

### 2.5 Gewicht en feedback ontbreken (impact: middel–hoog)

**Feiten**

- Geen camera-shake bij inslagen. Er bestaat wel een herbruikbare `CameraShake`, maar die is package-private in
  `client/weather` (`client/weather/CameraShake.java:10`) en wordt alleen door ring-3-gerommel gebruikt.
- Geen hitstop.
- Geen reactie op spelersslagen: `KNOCKBACK_RESISTANCE 1.0`, alleen de rode flits (`SealWardenRenderer.java:46-48`). Alleen
  de Unfinished (Nightmare) heeft een flinch.
- Geen eigen hurt-, step- of ambient-geluiden voor wachters (grep op `getHurtSound`/`playStepSound`: alleen de Layered).
  Vanilla speelt dus een standaard voetstap per afgelegd blok, terwijl een stap van deze reus ±4 blokken is.
- Geen GeckoLib-keyframe-events (geluid, particles of instructies) in een animatie of controller. De API bestaat wel:
  `setSoundKeyframeHandler`, `setParticleKeyframeHandler`, `setCustomInstructionKeyframeHandler` (javap 4.9.3).
- `turnsHead = false` overal, dus het hoofd volgt de speler nooit. **Let op:** `DefaultedEntityGeoModel(turnsHead=true)`
  *overschrijft* X- en Y-rotatie van de bone `head`, ook wat de animatie daar zet. De Asgezworene animeert het hoofd in walk
  en roar. Gewoon aanzetten breekt die animatie dus.
- Secundaire beweging bestaat, maar als vaste loops die niet reageren op draaien, versnellen of stoppen: cape (calm/wild),
  ambient-schijf, de orbit van de Ontbonden.
- De orbit van de Ontbonden rekent `tijd × snelheid`. Bij de fasewissel (0,008 → 0,075) springt de hoek
  (`UnboundWardenRenderer.java:67-68`).

### 2.6 Randgevallen in de animatiestaat (impact: middel, S-fixes)

- **Sterven midden in een aanval.** Een dode mob draait geen `serverAiStep` (`LivingEntity.isImmobile` = `isDeadOrDying`,
  `:2135-2136`), dus `Goal.stop()` en `stopTriggeredAnim` komen niet. De action-controller speelt de aanval uit over de
  death-animatie heen. Daarna snappen die bones naar de death-pose van dat moment. Raakt de Asgezworene, de Zon en de
  Ontbonden. De Sluier triggert `slump` op dezelfde controller en heeft dit probleem niet (`TheVeilWarden.java:219-228`).
  `SealWarden.die()` (`:378-389`) doet het niet centraal.
- **De Zon "staat stil" maar loopt door.**
  - `SunWardenAttackGoal` heeft geen flags, zodat `SunWardenMoveGoal` (MOVE+LOOK) blijft lopen (`:21-22`).
  - De aanval zet `navigation.stop()` en `setZza(0)` (`:59-60`), maar MoveGoal geeft elke tick `setWantedPosition`
    (`:46-48`).
  - `moveControl.tick()` draait ná de goals (`Mob.serverAiStep`) en zet `zza` weer op volle snelheid, inclusief de yaw-snap
    van 90°.
  - Bij doelwitten verder dan 6 blokken loopt en draait hij dus tijdens werp- en spike-aanvallen. Het commentaar in `:21`
    zegt het tegenovergestelde.
- **Verschijnen van de Sluier.** `setPos` en `setVeiled(false)` gebeuren in dezelfde tick (`VeilFight.java:251-253`). De
  client interpoleert ook teleports over 3 ticks (`ClientPacketListener.java:581`), dus je ziet een glij-streep. Dat wordt
  grotendeels gemaskeerd door de fade-in van 8 ticks (`VeilWardenRenderer.java:68-69`).
- **Wake en fasewissel.** De body-controller van 6–8 ticks laat de awaken-animatie 6–8 ticks later starten dan de server
  telt. Het staartje wordt dus afgekapt door de blend naar idle. Klein maar zichtbaar effect.
- **`STEP_HEIGHT 1.5`.** Opstappen is een directe y-sprong, die de client over 3 ticks interpoleert. Een reus "popt" zo een
  trede op.

### 2.7 Wat níet de oorzaak is (uitgesloten)

- **Fasewissels zonder overgang:** alle vier triggeren een fase-animatie (plant/roar, roar, unbind/sink, phase_shift). De
  stop + trigger in één tick blendt vanuit de huidige pose. Dat is in orde.
- **Snap bij het eind van een aanval in idle:** de begin- en eindposes van de aanvallen sluiten aan op idle (< 3°).
- **Bone-reset:** `getBoneResetTime` is in 4.9.3 standaard 5 ticks (bytecode), dus vrijgelaten bones snappen niet.
- **Netwerk:** interval 1–3 met een lerp van 3 ticks is glad genoeg zodra de server zelf glad draait. Dit wordt pas zichtbaar
  bij de snaps uit §2.1.

---

## 3. Verbeteringen per oorzaak

Omvang: S = < ½ dag, M = 1–2 dagen, L = > 2 dagen. Server en client tussen haakjes.

### 3.1 Rotatie (§2.1)

| Wat | Waar | Omvang | Impact |
|---|---|---|---|
| `createBodyControl()` override: geen 75°-speling en geen 10-ticks-wachten; lichaam = yRot, of `approachDegrees` naar yRot met dezelfde snelheid aan beide kanten. Patroon van `TheLostKeeper.java:179-194`. | `SealWarden` | S | beide (dezelfde code; geen packets) |
| `getMaxHeadYRot()` klein (bijv. 15–25°), zodat het hoofd niet het lichaam meesleept | `SealWarden` | S | beide |
| Eén draai-API `turnToward(yaw, maxStepPerTick)`, eventueel met hoekversnelling; per staat een snelheid: naderen, windup volgen, actief vergrendeld, herstel. Directe `setYRot`/`yBodyRot` in subklassen verbieden. | `SealWarden` + vier wachters | M | server |
| Eigen `WardenMoveControl`: max. 4–8°/tick (instelbaar per wachter), snelheid omlaag bij een grote hoekfout (eerst draaien, dan lopen) | nieuw, gezet in `SealWarden`-ctor | M | server |
| Draaien op de plek: client leidt `turnRate = yBodyRot − yBodyRotO` af; de body-controller kiest `turn_left`/`turn_right` (of een trage walk) boven een drempel | `SealWarden.registerControllers`-helper + clips per wachter | M (code S + clips) | client |
| Bijwerking van het geheel: treffergebieden en part-hitboxen kloppen weer met het beeld | — | — | fairness |

### 3.2 Aanvalstiming (§2.2)

| Wat | Waar | Omvang | Impact |
|---|---|---|---|
| Action-controller op transitie 0–1. Kan omdat de clips al op de idle-pose beginnen. Óf de transitie houden en de server compenseren: `contact = clipContact + ACTION_BLEND`. | per wachter, of centraal via helper | S | client (of server) |
| Eén timingbron per clip: `WardenAttackSpec` (§4.1). Geen hit-ticks in de config; de config mag alleen *pauzes* en *schade* sturen. | basis + Ontbonden | M | server |
| Schade in een **venster** (contactStart..contactEnd), met de geometrie van dat moment, in plaats van één tick | `WardenAttackRunner` | M | server |
| Effecten aan clientzijde (shake, stof, klap-geluid) op een GeckoLib-instructie-keyframe in de clip. Ze vallen dan altijd op het zichtbare contact, zonder netwerk. | controllers + JSON | S–M | client |
| Een GameTest/unit-test die de contactkey van de JSON vergelijkt met de Java-spec, zodat ze niet meer uit elkaar lopen | gametest | S | test |

### 3.3 Voortbeweging (§2.3)

| Wat | Waar | Omvang | Impact |
|---|---|---|---|
| "Beweegt"-signaal dat niet op velocity leunt: positiedelta op de client, zoals `TheLayered.java:975`, of een gesyncte `DATA_LOCOMOTION` (float, snelheid). De body-controller gebruikt dát in plaats van `isMoving()`. Repareert de walk van de Sluier direct. | `SealWarden` + helper | S | client (+1 synced field) |
| Glijders (Sluier, Ontbonden) via `setDeltaMovement` + `move()` in plaats van `setPos`. Dan kloppen ook velocity, botsingen en `limbSwing`. | `VeilFight`, `UnboundWarden` | M | server |
| Walk-snelheid per wachter **constant** afleiden uit stap en attribuut (factor ≈ werkelijk/nodig: as ≈ 0,52, zon ≈ 0,63) via `setAnimationSpeed`. Geen variabele `speedHandler`: die laat de cyclus springen. Alternatief: de amplitude verlagen (as 26° → ±14°, zon 24° → ±15°). | controllers / generator | S | client |
| Bob van de Asgezworene omdraaien (laagste punt in de spreidstand, ±−8 px); de Zon dieper laten zakken | `ashsworn_animations.py:102`, `sun_warden_animations.py:154` | S | client |
| Op- en afrem-ramp (10–15 ticks) in `WardenMoveControl` | basis | S (binnen 3.1) | server |
| Hysterese op stand-off/reach (bijv. stoppen < 5, pas lopen > 7) | wachter-goals | S | server |
| Arena's zijn bekende open schijven: rechtstreeks sturen (zoals de Zon al doet) in plaats van vanilla-pathfinding voor een romp van 4×12 | Asgezworene-goal | S | server |
| Ontbonden: een eigen walk of zweef-clip als het glijden bedoeld is | clip | M | client |

### 3.4 Keyframes (§2.4)

| Wat | Waar | Omvang |
|---|---|---|
| Per keyframe `easing` (GeckoLib leest `easing`/`easingArgs`; `EasingType` bestaat in 4.9.3): windup ease-out, slag ease-in, na contact overshoot en settle | generatoren of Blockbench | M per wachter |
| Meer keys plus overlap (torso leidt, arm volgt, zwaard sleept 1–2 ticks na); anticipatie vóór de windup; zichtbare adem in idle (±3–5 px op 11 blok) | idem | M–L per wachter |
| Sluier-walk: minimaal 4–8 keys met catmullrom, knie- en enkel-buiging | idem | S–M |

### 3.5 Gewicht en feedback (§2.5)

| Wat | Waar | Omvang | Impact |
|---|---|---|---|
| `CameraShake` publiek maken en verplaatsen (`client/fx/WardenShake`); aangestuurd door een instructie-keyframe `shake:<graden>` binnen een straal. Respecteert al de optie "Screen Effects". | client | S | client |
| Hitstop: `getTick(Object)` in de entity overriden (GeckoLib leest die, `GeoEntity.getTick` = tickCount) en 2–3 ticks "vasthouden" bij contact of bij een zware spelersslag. Monotoon houden. | `SealWarden` (client-pad) | S–M | client |
| Flinch op spelersslagen: additief 2–4° torso/hoofd weg van `hurtDir` gedurende `hurtTime`, in de renderer (net als `NightmareRenderer.java:63-73`) | `SealWardenRenderer` | S | client |
| Hoofd volgt de speler: **additief** in `setCustomAnimations`/`renderRecursively` (begrensd en gesmoothed), niet via `turnsHead=true` | `SealWardenRenderer` + boneconfig per wachter | S–M | client |
| Reactieve secundaire beweging: veer/demper per entity op benoemde bones (cape, ketting, tassets, lantaarn), gevoed door yaw-snelheid en versnelling | `SealWardenRenderer` | M | client |
| Voetstappen: `playStepSound` stil, stap-geluid en stof op een sound/particle-keyframe in de walk (een echte voetval) | basis + clips | S | client |
| Eigen hurt-geluid (metaal of steen per wachter) | per wachter | S | server |
| Orbit van de Ontbonden: een geaccumuleerde hoek in plaats van `tijd × snelheid` | `UnboundWardenRenderer.java:67-68` | S | client |

### 3.6 Randgevallen (§2.6)

| Wat | Waar | Omvang |
|---|---|---|
| In `SealWarden.die()`: `stopTriggeredAnim(actionController, null)` en de death laten blenden | basis (+ naam van de action-controller als hook) | S |
| Zon: de aanvalsgoal claimt `MOVE` (of de MoveGoal slaat over tijdens een aanval) | `SunWardenAttackGoal.java:22` | S |
| Sluier: eerst verplaatsen, ontsluieren 3 ticks later (of verplaatsen als hij al gesluierd is) | `VeilFight.java:251-253` | S |
| Opstap-pop: `STEP_HEIGHT` laten staan, maar een y-smoothing in de renderer (lerp van de modeloffset) | renderer | S |

---

## 4. Wat in de gedeelde basis hoort

De huidige basis doet staat, arena en schade goed, maar laat **alle beweging** over aan de subklassen. Die hebben elk een
eigen variant gebouwd (vier draaihelpers, vier timingbronnen, twee glijders). Het voorstel is vijf bouwstenen.

### 4.1 `WardenAttackSpec` + `WardenAttackRunner` (server)

```
record WardenAttackSpec(String clip, int windupEnd, int contactStart, int contactEnd, int recoveryEnd,
                        float trackTurn, float activeTurn, boolean breakable)
```

- **Eén bron** voor animatie en schade. Ticks zijn in *clip-tijd*; de runner telt `ACTION_BLEND` erbij op.
- Fases: windup (volgt het doelwit met `trackTurn`), actief (vergrendeld of `activeTurn`, schade in het venster), herstel
  (straf-venster voor de speler).
- De runner doet het triggeren, telegraph-callbacks (`warn(tick)`), `land(tick)` per venster-tick, stoppen bij een stun,
  fasewissel of dood (met `stopTriggeredAnim`), en de pauze erna. Vervangt `AshswornFightGoal.run`,
  `SunWardenAttackGoal.tick`, `VeilFight.tick` en `UnboundAttacks.tick`; die houden alleen hun keuzelogica en
  treffergeometrie.
- De Python-generatoren (of de Blockbench-export) schrijven per clip ook `contact`. Een test bewaakt de gelijkheid (§3.2).
- Afleiding: dit is het Souls-patroon "startup / active / recovery", in vechtspellen gangbaar als frame data.

### 4.2 `WardenMotion`: rotatie en voortbeweging (server + beide)

- `WardenMoveControl`: turn-rate, optrekken en afremmen, eerst draaien en dan lopen, plus een optionele **glide-modus**
  (wel velocity, geen benen) voor de Sluier en de Ontbonden.
- `WardenBodyControl` via `createBodyControl()`: `yBodyRot` volgt `yRot` met dezelfde rate op server en client.
- `turnToward(...)` als enige draai-API. Per wachter alleen getallen: draaisnelheid, loopsnelheid, stand-off met
  hysterese.
- Optioneel een gesynct `DATA_LOCOMOTION` (snelheid) voor de client.

### 4.3 `WardenAnimationKit` (gedeeld, aan clientzijde in gebruik)

- Fabriek voor de standaardcontrollers: body (blend 6–8, hysterese tussen idle en walk, turn-clips, walk-factor) en action
  (blend 0–1, keyframe-handlers voor shake, stof en geluid).
- Death-afhandeling: de action-controller stopt en de death blendt in.
- Eén plek voor de naamconventies (`animation.<wachter>.<clip>`), zodat de vier `*Animations`-klassen dun worden.

### 4.4 `SealWardenRenderer`-uitbreidingen (client)

- Additieve **hoofdtracking** (bone-naam en limieten per wachter).
- **Volg-dynamiek** op benoemde bones (veer/demper, gevoed door yaw-snelheid en lineaire versnelling).
- **Flinch** op `hurtTime`, **hitstop** via `getTick`, een **y-smoothing** voor opstappen.
- Patroon bestaat al in `KeeperPose.apply` (`client/entity/lostkeeper/KeeperPose.java:34-52`): bones per frame zetten
  ná de animaties, met reset (`:81-90`, gedeeld gebakken model).

### 4.5 `WardenShake` (client)

Een veralgemeende `CameraShake` (`client/weather/CameraShake.java`), aangestuurd door keyframe-instructies of een
afstandsfunctie. Geen netwerk nodig, want de trigger komt uit de animatie die de client toch al afspeelt.

**Multiplayer en dedicated server:** alles in 4.3–4.5 zit in `client/`. 4.1–4.2 is server-logica; de body-control draait
via `Mob.tickHeadTurn` aan beide kanten zonder client-classes. Hooguit één extra synced field (`DATA_LOCOMOTION`). Er
verandert niets aan het netwerkprotocol behalve dat field.

**Voor de Nightmares:** dezelfde kit is direct herbruikbaar. De Hollow heeft dezelfde config-windup en lineaire clips;
de Layered heeft al de bewegingsfix, de Keeper al de body-control.

---

## 5. Blockbench (GeckoLib-animaties) tegenover puur code

**Nu:** alle animaties zijn Python-generatoren met ingetypte keys (`tools/textures/*_animations.py`), met hier en daar een
PNG-preview (`*_preview.py`). Dat is reproduceerbaar en diffbaar, maar je ziet de beweging pas in het spel. Het rekenen in
sinussen levert symmetrische, mechanische cycli op.

**Wat Blockbench toevoegt** (feit: Blockbench-animatiemodus en de GeckoLib-plugin; zie bronnen)

- Afspelen op echte snelheid met het echte geo-model, met tijdlijn en grafiek-editor. Bogen, spacing en overlap worden
  zichtbaar en direct bij te stellen. Hierin zitten de winst van §2.4 en de bob- en stapfouten uit §2.3.
- **Easing per keyframe** in de GeckoLib-modus. Die schrijft het `easing`-veld dat GeckoLib 4 leest (`EasingType` in 4.9.3).
- **Keyframe-events** (geluid, particle, instructie) op de tijdlijn. Die komen binnen via de handlers uit §3.5: contact-shake
  en voetstappen zonder code per clip.
- Voeten op de grond zetten met een raster of grondvlak per frame.
  - *Te verifiëren:* of de IK van Blockbench naar Bedrock/GeckoLib-keyframes bakt.
  - *Te verifiëren:* of GeckoLib 4 Bézier-handles leest. Catmull-Rom en de GeckoLib-easing werken zeker.

**Wat alleen code kan**

- Alles wat **reageert**: rotatie- en bewegingspijplijn (§3.1/3.3), timing-sync (§3.2), hoofdtracking, volg-dynamiek,
  flinch, hitstop, de keuze van turn-clips en de walk-factor.
- Blockbench maakt de clips beter; code zorgt dat de clips bij de simulatie passen.
- **Volgorde:** eerst de code (§2.1–2.3 halen het grootste deel van de stroefheid weg, ook met de huidige clips), daarna de
  clips in Blockbench.

**Workflow-risico's**

- Wie bezit de `.animation.json`? Wordt een clip in Blockbench bewerkt, dan moet de generator voor die clip stoppen (of de
  export inlezen). Anders overschrijft de volgende run het handwerk.
- De timingtest uit §3.2 vangt verschuivingen op.
- De Blockbench-MCP (localhost:3000) staat in het project, maar was in deze sessie **niet bereikbaar** (ECONNREFUSED).
  Blockbench moet openstaan.

---

## 6. Risico's en haalbaarheid in 1.21.1

- **Draaisnelheid en fairness.** Een trage draai (4–6°/tick) maakt rondjes lopen om de wachter sterk. Dat is
  Souls-achtig ("punish windows"), maar vraagt aanvallen die de rug dekken (achterwaartse veeg, stamp). Ontwerpkeuze, geen
  techniekprobleem.
- **Hitstop via `getTick`** bevriest álle controllers, dus ook de cape. Dat is meestal gewenst. Alleen aan clientzijde, dus
  geen desync. Moet monotoon blijven, anders springt GeckoLib terug.
- **Een eigen `BodyRotationControl`** raakt ook `yHeadRot` (clamp). Zonder `turnsHead` is dat onzichtbaar, maar het moet
  in een GameTest gecontroleerd worden (bestaande wachter-tests: `UnboundWardenGameTests`, `VeilWardenGameTests`).
- **`move()` in plaats van `setPos`** voor de glijders brengt botsingen terug: de Sluier kan aan bogen haken. Oplossing:
  `noPhysics` tijdens het glijden, of de bestaande clamp (`VeilFight.onFloor`) blijven gebruiken op de doelpositie.
- **`updateInterval`** gelijk trekken (2) is goedkoop. Met een gladde server-rotatie is het niet kritisch.
- **Herbruikbaarheid voor de dungeon-engine:** de arena wordt een dungeon met een poort, en de bewegingskit is
  arena-agnostisch. Alleen `leftArena` en de stand-off hangen aan de arena.

---

## 7. Open vragen voor de sparring

1. **Draaisnelheid:** hoe traag mogen de reuzen draaien (per wachter een getal, bijv. sluier 8°/tick, as 4°/tick)? Willen
   we bewust straf-vensters in de rug?
2. **Contactmoment:** schade precies op het zichtbare contact, of 1 tick erna (vergevingsgezind)? En een schadevenster of één
   tick?
3. **Glijden of lopen:** zweeft de Sluier bewust (een geest in mist)? Dan een zweef-clip in plaats van idle. Zo niet, dan
   loopt hij met de bestaande walk. En de Ontbonden in fase 2: lopen of slepen aan zijn kettingen?
4. **Camera-shake en hitstop:** hoe sterk (Elden Ring houdt het subtiel)? Alleen bij boss-inslagen, of ook bij zware
   spelersslagen?
5. **Bron van de animaties:** blijven de Python-generatoren eigenaar, of gaan we per clip naar Blockbench (met de
   generator alleen nog voor timing en spec)?
6. **Scope:** eerst de basis-fixes (§4.1–4.2 + de death- en Zon-randgevallen) voor alle vier tegelijk, en daarna per wachter
   de clips? Mijn voorstel: ja, want de basis-fixes zijn S–M en raken alle vier.

---

## Bronnen

**Lokaal nagekeken (feiten)**

- Repo `P:/Projecten/Java/wt/f4-wint` @ `955af72f`: alle bestand:regel-verwijzingen hierboven. JSON-tellingen per script
  over `src/main/resources/assets/corruptedadventure/animations/entity/*.animation.json` en `geo/entity/*.geo.json`.
- Vanilla 1.21.1 (NeoForge 21.1.252-sources):
  - `MoveControl.java:86-99`
  - `BodyRotationControl.clientTick`/`rotateBodyIfNecessary`/`rotateHeadTowardsFront`
  - `Mob.java:378-379,557-560,820-840`
  - `LivingEntity.java:2135-2136,2384,2428-2430` en `aiStep` (travel-aanroep `:2821`)
  - `ClientPacketListener.java:581,632,653`
  - `ServerEntity.java:121`
  - `EntityType.java:1257`
- GeckoLib 4.9.3 (javap op `geckolib-neoforge-1.21.1-4.9.3.jar`):
  - `AnimationController.adjustTick` (snelheid × verstreken tijd), `process` (transitie → reset naar tick 0),
    `transitionLength`, `setAnimationSpeed(Handler)` en de keyframe-handlers;
  - `GeoAnimatable.getBoneResetTime` = 5.0;
  - `GeoRenderer.getMotionAnimThreshold` = 0.015, de `isMoving`-formule in `GeoEntityRenderer.actuallyRender`;
  - `GeoEntity.getTick` = tickCount;
  - `EasingType`.

**Extern (algemene referentie, niet opnieuw geopend in deze sessie)**

- GeckoLib-wiki (controllers, triggerable animations, keyframe triggers): https://github.com/bernie-g/geckolib/wiki
- GeckoLib-broncode: https://github.com/bernie-g/geckolib
- Blockbench (animatiemodus, plugins): https://www.blockbench.net/ en https://www.blockbench.net/plugins
- Game feel: Martin Jonasson & Petri Purho, "Juice it or lose it" (GDC Europe 2012), https://www.youtube.com/watch?v=Fy0aCDmgnxg.
  Jan Willem Nijman, "The art of screenshake" (2013), https://www.youtube.com/watch?v=AJdEqssNZ-U. Gebruikt als
  achtergrond voor §3.5, niet als bron voor feiten over code.
