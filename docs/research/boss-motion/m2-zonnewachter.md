# M2 — Motion-analyse De Zonnewachter (`sun_warden`, grens 2→3)

Onderzoek 2026-12-09, alleen lezen. Code: worktree `P:/Projecten/Java/wt/f4-wint` (integratie-branch). Paden hieronder zijn relatief aan
`src/main/java/nl/timtoys/corruptedadventure/` tenzij anders vermeld. Feit = gelezen in code/bytecode of berekend met de eigen
FK van de generator; **(afleiding)** = mijn interpretatie, niet in-game gemeten.

## Samenvatting

1. **Beeld en schade lopen ~5 ticks uit elkaar.** De ACTION-controller heeft een transition van 4 ticks; GeckoLib start de animatie
   pas ná die transition. Schade, worp en pieken vallen op de server dus ±250 ms vóór het zichtbare moment.
2. **Het lichaam kijkt de verkeerde kant op.** De server zet de yaw direct (30° snap, daarna 8°/tick; lopend 90°/tick), maar de client
   berekent `yBodyRot` zelf via vanilla `BodyRotationControl`: tot 75° achterstand, daarna een late "nadraai".
3. **De sweep is ruimtelijk fout.** Volgens de FK van de generator draait de torso *tegen* de zwaai in: de punt beschrijft 67° boog
   (−70° → −3°) in plaats van ~225°, stuitert in ticks 21–28 terug (Catmull-Rom + Euler-sprongen) en passeert op 3,7–6 blok hoogte,
   terwijl de schade een halve cirkel op grondhoogte in één tick is.
4. **Loopcyclus en verplaatsing kloppen niet.** Pas ~3,2 blok/s in de animatie tegen ~2,1 blok/s echt (1,4 op duinzand); geen
   geplante voet, de zwaaivoet komt niet los; geen armzwaai; voetstappen niet gesynct.
5. **Starre opbouw.** Alle bones raken hun sleutelpose op dezelfde frame, de onderarmen bewegen nooit (behalve hart-open), boven-
   armen staan stil in idle/walk; "holds" zijn geen holds; `body`-translaties drukken de voeten 0,35–0,64 blok de vloer in.
6. **Toestandswissels poppen:** stop-dan-trigger bij stun/fase, knielen in 6 ticks, opstaan zonder animatie, textuur- en
   zonneschijfwissel in één frame, duinen die de colossus in 1/8-blokstapjes optillen.
7. **Bug:** de loop-goal blijft tijdens aanvallen lopen (beide goals draaien tegelijk); `MoveControl` overschrijft de yaw, dus geen commit.
8. Snelste winst (S): transition-offset, body = yRot, aanval claimt MOVE/LOOK, orb vanuit de hand, sounds op contact, geen stop vóór trigger.
9. Structurele winst (M): generator v2 (Euler-unwrap, easings per key, IK-voeten, overlap, lint) + nieuwe animaties + procedurele clientlaag.
10. Hoofd: zit op 58–69° boven het oog van een speler in melee-afstand (buiten beeld), is klein t.o.v. schouders en schijf, en heeft
    0,8 px diepe vizierdetails. Head-look + "buig-momenten" + diepere vizier/ogen + donkerder helm.

---

## 1. Bewegings- en aanvalsinventaris

Tijden in ticks (20/s). "Sync" = hoe de client het weet; "+N" = vertraging van het beeld t.o.v. de serverlogica (excl. ping, die op
beide gelijk drukt).

| Beweging/aanval | Trigger (server) | Animatie (controller, transition) | Duur | Actiemoment | Sync / afwijking | Bestand:regel |
|---|---|---|---|---|---|---|
| Ontwaken | arena wekt → `WAKING` | `wake` (BODY, 6) hold | 60 | korst weg op 24 (client telt `wakeAge`) | `DATA_STATE`; anim +6, laatste 6 ticks worden afgekapt | `SealWarden.java:197-205`, `sun/SunWarden.java:313-314,408-409`, `SunWardenTimings.java:5-7` |
| Idle | `ACTIVE`, niet lopend | `idle` (BODY, 6) loop | 80 | — | alleen body/torso/head ±1,2°; armen en glaive stil | `SunWarden.java:410-411`, `tools/textures/sun_warden_animations.py:139-144` |
| Lopen | `SunWardenMoveGoal` → `MoveControl.setWantedPosition` als doel >6 blok; leash 7,5 blok rond het midden | `walk` (BODY, 6) loop, `isMoving()` = limbSwing >0,15 | 48 | — | snelheid-attribuut 0,22 ≈ 2,1 blok/s **(afleiding uit vanilla-formule)**; anim ≈ 3,2 blok/s | `sun/SunWardenMoveGoal.java:14-15,35-49`, `config/WardensConfig.java:33`, `animations.py:147-158` |
| Draaien | `faceTowards` 30° bij start, 8°/tick tot `hit-5`; lopend `MoveControl` 90°/tick | geen (geen draai-/stapanimatie) | — | — | client-`yBodyRot` via `BodyRotationControl`: ≤75° achter het hoofd, pas na 10 stille ticks bijgedraaid | `SunWarden.java:202,213-219`, `SunWardenAttackGoal.java:62-64`, vanilla `MoveControl.java:99`, `Mob.java:378-381,825-827` |
| Glaivezwaai (sweep) | dichtbij (≤14) gewicht 5, ver 0 | `sweep` (ACTION, 4) | 44 | schade 24; vlammenboog elke 4 ticks vanaf 4; geluid golem-aanval op 0, sweep op 24 | trigger-packet; beeld-impact ≈ tick 29 (+5) | `SunAttack.java:5`, `SunAttacks.java:67,77-83,117-146`, `animations.py:172-181` |
| Zandvuist (throw) | ver gewicht 5, dichtbij 2 | `throw` (ACTION, 4) | 40 | orb op 20 | orb start bij schouder (2,5 opzij, 8 hoog, 0 vooruit); hand staat bij loslaten op ≈ (4,6 opzij, 5,6 hoog, 4,4 vooruit) → **5,4 blok ernaast**, en 5 ticks te vroeg | `SunAttacks.java:150-159`, `animations.py:184-191` |
| Zandpieken | gewicht 3 | `spikes` (ACTION, 4) | 40 | pieken op 20; borrelen elke 3 ticks vanaf 0 | pieken staan ~5 ticks vóór de glaive-klap | `SunAttacks.java:197-260`, `animations.py:194-200` |
| Stormroep | fase ≥2, elke 360 | `storm_call` (ACTION, 4) + `heart_open` (GUARD, 8) | 60 | windstoot 30 | `DATA_CALLING` opent het hart direct; stoot beeld +5 | `SunWardenAttackGoal.java:85-88`, `SunAttacks.java:96-103,264-274`, `SunWarden.java:204,415-418` |
| Fasewissel (65 %, 30 %) | `checkPhase` → `breakOffAttacks` (stop-packet) → `DATA_PHASE` → `roar` | `roar` (ACTION, 4) | 40 (server-transition 40, onkwetsbaar) | — | textuur p2/p3 en verborgen `disc_break` wisselen in hetzelfde frame; `transitionTicks` niet gesynct | `SealWarden.java:292-303`, `SunWarden.java:184-192`, `client/entity/warden/sun/SunWardenRenderer.java:44-53,63` |
| Verdoving (dauwgolf) | sokkel in fase ≥2, 1× per sokkel | `stunned` (BODY, 6) kniel-loop | 80 | hart zakt 4,4 → 2,4 m (server-part) | knielen in 6 ticks (body −22 px = 1,4 blok in 0,3 s); einde: idle in 6 ticks en direct de volgende aanval, geen opsta-animatie | `SunArenaChanges.java:150-161`, `SealWarden.java:147-164`, `SunWarden.java:298-299,410` |
| Dood | HP 0 | `death` (BODY, 6) hold | 60 | — | ok | `SunWarden.java:404-405`, `SunWardenTimings.java:9` |
| Secundair | altijd (wakker) | `ambient` (AMBIENT, 0), 24 s loop | — | — | schijf 15°/s, scherven deinen, mantel 5×2 slingert (3 s), zandwervel ±60°/s — los van beweging en aanvallen | `animations.py:121-136` |
| Stormmuur | client-particles | — | — | — | 14/tick op de rand, 70/tick fase 3 | `SunWarden.java:313-342` |
| Duinen (fase 2) | elke 5 ticks 0,4 blok verschuiven | — | — | — | ook onder de wachter: hij stapt in 1/8-bloksprongen op/af; zand remt hem tot 65 % | `SunArenaChanges.java:27,85-122`, `sun/SunWardenContent.java:33-36` |

Ritme: aanval 40–44 ticks + pauze 30 (fase 3: 20) → één aanval per ~3,5 s, altijd stilstaand (`SunWardenConfig.java:26-27`).

---

## 2. Oorzaken van stroefheid, op impact gerangschikt

### 2.1 Beeld en schade niet gelijk (hoog)
- **Feit (GeckoLib 4.9.3, bytecode `AnimationController.process`):** een getriggerde animatie staat eerst `transitionLength` ticks in
  `TRANSITIONING` (lineair van de huidige pose naar de eerste keyframe) en reset dán pas de animatietijd. ACTION = 4 ticks
  (`SunWarden.java:384`). Daarbovenop telt de goal de starttick als `ticks = 1` (`SunWardenAttackGoal.java:57`).
- Gevolg: schade (sweep), orb (throw), pieken (spikes) en windstoot zijn ~5 ticks eerder dan de zichtbare klap. Ping drukt op
  beide gelijk; deze 5 ticks blijven. Voor een "lees en ontwijk"-baas is dit de grootste bron van "dat zag ik niet aankomen".
- De orb verschijnt bovendien 5,4 blok van de hand (FK-meting, zie §1).
- Geluid: de golem-aanvalsklank speelt op tick 0 (`SunAttacks.java:67`), dus 1,2 s vóór de klap — het oor zegt "nu", het oog "straks".

### 2.2 Lichaamsrichting client ≠ server (hoog, gedeeld met alle wachters)
- **Feit (vanilla 1.21.1, `BodyRotationControl.clientTick`, `Mob.tickHeadTurn`):** op de client wordt `yBodyRot` niet ontvangen maar
  berekend. Stilstaand mag het lichaam 75° achter het hoofd lopen en draait het pas bij na 10 ticks zonder hoofdbeweging (dan 10 ticks
  lang inhalen). De renderer gebruikt `yBodyRot`; `turnsHead=false` (`SunWardenRenderer.java:30`), dus wat je ziet ís het lichaam.
- De server zet `yBodyRot` direct (`faceTowards`, `SunWarden.java:213-219`) en rekent de sweepboog daarmee (`SunAttacks.java:129`).
- Gevolg **(afleiding)**: tijdens het opbouwen volgt het model het doel slecht en schokkerig (klemming per 15°-stap), de klap gaat
  zichtbaar ernaast, en ná de aanval "glijdt" het beeld nog rond. Lopend draait `MoveControl` 90°/tick: een beeld van 11 blok
  dat in één tick omdraait. Er is geen draai-/stapanimatie; draaien gebeurt op een vast punt (draaischijf-effect).
- Precedent voor de oplossing staat al in de repo: `entity/lostkeeper/TheLostKeeper.java:180-193` (lichaam = yRot).

### 2.3 De sweep zelf (hoog)
Gemeten met de FK van `tools/textures/sun_warden_model.py` en GeckoLib's eigen Catmull-Rom (echte spline met buurkeys, geverifieerd in
`EasingType$CatmullRomEasing` + `BakedAnimationsAdapter.addSplineArgs`):

| tick | 0 | 14 (cocked) | 18 | 21 | 22 | 23 | 24 (hit) | 25 | 28 (done) | 32 |
|---|---|---|---|---|---|---|---|---|---|---|
| hoek punt (°) | −61 | −70 | −82 | −70 | −29 | +21 | −27 | −42 | −3 | −3 |
| hoogte punt (blok) | 13,2 | 9,6 | 11,4 | 9,6 | 5,8 | 2,5 | 3,7 | 6,8 | 6,0 | 6,0 |
| voeten laagste punt (blok) | 0 | −0,25 | −0,25 | −0,25 | −0,33 | −0,44 | −0,50 | −0,49 | −0,38 | −0,38 |

- **Torso-twist tegengesteld:** `cocked` heeft `torso [4, 38, 0]`, `done` `[10, −42, 0]` (`animations.py:173,178`). In de FK draait
  de borst daarmee bij het opbouwen naar de glaive-*vrije* kant en bij de follow-through terug. Met omgekeerd teken wordt de boog
  −146° → −16° → +79° (≈225°); nu 67°. De halve cirkel schade (`SunAttacks.java:141`) dekt dus vooral een kant waar de kling nooit komt.
- **Terugslag in de klap:** tussen 21 en 28 gaat de punt −70 → +21 → −42 → −3. Oorzaak: Euler-sprongen per as (glaive z 136° → −67° →
  −169°, x −61 → 80 → −55; `offset()` wrapt per as los, `animations.py:34-42`) plus Catmull-Rom-overshoot.
- **"Hold" is geen hold:** `cocked` staat twee keer (0,7 en 1,05 s), maar Catmull-Rom met buren rest/through laat de pose 5–12°
  doorzwiepen en alvast terugkomen (punt −70 → −82 → −70). De anticipatie leest als zweven, niet als spanning.
- **Te hoog:** op het schademoment hangt de punt op 3,7 blok, de steel op 4,5–6 blok; de vlammenboog ligt op de vloer, de schade
  raakt alles met |dy| < 3. Speler wordt geraakt door een kling die boven hem langsging.
- **Momentane boog:** de hele halve cirkel wordt in tick 24 geraakt; de kling loopt er visueel 4 ticks over.

### 2.4 Lopen: glijden en zweven (hoog)
- Gemeten (FK, één cyclus 2,4 s): voet beweegt in stand 3,9 blok per stap → **≈3,2 blok/s** (piek 4,6); de entity loopt ≈2,1 blok/s
  (0,22 × 0,22 × 2,2 blok/tick, vanilla-landformule; op duinzand ×0,65 ≈ 1,4) → voeten schaatsen 1,5–2,3× te snel.
- Benen zijn sinussen uit 4 samples (`animations.py:148-157`): de standvoet heeft geen constante snelheid (0 → 4,6 blok/s), dus ook bij
  gelijke gemiddelde snelheid glijdt hij heen en weer.
- Geen geplante voet: beide voeten zweven 0,1–0,6 blok; de zwaaivoet komt níet hoger dan de standvoet (sleept). Bekkenbob slechts
  0,15 blok; geen gewichtsverplaatsing behalve 2,5° rol.
- Geen armzwaai: `walk` en `idle` keyen geen enkele arm; vier armen en een glaive van 13 blok hangen als beeld stil.
- Voetstappen: vanilla `playStepSound` (volume 0,15, elke ~1,7 blok) — klinkt als een zombie en valt niet op de contactframes.

### 2.5 Voortbeweging en goal-conflict (middel-hoog)
- **Bug (code-lezing, vanilla-volgorde geverifieerd in `Mob.serverAiStep`):** `SunWardenAttackGoal` heeft geen flags
  (`:22`), `SunWardenMoveGoal` wel MOVE+LOOK; beide draaien dus tegelijk. De move-goal zet elke tick een doel als de speler >6 blok
  weg is; daarna overschrijft `MoveControl.tick()` de `setZza(0)` en de yaw (90°/tick) van de aanval. Gevolg: tijdens throw/spikes en
  sweeps op 6–14 blok loopt hij door, draait hij mee tot de klap (geen commit) en spelen de benen `walk` onder een aanvalsbovenlijf.
- Optrekken/stoppen: volle snelheid na ~4 ticks, stilstand na ~3 ticks (wrijving 0,546/tick). Geen gewicht.

### 2.6 Pose-to-pose zonder overlap (middel)
- Alle bones van een aanval delen dezelfde keytijden (`timeline()`, `animations.py:83-99`): heup, torso, schouder, onderarm en glaive
  arriveren op hetzelfde frame. Geen "successive breaking of joints", geen follow-through, geen settle.
- Vrije arm (`arm_r`) in de sweep heeft alleen keys op 0 / 0,7 / 1,05 / 2,2: tijdens de klap drijft hij 1,15 s lui terug.
- Onderarmen: alleen `heart_open` raakt `arm2_*` (by design, `animations.py:10-12`). In aanvallen, idle en walk staan ze stijf
  gekruist (gaan alleen mee via de torso). Vier armen lezen als "twee bewegen soms, twee nooit".
- Catmull-Rom is uniform geparametriseerd: bij ongelijke segmentlengtes (0,7 / 0,35 / 0,15 / 0,2 s) springt de snelheid op elke key
  (bv. torso −63 → −147 °/s op 1,05 s).

### 2.7 Grondcontact (middel)
- Benen zijn kinderen van `body` (geo-hiërarchie). Elke `body`-positie verschuift dus de voeten: sweep −8 px → voeten 0,50 blok in de
  vloer, spikes −9 px → 0,64, roar −5 → 0,35; storm_call +4 → 0,27 blok zweven. `body`-yaw (sweep ±8–10°) laat de voeten draaien
  op de grond. Op camerahoogte (de screenshots zijn vanaf de voeten) valt dit direct op.

### 2.8 Toestandswissels (middel)
- Stun en fasewissel: `breakOffAttacks` → `stopTriggeredAnim` (`SunWardenAttackGoal.java:73-75`). Bones die BODY ook animeert
  (body/torso/head) springen meteen naar idle; armen vallen in 5 ticks terug (`GeoAnimatable.getBoneResetTime` = 5). Daarna start de
  nieuwe animatie met een transition vanaf die gesprongen pose.
- Knielen: 1,4 blok zakken in 6 ticks. Opstaan: van kniel naar rust in 4–6 ticks, en de volgende aanval start direct (pauze was al
  verstreken tijdens de stun).
- Fase 2/3: textuur en `disc_break` wisselen hard bij `DATA_PHASE` (renderer); de rauw (`roar`) is voor elke fase dezelfde.
- Duinen schuiven onder de wachter door (`layDune` slaat zijn voetafdruk niet over): verticale stapjes van 1/8 blok elke 5 ticks.

### 2.9 Ritme (middel, ontwerpkeuze)
- Vaste cadans (aanval + 30 ticks), alle aanvallen stilstaand, 1,5 s "dode tijd" waarin hij alleen staat of loopt. Met leash 7,5 staat
  hij bij een speler aan de rand gewoon te idlen tot de volgende worp. Leest als een geschutstoren, niet als een schildwacht.

### 2.10 Secundaire beweging los van het lichaam (laag-middel)
- Schijf, scherven, mantel en zandwervel lopen op een vaste 24-s-loop; reageren niet op lopen, draaien, klappen of treffers.
- Geen trefferreactie (knockback-weerstand 1, alleen rode flits). Geen stof op voetstappen, landen of knielen.

---

## 3. Verbeterplannen

Omvang: S ≤ ½ dag, M 1–3 dagen, L > 3 dagen. "Gedeeld" = beter in `SealWarden` voor alle vier de wachters (afstemmen met m0/m1).

### 3.1 Snel (S)

| ID | Wat | Waar | Omvang | Server/client |
|---|---|---|---|---|
| S1 | Actiemoment = beeldmoment. Óf ACTION-transition 4 → 0 (alle aanvallen beginnen toch in `at_rest`), óf `hit += ACTION_BLEND + 1` in de timings. Plus een unit-test die `SunWardenTimings` tegen de keytijden in de JSON legt. | `SunWarden.java:384`, `SunWardenTimings.java`, `SunWardenAttackGoal.java:57` | S | server-timing of client-controller; geen packets. **Gedeeld** |
| S2 | Lichaam = yRot aan beide kanten (`tickHeadTurn` → `yBodyRot = getYRot()`, zoals `TheLostKeeper.java:180-193`); alle draaien via yRot met één snelheidsbegrenzer. | `SunWarden` of `SealWarden` | S | gedeelde entity-code, geen clientclasses. **Gedeeld** |
| S3 | Aanval claimt `MOVE` + `LOOK` (of move-goal `canUse` = niet aan het aanvallen). Beweging tijdens aanvallen alleen nog als bewuste root motion (M4). | `SunWardenAttackGoal.java:22`, `SunWardenMoveGoal.java:26` | S | server |
| S4 | Orb op de hand en op het loslaatframe: offset (yaw-frame) ≈ 4,6 opzij, 5,6 hoog, 4,4 vooruit (laat de generator dit punt per release-frame printen en als constante wegschrijven). | `SunAttacks.java:154-155` | S | server |
| S5 | Geluid op contact: tick 0 een stenen kraak/inademing, `hit−3` een zwiep, `hit` de klap. Beter: GeckoLib-geluidskeyframes (`sound_effects` + `setSoundKeyframeHandler`, client) zodat geluid exact op de pose valt. | `SunAttacks.java:65-72`, `animations.py` | S | server of client |
| S6 | Geen stop vóór een nieuwe trigger: bij stun/fase direct `stagger`/`phase_x` triggeren; GeckoLib overgangt dan vanuit de *huidige* pose. Alleen stoppen als er niets volgt. | `SunWardenAttackGoal.java:71-81`, `SealWarden.java:156-164` | S | server (packets). **Gedeeld** |
| S7 | Duinen sparen de voetafdruk (r ≈ 2,5 rond de wachter) en laten een voor met zandspray achter: geen verticale schok, wel secundaire beweging. | `SunArenaChanges.java:107-122` | S | server |
| S8 | Opstaan na stun: server houdt `mayAttack` nog 20 ticks dicht na het einde (strafvenster) en triggert `rise`. | `SealWarden.java:272-276`, `SunWarden` | S | server |

### 3.2 Animatie-authoring (M)

**M1 — Generator v2** (`tools/textures/sun_warden_animations.py`, client-assets). Aanbevolen: de generator blijft de bron
(deterministisch, al FK aanwezig); Blockbench alleen als kijkdoos (de generator schrijft al een `.bbmodel`; voeg de animaties toe).
1. **Euler-continuïteit:** per bone de equivalente Euler-oplossing kiezen die het dichtst bij de vorige key ligt (unwrap); grote
   rotaties (> 60° per segment) via quaternion-slerp in tussenkeys (elke 1–2 ticks) bakken. GeckoLib interpoleert alleen per as.
2. **Easing per key** i.p.v. overal `catmullrom`: GeckoLib 4.9.3 leest `{"vector": [...], "easing": "...", "easingArgs": [...]}`
   (bytecode `BakedAnimationsAdapter`, 31 types incl. `easeInBack`, `easeOutQuart`, `easeOutBack`, `easeOutElastic`, `step`). De easing
   hoort bij de *eind*-key van een segment. Anticipatie `easeInOutSine`, klap `easeOutQuart`/`easeOutExpo`, settle `easeOutBack`, echte
   hold = twee gelijke keys met `linear`.
3. **Overlap:** per keten een tijdverschuiving: body 0, torso +1, schouder +2, onderarm +3, glaive +4 ticks (en omgekeerd terug);
   mantel en scherven +4…+8 met overshoot.
4. **Geplante voeten (IK):** analytische 2-bone IK (heup 78 px, dij 28, scheen 50): bij elke `body`-translatie/rotatie de been- en
   scheenhoeken zó oplossen dat de voet op y=0 blijft, behalve in bewuste stappen.
5. **Lint** (draait bij elke generatie, faalt hard): Euler-sprong > 90°/segment, voet < −0,05 of zwevend > 0,1 blok in standfase,
   glaivepunt-boog en -hoogte op het hit-frame, en `SunWardenTimings` = keytijden. De scripts uit dit onderzoek zijn hiervan het begin.

**M2 — Bestaande aanvallen herschrijven** met M1: torso-twist met het juiste teken, kling laag (punt ≤ 1,5 blok op het hit-frame,
steel 30–35° naar beneden, knieën gebogen via IK), vrije arm als tegenwicht, onderarmen "ademen" en spannen mee (hart blijft bedekt).

**M3 — Lopen opnieuw** (client): stand 60 % / zwaai 40 %; contact (bekken laagst: −L(1−cos θ) ≈ −6 px), doorzakken + stof + dreun,
passing (bekken hoogst, zwaaivoet 0,6–0,8 blok los), bekkenrol 3° naar het standbeen, torso-tegenrotatie ±5°, bovenarmen ±8°
tegen de benen in (glaive-arm ±4° met glaive-veer), onderarmen ±3° met 2 ticks vertraging, hoofd gestabiliseerd. Stap ≈ 2,5–3 blok.
Afspeelsnelheid gekoppeld aan echte grondsnelheid (`setAnimationSpeedHandler`: v_horizontaal / v_ontwerp, geklemd 0,6–1,4) in een
eigen LOCOMOTION-controller, zodat idle/stun niet meeversnellen. Geluids- en particle-keyframes op de contactframes.

**M4 — Root motion** (server): per aanval een tabel `deltaMovement` per tick die past bij de stap in de animatie (sweep 1,2 blok
vooruit in ticks 19–23; lunge 4 blok in 4 ticks). Leash en zuilen respecteren (botsing = stap afbreken).

**M5 — Procedurele clientlaag** (`client/entity/warden/sun/SunWardenModel extends DefaultedEntityGeoModel`, `setCustomAnimations`;
alleen client, server laadt hem nooit). Nodig omdat GeckoLib per bone overschrijft (de laatste controller wint) en niet optelt:
- head-look additief op de geanimeerde hoofdrotatie: yaw = netHeadYaw (±30° geklemd), pitch = headPitch (0…35° omlaag). De data is
  al gesynct (yHeadRot/xRot van de LookControl); niet `turnsHead=true` gebruiken, dat overschrijft de hoofd-keys.
- trefferreactie: bij `hurtTime` 10 → torso +3° pitch, glaive 2° tril, 6 ticks uitdempen; harttreffer → onderarmen schrikken 6° open.
- mantel als veer-demper per bone, gevoed door yaw-snelheid en voorwaartse snelheid (sleept bij lopen, zwiept na de sweep).
- schijf draait 3× sneller tijdens `storm_call` (AMBIENT-snelheid), zandwervel schaalt met snelheid.

**M6 — Fasewissels gechoreografeerd:** textuur- en schijfwissel op het slag-/breukframe in plaats van op tick 0. Eenvoudigst: de
client telt ticks sinds `DATA_PHASE` veranderde (zoals `wakeAge`) en wisselt pas op frame 22 resp. 18; de schijfscherven vliegen weg in
de animatie (positie/rotatie/schaal → 0) zodat het verbergen onzichtbaar is. S–M, client.

**M7 — Nieuwe animaties** (namen voorstel; lengtes in ticks):

| Naam | Lengte | Controller | Keyframe-idee |
|---|---|---|---|
| `turn_l` / `turn_r` | 16 | LOCOMOTION | twee schuifelstappen per ~40°: voet op 0–4, draai 4–10, neerzetten 10 + dreun; bij yaw-snelheid > 1,5°/tick zonder lopen |
| `walk` (nieuw) | 56–64 loop | LOCOMOTION | zie M3 |
| `sweep` (nieuw) | 48 | ACTION | zie §4 fase 1; laag maaien, twist naar glaive-kant, hold 14–20, klap 20–25, sleep door het zand 25–34 |
| `sweep_return` | 30 | ACTION | combo vanuit de follow-through-pose: onderarmen duwen de glaive terug (backhand), alleen fase 2+ |
| `throw` (nieuw) | 40 | ACTION | 0–8 zand scheppen van de vloer (zandstroom omhoog), 8–14 orb groeit 1 → 1,6, 14–18 hold, 19 los (orb-schaal 0 exact op 19), glaivevoet geplant |
| `spikes` (nieuw) | 44 | ACTION | 0–12 tweehandig heffen (punt ~20 blok: mooi silhouet, houden), 12–18 knieën in (IK), 20 klap + elastische natril 20–24, 26–34 glaive uit de grond (traag → snel), 34–44 rechten |
| `storm_call` | 60 | ACTION | houden; hoofd 30 achterover, dan vooruit; onderarmen synchroon met GUARD |
| `stagger_in` | 14 | ACTION | weg van de golf: torso 12° terug, één stap achteruit, op 14 op één knie (eindigt exact op frame 0 van `stunned`), stof + dreun |
| `rise` | 20 | ACTION | glaive als kruk planten 0–6, opduwen 6–16, settle 16–20 |
| `phase_2` "duinbreuk" | 60 | ACTION | zie §4 |
| `phase_3` "zonnebreuk" | 60 | ACTION | zie §4; `disc_break`-scherven vliegen uit, schaal 0 op 18 |
| `rear_strike` | 36 | ACTION | speler > 40 ticks in de rugkegel (>120°): hoofd draait eerst 0–6, onderarm-backhand of glaivevoet naar achter, klap 14–17 |
| `lunge_sweep` | 50 | ACTION | alleen fase 3: hurken 0–16, uitval 16–22 met 4 blok root motion, lang herstel 22–50 |

### 3.3 Ritme en AI (L, sparren)
Variabele pauze (10–25 ticks), combo's in fase 2+, rugaanval, uitval in fase 3, herpositioneren tijdens de pauze (stappen/draaien in
wachthouding) in plaats van stilstaan. Draaisnelheid ±4°/tick lopend en 6°/tick in de opbouw (een sprintende speler op 4 blok haalt
~80°/s, dus de rug blijft bereikbaar; daarom de rugaanval).

---

## 4. Ideale choreografie per fase (voorstel, ticks; S1 toegepast: animatietick = servertick)

Richtwaarden voor deze grootte: telegraph ≥ 16 (fase 1) … ≥ 12 (fase 3), actief 2–5, herstel ≥ 15 met een duidelijk strafvenster.

### Fase 1 — De wacht (tempo 1,0, statig)
| Beweging | Telegraph | Actie | Herstel | Notities |
|---|---|---|---|---|
| Glaivezwaai | 0–6 voeten planten + één draaistap (≤ 6°/tick); 6–14 glaive laag naar achter, torso twist naar de glaive-kant, onderarmen spannen, vlammenboog vanaf 6, volgen tot 14; 14–20 hold (1 px tril, inademgeluid op 16) | 20–25: heup 20, torso 21, schouder 22, glaive 23; stap 1,2 blok (19–23); schade in 3 sectoren: 22 glaive-kant, 23 midden, 24 overkant; klap + stof 23 | 25–34 doorzwaai tot +70°, punt sleept door het zand; 34–40 zware hold (straf); 40–48 terug in wacht (`easeOutBack`) | volgende keuze ≥ 48 + pauze 10–25 |
| Zandvuist | 0–8 schep, 8–14 orb groeit + arm naar achter, 14–18 hold (orb pulseert) | 19 los vanuit de hand | 20–38 doorzwaai laag, terug | glaivevoet geplant, onderarmen dicht |
| Zandpieken | 0–12 tweehandig heffen, borrelen vanaf 0, 12–18 knieën in, 18–20 hold | 20 klap: pieken + dreun + stofring; 20–24 natril | 26–34 glaive uit de grond, 34–44 rechten | pieken staan 30 |
| Lopen/draaien | draaistap bij > 30° verschil; optrekken 12, afremmen 8 ticks | — | — | nooit draaien zonder voetbeweging |
| **Fase 1→2 "duinbreuk"** (60) | 0–8 stagger vanuit de huidige pose (geen stop); 8–22 op één knie, glaive omhoog | 22 glaive in de vloer: stofgolf, textuur → p2 op dít frame, duinen starten vanuit dit punt, zuilwaarschuwing start | 22–40 zand stroomt uit de scheuren; 40–60 opstaan, armen open, rauw op 44 | onkwetsbaar 0–60 |

### Fase 2 — De duinen stijgen (tempo ~1,15: telegraphs −15 %)
| Beweging | Telegraph | Actie | Herstel | Notities |
|---|---|---|---|---|
| Zwaai + terugslag | 0–17 | 17–22 | combo: als het doel nog voor hem staat `sweep_return` 22–28 telegraph (kort, leesbaar als vervolg), 28–31 klap, 31–52 herstel; anders herstel als fase 1 | |
| Duinslag (spikes-variant) | 0–18 | 18 klap; pieken lopen in een lijn naar het doel, 1 blok/tick | 20–40 | leesbaar op afstand |
| Stormroep | 0–16 armen omhoog, hart open op 4, schijf ×3, wervel groeit; 16–30 zwellen, volgen uit | 30–33 windstoot | 33–60 armen omlaag, hart open tot 60 | het strafvenster van de fase |
| Dauwgolf-stun | — | 0–14 `stagger_in` weg van de golfbron, knie op 14 (dreun, stof) | 14–80 kniel (hart laag), 80–100 `rise`, aanvallen vanaf 100 | |
| Rugaanval | 0–6 hoofd draait, 6–14 onderarm/glaivevoet naar achter | 14–17 | 17–36 | pas na > 40 ticks in de rugkegel |
| **Fase 2→3 "zonnebreuk"** (60) | 0–10 grijpt naar de schijf, schijf trilt (2 px) | 10–18 schijf breekt, scherven vliegen; 18 beide ogen wit (textuur p3) + flits | 18–40 armen gespreid; stormmuur begint op 40 te kruipen; 40–60 rauw | onkwetsbaar 0–60 |

### Fase 3 — De storm kruipt in (tempo ~1,3, wanhoop)
| Beweging | Telegraph | Actie | Herstel | Notities |
|---|---|---|---|---|
| Zwaai | 0–14 | 14–19 | 19–40 | pauze 5–15 |
| Uitval-zwaai | 0–16 hurken, glaive terug | 16–22 met 4 blok root motion | 22–50 (lang: straf) | alleen als de leash het toelaat |
| Zandvuist | 0–12 | 13 | 14–30 | |
| Wachthouding | onderarmen half open (hart bloot), trillen; mantel gerafeld en wilder | | | |
| Dood (60) | stagger 0–8, knie 8–22, voorover over de glaive 22–45, zinken 45–60 (bestaand, goed) | | | |

---

## 5. Het hoofd beter leesbaar maken (kort)

Gemeten: ogen op 9,9 blok (idle), 7,1 blok geknield. Vanaf een speleroog op 4 / 6 / 8 / 10 / 14 blok afstand staan de ogen op
69° / 58° / 49° / 42° / 32° elevatie; het verticale gezichtsveld (FOV 70) reikt 35° omhoog. **In melee is het gezicht buiten beeld**,
en wie omhoog kijkt ziet de onderkant van de kin. Helm 21 px breed op schouders van ~92 px (23 %), met een schijf van Ø 85 px erachter;
het gezicht zit 5–7 px achter de borstvoorkant en de schouderrichel (30 px diep) dekt de kin af; vizier en ogen zijn reliëfs van 0,8 px.

1. **Head-look** (M5): het gezicht draait en kantelt naar de speler. Grootste winst per regel code.
2. **Buig-momenten in de choreografie:** in de opbouw van de sweep en de pieken het hoofd 25–30° omlaag met oplichtende ogen (de
   telegraph via de blik); de stun-kniel 6–8 px dieper zodat de ogen rond 5–6 blok komen; de fase-rauw naar de spelers toe in plaats van
   achterover (nu leunt het hoofd 1,2 blok naar achteren).
3. **Model:** helm +25–30 % (≈ 27 px breed), 4–6 px naar voren, kam/zonnekroon die boven de schijfring uitsteekt (silhouet), vizier als
   echte gleuf van 2–3 px diep met donker interieur, ogen erin en groter (6 × 3 px), in fase 3 een zwakke particle-gloed bij de ogen.
4. **Waardecontrast:** helm donkerder (geschroeid/houtskoolpalet) zodat donkerste vlak + helderste ogen samenvallen; donker hart van de
   schijf direct achter het hoofd (negatieve ruimte).

**Kolossenhoofden** (tempel, scope `structures` → backlog): nu een massief 5×5 blok `CHISELED` met twee `LAMP`-ogen, hetzelfde
materiaal als het lijf (`temple/sun/SunTempleShape.java:582-584`). Voorstel: donkerder helmmateriaal, T-vizier als 1 blok diepe gleuf,
ogen één blok terugliggend achter de gleuf, wenkbrauwrichel van treden/slabs, kam van 2–3 blok die de halo raakt, wangstukken (7 breed).

---

## 6. Risico's en haalbaarheid (MC 1.21.1 / GeckoLib 4.9.3)

- GeckoLib telt niet op: de laatste controller die een bone keyt wint. Lagen (LOCOMOTION / ACTION / GUARD / AMBIENT) moeten dus
  disjuncte bones keyen, of de ACTION-animatie keyt bewust ook de benen (stap, kniel). Additieve dingen (head-look, treffer, mantel)
  alleen procedureel in `setCustomAnimations` (client).
- Alleen Euler-interpolatie per as: grote rotaties altijd laten bakken (M1); anders blijven flips terugkomen.
- Root motion: botsingen met zuilen en de leash; houd stappen kort en breek af bij botsing. Server-autoritatief, client volgt via
  positie-lerp (`updateInterval(2)`, lerp 3 ticks): vloeiend genoeg.
- Draaicap maakt de rug bereikbaar; dat is gewenst, maar vraagt een rugaanval of de baas wordt te makkelijk.
- Dedicated server: alle nieuwe clientcode in `client/`; `SunWardenModel` alleen via de renderer. S2/S3/S5/S6/S8 zijn servercode zonder
  clientclasses.
- Gedeelde fixes (S1, S2, S6) raken alle wachters; doe ze één keer in `SealWarden` en test alle vier.
- Verificatie in-game: `/tick freeze` + `/tick step` (vanilla sinds 1.20.3) om frame voor frame klap vs. schade te zien; F3+B voor
  hitbox en kijkrichting. Mijn FK-metingen gebruiken de conventies van de eigen generator (dezelfde als zijn preview); de tekenfout
  van de torso-twist eerst in-game bevestigen voor er geherschreven wordt.

## 7. Open vragen voor de sparring

1. Sweep laag (maaien op grondhoogte, past bij de vloerboog) of hoog (springen helpt)? Advies: laag.
2. Mag de wachter root motion gebruiken (stap, uitval), ook als hij daarmee kort over de leash gaat?
3. Combo's en een rugaanval in fase 2/3, of blijft hij de statige schildwacht met losse slagen?
4. Hit-stop en lichte camera-schok bij zware klappen (clienteffect via payload)?
5. Bron van waarheid voor animaties: generator v2 (advies) of Blockbench met de hand?
6. S1/S2/S6 meteen voor alle vier de wachters in `SealWarden`?
7. Hoofd: model aanpassen (geo + textuur opnieuw genereren) of eerst alleen head-look + buig-momenten?

## Bronnen

- Code (worktree `f4-wint`): `entity/warden/sun/*`, `entity/warden/SealWarden.java`, `client/entity/warden/sun/SunWardenRenderer.java`,
  `config/WardensConfig.java`, `temple/sun/SunTempleShape.java`, `tools/textures/sun_warden_animations.py`, `tools/textures/sun_warden_model.py`,
  `assets/corruptedadventure/{animations,geo}/entity/sun_warden.*.json`, plaat `docs/design/img/zegelwachter-grens2-3-de-zonnewachter.png`,
  screenshots `build/test/shots/wint-report/sun_warden-*.png`.
- GeckoLib 4.9.3 (`geckolib-neoforge-1.21.1-4.9.3.jar`, bytecode met `javap`): `AnimationController.process` (transition vóór start),
  `EasingType$CatmullRomEasing` en `BakedAnimationsAdapter.addSplineArgs` (echte spline met buurkeys), `easing`/`easingArgs` per key,
  `GeoAnimatable.getBoneResetTime` = 5, sound-/particle-/instruction-keyframe-handlers.
- Vanilla 1.21.1 (NeoForge 21.1.252 sources-jar): `BodyRotationControl.clientTick`, `MoveControl.java:99` (90°/tick), `Mob.tickHeadTurn`,
  `Mob.getMaxHeadYRot` = 75, `Mob.serverAiStep` (goals → move → look), `Mob.setSpeed` (zza = speed).
- Metingen: eigen FK-scripts (buiten de repo) op basis van de generator + GeckoLib-Catmull-Rom; niet in-game gemeten.
