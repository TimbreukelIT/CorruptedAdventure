# Bron-uittreksel: L_Ender's Cataclysm (broncode, 1.20.1 Forge)

- **Opgehaald:** 2026-12-09, sparse clone van https://github.com/lender544/new1.20.1 (branch `master`, laatste push 2026-10-04).
  Repo-beschrijving zegt "Lionfish API", maar inhoud is de volledige mod `com.github.L_Ender.cataclysm`.
- **Is de broncode publiek?** Ja, leesbaar op GitHub (account `lender544`; ook oudere repo's per versie, bv.
  `cataclysm1.19.2modding`, `L_ender-s-Cataclysm-Backport-1.19.2-1.80`). Geen 1.21.1-repo gevonden.
- **Versie:** `gradle.properties`: Minecraft 1.20.1, Forge 47.3.22. **Licentie:** `LICENSE.txt` = **CC BY-NC-ND 4.0**
  (geen afgeleide werken): alleen techniek leren, geen code overnemen.
- Paden relatief aan `src/main/java/com/github/L_Ender/cataclysm/`. Basis-URL:
  https://github.com/lender544/new1.20.1/blob/master/src/main/java/com/github/L_Ender/cataclysm/

## 1. Bescherming van dungeons
- `init/ModBlocks.java` r.218: `dungeon_block` = `strength(-1.0F, 3600000.0F).noLootTable()` → onbreekbaar als bedrock,
  onopblaasbaar. Wordt in de structuur-NBT's geplaatst (lokale bescherming, zoals het dak van de Ancient Factory).
- `blocks/Door_of_Seal_Block.java`: ook `strength(-1.0F, 3600000.0F)`; opent bij `use` met **`ModItems.STRANGE_KEY`** in de hand
  (blockstate `OPEN`). Dit bevestigt "sleutel uit de dungeon opent de zegeldeur" (Frosted Prison).
- `event/ServerEventHandler.java`: `BlockEvent.BreakEvent` en `EntityPlaceEvent` worden **alleen** geannuleerd als de speler het
  eigen stun-effect heeft. **Geen structuurbrede bescherming tegen graven/bouwen**; geen config ervoor gevonden.
- Boss-blokschade: tags `harbinger_immune`, `ignis_immune`, `netherite_monstrosity_immune`, `altar_destroy_immune`, ... (`init/ModTag.java`,
  `data/cataclysm/tags/blocks/*.json`): lijsten met o.a. bedrock, barrier, reinforced_deepslate, de altaren; de boss breekt al het
  andere (bv. `berserkBlockBreaking(8,8,8)` bij de Monstrosity-fasewissel).
- `blocks/Boss_Respawn_Spawner_Block.java` + block-entity: item in de spawner → `onHit` → boss opnieuw spawnen (rematch).

## 2. Aanvallen synchroon met animaties ("Internal Animation"-bosses)
- `entity/InternalAnimationMonster/Internal_Animation_Monster.java`: één gesynchroniseerde int **`ATTACK_STATE`**
  (`SynchedEntityData`). `setAttackState(n)` zet `attackTicks = 0` en stuurt een entity-event zodat de client ook op 0 begint;
  beide kanten tellen `attackTicks` elke tick op.
- Client (`entity/.../NewNetherite_Monstrosity/Netherite_Monstrosity_Entity.onSyncedDataUpdated`): bij een nieuwe state
  `stopAllAnimationStates()` en dan de juiste vanilla **`AnimationState.startIfStopped(tickCount)`**. Model
  (`client/model/entity/Netherite_Monstrosity_Model.java`) is een vanilla `HierarchicalModel` met `animate(state, KeyframeAnimation, ageInTicks)`
  en `animateWalk(...)` voor lopen. Afleiding: wissels tussen states zijn harde cuts (stopAll → start).
- Server: effecten op vaste ticks in `aiStep()`, bv. state 3 (smash): `attackTicks == 19` → `EarthQuake(6.25)` + `ScreenShake_Entity`
  (radius 20, 0,3) + deeltjes; state 4 (fasewissel): tick 17 blokbreken + aardbeving.
- Goal `entity/InternalAnimationMonster/AI/InternalAttackGoal.java(entity, getState, attackState, endState, maxTick, seeTick, range)`:
  start = state zetten + navigatie stop; tot `seeTick` kijkt hij naar het doel (30°/tick), daarna `setYRot(yRotO)` = richting vast.
  Smash Monstrosity: `InternalAttackGoal(this, 0, 3, 0, 58, 12, 6)` → 58 ticks, volgt tot tick 12, impact op tick 19.
- Oudere bosses (Ignis, Harbinger, Ender Guardian, Leviathan) erven nog van `LLibrary_Boss_Monster` (zelfde LLibrary-systeem als
  Mowzie's oude mobs).

## 3. Hitboxes
- Netherite Monstrosity: hoofd-AABB `sized(3.0f, 5.75f)` + **multipart**: `isMultipartEntity() = true`, `getParts()` met één
  `Netherite_Monstrosity_Part(this, 1.6F, 2.5F)` (hoofd), elke tick gepositioneerd met `setPartPosition`; client koppelt ID's via
  `Cm_Part_Entity.assignPartIDs` in `recreateFromPacket`.
- Overige maten (`init/ModEntities.java`): Ancient Remnant 4.35×5, Leviathan 4.5×3, Ender Guardian 2.5×3.8, Ignis 2.25×3.5,
  Harbinger 1.6×3.75, Maledictus 1.5×3.0, Scylla 1.4×3.0. Dus ook Cataclysm-bosses zijn qua hitbox ≤ ~5,75 hoog.
