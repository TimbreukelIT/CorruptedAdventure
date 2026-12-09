# 10 — Animatietechniek voor vloeiende bossbeweging (GeckoLib 4.9.3, NeoForge 1.21.1)

Onderzoek 2026-12-09. Dit stuk levert opties en onderbouwing, geen besluiten (zie `docs/research/dungeons/00-brief.md`).
Codeverwijzingen naar de wachters gaan naar worktree `wt/f4-wint` (branch `f4/warden-int`, d4c16831), want de zegelwachters staan
nog niet op `main`.

**Bronlabels.** `[GL-jar]` = bytecode van `geckolib-neoforge-1.21.1-4.9.3.jar` uit de Gradle-cache, gelezen met `javap` (feit, exact
onze versie). `[MC]` = vanilla 1.21.1 via `build/moddev/artifacts/neoforge-21.1.252-sources.jar` (feit). URL's = externe bron (feit
volgens die bron). *(afleiding)* = eigen redenering of eigen voorstel.

---

## 0. Samenvatting

1. Het meeste van het stroeve komt uit **onze eigen aansturing**, niet uit GeckoLib. Er zijn zes concrete oorzaken (§1).
2. **Lichaamsrichting:** de server zet `yBodyRot`, maar dat veld wordt niet naar de client gestuurd. De client rekent zelf met vanilla
   `BodyRotationControl`, die het lichaam pas na 10+ ticks laat bijdraaien en tijdens het lopen tot 90°/tick laat snappen.
3. **Timing:** de actie-controllers hebben `transitionLength` 4. Daardoor start de keyframe-tijdlijn 4 ticks later, terwijl de server
   de schade op de keyframe-tick zelf doet. De klap is dus 200 ms na de schade te zien.
4. **Overlap:** de BODY- en ACTION-controllers animeren dezelfde botten. Na een aanval springen die botten terug, zonder uitblend.
5. **Curves:** alle keys zijn catmullrom. Er is geen contrast tussen aanloop en klap, en de holds blijven doorzweven.
6. **Lopen:** de walk-cyclus heeft een vaste lengte en GeckoLibs `isMoving` heeft geen hysterese. Gevolg: voetglijden en flikkeren
   tussen idle en walk.
7. **Toolkit (§5):** server-helpers `AttackTimeline`, `WardenBodyControl` en `WardenMoveControl` (de server bepaalt wát en wannéér),
   client-helpers `PhaseController`, `LocomotionGait`, `WardenPoser` (kijkrichting, ademen, veren) en `WardenFx` (shake, stof,
   hitstop) (de client bepaalt hóé het eruitziet), en easing per key in de Python-generator.
8. Grootste winst per regel code: body/move-control (§5.3c–d) en hit-tick = blend + keyframe (§5.3a), daarna easing.
9. Referentiemods (zie ook `11-mowzie-cataclysm-bron.md`): Mowzie's Mobs (STARTUP/ACTIVE/RECOVERY, commit 7 ticks vóór de impact, ketens), Cataclysm (attack state in
   SynchedEntityData) en Citadel (animatietick via een packet). De technieken zijn bruikbaar, de code niet (licenties, §4).
10. Belangrijkste valkuilen: GeckoLib-internals (`adjustTick`/`tickOffset`), animaties die alleen bij het renderen lopen, en `bezier`
    die in 4.9.3 stil lineair wordt.

---

## 1. Diagnose van de huidige wachters

| # | Wat je ziet | Oorzaak | Bewijs |
|---|---|---|---|
| 1 | Het lichaam draait laat en dan in één ruk bij; tijdens de aanloop staat het model scheef ten opzichte van de slagrichting | De server zet `yRot`, `yBodyRot` en `yHeadRot` tegelijk. Alleen `yRot` (bewegingspakket) en `yHeadRot` (`ClientboundRotateHeadPacket`) gaan naar de client. De client berekent `yBodyRot` zelf in `BodyRotationControl.clientTick()`: bij stilstand volgt het lichaam het hoofd pas als dat meer dan 15° afwijkt (en dan alleen tot 75°), en anders na 10 ticks rust in 10 ticks. De slag zelf gebruikt de `yBodyRot` van de server | `SunWarden.java:213-219` (`faceTowards`), `AshswornFightGoal.java:122-128` (`turnTo`), `SunAttacks.java:119/129/154` (richting = `yBodyRot`); [MC] `BodyRotationControl`, `LivingEntity.recreateFromPacket` (zet `yBodyRot` alleen bij spawn), `ClientPacketListener.handleRotateMob` |
| 2 | De kolos draait tijdens het lopen in één tick om | Vanilla `MoveControl.tick` draait `yRot` met `rotlerp(…, 90.0F)`, dus tot 90°/tick. Tijdens het lopen zet `BodyRotationControl` `yBodyRot = getYRot()` direct | `SunWardenMoveGoal.java:47` (vanilla MoveControl); [MC] `MoveControl:99`, `BodyRotationControl.clientTick` |
| 3 | De schade komt vóór de klap | De actie-controller heeft `transitionLength` 4. GeckoLib blendt eerst 4 ticks naar de eerste key en zet daarna de tijdlijn op 0. De server doet de hit op tick = keyframe | `SunWarden.java:384`, `AshswornWarden.java:253`, `UnboundWarden.java:432`, `TheVeilWarden.java:329` (allemaal 4); `AshswornAttack.java:3` ("the tick the blow lands (as in the animation)"); `SunWardenTimings.SWEEP_HIT = 24` = key 1,2 s; [GL-jar] `AnimationController.process` (TRANSITIONING → RUNNING zodra `adjustedTick >= transitionLength`, daarna tick-reset) |
| 4 | Na een aanval verspringen torso, hoofd en romp | BODY (idle/walk) en ACTION (aanval) keyen allebei `torso`, `head` en `body`. ACTION eindigt met `PlayState.STOP`, en dan neemt BODY die botten zonder blend weer over | `SunWarden.java:381-389`, `sun_warden_animations.py:139-158` (idle/walk keyen `torso`/`head`/`body`); [GL-jar] `AnimationProcessor.tickAnimation` (`setRotX(waarde + initial)`: zetten, niet optellen) |
| 5 | De klappen zijn papperig en de holds zweven door | Elke key is `catmullrom`. *(afleiding)* Bij Catmull-Rom is de raaklijn in een hold-key (P2−P0)/2 ≠ 0. Daardoor schiet de curve door de hold heen en vertrekt te vroeg naar de klap. Een versnelling naar de impact ontbreekt | `sun_warden_animations.py:75-80`, `ashsworn_animations.py:30` |
| 6 | Voeten glijden; idle en walk wisselen af | De walk-cyclus is vast (2,4 s) en er is geen speed-handler. `isMoving` = (\|vx\|+\|vz\|)/2 ≥ 0,015 én `limbSwingAmount` ≠ 0, zonder hysterese. Het beweegdoel wordt alleen gezet als het meer dan 2 blokken weg ligt, dus de wachter stopt en start telkens | `sun_warden_animations.py:147-158`; `SunWardenMoveGoal.java:46-47`; [GL-jar] `GeoEntityRenderer.actuallyRender`, `GeoRenderer.getMotionAnimThreshold` = 0,015 |
| 7 | Het hoofd kijkt nooit naar de speler | Alle renderers gebruiken `turnsHead = false`. Er is ook geen eigen look-logica | `SealWardenRenderer.java:25`, `AshswornRenderer.java:28`, `UnboundWardenRenderer.java:29`, `VeilWardenRenderer.java:41`, `SunWardenRenderer.java:30` |
| 8 | Een aanval loopt achter als je net wegkeek | GeckoLib verwerkt controllers alleen tijdens het renderen. Een getriggerde animatie begint pas op frame 0 als het model weer in beeld komt | [GL-jar] `GeoEntityRenderer.actuallyRender` → `GeoModel.handleAnimations`; Mowzie-commentaar (§4.1) |
| 9 | Dashes en sprongen lopen achter op de animatie | `updateInterval` is 2 (Zonnewachter) of 3 (standaard). De client lerpt positie en rotatie bovendien over 3 stappen | `SunWardenContent.java:40`, `ModUnboundWarden.java:31`; [MC] `EntityType.Builder.updateInterval = 3`, `ClientPacketListener` (`lerpTo(…, 3)`), `ServerEntity.sendChanges` |

*(afleiding)* Punten 1–4 zijn reparaties aan de techniek en vragen geen nieuw ontwerp. Punten 5–7 bepalen het gevoel. Punten 8–9 zijn randgevallen.

---

## 2. Bevindingen: GeckoLib 4.9.3

### 2.1 Controllers, overgangen, volgorde
- **transitionLength.** Bij een nieuwe animatie bewaart de controller de huidige botwaarden. Daarna lerpt hij in `transitionLength`
  ticks naar de waarde van de eerste keyframe, en pas dan begint de tijdlijn bij 0 [GL-jar `AnimationController.process`]. De wiki
  zegt erover: "can act to smooth out movement, but may also cause your animation's timing to look off"
  (https://github.com/bernie-g/geckolib/wiki/The-Animation-Controller-(Geckolib4)). Bij 0 is er geen overgang en "snaps to the next
  position as soon as possible" (https://github.com/bernie-g/geckolib/wiki/Defining-Animations-in-Code-(Geckolib4)).
  `transitionLength(int)` is publiek en kan dus per animatie worden gezet [GL-jar].
- **Volgorde.** Controllers draaien in registratievolgorde: "animations that are handled by later-registered controllers override
  earlier-registered ones" (controller-wiki). Een andere wikipagina zegt het omgekeerde (`_raw/10-geckolib-wiki-fetch.md`); de
  bytecode beslist: hieronder. In de bytecode is elke botwaarde een `set` en geen optelling
  [GL-jar `AnimationProcessor.tickAnimation`]. Lagen werken dus alleen op **verschillende botten**.
- **Botten zonder controller** keren in `getBoneResetTime()` ticks terug naar hun rustpose. De default is **5** [GL-jar `GeoAnimatable`].
- **State handler** "is called every single render frame". Het is een plek om de huidige staat te bepalen, "not a place to tell
  animations to start/stop" (controller-wiki).
- **Triggerable animations.** Je registreert ze met `.triggerableAnim(naam, RawAnimation)`, en de server start ze met `triggerAnim`.
  Ze slaan de state handler over. Advies uit de wiki: "only trigger non-looping animations"
  (https://github.com/bernie-g/geckolib/wiki/Triggerable-Animations-(Geckolib4)). `stopTriggeredAnim` bestaat sinds 4.7
  (changelog: https://modrinth.com/mod/geckolib/changelog).
- **Einde van een getriggerde animatie** [GL-jar `handleAnimationState`/`setAnimation`]: is de animatie klaar, dan wordt
  `triggeredAnimation` null, `needsAnimationReload` true, en roept GeckoLib de state handler aan.
  - Zet de state handler idle of walk, dan begint een nieuwe overgang van `transitionLength`: er wordt **uitgeblend**.
  - Geeft de handler `PlayState.STOP` (zoals onze ACTION-controllers), dan stopt de controller. Het bot valt dan terug naar een lagere
    controller zonder blend, of naar de rustpose in 5 ticks.
- **Snelheid.** `adjustTick(tick)` = `speed × max(tick − tickOffset, 0)` [GL-jar]. De snelheid vermenigvuldigt dus de **totale** tijd
  sinds de start en wordt niet geïntegreerd. *(afleiding)* Een veranderende `setAnimationSpeedHandler` midden in een lus geeft
  daardoor een fasesprong. Dit is de valkuil bij snelheidsgekoppelde walk-animaties (§5.4a).
- **Alleen bij renderen.** De controllers worden aangeroepen vanuit `GeoEntityRenderer.actuallyRender` → `GeoModel.handleAnimations`
  [GL-jar]. Een entity die niet in beeld is, laat zijn animaties dus niet vorderen (§1 punt 8).

### 2.2 Keyframes, easing en snaps
- **Keyframe-vormen** [GL-jar `BakedAnimationsAdapter`]:
  - GeckoLib-object `{"vector":[x,y,z], "easing":"…", "easingArgs":[…]}`;
  - Bedrock `{"pre":[…], "post":[…], "lerp_mode":"…"}`, waarbij `lerp_mode` als `easing` wordt doorgegeven;
  - een kale array (lineair).
  
  `pre` landt op t − 0,001 s. Een key met `pre` ≠ `post` is dus een **directe sprong**, handig voor impact-schokken.
- **Easing-types** [GL-jar `EasingType`]: `linear`, `step`, `catmullrom` en de reeks `easeIn/Out/InOut` × `sine`, `quad`, `cubic`,
  `quart`, `quint`, `expo`, `circ`, `back`, `elastic`, `bounce`. De naam wordt naar kleine letters gezet, en een **onbekende naam
  wordt stil `linear`** (`getOrDefault(…, LINEAR)`). Er is **geen `bezier`**. Eigen types kun je toevoegen met
  `EasingType.register(naam, …)` [GL-jar], of volgens de wiki met `GeckoLibUtil.addCustomEasingType` bij de mod-constructie.
- **Waar een easing geldt.** Een `Keyframe` bevat lengte, startwaarde, eindwaarde en easing, waarbij de easing van de doel-key komt
  [GL-jar `Keyframe(double, MathValue, MathValue, EasingType, List)`]. *(afleiding)* De easing van key K vormt dus het stuk
  **naar** K toe. Voorbeeld: `easeInCubic` op de impact-key laat het wapen versnellen tot de klap.
- `setOverrideEasingType` zet één easing voor alle keys van een controller (controller-wiki). Voor ons is dat niet nuttig.

### 2.3 Keyframe-events (geluid, deeltjes, instructies)
- Handlers: `setSoundKeyframeHandler`, `setParticleKeyframeHandler` en `setCustomInstructionKeyframeHandler`. Het geluidsformaat is
  `namespace:id|volume|pitch` (https://github.com/bernie-g/geckolib/wiki/Keyframe-Triggers-(Geckolib4)).
  `AutoPlayingSoundKeyframeHandler` splitst op `|` en speelt het geluid met `level.playLocalSound` [GL-jar].
- *(afleiding, ook zo vastgesteld door de deelonderzoeker)* Events vuren binnen de controllerverwerking en die gebeurt alleen bij het
  renderen. In de praktijk zijn ze dus **client-only en cosmetisch**: een speler die het model niet ziet, hoort of ziet ze niet. Wat
  gameplay is, zoals schade of zichtbare telegraphs voor iedereen, hoort op de server.
- Een custom instruction is een vrije string: `event.getKeyframeData().getInstructions()` [GL-jar]. In de JSON staat die onder
  `"timeline": {"1.2": "…"}` [GL-jar `KeyFramesAdapter`: `timeline`, `sound_effects`, `particle_effects`].

### 2.4 Procedurele botten
- `GeoModel.setCustomAnimations(animatable, instanceId, state)` draait **na** de keyframe-controllers, elk frame. `state.getData(
  DataTickets.ENTITY_MODEL_DATA)` geeft `netHeadYaw()` en `headPitch()`, en `DataTickets.TICK` geeft de animatietick [GL-jar].
- `DefaultedEntityGeoModel(id, turnsHead=true)` doet `head.setRotX(headPitch·π/180)` en `head.setRotY(netHeadYaw·π/180)`. Dat is
  een **set**, dus alle keyframes op `head` worden overschreven [GL-jar; bron:
  https://raw.githubusercontent.com/bernie-g/geckolib/1.21.1/common/src/main/java/software/bernie/geckolib/model/DefaultedEntityGeoModel.java].
- `GeoBone` heeft getters en setters voor rot/pos/scale, `addRotationOffsetFromBone` en `setTrackingMatrices`, en daarnaast
  `getWorldPosition()` en `getModelPosition()` [GL-jar]. *(afleiding)* De wereldpositie van een bot (voor deeltjes op een zwaardpunt)
  vereist dat tracking voor dat bot aanstaat. Zet het dus alleen aan voor botten die het nodig hebben.
- *(afleiding)* Het `BakedGeoModel` en de `GeoModel` worden **gedeeld** door alle instanties. Ons `SunWardenRenderer.preRender`
  vermeldt dat al. Toestand per entity, zoals veersnelheden, mag dus niet in het model staan.

---

## 3. Bevindingen: vanilla 1.21.1, beweging en sync [MC]

- `BodyRotationControl.clientTick()` draait aan **beide kanten**: `LivingEntity.tick` → `Mob.tickHeadTurn` → `clientTick()`.
  - Bij beweging (positieverschil² > 2,5·10⁻⁷): `yBodyRot = getYRot()`, en het hoofd wordt binnen `getMaxHeadYRot()` gehouden.
  - Bij stilstand: wijkt het hoofd meer dan 15° af, dan wordt het lichaam alleen tot binnen 75° van het hoofd geduwd. Anders begint het
    lichaam na 10 ticks rust in 10 ticks naar het hoofd te draaien.
- `Mob.getMaxHeadYRot()` = 75, `getMaxHeadXRot()` = 40, `getHeadRotSpeed()` = 10. `createBodyControl()` is overschrijfbaar.
  *(afleiding)* Die methode wordt aangeroepen in de `Mob`-constructor, vóór de velden van de subklasse bestaan. Gebruik daar dus
  constanten en geen instantievelden.
- `MoveControl.tick` draait `yRot` met tot 90°/tick en roept `mob.setSpeed(speedModifier × MOVEMENT_SPEED)` aan.
  `Mob.setSpeed` zet ook `zza = speed`. *(afleiding)* `travel` vermenigvuldigt dat nog eens met de snelheid, dus de werkelijke
  loopsnelheid schaalt ongeveer kwadratisch met het attribuut. Meet daarom de loopsnelheid en reken die niet uit.
- **Sync** (`ServerEntity.sendChanges`):
  - De server stuurt elke `updateInterval` ticks een update, en daarnaast direct als `hasImpulse` of synced data dirty is.
  - Elke 400 ticks volgt een volledige positie.
  - `yRot` en `yHeadRot` gaan als byte: 256 stappen, ≈ 1,4°.
  - De client lerpt positie en `yRot` over **3** stappen (`lerpTo(…, 3)`) en het hoofd ook (`lerpHeadTo(…, 3)`).
  - `yBodyRot` komt alleen mee bij de spawn (`recreateFromPacket`).
- **Loopanimatie op de client:**
  - `LivingEntity.travel` roept op de client `calculateEntityAnimation` aan met de verplaatsing van de gelerpte positie.
  - `walkAnimation.update(min(4·afstand, 1), 0.4)` maakt van `limbSwingAmount` een gladde maat voor de snelheid (≈ 4 × blokken/tick).
    Die verzadigt bij 0,25 blok/tick.
  - De `deltaMovement` van een niet-lokale mob komt uit motion-pakketten en vervalt elke tick ×0,98. Daarop leunt GeckoLibs `isMoving`.
- `EntityType.Builder` heeft standaard `updateInterval = 3`.

---

## 4. Referentiemods: technieken met bron

Het deelonderzoek (web, 2026-12-09) heeft de bronbestanden gelezen. De URL's verwijzen naar die bestanden.

### 4.1 Mowzie's Mobs (`BobMowzie/MowziesMobs-Public`, branch `main` = MC 1.21.1, GeckoLib 4.8.3)
- **Abilities zijn server-autoritatief.** `AbilityHandler.sendAbilityMessage` activeert de ability en stuurt `MessageUseAbility` naar
  de spelers die de entity volgen. Voor onderbreken en springen naar een sectie zijn er aparte berichten.
  https://raw.githubusercontent.com/BobMowzie/MowziesMobs-Public/main/src/main/java/com/bobmowzie/mowziesmobs/server/ability/AbilityHandler.java
- Een ability is een **spoor van secties**: `STARTUP`, `ACTIVE`, `RECOVERY` en `MISC`, met de vormen Duration, Instant en Infinite.
  Bij `MeleeAttackAbility` valt de schade in `beginSection` van de ACTIVE-sectie. De animatie start alleen client-side.
  - https://raw.githubusercontent.com/BobMowzie/MowziesMobs-Public/main/src/main/java/com/bobmowzie/mowziesmobs/server/ability/AbilitySection.java
  - https://raw.githubusercontent.com/BobMowzie/MowziesMobs-Public/main/src/main/java/com/bobmowzie/mowziesmobs/server/ability/abilities/mob/MeleeAttackAbility.java
- `MowzieAnimationController.playAnimation` doet `forceAnimationReset` + `setAnimation`, zet de tick direct goed met `adjustTick` en
  gebruikt `transitionLength = 0`. Het commentaar zegt: "Normally, mobs won't start playing an animation until they are rendering on
  screen" (bevestigt §1 punt 8).
  https://raw.githubusercontent.com/BobMowzie/MowziesMobs-Public/main/src/main/java/com/bobmowzie/mowziesmobs/client/model/tools/geckolib/MowzieAnimationController.java
- **`MowzieGeoModel`** zet elk frame alle botten terug naar hun snapshot, zodat procedurele offsets altijd *additief* zijn. Geanimeerde
  hulpbotten dienen als scalaire kanalen (`getControllerValue` leest `posX`).
  https://raw.githubusercontent.com/BobMowzie/MowziesMobs-Public/main/src/main/java/com/bobmowzie/mowziesmobs/client/model/tools/geckolib/MowzieGeoModel.java
- **`GeckoDynamicChain`** (ketens, staarten, capes):
  - tijdbasis `tickCount + partialTick`, 10 substappen;
  - zwaartekracht 0,1, demping 0,02, aantrekking 0,1;
  - bij `deltaTime > 1` terug naar de rustpose (geen gespring na culling);
  - verbergt de originele botten, maakt kopieën en schrijft een volledige wereldmatrix.
  
  https://raw.githubusercontent.com/BobMowzie/MowziesMobs-Public/main/src/main/java/com/bobmowzie/mowziesmobs/client/model/tools/dynamics/GeckoDynamicChain.java
  
  De oudere `DynamicChain` is een hoekveer-demperketen waarvan de stijfheid afneemt met de diepte. De fysica rekent per tick en wordt
  per frame geëxtrapoleerd.
  https://raw.githubusercontent.com/BobMowzie/MowziesMobs-Public/main/src/main/java/com/bobmowzie/mowziesmobs/client/model/tools/dynamics/DynamicChain.java
- `ControlledAnimation` is een tick-timer met partial-tick-lerp en een `sin²`-curve ("very smooth").
  https://raw.githubusercontent.com/BobMowzie/MowziesMobs-Public/main/src/main/java/com/bobmowzie/mowziesmobs/client/model/tools/ControlledAnimation.java
- **Camera shake** is een server-entity met 4 synced velden (straal, sterkte, duur, uitsterven) en kwadratische afname in tijd en
  afstand. De client telt de shakes binnen 20 blokken op in `ViewportEvent.ComputeCameraAngles`, met een cosinus op pitch, yaw en
  roll en een config-schakelaar.
  - https://raw.githubusercontent.com/BobMowzie/MowziesMobs-Public/main/src/main/java/com/bobmowzie/mowziesmobs/server/entity/effects/EntityCameraShake.java
  - https://raw.githubusercontent.com/BobMowzie/MowziesMobs-Public/main/src/main/java/com/bobmowzie/mowziesmobs/client/ClientEventHandler.java
- Licentie: GitHub toont geen licentie ("NOASSERTION"). De bronnen-verifier las de repo-tekst als **All Rights Reserved**
  (`11-mowzie-cataclysm-bron.md`). We nemen dus alleen **technieken** over, geen code.
- **Aanvullend, uit `11-mowzie-cataclysm-bron.md`** (broncode geverifieerd door r11):
  - Zware slagen volgen het doel tot een commit-tick en zetten de rotatie daarna vast: **7 ticks vóór de impact** (Wroughtnaut
    verticaal: commit 21, impact 28; Monstrosity smash: commit 12, impact 19).
  - `SmartBodyHelper` laat het lichaam lopend naar de **gemiddelde bewegingsrichting van de laatste 10 posities** draaien (factor 0,6
    per tick).
  - De loopcyclus staat **in code** op `limbSwing`, met vier richtingsgewichten (vooruit, achteruit, links, rechts).
  - **Controller-bones**: van een dummy-bot keyt de animator `posX` als gewicht van een procedurele laag, bijvoorbeeld locomotie of
    staartfysica per clip.
  - Hurt onderbreekt een aanval alleen boven een schadedrempel.

### 4.2 L_Ender's Cataclysm (`lender544/new1.20.1`, MC 1.20.1)
- Modellen zijn vanilla `HierarchicalModel` met Blockbench-export naar `AnimationDefinition` (catmullrom en lineair). Ze gebruiken geen
  GeckoLib.
  https://raw.githubusercontent.com/lender544/new1.20.1/master/src/main/java/com/github/L_Ender/cataclysm/client/animation/Maledictus_Animation.java
- **Attack state.**
  - `ATTACK_STATE` is een synced int. `setAttackState` zet `attackTicks = 0` en stuurt een entity-event, waarna de client zijn eigen
    `attackTicks` op 0 zet.
  - Beide kanten tellen daarna zelf door.
  - In `onSyncedDataUpdated` start de client de juiste vanilla `AnimationState`.
  - https://raw.githubusercontent.com/lender544/new1.20.1/master/src/main/java/com/github/L_Ender/cataclysm/entity/InternalAnimationMonster/Internal_Animation_Monster.java
  - https://raw.githubusercontent.com/lender544/new1.20.1/master/src/main/java/com/github/L_Ender/cataclysm/entity/InternalAnimationMonster/IABossMonsters/Maledictus/Maledictus_Entity.java
- `InternalAttackGoal` volgt het doel tot `attackseetick` en **zet daarna de yaw vast**. De schade valt op een exacte
  `attackTicks == n` met een server-guard. Dashes gebruiken `setDeltaMovement` en `push`, geen teleport.
  https://raw.githubusercontent.com/lender544/new1.20.1/master/src/main/java/com/github/L_Ender/cataclysm/entity/InternalAnimationMonster/AI/InternalAttackGoal.java
- De screen shake is een entity met dezelfde opbouw als die van Mowzie.
  https://raw.githubusercontent.com/lender544/new1.20.1/master/src/main/java/com/github/L_Ender/cataclysm/entity/effect/ScreenShake_Entity.java
- Licentie: **CC BY-NC-ND 4.0**. De code inzien mag, porten niet. https://raw.githubusercontent.com/lender544/new1.20.1/master/README.md

### 4.3 Citadel / Alex's Mobs (`AlexModGuy/Citadel`, branch `1.21`)
- `AnimationHandler.sendAnimationMessage` (server) stuurt animatie-id en index naar **alle** spelers. De client zet de tick op 0, en
  daarna telt elke kant zelf.
  - https://raw.githubusercontent.com/AlexModGuy/Citadel/1.21/src/main/java/com/github/alexthe666/citadel/animation/AnimationHandler.java
  - https://raw.githubusercontent.com/AlexModGuy/Citadel/1.21/src/main/java/com/github/alexthe666/citadel/ClientProxy.java
- `ModelAnimator` blendt met `sin(t·π/2)`. `AdvancedEntityModel` heeft procedurele `chainSwing`, `chainWave`, `bob` en `faceTarget`,
  zonder fysica.
  https://raw.githubusercontent.com/AlexModGuy/Citadel/1.21/src/main/java/com/github/alexthe666/citadel/client/model/AdvancedEntityModel.java
- `LegSolver` meet per poot de grondhoogte, beweegt hooguit 0,25 per tick en interpoleert met partial ticks. Daarmee kunnen voeten
  zich aan trappen en hellingen aanpassen.
  https://raw.githubusercontent.com/AlexModGuy/Citadel/1.21/src/main/java/com/github/alexthe666/citadel/animation/LegSolver.java
- Een `ChainBuffer` of andere staartfysica is in Citadel 1.21 **niet gevonden**.
- Alex's Mobs `EntityGorilla` (`_raw/10-citadel-alexsmobs-fetch.md`): `ANIMATION_ATTACK = Animation.create(20)`. `doHurtTarget`
  start alleen de animatie; de schade volgt server-side in `tick()` bij `animationTick == 10`, met een kleine lunge via
  `setDeltaMovement`. Dat is dezelfde impact-tick-regel als hierboven.
  https://github.com/AlexModGuy/AlexsMobs/blob/1.20/src/main/java/com/github/alexthe666/alexsmobs/entity/EntityGorilla.java
- Twilight Forest: niet onderzocht (tijd).

### 4.4 Blockbench en de GeckoLib-plugin
- Workflow volgens de GeckoLib-wiki en de Blockbench-wiki (`_raw/10-blockbench-fetch.md`):
  - export via File → Export → GeckoLib Model;
  - "Only groups can be animated";
  - effect-keyframes (particle, sound, instruction) via "Animate Effects"; particle-keys hangen aan locators;
  - easing met de richtingen In, Out en InOut.
  
  https://github.com/bernie-g/geckolib/wiki/Making-Your-Models-(Blockbench),
  https://www.blockbench.net/wiki/guides/minecraft-particles-sounds
- Interpolatie per keyframe: `linear`, `catmullrom`, `bezier` of `step`. In de Bedrock-export komt `lerp_mode` alleen bij catmullrom;
  `step` wordt een `pre`/`post`-paar.
  https://raw.githubusercontent.com/JannisX11/blockbench/master/js/animations/keyframe.js
- Sinds v4.6.0: "Bezier keyframes are baked on export in all formats that support animations". In Bedrock gebeurt dat
  geoptimaliseerd, met minder keys. https://api.github.com/repos/JannisX11/blockbench/releases/tags/v4.6.0
- De graph editor en null objects bestaan sinds v3.8.0 (https://api.github.com/repos/JannisX11/blockbench/releases/tags/v3.8.0). IK
  werkt via een null object en een IK-target sinds v4.1.0 (https://api.github.com/repos/JannisX11/blockbench/releases/tags/v4.1.0),
  IK-poles sinds v5.2.0 (https://api.github.com/repos/JannisX11/blockbench/releases/tags/v5.2.0). *(afleiding uit de release notes)*
  IK wordt bij export in gewone bot-keys gebakken, en GeckoLib ziet alleen het resultaat.
- Wiki: keyframe-expressies "generally don't work in keyframes with smooth or bézier interpolation".
  https://blockbench.net/wiki/guides/animation-expressions/
- **De GeckoLib-plugin** (`JannisX11/blockbench-plugins`, `plugins/geckolib`) schrijft `easing`/`easingArgs` met dezelfde namen als
  GeckoLib, maar bij bezier schrijft hij `easing: "bezier"` met handles. **In 4.9.3 wordt dat stil lineair** (§2.2). Gebruik in de
  plugin dus de easing-types en geen bezier, of exporteer bezier-werk via het gewone Bedrock-formaat, dat bezier bakt.
  - https://raw.githubusercontent.com/JannisX11/blockbench-plugins/master/plugins/geckolib/src/ts/keyframe.ts
  - https://cdn.jsdelivr.net/gh/JannisX11/blockbench-plugins@master/plugins/geckolib/src/ts/easing.ts

---

## 5. Toepassing: een animatie-toolkit voor de vier wachters

### 5.1 Principes
1. **De server bepaalt wát en wannéér:** staat, facing (alleen via `yRot`), hit-tick, root motion en hitstop.
   **De client bepaalt hóé het eruitziet:** curves, blends, kijkrichting, veren, shake en stof. Er gaat geen gameplay via de client.
2. **Eén tijdbron per aanval:** server-hit-tick = `blendIn + keyframe-tick`. Een test controleert dat (§5.5).
3. **Nooit twee controllers op hetzelfde bot.** Lagen werken alleen bij gescheiden botten (§2.1).
4. **Groot is traag:** draaien met een begrensde hoeksnelheid en hoekversnelling, versnellen en afremmen bij het lopen, geen snaps.
   Snappen mag alleen als bewust stijlmiddel, met `pre`/`post`.
5. **Zwaar, niet speelgoedachtig** (art direction): geen `bounce`/`elastic`, en `back` alleen subtiel bij herstel.

### 5.2 Conventies

**Controllers (voorstel):**

| Controller | Doet | Botten | transition |
|---|---|---|---|
| `main` | state handler voor statue/idle/walk/stunned; getriggerd: wake, roar, death en **alle aanvallen** | hele lichaam | per animatie via blendtabel (`transitionLength(int)` vóór `setAndContinue`) |
| `upper` (optioneel) | aanvallen tijdens het lopen | alleen torso en hoger, **geen** `body`/benen | 3 |
| `ambient` | zonneschijf, zandwervels, scherven, runen | **alleen fx-botten**, nooit lichaamsdelen | 0 |
| procedureel | kijkrichting, ademen, overhellen, veren | eigen hulpbotten (zie hieronder) + additief | n.v.t. |

Omdat aanvallen in `main` zitten, blendt GeckoLib na de aanval zelf terug naar idle of walk (§2.1). Dat lost §1 punt 4 op zonder extra
code. Een aanval die tijdens het lopen moet kunnen, gaat naar `upper`.

De blend bij de **start** van een aanval kan op twee manieren:
- **(a)** `blendIn` = 0, zoals Mowzie (§4.1). De clip zelf begint dan in de rustpose met een korte ease. Simpelst, en hit-tick =
  keyframe-tick.
- **(b)** een vaste `blendIn` (2–3 ticks) die in de server-hit-tick wordt meegerekend (§5.3a).

Beide lossen §1 punt 3 op. (a) heeft de voorkeur als de clips vanuit de rustpose beginnen.

**Namen in de andere docs.** `AttackTimeline` hieronder is hetzelfde idee als `WardenAttackSpec`/`WardenAttackRunner` in
`m0-basis.md` §4.1, en de shake uit `WardenFx` is daar `WardenShake` (§3.5). Het bouwplan kiest één naam; dit stuk levert alleen de
techniek.

**Botten:**
- `look_neck` en `look_head`: lege tussenbotten boven `head`, zonder keyframes. Alleen de code draait ze. Zo botst de kijkrichting nooit
  met de keyframes op `head`.
- `cloth_<naam>_<n>` en `chain_<naam>_<n>`: veerbotten. Keyframes geven hooguit de rustoffset.
- `fx_<naam>` (locator of leeg bot): het punt voor stof of vonken, bijvoorbeeld `fx_glaive_tip` en `fx_foot_l`.

**Fasen van een aanval** (*eigen voorstel*; de namen volgen Mowzie: STARTUP/ACTIVE/RECOVERY):

| Klasse | Aanloop (telegraph) | Klap | Impact-hold | Herstel (strafkans) |
|---|---|---|---|---|
| lichte slag | 14–18 ticks | 3–4 | 3–4 | 12–16 |
| zware slag/slam | 24–32 | 4–5 | 6–8 (+ hitstop 2–3) | 20–30 |
| werpen/projectiel | 16–20 | 2 | 2–4 | 10–14 |
| roar/fasewissel | 10 aanloop, 30–40 vol | – | – | 10 |

Stop het bijsturen van de facing (commit) **~7 ticks vóór de klap** bij zware slagen (de waarde bij Mowzie en Cataclysm, §4.1) en
≥ 5 bij lichte. *(afleiding)* De speler ontwijkt op zijn eigen client, maar de
server ziet die beweging pas een halve RTT later. Een lange telegraph en een vroege commit compenseren dat. Nu is de commit 5 ticks:
`SunWardenAttackGoal.java:62`.

**Easing per fase** (*eigen voorstel*): toegepast op de key waar het stuk eindigt (§2.2).

| Stuk | Easing | Waarom |
|---|---|---|
| rust → aanloop-pose | `easeInOutSine` | rustig opbouwen, goed leesbaar |
| aanloop → spanningspunt | `easeOutQuad` + bewegende hold (1–2° drift, `linear`) | gewicht; niets staat helemaal stil |
| spanning → impact | `easeInCubic` of `easeInExpo` | versnellen tot de klap; de kern van "zwaar" |
| impact | `pre`/`post` met een kleine schok (1–3°) | de klap voelt hard |
| impact → herstel | `easeOutCubic` | uitrollen |
| herstel → rust | `easeInOutSine` (eventueel `easeOutBack` met args ≤ 0,6) | landen; `back` alleen licht |
| loops (idle, walk, ambient) | `catmullrom` | hier hoort het vloeiende juist |

### 5.3 Server-helpers (common, bijv. `entity/warden/motion/`)

**a) `AttackTimeline`: één bron van waarheid per aanval.**
```java
/** One attack in server ticks; key* come from the animation (seconds × 20), blendIn is main's transition for it. */
public record AttackTimeline(String animation, int blendIn, int keyLength, int keyCommit, int keyHit,
                             RootMotion root, int hitstop) {
    public int length()     { return blendIn + keyLength; }
    public int commitTick() { return blendIn + keyCommit; }  // stop tracking the target from here
    public int hitTick()    { return blendIn + keyHit; }     // damage; equals the visual impact
}
/** Forward displacement over [fromKey, toKey), eased; applied with move(), so collisions still hold. */
public record RootMotion(int fromKey, int toKey, double blocks, DoubleUnaryOperator ease) {
    public static final RootMotion NONE = new RootMotion(0, 0, 0, t -> t);
    public double stepAt(int keyTick) {          // blocks to move this tick
        if (keyTick < fromKey || keyTick >= toKey) return 0;
        double span = toKey - fromKey;
        return blocks * (ease.applyAsDouble((keyTick + 1 - fromKey) / span) - ease.applyAsDouble((keyTick - fromKey) / span));
    }
}
```

**b) `WardenAttackDriver`: tickt de timeline op de server.**
```java
void tick(ServerLevel level) {
    if (hitstopLeft > 0) { hitstopLeft--; return; }          // the timeline freezes; the client reads DATA_HITSTOP
    int t = ++ticks;
    if (t < tl.commitTick() && target != null) warden.turnIntent(target.position(), trackTurnPerTick);  // yRot only
    double step = tl.root().stepAt(t - tl.blendIn());
    if (step != 0) { warden.move(MoverType.SELF, Vec3.directionFromRotation(0, warden.yBodyRot).scale(step)); warden.hasImpulse = true; }
    if (t == tl.hitTick() && strikes.land(level, tl) && tl.hitstop() > 0) { hitstopLeft = tl.hitstop(); warden.setHitstop(tl.hitstop()); }
}
```
Bij de start van een aanval gaan er twee dingen naar de client:
- `triggerAnim("main", tl.animation())`;
- `level.broadcastEntityEvent(warden, EVENT_ATTACK_START)` (patroon van Cataclysm). De client zet daarop zijn eigen `attackTicks` op 0
  en telt in `tick()` mee. Dat is de referentie voor §5.4a.

`hasImpulse` dwingt in dezelfde tick een update af (§3). Voor dashes kun je ook `updateInterval(1)` op het wachter-type zetten (open
vraag 7).

**c) `WardenBodyControl`: het lichaam volgt de gesyncte `yRot` met een begrensde, vloeiende draai.**
```java
/** Runs on both sides (vanilla calls it from Mob.tickHeadTurn), so client and server get the same body yaw from the synced yRot. */
public final class WardenBodyControl extends BodyRotationControl {
    private final Mob mob; private final float maxTurn, turnAccel;   // °/tick, °/tick², e.g. 4 and 0.8
    private float turnSpeed;
    public WardenBodyControl(Mob mob, float maxTurn, float turnAccel) { super(mob); this.mob = mob; this.maxTurn = maxTurn; this.turnAccel = turnAccel; }
    @Override public void clientTick() {
        float delta = Mth.wrapDegrees(mob.getYRot() - mob.yBodyRot);
        // Brake before the goal (v² = 2·a·s), so it neither overshoots nor stops dead.
        float wanted = Math.copySign(Math.min(maxTurn, (float) Math.sqrt(2 * turnAccel * Math.abs(delta))), delta);
        turnSpeed = Mth.approach(turnSpeed, wanted, turnAccel);
        mob.yBodyRot = Mth.wrapDegrees(mob.yBodyRot + turnSpeed);
        mob.yHeadRot = Mth.rotateIfNecessary(mob.yHeadRot, mob.yBodyRot, mob.getMaxHeadYRot());
    }
}
// In the warden: @Override protected BodyRotationControl createBodyControl() { return new WardenBodyControl(this, TURN, TURN_ACCEL); }
```
Gevolgen:
- Goals zetten alleen nog `yRot` (de bedoelde richting) en `yHeadRot`, en nooit meer `yBodyRot`.
- Slagrichtingen blijven `yBodyRot` gebruiken. Die is nu aan beide kanten gelijk, op latency, 3 lerp-ticks en 1,4° kwantisering na.
- *(afleiding)* `turnSpeed` (°/tick) is ook bruikbaar voor de client-pose: overhellen in de bocht en een draai-schuifelpas (§5.4b).

**d) `WardenMoveControl`: eerst draaien, dan lopen, met op- en afbouw van snelheid.**
```java
@Override public void tick() {
    if (operation != Operation.MOVE_TO) { speedNow = Mth.approach(speedNow, 0, accel * 2); mob.setSpeed(speedNow); return; }
    double dx = wantedX - mob.getX(), dz = wantedZ - mob.getZ(), dist = Math.sqrt(dx * dx + dz * dz);
    if (dist < 0.75) { operation = Operation.WAIT; return; }
    float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
    mob.setYRot(rotlerp(mob.getYRot(), yaw, maxTurn));                       // intent; the body follows via WardenBodyControl
    double align = Math.max(0, Math.cos(Math.toRadians(Mth.wrapDegrees(yaw - mob.yBodyRot))));  // no walking sideways
    double arrive = Math.min(1, dist / slowRadius);                          // slow down in the last blocks
    speedNow = Mth.approach(speedNow, (float) (speedModifier * mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * align * arrive), accel);
    mob.setSpeed(speedNow);
}
```
Dit is direct sturen zonder pathfinding. *(afleiding)* Dat past bij de open arena's: `SunWardenMoveGoal` doet het al. Vanilla's
`WalkNodeEvaluator` met een hitbox van 3×11 loopt vast onder bogen en galerijen. Pathfinding is pas nodig als een wachter door gangen
van de dungeon moet; dat is open vraag 9.

### 5.4 Client-helpers (`client/entity/warden/motion/`)

**a) `PhaseController`: geïntegreerde snelheid, en optioneel zoeken naar de server-tick.** *(experimenteel; gebruikt de protected
internals uit §2.1)*
```java
public class PhaseController<T extends GeoAnimatable> extends AnimationController<T> {
    private double phase, last = Double.NaN;
    @Override protected double adjustTick(double tick) {
        if (shouldResetTick) {
            if (getAnimationState() != State.STOPPED) tickOffset = tick;
            shouldResetTick = false; last = tick; phase = seekOnStart();    // 0, or ticks the server is already ahead
            return phase;
        }
        double dt = Double.isNaN(last) ? 0 : Math.max(0, tick - last);    // same tick several times per frame → dt 0
        last = tick;
        phase += dt * animationSpeedModifier.apply(animatable);           // integrated: no phase jump when speed changes
        return phase;
    }
}
```
Wat dit oplost:
- Geen fasesprong bij een veranderende walk-snelheid (§2.1).
- Met `seekOnStart()` = client-`attackTicks` (+ partial − blendIn, ≥ 0) loopt een aanval die buiten beeld begon meteen in de pas met de
  server, zoals Mowzie's `adjustTick` dat doet (§4.1).

`AnimationController` is een common GeckoLib-class, dus deze klasse mag desnoods buiten `client/`. Hij verwijst naar niets client-only
(`ClientIsolationTest` weert alleen `geckolib.renderer`, `.model` en `.cache.object`). Na elke GeckoLib-update moet dit opnieuw getest
worden.

**b) `LocomotionGait`: lopen met hysterese en een snelheid die bij de pas past.**
- Houd in `tick()` aan de **client**kant (`level().isClientSide`, plain velden, geen client-class) bij of de wachter loopt.
  - Bron: `walkAnimation.speed()`, op de client al glad en ≈ 4 × blokken/tick (§3).
  - Start bij > 0,02 blok/tick, stop pas na 4 ticks onder 0,008. Vervang `animation.isMoving()` door die vlag.
- Animatiesnelheid van walk = `clamp(grondsnelheid / pasSnelheid, 0,6, 1,5)`.
  - `pasSnelheid` (blokken/tick die de walk-cyclus "afloopt") laat de Python-generator uitrekenen uit beenlengte en zwaai, en als
    constante wegschrijven.
  - Geef de speed-handler **alleen** voor walk een andere waarde dan 1. Anders schuiven ook de aanvalstijden.
- Draaien op de plaats: als `|turnSpeed|` > 1°/tick en de wachter niet loopt, speel dan walk (of `turn_l`/`turn_r`) af met snelheid
  `|turnSpeed| × voetstraal / pasSnelheid`. Zo schuifelen de voeten mee en glijden ze niet.

**c) `WardenPoser`: de procedurele laag in een eigen `GeoModel`.**
```java
public class WardenGeoModel<T extends SealWarden> extends DefaultedEntityGeoModel<T> {
    public WardenGeoModel(ResourceLocation id) { super(id, false); }   // false: we turn the head ourselves, additively
    @Override public void setCustomAnimations(T warden, long id, AnimationState<T> state) {
        super.setCustomAnimations(warden, id, state);
        PoseState s = PoseState.of(warden);                            // per entity, not in the shared model
        float dt = s.advance(state.getData(DataTickets.TICK));         // ticks since the last frame (0 when paused)
        EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
        s.lookYaw.update(Mth.clamp(data.netHeadYaw(), -60, 60) * Mth.DEG_TO_RAD, dt, 0.35F);
        s.lookPitch.update(Mth.clamp(data.headPitch(), -25, 25) * Mth.DEG_TO_RAD, dt, 0.35F);
        bone("look_neck").ifPresent(b -> { b.setRotY(s.lookYaw.value * 0.4F); b.setRotX(s.lookPitch.value * 0.4F); });
        bone("look_head").ifPresent(b -> { b.setRotY(s.lookYaw.value * 0.6F); b.setRotX(s.lookPitch.value * 0.6F); });
        bone("torso").ifPresent(b -> b.setScaleY(b.getScaleY() * (1 + 0.012F * Mth.sin(s.time * 0.08F))));  // breathing
        bone("body").ifPresent(b -> b.setRotZ(b.getRotZ() - s.turn.value * 0.6F * Mth.DEG_TO_RAD));          // lean into the turn
        s.cloth.drive(this, warden, dt);                               // springs; see d)
    }
}
```
- Botten die **alleen** procedureel zijn (`look_*`, veerbotten zonder keys) krijgen een absolute waarde.
- Geanimeerde botten krijgen een waarde **bovenop** de animatie (`get…() + x` of `× x`).
- Mowzie zet voor de zekerheid alle botten elk frame terug (§4.1). *(afleiding)* Tel je op bij een bot dat geen controller aanraakt, dan
  moet dat terugzetten er ook komen; anders kan de waarde frame na frame oplopen. Test dat met één bot.
- `PoseState` hoort per entity: een `Int2ObjectMap` op entity-id die wordt opgeruimd bij remove, of een `Object`-veld op de entity dat
  alleen de client vult.

**d) Veren en ketens.**
```java
/** Critically damped spring, implicit Euler: stable at low frame rates. Time in ticks; omega ≈ 0.2 (slow cloth) … 0.6 (stiff). */
final class Spring {
    float value, velocity;
    void update(float target, float dt, float omega) {
        float f = 1 + 2 * dt * omega, hoo = dt * omega * omega, hhoo = dt * hoo, det = 1 / (f + hhoo);
        float next = (f * value + dt * velocity + hhoo * target) * det;
        velocity = (velocity + hoo * (target - value)) * det;
        value = next;
    }
}
```
- **Mantel, lendendoek, banieren:** per strook een veer per bot.
  - Doel = rust + `k₁ × voorwaartse snelheid` (luchtweerstand, de stof waait naar achter) − `k₂ × turnSpeed` (de stof slingert uit de
    bocht).
  - Elk dieper bot krijgt een lagere `omega`, wat vanzelf follow-through geeft.
  - Dit vervangt de vaste sinuslussen in `ambient` (`sun_warden_animations.py:121-136`) door stof die op beweging reageert.
- **Echte hangende ketens** (De Ontbonden Wachter, de lantaarn van De Sluierwachter): een verlet-keten in wereldruimte zoals Mowzie's
  `GeckoDynamicChain`. Neem van Mowzie over: substappen, terug naar rust bij een grote `dt`, en de originele botten vervangen.
  Ongeveer 150–250 regels; begin met één keten.

**e) `WardenFx`: shake, stof en flits op het juiste frame.**
- Cosmetische momenten (voetstap, impactstof, vonk, kleine shake) gaan als custom instruction in de animatie:
  `"timeline": {"1.2": "shake 0.6 18; dust fx_glaive_tip 12"}`.
  - De client voert ze precies op het zichtbare frame uit, zonder pakket.
  - De handler zet je in `registerControllers` (common code). Hij mag daarom geen client-class noemen. Gebruik een common interface
    `WardenFxSink`, die de client bij `FMLClientSetupEvent` invult; de default doet niets. Dat houdt `ClientIsolationTest` groen.
- Gameplay-relevante effecten (waar de klap landt, telegraph-cirkels) blijven server-side met `sendParticles`, zoals nu
  (`SunAttacks.showArc`).
- Camera shake:
  - Hergebruik `client/weather/CameraShake` (nu package-private). Verplaats hem naar een gedeelde `client/fx`-package en geef hem een
    afstandsafname: kwadratisch, binnen ~20 blokken, zoals Mowzie.
  - Respecteer "Screen Effects" net als `Ring3Ambience`.
- Hitstop: de server bevriest de timeline (§5.3b) en zet `DATA_HITSTOP`. De speed-handler van `main` geeft zolang ~0,05. Server en
  client blijven zo samen op dezelfde tick.

### 5.5 De Python-generator: easing per key (`tools/textures/warden_anim_lib.py`)
Het project schrijft animaties in Python (`*_animations.py`). Dat blijft het snelst voor Claude, maar de bouwstenen moeten die van een
animator worden:
```python
def key(t, v, ease="linear"):            # GeckoLib form: the easing applies to the stretch *towards* this key
    return t, {"vector": rnd(v), "easing": ease}

def snap(t, before, after):              # instant jolt on impact (pre lands on t - 0.001)
    return t, {"pre": rnd(before), "post": rnd(after)}

def moving_hold(t0, t1, v, drift=(1.0, 0, 0)):   # a hold that never stands quite still
    return [key(t0, v, "easeOutQuad"), key(t1, add(v, drift), "linear")]

def overlap(frames, delay, damp=0.7):    # follow-through: a child bone repeats the parent's motion later and weaker
    return [(t + delay, scale(v, damp)) for t, v in frames]

def event(t, instruction):               # "timeline" key: hit marker and fx in one source
    return {str(round(t, 3)): instruction}
```
- Elke aanval krijgt in `"timeline"` een marker `"hit"` en `"commit"`. Een unit-test leest de `*.animation.json` en controleert per
  aanval:
  - `Timings.HIT == round(t_hit × 20) + BLEND_IN`;
  - dat geen twee controllers hetzelfde bot keyen. De controllerindeling komt uit een kleine tabel in dezelfde test.
  
  Daarmee kan §1 punt 3 niet terugkomen.
- `catmullrom` blijft voor loops. Voor aanvallen gebruikt `keys()` voortaan de easing-tabel uit §5.2.
- De generator schrijft `WALK_STRIDE` (blokken per tick) uit de beengeometrie die hij al kent (`sun_warden_model.py`).
- Preview: de bestaande preview-tools (bijv. `unbound_warden_preview.py`) kunnen per easing een curveplot maken. Optioneel kun je de
  JSON in Blockbench openen ter controle; dan is Python de enige bron en wordt Blockbench niet teruggeëxporteerd.

### 5.6 Per wachter

| Wachter | Secundaire beweging | Aanvalsaccent | Let op |
|---|---|---|---|
| **De Sluierwachter** (~9,5 b, zwaard + lantaarn) | lantaarn als pendel (2-schakelveer aan `fx_hand_l`); sluiermantel als 4–6 veerstroken; mist-deeltjes uit de mantelrand bij snelle draaien | snellere ridder: kortere aanloop (14–18), dash-steek met root motion | sneller `maxTurn` (6–8°/tick) dan de kolossen; fase 2 "wordt de mist": veren slap (`omega` omlaag) en schaal/alpha |
| **De Zonnewachter** (~11 b, 4 armen, glaive, zonneschijf) | onderarmen volgen de bovenarmen met 2–3 ticks vertraging (`overlap`); lendendoek (`loin_*`) en `mantle_*` als veren i.p.v. sinuslus | glaive-sweep: lange torsiedraai als aanloop, `easeInExpo`-klap, `snap` + shake 0,5 | zwaarste stap: shake en stof per voetstap op walk-keys; `maxTurn` 3–4°/tick; ambient-controller alleen fx-botten (schijf, wervels, scherven) |
| **De Asgezworene** (~11 b, brons, lavazwaard, kruik) | cape (nu eigen `CLOAK`-controller, 10 ticks) → veren; kruik aan riem als pendel | slam met hitstop 3 + asstoot (server) + shake (client); zwaard laat gloeispoor (client-deeltjes langs `fx_blade_*`) | `CLOAK` keyt nu mogelijk botten die ook `BODY` keyt: controleren met de test uit §5.5 |
| **De Ontbonden Wachter** (~11 b, kettingen, void, platen) | **ketens als showcase**: verlet-keten per hangende ketting; losse harnasdelen drijven met kleine ruis-veren | fase 2 lage zwaartekracht → ketting-gravity omlaag, alles trager uitdempen | platen (`UnboundPlate`) zijn eigen entities met `updateInterval(2)`; de wachter zelf staat op de default 3 → voor dashes naar 1 (vraag 7) |

### 5.7 Volgorde van invoeren (*voorstel*, met de grootste winst eerst)
1. `WardenBodyControl` + `WardenMoveControl` + goals die alleen nog `yRot` zetten. Klein en voor alle vier tegelijk.
2. Hit-tick = blendIn + key, via `AttackTimeline`, en de aanvallen naar `main`. Weg zijn de vroege schade en de sprong na de aanval.
3. `warden_anim_lib.py` met easing, snaps en bewegende holds; de vier aanvalssets opnieuw genereren; de JSON-test.
4. `LocomotionGait` (hysterese, staplengte, draaipas).
5. `WardenPoser`: eerst kijkrichting en ademen, dan veren.
6. `WardenFx`: shake, stof, hitstop.
7. `PhaseController` (integratie en zoeken naar de server-tick), na een proef.
8. Verlet-ketens voor De Ontbonden Wachter.

Begin met één proefwachter. *(advies)* De Zonnewachter toont de meeste gebreken uit §1 en heeft de meeste botten (54).

---

## 6. Risico's en haalbaarheid in 1.21.1

- **GeckoLib-internals.** `adjustTick`, `tickOffset`, `shouldResetTick` en `animationSpeedModifier` zijn protected velden en methoden
  uit 4.9.3 [GL-jar]. Ze kunnen in een minor-update veranderen. Mowzie leunt op dezelfde internals en draait op 4.8.3 (§4.1).
  - Maatregel: versie pinnen (staat in `gradle.properties`), `PhaseController` klein houden en er een smoke-test op zetten.
  - *(niet in deze sessie geverifieerd)* GeckoLib 5 voor nieuwere MC-versies verandert de renderer-API. Houd helpers dun rond GeckoLib.
- **Prestaties.** De wachters hebben ±38–54 botten en ±134–255 cubes (geteld in de `geo.json`'s). Eén boss in beeld is ruim binnen
  budget. Aandachtspunten:
  - Geen allocaties per frame in `setCustomAnimations`: hergebruik `PoseState` en vectoren.
  - Matrix-tracking alleen voor `fx_*`-botten.
  - Ketens: maximaal ~10 substappen, en bij een grote `dt` terug naar rust zoals Mowzie.
  - Veren per frame zijn verwaarloosbaar.
- **Multiplayer.**
  - Hitstop bevriest de boss voor iedereen, dus houd die kort (2–3 ticks) en alleen voor zware klappen.
  - Camera shake is per client en hangt af van de afstand.
  - Latency verkleint het ontwijkvenster met ~RTT. Daarom een lange aanloop en een vroege commit (§5.2).
  - Alles wat telt voor gameplay (staat, richting, schade, root motion) blijft op de server.
- **Dedicated server.** Renderer, `GeoModel`-subklassen, `Spring`/`PoseState`/`WardenFx`/`CameraShake` staan in `client/`. Common code
  noemt alleen `WardenFxSink` en `AnimationController`. `runServer` is verplicht bij elke stap uit §5.7.
- **Determinisme.** Animatie raakt worldgen niet. Client-ruis in veren is cosmetisch en mag zonder seed.
- **Licenties.** Cataclysm is NC-ND (niet porten); Mowzie heeft geen licentie vermeld. **We schrijven alles zelf** en nemen alleen
  technieken over.
- **Bezier.** De GeckoLib-plugin exporteert `"bezier"`, en dat wordt in 4.9.3 lineair (§2.2, §4.4). Zolang de generator in Python
  schrijft geen probleem, wel als we ooit in Blockbench gaan animeren.
- **Testbaarheid.** Timing en controllerindeling zijn met een unit-test op de JSON af te dekken (§5.5). Facing en root motion kunnen met
  een GameTest (draait de wachter maximaal X°/tick?). Het gevoel zelf blijft een speeltest.

---

## 7. Open vragen voor de sparring

1. **Bron van animaties.** Blijft Python (Claude schrijft, met een animator-bibliotheek, §5.5) de enige bron? Of animeren we
   heldenaanvallen in Blockbench (graph editor, IK; via de Blockbench-MCP of met de hand) en houdt Python alleen de lussen?
2. **Planten of lopen tijdens aanvallen.** Staan de wachters stil bij elke aanval (zwaarder, beter leesbaar, eenvoudiger: alleen
   `main`)? Of mogen sommige aanvallen tijdens het lopen (extra `upper`-controller)?
3. **Hitstop.** Ja of nee, en hoe lang? In multiplayer ziet iedereen de bevriezing.
4. **Camera shake.** Hoe sterk mag die zijn, en ook bij voetstappen of alleen bij zware klappen? Altijd via "Screen Effects" uit te zetten?
5. **Draaisnelheid per wachter.** Kolossen 3–4°/tick (± 70°/s) tegenover De Sluierwachter 6–8°/tick? Dat bepaalt hoe makkelijk je
   achter een wachter komt.
6. **Minimale aanloop.** Is 14 ticks voor een lichte slag de ondergrens? Dat telt mee voor de moeilijkheid en de latency-marge.
7. **`updateInterval(1)`** voor de wachters: vloeiender bij dashes, iets meer bandbreedte (één entity). Of alleen `hasImpulse` tijdens
   een dash?
8. **Proefwachter.** Eerst De Zonnewachter helemaal ombouwen en laten zien, en dan uitrollen?
9. **Dungeon-koppeling.** Moeten wachters de arena ooit verlaten, bijvoorbeeld om je door de dungeon te achtervolgen? Dan is
   pathfinding voor grote hitboxes nodig. Blijven ze in de arena, dan volstaat direct sturen (§5.3d).
