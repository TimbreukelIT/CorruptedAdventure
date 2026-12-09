# Citadel / Alex's Mobs attack-sync (verified source, relayed 2026-12-09)
Cataclysm repo github.com/lender544/L_Enders-Cataclysm → 404 (not read).
- Citadel animation system (not GeckoLib): https://github.com/AlexModGuy/Citadel/tree/master/src/main/java/com/github/alexthe666/citadel/animation
  - IAnimatedEntity: get/setAnimationTick, get/setAnimation, getAnimations(); no SynchedEntityData attack int.
  - AnimationHandler.sendAnimationMessage: server-only; setAnimation + AnimationMessage(entityId, index) to all clients. updateAnimations every tick: tick 0 → AnimationEvent.Start + message; increments to duration, then NO_ANIMATION. Inference: each side advances its own tick, only the start is synced.
- Alex's Mobs EntityGorilla (https://github.com/AlexModGuy/AlexsMobs/blob/1.20/src/main/java/com/github/alexthe666/alexsmobs/entity/EntityGorilla.java):
  - ANIMATION_ATTACK = Animation.create(20); doHurtTarget only starts the animation; actual damage in tick() on server when animation == ATTACK and animationTick == 10: small setDeltaMovement lunge + knockback + hurt. => damage on a fixed impact tick of the animation (the pattern we want).
  - Navigation AdvancedPathNavigateNoTeleport.
