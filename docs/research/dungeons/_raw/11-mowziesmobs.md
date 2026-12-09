# Bron-uittreksel: Mowzie's Mobs (broncode, 1.21.1 NeoForge)

- **Opgehaald:** 2026-12-09, sparse clone van https://github.com/BobMowzie/MowziesMobs-Public (branch `main`, laatste commit
  2026-04-23 "1.8.2 update"). `BobMowzie/MowziesMobs` zelf geeft 404; de publieke kopie is de bron.
- **Versie:** `gradle.properties`: Minecraft 1.21.1, NeoForge 21.1.162, **GeckoLib 4.8.3**, mod 1.8.2.
- **Licentie (belangrijk):** `License.txt`: "All Rights Reserved unless otherwise explicitly stated", geldt ook voor "ideas, names,
  code". Alleen de LLibrary-packages zijn uitgezonderd. **Dus: techniek leren, geen code overnemen.**
- Alles hieronder is gelezen in de code; paden relatief aan `src/main/java/com/bobmowzie/mowziesmobs/`.
  Basis-URL: https://github.com/BobMowzie/MowziesMobs-Public/blob/main/src/main/java/com/bobmowzie/mowziesmobs/

## 1. Twee animatiesystemen naast elkaar
1. **Oud (LLibrary, server-tick-gedreven):** Ferrous Wroughtnaut en Frostmaw. `Animation.create(<ticks>)` met vaste lengte;
   `AnimationHandler.sendAnimationMessage` zet de animatie op de server en stuurt een packet naar alle trackende spelers; daarna tellen
   **beide kanten** `animationTick` elke tick op. Aanval-logica in goals (`AnimationAI`-subklassen) die op `getAnimationTick() == N`
   reageren. (`com/ilexiconn/llibrary/server/animation/AnimationHandler.java`)
2. **Nieuw (GeckoLib + eigen "Ability"-systeem):** Elokosa, Umvuthana/Umvuthi, Sculptor, Bluff, speler-abilities.
   - `server/ability/AbilitySection.java`: secties `STARTUP`, `ACTIVE`, `RECOVERY`, `MISC`; elk een `Duration(ticks)`, `Instant` of `Infinite`.
   - `server/ability/Ability.java`: houdt `ticksInUse`, `ticksInSection`, sectie-index en cooldown bij; `beginSection`/`endSection`-hooks.
     Server beslist (`canUse`), stuurt `MessageUseAbility` naar trackende spelers; beide kanten tikken dezelfde sectietrack.
     De client roept `playAnimation(RawAnimation)` aan op de GeckoLib-controller.
   - `server/ability/abilities/mob/MeleeAttackAbility.java`: track = STARTUP(n) → ACTIVE(instant: schade als
     `targetDistance <= range`) → RECOVERY(m). Tijdens gebruik: navigatie stop, `lookAt(target, 30F, 30F)`.
   - Voorbeeld combo (`entity/elokosa/EntityElokosa.java`, `ElokosaAttackComboAbility`): STARTUP 12 → ACTIVE → STARTUP 10 → ACTIVE →
     RECOVERY 17, met **één** animatieclip `attack_combo` (`thenPlayAndHold`). Lunge-beweging via `setDeltaMovement` op vaste ticks
     (2-6, 7-11, 17-21, 27-32): "root motion" in code, niet uit de animatie. Combo kan alleen door de scythe-aanval geannuleerd worden.
   - Hurt-animatie onderbreekt een ability alleen als `damageInterrupts()` en schade ≥ drempel (`MowzieGeckoEntity.hurt`).

## 2. Aanval-timing Ferrous Wroughtnaut (server-ticks, feit)
Bron: `server/ai/animation/AnimationFWNAttackAI.java`, `AnimationFWNVerticalAttackAI.java`, `server/ai/WroughtnautAttackAI.java`,
`server/entity/wroughtnaut/EntityWroughtnaut.java`.
- Hitbox: `sized(2.5f, 3.5f)` (één vanilla-AABB; **geen multipart**). Frostmaw: `sized(4f, 4f)`. Geen `PartEntity` in de bosses
  (enige treffer: een effect-entity `EntityAxeAttack`).
- Horizontale zwaai (`ATTACK_ANIMATION`, 50 ticks): tick 6 kraak-geluid, 25 whoosh, **27 schade**. Volgt het doel alleen tot tick 23
  (`lookAt` max 30°/tick), daarna rotatie vast (`setYRot(yRotO)`) = commitment. Beweging tijdens de aanval op 0.
- Treffertest: alle levende wezens in een doos rond de boss, dan **boog + afstand**: horizontale afstand minus halve breedte van het
  doel ≤ `range` (5) en hoek binnen `arc` (100°) t.o.v. `yBodyRot`. Schild van de speler krijgt 400 duurzaamheidsschade.
- Combo-escalatie: op tick 37 vervolg `ATTACK_TWICE` als doel nog in bereik (+2,5) of dichterbij komt, **HP ≤ 90%** en 60% kans;
  daarna `ATTACK_THRICE` bij **HP ≤ 60%**. Lagere HP = langere strings.
- Keuze (`WroughtnautAttackAI`): aanval als doel < 3,5 blok en vóór hem (`dot > 0`); verticale slag na `3 + 2*(1-HP%)` aanvallen
  of 18% kans; stomp als doel < 6 blok en > 200 ticks sinds de vorige stomp. Herpad elke 4-10 ticks (+ meer op afstand).
- Kwetsbaar-venster: verticale slag (105 ticks), bijl landt op tick 28 met camerashake; **ticks 27-84 `vulnerable = true`** en
  rotatie bevroren. In `hurt()`: alleen schade als `vulnerable` én de treffer **niet uit de voorste 220°-boog** komt (dus van achteren);
  anders "undamaged"-geluid en geen schade.
- Frostmaw-veeg (`AnimationAreaAttackAI`): animatie 28 ticks, `range 6.5`, `height 6`, `arc 135`, schade op **frame 9**; draait naar
  het doel tot de schadeframe.

## 3. Vloeiendheid: wat ze doen
- **Controllers en blend** (`server/entity/MowzieGeckoEntity.java`, `client/model/tools/geckolib/MowzieAnimationController.java`):
  hoofdcontroller met transitie 5; tijdens een ability `transitionLength(0)` en `playAnimation` forceert een reset en start
  **direct, ook buiten beeld** (commentaar: anders start GeckoLib pas als de mob gerenderd wordt). Looping-anims zetten weer 4-10 ticks
  (`EntityElokosa` 4, `EntitySculptor` 10, `EntityUmvuthi` 4). Aparte controllers voor lagen: `walk_run_controller` (4),
  `mask_controller`, `blink_controller`, `jaw_scream_controller`.
  Afleiding: de aanval-overgang is een harde start; de vloeiendheid zit in de geanimeerde anticipatie zelf en in de procedurele lagen.
- **"Controller-bones"** (`client/model/tools/geckolib/MowzieGeoModel.getControllerValue`): dummy-bones in het model waarvan de
  `posX` als **geanimeerde gewichtswaarde** wordt gelezen. `ModelElokosa` gebruikt `locomotionAnimController`,
  `walkRunSwitchController`, `tailPhysicsBlendController`: de animator keyframet zo hoeveel procedurele loop- of staartfysica meedoet.
- **Procedurele loop** (`client/model/entity/ModelElokosa.java`): walk vooruit/achteruit/links/rechts als code (golven op `limbSwing`),
  gemengd met gewichten `moveDirForward/Backward/Left/Right` uit `MowzieGeckoEntity.tick()` (dot van bewegingsvector met lichaamsas),
  geïnterpoleerd met partialTick. Afleiding: de pas volgt de echte snelheid, dus geen glijdende voeten.
- **SmartBodyHelper** (`server/entity/SmartBodyHelper.java`): eigen `BodyRotationControl`; lichaam draait naar de **gemiddelde
  bewegingsrichting over 10 posities** (factor 0,6 per tick); stilstaand volgt het lichaam het hoofd met een grens van 75° die na
  10 ticks afloopt. Gebruikt door de Wroughtnaut (`createBodyControl`).
- **LegSolver** (`server/entity/LegSolver.java`, `LegSolverQuadruped`, door pau101): per poot de grondhoogte onder de voet zoeken,
  geïnterpoleerd; `client/model/tools/LegArticulator.articulateQuadruped` buigt de poten van Frostmaw naar het terrein.
- **Dynamic chains** (`client/model/tools/dynamics/GeckoDynamicChain.java`): verlet/veer-simulatie op een reeks bones (zwaartekracht,
  demping, aantrekking naar de geanimeerde pose, stijfheid, vloercollisie), **alleen client** (`if (world.isClientSide)`), geüpdatet in
  `MowzieGeoEntityRenderer` met partialTick. Gebruikt voor de staart van Elokosa en de baard van de Sculptor; de blend met de
  animatie loopt via `setAlpha` en een controller-bone.
- **Camerashake** (`server/entity/effects/EntityCameraShake.java`, `client/ClientEventHandler.onSetupCamera`): server spawnt een
  korte effect-entity met radius, magnitude, duur en fade; client telt alle shakes binnen bereik op (kwadratisch verval met afstand en
  tijd, max 1) en wiebelt pitch/yaw/roll. Uit te zetten met client-config `doCameraShakes`.

## Korte citaten (≤15 woorden)
- MowzieAnimationController: "mobs won't start playing an animation until they are rendering on screen".
- License.txt: "All Rights Reserved unless otherwise explicitly stated."
