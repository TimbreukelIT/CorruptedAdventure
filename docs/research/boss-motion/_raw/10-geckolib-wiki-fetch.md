# GeckoLib 4 wiki fetch (verified, relayed by main session 2026-12-09)
Pages (HTTP 200): github.com/bernie-g/geckolib/wiki/ The-Animation-Controller-(Geckolib4), Triggerable-Animations-(Geckolib4), Keyframe-Triggers-(Geckolib4), Geckolib-4-Changes, Defining-Animations-in-Code-(Geckolib4), Molang-(Geckolib4), Stateless-Animations-(Geckolib4), Home.
- transitionTickTime/transitionLength = "the number of game ticks that the controller should use to interpolate between two animations (or when starting an animation)"; 0 "snaps to the next position as soon as possible".
- Controller priority: pages contradict each other on order (one: later overrides earlier; other: lower in registration = higher priority). Same-bone conflicts possible.
- Re-calling setAnimation with same anim is safe; non-looping plays once unless forceAnimationReset.
- Triggerable: .triggerableAnim("name", RAW) on controller; server: triggerAnim(...) inside ServerLevel check; singletons register via SingletonGeoAnimatable.registerSyncedAnimatable. Triggered anim overrides the AnimationState predicate while playing, stop() on controller stops it; on finish it "will clear itself and return to checking the AnimationState as normal". .receiveTriggeredAnimations() lets controller interrupt; isPlayingTriggeredAnimation for predicate.
- RawAnimation.begin().thenPlay(...); default loop type from JSON since 4.0. (thenLoop/thenPlayAndHold/thenWait/thenPlayXTimes not on fetched pages.)
- setAnimationSpeed (2 = twice as fast); setAnimationSpeedHandler (customisable).
- Keyframe triggers authored in Blockbench (Animate Effects): setSoundKeyframeHandler, setParticleKeyframeHandler, setCustomInstructionKeyframeHandler; AutoPlayingSoundKeyframeHandler; JSON namespace:soundid|volume|pitch.
- Easing: Bedrock format, catmullRom/smooth; examples stepped, elastic; setOverrideEasingType(EasingType)/setOverrideEasingTypeFunction; custom via GeckoLibUtil.addCustomEasingType(String, EasingType) at mod construction.
- Head bone auto-rotate: DefaultedEntityGeoModel boolean ctor; DataTickets via state.getData; Molang query.head_y_rotation; custom queries via GeoModel#applyMolangQueries.
- Perf: AnimationStateHandler "is called every single render frame"; cache RawAnimation in static fields; stateless anims "a less efficient and less responsive method".
