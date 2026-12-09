# MB-C — client-motionlaag van de zegelwachters

Stroom `mbc` (n 122), worktree `wt/f4-mbc`, branch `f4/motion-client`, basis `7eed1763` (interface-commit MB-S).
Bron: `MOTION.md` MB-9 t/m MB-11, §4b (interface-afspraken), §5.0 (antwoorden gebruiker). Scope: `mobs` (alleen `client/`).
Client/server: alles client-only (`client/` via `Dist.CLIENT`), geen payloads, geen servercode; `ClientIsolationTest` groen.

## Gebouwd

| Onderdeel | Klasse(n) | MOTION |
|---|---|---|
| Fx-implementatie: shake, stof, geluid, particles op het keyframe-frame | `fx/WardenFxClient`, `fx/FxParticle` | MB-10 |
| Camera-shake | `fx/WardenShake` | MB-10, Q7 |
| Geo-model met hoofd, veren, flinch, y-smoothing | `motion/WardenGeoModel`, `WardenPose`, `SpringChainState`, `CriticalDamper`, `Flinch`, `StepSmoother`, `ModelSpace`, `PoseBones`, `Springs` | MB-9, MB-11 |
| Status per wachter | `motion/WardenPoseCache` | MB-9 |
| Bedrading | `WardenMotionClient`, één regel `WardenFx.set(...)` in `CorruptedAdventureClient` | §4 |
| Rig per wachter | publieke `RIG` in `VeilWardenRenderer`, `SunWardenRenderer`, `AshswornRenderer`, `UnboundWardenRenderer` | §4 merge-tabel |

(Paden relatief aan `client/entity/warden/`.)

## Technische keuzes

- **Hoofd.** `netHeadYaw`/`headPitch` uit `ENTITY_MODEL_DATA` (GeckoLib geeft ze al in bone-zin), yaw geklemd op ±`headYawMax`,
  pitch alleen omlaag tot `headPitchMax`, kritisch gedempt (exacte stap, ω 0,8/t ≈ 6 t tot 95 %). Additief op `rig.head`;
  is `rig.head` = `look_head`, dan 60 % daarop en 40 % op `look_neck`. Additief is veilig: GeckoLib zet elke bone elk frame
  opnieuw (gekeyd naar de clip, anders naar rust), en bij een re-render van hetzelfde frame wordt `setCustomAnimations` niet
  aangeroepen.
- **Gewicht en lock.** Gewicht = `rig.headWeight` × `ctrl_head` × (ACTIVE, levend, niet gestund). Een controller-bone telt
  alleen als een lopende clip zijn positie keyt (per-entity `BoneSnapshot.isPosAnimInProgress`); anders 1. De client kent de
  lock van de server niet; het hoofd zet zich vast via (a) `ctrl_head` = 0 in de clip over L..A (M-streams in Blockbench),
  en/of (b) de server die `yHeadRot` tijdens de lock gelijk houdt aan de body (wens aan MB-S, zie rapport).
- **Veerketens.** Per tick een *drive* (graden om model-x en -z): yaw-snelheid × hefboom (pivot van de wortelbone; ω × r),
  versnelling in modelruimte, en de draaisnelheid van de geanimeerde ouders (som van rotX/rotZ omhoog in de boom, ×0,8).
  Per frame veert elke bone (semi-impliciete Euler, stappen ≤ ¼ t) naar de drive van `i × lagPerBone` ticks geleden,
  +30 % per bot verder; een bone krijgt het verschil met de bone erboven (de keten buigt, het eind zwiept na), geklemd op
  `maxDeg`, × gewicht (`ctrl_cloth`, gevolgd over ~4 t). Stilstand van > 5 t tussen frames (buiten beeld) = opnieuw uit rust.
  Eenheden: stiffness per tick², damping = aandeel verlies per tick, lag in ticks, drives in ° per (°/t × blok) en per blok/t².
- **Flinch.** 3° op de eerste flinch-bone, 60 % op de volgende, weg van de dichtstbijzijnde speler (≤ 16 blok; de client weet
  niet wie sloeg — `getHurtDir` is 0 voor mobs), omhullende over `hurtTime` (20 % op, rest terug). Alleen in ACTIVE.
- **Y-smoothing.** Getekende hoogte volgt omhoog met ≤ 0,25 blok/t, alleen op de grond; vallen, zweven en > 2 blok direct.
  Via `posY` van de root-bones.
- **Shake.** Kick op de wachter; per kijker sterkte = graden × (1 − d/r)² × (1 − t/12)², opgeteld, max 2° (Q7: ≤ ~2°),
  straal ≤ 16, × "Screen Effects". Drie sinussen op pitch/yaw/roll. Los van `client/weather/CameraShake` (backlog).
- **Fx.** `dust:<n>` (standaard 8, max 48): blokstof van de grond rond de voeten; `contact`: niets zichtbaar (marker);
  geluid: `playLocalSound` op de wachter (onbekende id → variabel-bereik-event, dus een sounds.json-geluid werkt ook);
  particle: effect `id` of `id|count` (max 32, alleen `SimpleParticleType`), op de locator-bone. De locator-positie komt uit
  GeckoLib's matrix van de laatste render van die soort wachter; de eerste keer zet hij tracking aan en valt terug op de
  pivothoogte boven de voeten.

## Controllervolgorde (MB-8: "MB-C bevestigt")

Bevestigd in de 4.9.3-jar (gedecompileerd): `AnimatableManager` bouwt zijn controllers in een `Object2ObjectArrayMap`
in registratievolgorde, en `AnimationProcessor.tickAnimation` loopt ze in die volgorde af; elke controller zet de bones
die hij keyt **absoluut** (`initial + keyframewaarde`). De laatst geregistreerde controller die een bone keyt, wint dus.
`body` als laatste registreren klopt. Bones die geen enkele controller keyt, lerpen in `getBoneResetTime` naar rust.

## Voorlopig (bevestigen bij de teststop)

- Rig-getallen: hoofd ±30°, 35° omlaag; gewicht 1, Asgezworene 0,5 (5b "half gewicht"). Veren via `Springs.cloth`
  (k 0,05, demping 0,12, lag 1,5, yaw 0,5, accel 300, max 12°), `heavyCloth` (Ontbonden-achtermantel: 0,035/0,1/2/0,4/260/10°),
  `pendulum` (lantaarn Sluier, kruik Asgezworene: 0,07/0,06/1/0,6/400/18°, altijd aan).
- Shake-duur 12 t; stof standaard 8 deeltjes; flinch 3° / 1,8°.
- Ontbonden: de bindkettingen (`chain_1..4`, naar de vloer) krijgen geen veer.
- Hoofdlock: vanaf lockTick zet de server `yHeadRot = yBodyRot` (MB-S); het clienthoofd volgt dat doel via de
  kritisch gedempte veer en staat na ≈ 6 t recht op de romp (geen snap). Is de windup na de lock korter, dan draait het
  hoofd nog bij tijdens de slag.

## Bekende grenzen

- GeckoLib verwerkt clips alleen als het model getekend wordt: een wachter buiten beeld stuurt geen events (geen shake of
  voetstap van een slam achter je). → backlog.
- Locator-matrix is per soort wachter gedeeld (één wachter per soort per arena: geen probleem in de praktijk).
- Flinchrichting = dichtstbijzijnde speler, niet de echte aanvaller.
- Locator van een particle-keyframe = een botnaam: GeckoLib 4.9.3 bakt Blockbench-`locators` niet tot bones. Een
  onbekende naam valt stil terug op het midden van het lijf. → backlog (lint).

## Review (`/code-review low`, 2026-12-09) en verwerking

- Offsets stapelden op bones die geen clip keyt: `GeoBone.setRot*/setPos*` zet GeckoLib's wijzig-vlag en de resetlus van
  `AnimationProcessor.tickAnimation` slaat gemarkeerde bones over (gecontroleerd in de 4.9.3-bytecode; alleen die lus
  leest de vlaggen). Fix: `WardenGeoModel.settle` wist de vlaggen na de pose. Test `BoneSettleTest` draait GeckoLib's
  eigen processor: premisse (zonder settle blijft de waarde staan), 200 frames zonder drift, twee wachters van één soort
  delen geen offset.
- Teleport: een verplaatsing > 1 blok/tick geeft geen versnelling (ook niet het stoppen erna).
- Herstart alleen bij > 1 tick terug in de tijd; een render iets achter de vorige (preview op partialTick 1) laat geen tijd
  verstrijken.
- Een frame over meer ticks pusht de drive voor elke tick (vertraging blijft in ticks); `yawRate` niet meer op 0 bij een
  overgeslagen tick.
- `WardenShake.kick` weigert NaN.
- Head pitch: GeckoLib geeft `-xRot` door (negatief = omlaag) en draait met `rotationX`; het hoofd kijkt dus omlaag naar
  een speler onder hem en niet omhoog (ontwerp). Vastgelegd in `PoseMathTest.aTargetBelowTipsTheHeadDown`.

## Tests

- Unit: `CriticalDamperTest` (≈ 6 t, geen overshoot, framerate-onafhankelijk), `SpringChainStateTest` (statische buiging,
  terugveren, eind volgt later, `maxDeg`, `ctrl_cloth`-fade, framerate, tekens van de drives), `PoseMathTest` (modelruimte,
  flinch, step), `WardenFxClientTest` (shake-verval en cap, instructie-tokens, `FxParticle`), `WardenRigsTest` (alle
  rig-bones bestaan in de geo's, ketens volgen de boom, hoofd ≤ 30°) + `ClientIsolationTest`: groen.
- Client-check (één wachter, de Zonnewachter; wereld `mbc`, seed 20260930, dedicated server + 1 client, 2026-12-09):
  beeld → `/ca warden wake sun_warden` → gevecht. Model met `WardenGeoModel` rendert als beeld en actief; tijdens de
  glaivezwaai kijkt het hoofd naar de speler terwijl de romp meedraait; mantelbanen zichtbaar, geen losgeschoten bones.
  Server- en clientlog: geen excepties, geen client-class-fouten (alleen de bekende lock op `run/logs` bij twee JVM's).
  Shots: `build/test/shots/mbc-report/01-statue.png`, `03-fight-a.png`, `04-side-a.png`, `04-side-b.png`, `05-back.png`.
  Shake/stof/particles zijn niet zichtbaar te testen: nog geen clip heeft keyframe-events (komt met M1–M4); gedekt door de
  unit-tests.
- Eindtest na merge van main `921d1583` (MB-S met hoofdlock, MB-T), 2026-12-09: unit-tests + `ClientIsolationTest`
  opnieuw groen; zelfde wereld, Zonnewachter gewekt en gevochten (ook op 2 en 4 tps). Server en client draaien samen met
  de hoofdlock zonder excepties of client-class-fouten. Het lock-moment zelf liet zich in shots niet scheiden van de
  draaiende romp (camera te dicht op het lijf, zandwolken van `SunAttacks`); de samenwerking volgt uit de opbouw (doel van
  het clienthoofd = `yHeadRot − yBodyRot`, tijdens de lock 0) en MB-S' GameTest
  `theHeadHoldsOnTheBodyFromTheLockThroughTheBlow`. Shots: `build/test/shots/mbc-report/lock*-sheet.png`.
- Na de reviewfixes (`36b91474`), 2026-12-09: tests groen (25, incl. `BoneSettleTest` en de pitch-test). In-game,
  derde persoon, speler 9 blokken voor de Zonnewachter: het gezicht kijkt omlaag naar de speler (b13), het hoofd draait
  mee terwijl de romp zijwaarts staat (b10), de mantel hangt en zwaait zonder door te draaien. Na ~40 s vechten op
  20 tps staat het beeld weer symmetrisch, zonder scheve of doorgedraaide bones (d03). Logs: geen excepties of
  client-class-fouten. Shots: `build/test/shots/mbc-report/below2-sheet.png`, `drift-sheet.png`.
