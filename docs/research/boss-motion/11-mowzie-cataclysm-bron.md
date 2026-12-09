# 11 — Animatietechniek uit de broncode van Mowzie's Mobs en Cataclysm (2026-12-09)

Bronnen-verifier, 2026-12-09. Gelezen in de broncode, niet in wiki's of video's. Ruwe uittreksels:
`docs/research/dungeons/_raw/11-mowziesmobs.md` en `docs/research/dungeons/_raw/11-cataclysm.md`.

- **Mowzie's Mobs:** https://github.com/BobMowzie/MowziesMobs-Public (branch `main`, 1.8.2, **MC 1.21.1, NeoForge 21.1.162,
  GeckoLib 4.8.3**). Dezelfde stack als dit project (GeckoLib 4.9.3).
- **L_Ender's Cataclysm:** https://github.com/lender544/new1.20.1 (MC 1.20.1, Forge 47). Geen 1.21.1-repo gevonden.
- **Licenties:** Mowzie = "All Rights Reserved" (ook ideeën en code; alleen de LLibrary-packages uitgezonderd); Cataclysm =
  CC BY-NC-ND 4.0. **We nemen technieken over, geen code.**

Labels: **[feit]** = gelezen in de code (pad erbij); **[afleiding]** = mijn conclusie voor dit project.

## Samenvatting
1. Beide mods laten de **server** beslissen en schade doen op **vaste tick-offsets**; de client speelt een animatie die op dezelfde
   tick start. Geen schade op keyframes. [feit]
2. Mowzie start een aanvalsanimatie **met transitie 0** en forceert de start ook als de mob niet in beeld is; blends van 4-10 ticks
   gebruiken ze alleen voor idle/lopen. Dit sluit aan op de bevinding in `m0-basis.md`/`m4-ontbonden.md` dat transitie 4 de
   aanval visueel later laat beginnen dan de server-tick. [feit + afleiding]
3. Zware aanvallen: de boss **volgt het doel tot een vast "commit"-tick en bevriest dan zijn rotatie**; bij Wroughtnaut (verticaal) en
   Netherite Monstrosity (smash) is dat **7 ticks (~350 ms) vóór de impact**. Dat valt precies op de 340 ms die het DS3-artikel noemt
   voor Attack Signal + Attack. [feit + afleiding]
4. Vloeiendheid komt uit **procedurele lagen** bovenop de clips: loopcyclus in code op `limbSwing` met richtingsgewichten, eigen
   body-rotatie met afvlakking, voetplaatsing op terrein, en client-only veerketens voor staarten/baarden. [feit]
5. **Controller-bones**: dummy-bones in het model waarvan de animator de `posX` keyframet als gewicht (bv. hoeveel procedurele loop of
   staartfysica meedoet). Daarmee stuurt Blockbench de procedurele lagen per clip aan. [feit]
6. Hurt-animatie **onderbreekt een aanval alleen boven een schadedrempel**; anders loopt de aanval door. [feit]

## 1. Server-client-synchronisatie

| | Mowzie (nieuw: GeckoLib + Ability) | Mowzie (oud: LLibrary) | Cataclysm (Internal Animation) |
|---|---|---|---|
| Wie beslist | server `Ability.canUse()` → `MessageUseAbility` naar trackende spelers | server `AnimationHandler.sendAnimationMessage` | server `setAttackState(n)` |
| Gedeelde klok | `ticksInUse`, `ticksInSection` op beide kanten | `animationTick` op beide kanten | `attackTicks` op beide kanten; entity-event zet client op 0 |
| Fasen | `AbilitySection`: STARTUP / ACTIVE / RECOVERY / MISC, elk Duration/Instant/Infinite | vaste `Animation.create(ticks)` | int-state + max-tick in de goal |
| Schade | `beginSection(ACTIVE)` | `getAnimationTick() == N` in de goal | `attackTicks == N` in `aiStep()` |
| Client-animatie | `controller.playAnimation(RawAnimation)` | LLibrary-model met animator | vanilla `AnimationState.startIfStopped` + `KeyframeAnimation` |

Paden: `server/ability/Ability.java`, `server/ability/AbilitySection.java`, `server/ability/AbilityHandler.java`,
`com/ilexiconn/llibrary/server/animation/AnimationHandler.java` (Mowzie); `entity/InternalAnimationMonster/Internal_Animation_Monster.java`
(Cataclysm).

**Off-screen start** [feit] (`client/model/tools/geckolib/MowzieAnimationController.java`): commentaar: GeckoLib laat een mob een animatie
pas starten als hij gerenderd wordt. Hun `playAnimation` doet `forceAnimationReset()`, zet de animatie, roept `adjustTick` aan met de
huidige tick + partialTick en zet `transitionLength = 0`. De override van `adjustTick` rekent de tijd vanaf dat startmoment.
[afleiding] Bij ons kan een wachter die net buiten beeld een aanval start dus met een verschoven clip binnenkomen; controleren of
GeckoLib 4.9.3 dit nog zo doet, en zo ja hetzelfde principe toepassen (clip-tijd afleiden van de server-starttick, niet van het eerste
render-frame).

## 2. Timing in getallen (feit, server-ticks; 1 tick = 50 ms)

| Aanval | Totaal | Volgt doel tot | Impact | Daarna | Bron |
|---|---|---|---|---|---|
| Wroughtnaut horizontaal | 50 | 23 | 27 | combo-check op 37 | `server/ai/animation/AnimationFWNAttackAI.java` |
| Wroughtnaut verticaal | 105 | 21 | 28 (+camerashake) | kwetsbaar t/m 84 | `AnimationFWNVerticalAttackAI.java` |
| Frostmaw veeg | 28 | 9 | 9 | 19 ticks herstel | `EntityFrostmaw.java` + `AnimationAreaAttackAI.java` |
| Elokosa combo | 12+0+10+0+17 | hele aanval | na 12 en na 22 | recovery 17 | `entity/elokosa/EntityElokosa.java` |
| Monstrosity smash (Cataclysm) | 58 | 12 | 19 (aardbeving + shake) | 39 | `.../NewNetherite_Monstrosity/Netherite_Monstrosity_Entity.java` |

- Draaien tijdens de tell: `lookAt(target, 30F, 30F)` = max 30° per tick; na het commit-tick `setYRot(yRotO)` (Cataclysm ook
  `InternalAttackGoal`: `seeTick`). [feit]
- Beweging tijdens de aanval: navigatie stop en `setDeltaMovement(0, y, 0)`; een lunge is **code** (`setDeltaMovement` op vaste ticks),
  geen root motion uit de clip. [feit]
- Geluid als tell: Wroughtnaut kraak op 6, whoosh op 25, zwaai op 27; Frostmaw/Monstrosity combineren impact met camerashake. [feit]
- Combo's groeien met lagere HP: tweede slag alleen bij HP ≤ 90%, derde bij HP ≤ 60% (Wroughtnaut). [feit]

## 3. Procedurele lagen (Mowzie)

- **Directional walk** [feit] (`server/entity/MowzieGeckoEntity.tick`, `client/model/entity/ModelElokosa.java`): server/client berekent
  `moveDirForward/Backward/Left/Right` (dot van bewegingsvector met lichaamsas); het model speelt vier loopcycli **in code** op
  `limbSwing`/`limbSwingAmount` en mengt ze op die gewichten (geïnterpoleerd met partialTick). Geen glijdende voeten, ook niet bij strafe.
- **Controller-bones** [feit] (`client/model/tools/geckolib/MowzieGeoModel.getControllerValue`): bones als `locomotionAnimController`,
  `walkRunSwitchController`, `tailPhysicsBlendController`; hun `posX` is het gewicht. In een aanvalsclip zet de animator de locomotie
  bijvoorbeeld op 0 en blendt hem aan het eind weer in.
- **SmartBodyHelper** [feit] (`server/entity/SmartBodyHelper.java`): eigen `BodyRotationControl`. Lopend: lichaam draait naar de
  **gemiddelde bewegingsrichting over 10 posities** met factor 0,6 per tick. Stilstaand: lichaam volgt het hoofd met een maximum van 75°
  dat na 10 ticks afloopt. Gebruikt door de Wroughtnaut.
- **LegSolver / LegArticulator** [feit] (`server/entity/LegSolver.java`, `client/model/tools/LegArticulator.java`): per poot de
  grondhoogte zoeken en geïnterpoleerd doorgeven; de client buigt de poten (Frostmaw, viervoeter).
- **Dynamic chains** [feit] (`client/model/tools/dynamics/GeckoDynamicChain.java`): verlet-achtige veersimulatie over een reeks bones
  met zwaartekracht, demping, aantrekking naar de geanimeerde pose, stijfheid en vloercollisie. Alleen client (`if (world.isClientSide)`),
  geüpdatet in de renderer met partialTick. Blend met de clip via `setAlpha`, aangestuurd door een controller-bone. Gebruikt voor de
  staart van Elokosa en de baard van de Sculptor.
- **Camerashake** [feit] (`server/entity/effects/EntityCameraShake.java`, `client/ClientEventHandler.onSetupCamera`): server spawnt
  een kort effect-entity (radius, magnitude, duur, fade); client telt alle shakes binnen bereik op met kwadratisch verval in afstand en
  tijd (max 1) en wiebelt pitch/yaw/roll. Client-config `doCameraShakes`.
- **Hurt-onderbreking** [feit] (`MowzieGeckoEntity.hurt`): hurt-ability alleen als de actieve ability `damageInterrupts()` is én de
  schade ≥ `damageInterruptThreshold()`.

## 4. Toepassing op de zegelwachters [afleiding]

| Techniek | Waar bij ons | Opmerking |
|---|---|---|
| Server-sectietrack per aanval (STARTUP/ACTIVE/RECOVERY in ticks) | `WardenAttackSpec` uit `m0-basis.md` §4.1 | Bevestigt die richting; één tabel voedt server en clip-lengte |
| Transitie 0 op aanvalsstart, 4-10 alleen naar idle/lopen | action-controllers (nu 4) | Sluit aan op P2 in `m4-ontbonden.md` |
| Clip-tijd uit server-starttick (off-screen-fix) | `SealWardenRenderer`/controller | Eerst meten of 4.9.3 dit probleem heeft |
| Volgen tot commit-tick, dan rotatie vast; commit ~7 ticks vóór impact bij zware slagen | alle vier | Leesbaar én eerlijk; past bij 340 ms (DS3) |
| Loop in code op `limbSwing` met richtingsgewichten | alle vier (lopende ridders/schildwacht) | Lost glijdende voeten op zonder extra clips |
| Controller-bones voor procedurele gewichten | Blockbench-modellen | Animator stuurt per clip hoeveel procedureel meedoet |
| Dynamic chains | mantel/lantaarn Sluierwachter, kettingen Ontbonden Wachter, doek Asgezworene | Client-only, puur visueel; multiplayer-veilig |
| Body-rotatie via gemiddelde bewegingsrichting | alle vier | Tegen kop-/lichaamssnap bij doelwissel |
| Camerashake als server-event met radius en verval, client-toggle | impact zware slagen, fasewissel | Komt overeen met `WardenShake` in `m0-basis.md` §4.5 |
| Hurt onderbreekt alleen boven drempel | alle vier | Voorkomt stotteren bij veel kleine treffers in multiplayer |

## 5. Open punten
- Controleren of GeckoLib 4.9.3 (ons) het off-screen-startgedrag nog heeft dat Mowzie met 4.8.3 omzeilt.
- Dynamic chains zijn een eigen simulatie; GeckoLib 4.9.3 heeft hier geen ingebouwde variant voor (niet geverifieerd in deze sessie).
- Mowzie's oudere bosses (Wroughtnaut, Frostmaw) zijn LLibrary, niet GeckoLib; hun timing is bruikbaar, hun rendercode niet.
