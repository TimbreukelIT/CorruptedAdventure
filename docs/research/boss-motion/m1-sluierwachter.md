# Boss-motion m1 — De Sluierwachter (`the_veil_warden`, grens 1→2)

Onderzoek 2026-12-09 · alleen lezen, branch `f4/warden-veil` (worktree `P:/Projecten/Java/wt/f4-w1`, HEAD `f4a7ec05`).
Paden hieronder zijn relatief aan `src/main/java/nl/timtoys/corruptedadventure/` tenzij anders vermeld; `py:` =
`tools/textures/veil_warden_animations.py` (de generator van `the_veil_warden.animation.json`).
Niets is in-game bekeken (geen Minecraft gestart): alles volgt uit code, assets en de gedecompileerde bibliotheken.

## Samenvatting

1. **De loopanimatie speelt nooit.** `travel()` zet `deltaMovement` elke tick op nul (ook op de client), en GeckoLibs
   `isMoving()` kijkt juist naar `deltaMovement`. De ridder van 9,5 blok glijdt dus in idle-houding over de vloer.
2. **Elke slag komt visueel ~4 ticks (+ ping) ná de schade.** GeckoLib speelt eerst 4 ticks overgang (controller
   `attack`) en start de clip pas dáárna; de servertimings in `VeilAction` gaan uit van clip-tijd 0 = actiestart.
3. **Alle keyframes zijn lineair** (`py:12`). Er is geen ease-in/out, geen anticipatie, geen overshoot en geen hitstop.
4. **De draairichting is houterig.** De server zet de yaw met een sprong; als hij stilstaat draait het lichaam op de
   client pas na 10+10 ticks mee (vanilla `BodyRotationControl`, tot 75° achterstand). De slagrichting ligt vast op t0.
5. **De beweging is aan/uit**: van 0 naar 3,2 blok/s en terug in één tick, er is geen hysterese bij 4,5 blok en geen
   root motion (stoot en slam blijven ter plaatse).
6. **De secundaire beweging is stijf.** De mantel opent in alle aanvallen als één paraplu (alle 24 slippen tegelijk,
   lineair), de lantaarn is star meegekeyed en de gebroken zegelkrans springt elke 6 s 90° terug (idle-loop).
7. **Fasewissels en het verdwijnen in de mist "poppen"**: staf, lantaarn en zegel verdwijnen op t0, de mist-alpha
   wisselt binair tussen 1 en 0,45, en na het verdwijnen glijdt hij 3 ticks zichtbaar naar zijn nieuwe plek.
8. De meeste fixes zijn **S/M en client-only of puur servertiming**. Er zijn geen nieuwe pakketten nodig; dedicated-veilig.

---

## 1. Bewegings- en aanvalsinventaris

Basisgetallen: `movementSpeed` 0,23 (`config/WardensConfig.java:31`) → glijden `0,23 × 0,7` = **0,161 blok/tick = 3,2 blok/s**,
fase 3 × `ragePaceFactor` 1,35 = **4,35 blok/s** (`entity/warden/veil/VeilFight.java:284-290`). Entity-type
`updateInterval(1)`, de client interpoleert elke positie/yaw over **3 ticks** (`registry/ModVeilWarden.java:25`; vanilla
`ClientPacketListener` → `lerpTo(...,3)`). Controllers: `main` (transitie **8** ticks) en `attack` (transitie **4** ticks)
(`entity/warden/veil/TheVeilWarden.java:324-335`).

| Beweging / aanval | Trigger (server) | Animatie (clip) | Duur: server impact/lengte · clip | Sync | Bestand:regel |
|---|---|---|---|---|---|
| Naderen (glijden) | `idle()`: doel > `CLOSE` 4,5 blok → `setPos` 0,161 b/t; óók tijdens de pauze na een aanval | bedoeld `walk` (loop 2,4 s), **speelt nooit**; feitelijk `idle` (loop 6,0 s) | continu; geen versnelling/remmen | positie elke tick + 3-tick lerp; `deltaMovement` altijd 0 | `VeilFight.java:111-113, 284-290`; `TheVeilWarden.java:158-162, 327` |
| Draaien | `face()` zet `yRot`, `yBodyRot`, `yHeadRot` direct, elke idle-tick en elke actietick | geen | — | yaw/hoofd via pakketten (lerp 3 t); `yBodyRot` rekent de client zelf uit (`BodyRotationControl`); `turnsHead=false` | `VeilFight.java:88, 109, 300-305`; `VeilWardenRenderer.java:41` |
| Veeg (`SWEEP`) | afstand ≤ 8 (fase 1: 2 van de 3 beurten) | `sweep` 2,2 s | 24/44 · clip-impact 1,2 s → **visueel t28** | GeckoLib-triggerpakket (alleen huidige watchers) + `DATA_ACTION` | `VeilAction.java:11`; `VeilFight.java:128-145, 168, 184-191`; `py:128-140` |
| Stoot (`THRUST`) | afstand 8–11,5, of elke 3e beurt | `thrust` 1,8 s | 20/36 · clip 1,0 s → **t24** | idem | `VeilAction.java:13`; `VeilFight.java:192-199`; `py:143-151` |
| Lantaarnflits (`FLASH`) | elke ≥ 200 t, ≤ 15 blok, zichtlijn | `flash` 2,4 s | 30/48 · clip 1,5–1,6 s → **t34–36** | idem | `VeilAction.java:15`; `VeilFight.java:200-209`; `py:154-164` |
| Oplossen (`DISSOLVE`, fase 2) | fase 2, na de pauze | `dissolve` 1,0 s, hold | 20/20; renderer-alpha 1→0 lineair over 20 t | trigger + `DATA_ACTION`; `DATA_VEILED` op t20 | `VeilFight.java:227-230`; `VeilWardenRenderer.java:65-67`; `py:167-173` |
| Verborgen (`HIDDEN`) | 40 t (`hiddenTicks`) | geen (dissolve blijft hangen) | 40 | blijft onzichtbaar op de plek van het oplossen | `VeilFight.java:247-256` |
| Slag uit de mist (`STRIKE`) | na `HIDDEN`: `setPos` naast de prooi **en** `veiled=false` in dezelfde tick | `strike` 2,0 s | 24/40 · clip 1,2 s → **t28**; alpha 0→1 in 8 t; mist dunner tot t24 | positie (lerp 3 t) + data in dezelfde tick | `VeilFight.java:251-255, 262-282`; `VeilWardenRenderer.java:68-70`; `VeilMistFog.java:61`; `py:176-186` |
| Nablijven (linger) | 50 t na de strike, glijdt mee naar de prooi | `idle` op alpha 0,45 | 50 | — | `VeilFight.java:243` |
| Slam (fase 3) | afstand ≤ 9, om de beurt met de veeg | `slam` 4,0 s | 24/80; core-hitbox laag van t24 tot t68 (sprong) · clip 1,2–3,4 s → **t28–t72** | trigger + `DATA_ACTION` | `VeilAction.java:23`; `TheVeilWarden.java:277-289`; `py:189-208` |
| Fasewissel | HP-drempel → `phase_shift` | `phase_shift` 3,0 s | 60 t (`PHASE_TICKS`) · clip t4–t64 | trigger; `DATA_PHASE` direct → bones/textures wisselen op t0 | `TheVeilWarden.java:203-210`; `SealWarden.java:292-303`; `VeilWardenRenderer.java:104-106, 147-150` |
| Ontwaken | arena vol → `WAKING` 80 t | `main` → `awaken` 4,0 s (hold) | 80 · clip t8–t88 (afgekapt op t80); steentextuur weg op t44 | state-gedreven (`DATA_STATE`) | `TheVeilWarden.java:36, 165, 326`; `VeilEffects.java:35-56`; `py:223-235` |
| Dood | `die()` | `slump` 3,0 s, hold | 90 t, dan `remove` + vanilla-poef (event 60) | trigger | `TheVeilWarden.java:220-228`; `SealWarden.java:392-398`; `py:238-250` |
| Instorting (fase 3) | start op fase-3-begin | geen (blokken) | waarschuwing 40 t, val 18 t | blokupdates | `VeilCollapse.java:23-58` |

**Secundaire beweging nu:**
- Mantel: in idle en walk een golf met fasevertraging per slip en segment (`py:51-65`, goed opgezet). In elke aanval
  vervangt `mantle_burst` dat door **dezelfde lineaire keys voor alle 24 slipbones**, alleen geschaald per diepte
  (`py:68-76`). Er is geen vertraging naar beneden en geen reactie op glijden of draaien.
- Lantaarn: hangt als kind aan de staf (pivot bovenaan de staf). Idle zwaait hij ±4° over 6 s; in `thrust` en `flash`
  draait hij exact tegen de staf in (−140°/+140°), dus star "vastgelijmd" (`py:150, 160`). Er is geen slinger.
- Zegelkrans: in de geo een ring van 18°-segmenten met een **gat** van 3 segmenten (108–144°), dus asymmetrisch. Idle
  draait hem 0,25 slag per loop van 6 s (`py:79-82, 109`). Bij elke herstart van de loop **springt hij 90° terug**.
  In walk is dat 36° per 2,4 s.
- Veiltextuur: geanimeerd (frametime 4, interpolate). Dat is de enige continue "stof"-beweging, en die werkt.

---

## 2. Oorzaken van de stroefheid, gerangschikt op impact

Feiten met bron; afleidingen staan erbij als *(afleiding)*.

**O1 — Loopanimatie speelt nooit (zeer hoog).**
`TheVeilWarden.travel()` doet `setDeltaMovement(Vec3.ZERO)` (`TheVeilWarden.java:158-162`). `travel()` draait ook op de
client (vanilla `LivingEntity.aiStep`, regel ~2821 in de 1.21.1-bron). GeckoLib 4.9.3 `GeoEntityRenderer` bouwt
`isMoving = avgVelocity(getDeltaMovement()) >= motionThreshold && limbSwingAmount != 0` (gedecompileerd, rond regel
203-207). Dus is `state.isMoving()` in de `main`-predicate (`TheVeilWarden.java:327`) altijd false. *(Afleiding)*: de ridder
schuift als beeld over de vloer. De walk-clip met zijn mantel-lift is nooit te zien geweest.

**O2 — De slag landt vóór het zwaard (hoog).**
GeckoLib `AnimationController.process`: in `TRANSITIONING` worden de bones over `transitionLength` ticks naar frame 0
geblend. Pas als `adjustedTick >= transitionLength` gaat de controller naar `RUNNING` en zet hij de tijd op 0
(gedecompileerd, regels ~265-269). De clip loopt dus 4 ticks (attack) of 8 ticks (main) achter op de server. `VeilAction`
is precies op clip-tijd afgesteld (`VeilAction.java:4-5`), dus de schade valt **4 ticks + halve ping** vóór het zichtbare
raakmoment (~250 ms bij 50 ms ping). *(Afleiding)*: "ik werd geraakt voordat het zwaard er was" voelt stroef en oneerlijk.
Hetzelfde geldt voor de core-hitbox van de slam (springt op t24, model op t28) en de mist die dunner wordt
(`VeilMistFog.java:61`).

**O3 — Lineaire keyframes, geen animatieprincipes (hoog).**
`keys()` schrijft kale arrays (`py:25-26`); de docstring zegt "Keyframes are linear" (`py:12`). GeckoLib 4.9.3 ondersteunt
per keyframe `"easing"` + `"easingArgs"` en Blockbench' `"lerp_mode"` (gedecompileerde `BakedAnimationsAdapter` ~151-154,
195-199; `EasingType`: `easeInOutSine` … `easeOutBack`, `easeInExpo`, `catmullrom`). *(Afleiding)*: elke zwaai heeft een
constante hoeksnelheid. De veeg draait 110° romp in 7 ticks lineair zonder aanloop, zonder doorzwaai en zonder
hitstop. Herstel is een lineaire terugval naar rust.

**O4 — Draaien: sprongen op de server, traag lichaam op de client (hoog).**
`face()` zet de yaw in één tick (`VeilFight.java:300-305`). Op de client wordt `yBodyRot` (wat GeckoLib tekent,
`GeoEntityRenderer` regel ~160; `turnsHead=false`) door vanilla `BodyRotationControl` bepaald. Tijdens bewegen geldt
lichaam = `yRot`, dus een 3-tick whip. Bij stilstand draait het lichaam pas mee als het hoofd >75° voorloopt, en pas na
**10 ticks stabiel hoofd over nog 10 ticks** naar voren (`BodyRotationControl` 15°/10/10; `Mob.getMaxHeadYRot()` = 75).
De wachter staat stil binnen 4,5 blok en tijdens elke aanval. *(Afleiding)*: als je om hem heen loopt hangt hij tot 75°
achter en schuift dan in één keer bij. Bij een aanval die vlak na een draai start, wijst het model 10–20 ticks de
verkeerde kant op terwijl de telegraph-boog al goed ligt. De slagrichting ligt vast op t0 (`VeilFight.java:148`): geen
tracking, dan een robotachtige commit.

**O5 — Voortbeweging aan/uit (middel-hoog).**
Direct 3,2 blok/s, direct 0 (`VeilFight.java:111-113`). Er is geen hysterese op `CLOSE` 4,5, dus *(afleiding)* stop-start-
jitter als de speler net rond 4,5 blok beweegt. Een aanval kan tijdens het glijden starten (bereik tot 11,5), en dan
staat hij in één tick stil. De stoot (12,5 blok bereik) en de slam doen geen stap: er is geen root motion. Het
voetstuk (|x|,|z| < 1,5) geeft een **sprong van 1 blok in y** (`VeilFight.java:296`). In fase 3 glijdt hij bewust op
vloerhoogte boven de ingestorte strook (`TheVeilWarden.java:28-29`): een stalen ridder die in de lucht staat.

**O6 — Mantel, lantaarn en krans zonder naslingering (middel).** Zie §1. De mantel heeft geen follow-through en
reageert niet op snelheid of draaien. De lantaarn heeft geen slinger. De krans springt 90° per 6 s.

**O7 — Fasewissels en mist "poppen" (middel).**
- `DATA_PHASE` wisselt op t0. Daardoor worden `seal_plate` en `staff` (+ lantaarn als kind) **meteen** verborgen
  (`VeilWardenRenderer.java:104-106`) en wisselt de crack-textuur direct (`:147-150`), terwijl het scheurmoment in de clip
  op 1,2 s ligt (`py:211-220`). Het glasgeluid en de END_ROD-burst klinken ook op t0 (`VeilEffects.java:58-67`).
- `alpha()` is binair: 0,45 buiten en 1,0 binnen sokkellicht, per frame (`VeilWardenRenderer.java:64, 74-80`). Dat
  geeft een pop bij de fasewissel én bij elke rand van een lichtcirkel. De mistfog zelf eased wel (0,04/tick,
  `VeilMistFog.java:32, 53`).
- De core-hitbox springt tussen staan en gebukt (`TheVeilWarden.java:277-289`).

**O8 — Verschijnen uit de mist (middel).** Teleport en zichtbaar worden gebeuren in dezelfde tick
(`VeilFight.java:252-255`). *(Afleiding)*: de client lerpt 3 ticks van de oplosplek naar de nieuwe plek terwijl de alpha
al oploopt (0→1 in 8 t), plus een yaw-zwiep. Je ziet dus een geest die wegschiet. Er is geen aankondiging op de
verschijnplek. De plaat zegt "lantaarn: zijn licht verraadt hem in de mist"; dat wordt nu niet gebruikt terwijl hij
verborgen is.

**O9 — Walk-clip past niet bij de snelheid (latent, wordt zichtbaar zodra O1 is opgelost).** Beenlengte 56 px = 3,5 blok
(geo: heup-pivot y 56), zwaai ±18° → ~2,2 blok per stap, 2 stappen per 2,4 s ≈ **1,8 blok/s**. Glijden gaat 3,2 (fase 1-2)
en 4,35 blok/s (fase 3), dus **voetglijden ×1,8 / ×2,4**. Walk-krans: 36°-sprong per loop.

**O10 — Overgangen tussen controllers (middel, latent).** Na een getriggerde clip gaat `attack` naar `STOP` en geeft hij
de bones zonder blend terug aan `main`. Elke clip eindigt in rust (0,0,0), dus *(afleiding)* er komt een pop naar de
idle/walk-pose (torso 6°, mantel 7–13° zodra walk werkt). Bij het ontwaken zorgt de 8-tick-blend dat de mantel van het
stenen beeld al flappert vóór de steen springt (clip-mantel opent op 1,6 s = t40 incl. blend; steen weg op t44).

**O11 — Klein (laag).** Er is geen schrikreactie bij een treffer (alleen rode overlay). De dood eindigt met een vanilla-poef
op t90 in plaats van oplossen in mist. Wie mid-aanval in beeld komt, mist de clip: het triggerpakket gaat alleen
naar huidige watchers (`SealWarden.java:569-594`).

---

## 3. Verbeterplannen

Omvang: S ≈ ≤ ½ dag, M ≈ 1–2 dagen, L ≈ 3+ dagen. "Server" = gameplaylogica (deterministisch, geen extra pakketten).
"Client" = alleen in `client/` of assets; een dedicated server laadt het nooit.

### P1 — Loopanimatie laten spelen (S, client) → O1
- **Snel:** in de `main`-predicate `state.getLimbSwingAmount() > 0.15F` gebruiken in plaats van `state.isMoving()`.
  `limbSwingAmount` komt uit `walkAnimation`, en dat werkt `travel()` via `calculateEntityAnimation(false)` op de client
  al goed bij (de gelerpte positie). Eén regel in `TheVeilWarden.java:327`.
- **Netjes (samen met P5):** de glijsnelheid als echte `deltaMovement` zetten en `travel()` die niet meer laten nullen.
  Dan kloppen `isMoving`, `query.ground_speed` en vanilla-logica allemaal vanzelf.

### P2 — Servertiming gelijk aan beeldtiming, één controller (S–M, server + client) → O2, O10
- **S:** in `VeilAction` een constante `BLEND = 4` en `impact()`/`length()` = clip-waarde + `BLEND`. Dezelfde offset in
  `placeCore` (`SLAM_UP_AGAIN`), `VeilMistFog:61` en de renderer-alpha.
- **M (aanbevolen):** `main` en `attack` samenvoegen tot één full-body controller (transitie 5 t). Alle aanvallen worden
  daarop triggerable; de predicate geeft `statue`/`awaken`/`idle`/`walk`. Als de getriggerde clip klaar is, valt
  GeckoLib terug op de predicate en **blendt** hij vanuit de laatste aanvalspose. Zo is er blend-in én blend-out.
  Call-sites: `TheVeilWarden.java:205, 216, 226`, `VeilFight.java:71, 157`.
- **Optie (M):** de clipkeuze volledig state-gedreven maken vanuit `DATA_ACTION` (en een `PHASE_SHIFT`-actie) in
  plaats van triggerpakketten. Wie later in beeld komt ziet dan ook de lopende clip. Let op: twee keer dezelfde actie
  achter elkaar moet een `NONE` ertussen hebben (nu altijd zo door de pauze).
- Ontwaken: `statue` en frame 0 van `awaken` zijn gelijk (hoofd 14°). Zet de transitie van statue naar awaken op 0, dan
  ligt de steenburst op t44 precies op de clip.

### P3 — Easing, anticipatie, doorzwaai en hitstop in de generator (M, client-assets) → O3, O6 (deels), O9
- `keys()`/`ch()` in `py` uitbreiden: een key mag `(t, value, "easeInExpo")` zijn en wordt dan
  `{"vector":[…],"easing":"easeinexpo"}`. Standaard `catmullrom` voor loops en golven.
- Vuistregels: windup `easeInOutSine`; vlak voor impact `easeInExpo`/`easeInQuart` (versnellen in de slag); doorzwaai
  `easeOutBack` (overshoot); herstel `easeInOutSine`. **Hitstop**: 2 ticks dezelfde waarde direct na impact.
- `mantle_burst` met vertraging per segment (a → b +2 t → c +4 t) en per kant (de achterblijvende kant +2 t),
  plus overshoot en uitdemping (2–3 kleinere keys). Dan wappert het als stof en niet als paraplu.
- Frame 0 van elke aanval wordt al een lichte anticipatiepose (romp 4–6° terug, lichaam −1 px). De blend leest dan als
  het begin van de windup en niet als "eerst terug naar rust".
- De zegelkrans uit idle en walk halen en procedureel laten draaien (P6), of een geheel aantal slagen per loop.
- Controle met de bestaande `tools/textures/veil_warden_preview.py`.

### P4 — Draaien: lichaam = yaw, draaisnelheid op de server, lock-moment per aanval (S–M, server) → O4
- `createBodyControl()` overschrijven met een `BodyRotationControl` waarvan `clientTick()` alleen
  `yBodyRot = getYRot()` doet. Dan geen luie lichaamscorrectie meer; de server bepaalt de draai. Gedeelde entity-code,
  geen client-class.
- `face()` begrenzen met `Mth.approachDegrees`: idle/glijden 6°/t (fase 3 8°/t), windup vóór de lock 3°/t, na de lock 0.
  De client-lerp (3 t) maakt dat vloeiend.
- `VeilAction` krijgt een `lock`-tick. `facing` (de hitrichting) ligt vast op de lock en niet op t0. De telegraph
  (boog/baan/cirkel) volgt tot de lock en bevriest dan met een eigen signaal (END_ROD-glinster op de kling, kort geluid).
  **Ontwerpkeuze**: dit verandert "richting ligt vast bij de start" (`VeilFight.java:19-21`) → zie open vragen.
- Optioneel (S, client): draaien op de plek > 2°/t → `walk` op halve snelheid of een korte `turn_step`-clip, zodat hij
  niet als draaischijf ronddraait.

### P5 — Voortbeweging met massa (M, server) → O5, O9
- Glijden met een snelheidsvector: optrekken naar topsnelheid in ~10 t (fase 3: 6 t), remmen in ~6 t, hysterese (stoppen
  op 4,5, pas weer lopen boven 6,0). `deltaMovement` = die vector (zie P1).
- **Plant**: een aanval start niet vanuit volle vaart. Het remmen loopt de eerste 4–6 ticks van de windup door, of
  `choose()` wacht tot de snelheid < 0,05 is.
- **Root motion** per actie (curve in `VeilAction`, toegepast via dezelfde `onFloor`-clamp): stoot +2,0 blok in de
  ticks vóór impact, veeg +0,8, strike +1,5, slam +1,0. De clips krijgen dan géén voorwaartse body-translatie. De
  telegraph-baan moet rekening houden met de eindpositie (`land()` gebruikt al de actuele positie).
- Y op het voetstuk vloeiend maken (≤ 0,25 blok/t naar de doelhoogte) of het voetstuk uit het looppad halen.
- Walk-clip op de snelheid afstemmen: `walk` 1,9 s met benen ±26° (≈ 3,1 blok per stap → 3,2 blok/s) en een aparte
  `walk_rage` 1,4 s voor 4,35 blok/s. **Niet** `setAnimationSpeedHandler` met een wisselende snelheid gebruiken:
  GeckoLib vermenigvuldigt de hele verstreken tijd met de factor (`adjustTick`), dus een wisseling midden in de clip
  laat de pose springen. Een constante factor per fase mag wel.

### P6 — Procedurele secundaire beweging (M, client) → O6
- Een eigen `VeilWardenModel extends DefaultedEntityGeoModel` in `client/` met `setCustomAnimations(...)`. Die draait na
  de keyframes, elk frame en vóór het tekenen (`GeoModel.handleAnimations`, gedecompileerd ~156). Tel er offsets bij op:
  - **Lantaarn als slinger** (veer-demper, ~0,9 Hz, demping 0,15), aangedreven door de hoekversnelling van de staf (de
    rotatie van `staff`/`arm_right` per frame afleiden), de versnelling van de entity en de yaw-snelheid. Zo zwaait
    hij na bij stoot, flits, lopen en draaien.
  - **Mantel als keten**: per slip een veer op a/b/c met toenemende vertraging, gedreven door lokale snelheid (slippen
    slepen achter bij glijden) en yaw-snelheid (waaieren uit naar de buitenbocht).
  - **Zegelkrans**: `rotZ = (tickCount + partial) × 0,6°` (30 s per slag), additief op de `phase_shift`-wervel.
  - **Treffer-schok**: `hurtTime` → romp −4°, hoofd −6°, uitdempend over 6 t.
- Veerstatus per entity bewaren in de client (map op entity-id, opruimen bij verwijderen), want het baked model wordt
  gedeeld (zie de opmerking in `VeilWardenRenderer.java:103`). Geen serverkosten.

### P7 — Fasewissels als choreografie in plaats van schakelaar (S–M, server + client) → O7
- De client noteert `phaseSince` in `onSyncedDataUpdated(DATA_PHASE)`, zoals `actionSince` al doet.
- Renderer: staf/lantaarn/zegel pas verbergen op shift-tick 28 (= clip 1,2 s + blend), nadat de nieuwe clip
  `phase_shift_3` ze heeft laten breken. Crack-laag crossfaden over 20 t (alpha van de laag). Mist-alpha per tick
  smoothen naar het doel (0,45 of 1,0) met ~0,08/t, ook bij de lichtcirkelranden.
- Server: phase-effecten (`VeilEffects.phaseStart` fase 3: glas, END_ROD) op tick 28 in plaats van t0. Optioneel
  de instorting ook op t28 laten beginnen (zie open vragen).
- Core-hitbox (`placeCore`) interpoleren met dezelfde curve als de slam-clip (functie van `actionTicks`) in plaats van
  een boolean.

### P8 — Verschijnen uit de mist met aankondiging (S–M, server + client) → O8
- Server: op `hiddenTicks − 12` de (nog onzichtbare) wachter naar de verschijnplek zetten en draaien. De 3-tick lerp is
  klaar voordat hij zichtbaar wordt. Ontsluieren en strike op `hiddenTicks`.
- In die 12 ticks op de plek: een kolom mistdeeltjes die naar binnen draait (server-particles, zoals `gather`), en client-
  side de **glow-laag van de lantaarn** al op alpha 0→0,6 (renderer: als `HIDDEN` en `actionTicks > hidden−12`, alleen
  de GLOW-pass). "Zijn licht verraadt hem" van de plaat wordt zo een leesbare telegraph.
- Strike-clip frame 0 gelijk maken aan de laatste pose van `dissolve` (lichaam −10, romp 18°, hoofd 24°, mantel 38°).

### P9 — Dood en kleine afwerking (S)
- Dood: de renderer fadet de alpha 1→0 (easeInQuad) over t60–t90 met mantel-mistdeeltjes, en `remove` zonder event 60
  (alleen wolk). Dan "lost hij op", passend bij "inzakken tot beeld".
- Camera-shake bij de slam is sfeer (`atmosphere`), dus naar de backlog en niet in deze scope.

### Nieuwe of aangepaste animaties (generator `py`, of Blockbench met de GeckoLib-plugin)

| Naam | Lengte | Keyframe-idee |
|---|---|---|
| `walk` (herzien) | 1,9 s loop | benen ±26° (`catmullrom`); lichaam −2,5 px bij elk neerkomen (0 / 0,95 s), +1 px bij het passeren; romp draait ±5° tegen de benen in; mantel achter +10° lift en voor +4°, segmenten 0,1 s vertraagd; geen krans (procedureel) |
| `walk_rage` (nieuw) | 1,4 s loop | benen ±28°, romp 10° voorover, neerkomen −3,5 px, vrije arm zwaait ±20°, gescheurde slippen flapperen met 2× amplitude |
| `idle_mist` (nieuw, fase 2) | 4,0 s loop | zweven ±3 px (`easeInOutSine`), mantelgolf 8° + lift 10°, hoofd zoekend ±8° yaw |
| `idle_rage` (nieuw, fase 3) | 2,0 s loop | zware ademhaling: romp ±3°, schouders ±1,5 px, zwaard tikt op de grond |
| `turn_step` (optioneel) | 0,8 s | romp loopt 15° voor, dan twee korte stapjes (benen ±12°) |
| `sweep` (herzien) | 2,2 s | f0 anticipatie; 0–0,7 uithalen links + gewicht op het achterbeen (`easeInOutSine`); 0,7–1,05 opgespannen met 2° trilling; 1,05–1,2 slag (`easeInExpo`); 1,2–1,3 hitstop; 1,3–1,45 doorzwaai +58° (`easeOutBack`); mantel gestaffeld; 1,6–2,2 herstel |
| `thrust` (herzien) | 1,8 s | 0–0,6 terugtrekken + halve stap achteruit (benen); 0,6–0,9 vasthouden; 0,9–1,0 uitval met het voorste been naar voren (root motion op de server); 1,0–1,35 gestrekt; herstel `easeInOutSine`; lantaarn procedureel |
| `flash` (herzien) | 2,4 s | optillen `easeOutCubic`; opzwellen `easeInQuad`; burst-schaal `easeOutExpo`; terugdeinzen hoofd/romp; lantaarn hangt stil vlak voor de burst (slinger gedempt) |
| `dissolve` (herzien) | 1,0 s hold | slippen eerst omhoog (a → b → c gestaffeld), dan zakken `easeInQuad`; eindpose = frame 0 van `strike` |
| `strike` (herzien) | 2,0 s | f0 = eindpose van dissolve; oprijzen `easeOutCubic` 0–0,5; zwaard heffen 0,5–1,05; neer `easeInExpo` 1,05–1,2; hitstop 2 t; herstel |
| `slam` (herzien) | 4,0 s | heffen `easeOutCubic` 0–0,5; boven het hoofd vasthouden met trilling 0,5–1,1; neer `easeInExpo` 1,1–1,2; hitstop 2 t; vastzitten 1,3–3,4 met hijgen (romp ±3°, 0,8 Hz); omhoog 3,4–4,0 met afzetten (rechterarm duwt) |
| `phase_shift_2` (nieuw, 1→2) | 3,0 s | 0–0,5 wankelen achteruit `easeOutQuad`; 0,5–1,2 oprichten; 1,2 sluier scheurt open (mantel max, gestaffeld); 1,2–3,0 overgaan in `idle_mist` (renderer fadet naar 0,45) |
| `phase_shift_3` (nieuw, 2→3) | 3,0 s | 0–0,6 terugdeinzen, rechterhand naar het borstzegel; 1,2 zegel breekt (`seal_plate` schaal 1→0 in 0,1 s `easeInExpo`); staf valt 1,2–1,8 (rotatie 90°, positie −40 `easeInQuad`), daarna verborgen; brullen (hoofd −34°, slippen gescheurd); 2,2–3,0 overgaan in `idle_rage` |
| `awaken` (bijgesteld) | 4,0 s | mantelburst pas vanaf 2,2 s (= steenburst t44 bij blend 0), piek 2,6 s |
| `slump` | 3,0 s hold | ongewijzigd; renderer-fade erna (P9) |

---

## 4. Voorstel ideale choreografie (ticks vanaf de start van de actie, blend van 4 t inbegrepen)

Notatie: **T** = telegraph begint · **L** = lock (richting vast, marker bevriest) · **I** = impact (schade + beeld
tegelijk) · **H** = hitstop · **R** = herstel/strafvenster. Servertimings = clip-tijd + 4.

### Fase 1 — Zwaard en lantaarn (100–60 %)
| Actie | Verloop |
|---|---|
| Naderen | optrekken 0→3,2 blok/s in 10 t (`walk` 1,9 s); remmen in 6 t zodra het gekozen bereik gehaald is; stoppen op 4,5, weer lopen boven 6,0 |
| Veeg (48 t) | T0 geluid + boog volgt het lichaam · 0–4 blend naar anticipatie · 4–18 uithalen (tracking ≤ 3°/t) · **L18** glinster op de kling · 18–26 opgespannen · 26–28 slag + stap +0,8 · **I28** · H28–30 · 30–34 doorzwaai · **R34–48** + pauze 30 = ~2,2 s strafvenster |
| Stoot (40 t) | T0 baan volgt · 4–16 terugtrekken + halve stap achteruit · **L16** · 16–22 vasthouden (trilling) · 22–24 uitval +2,0 blok · **I24** · H24–26 · 26–31 gestrekt · **R31–40** |
| Flits (52 t) | T0 ankergeluid · 4–18 lantaarn omhoog · 18–34 opzwellen (gather intenser, slinger gedempt) · **I34** (zichtlijn = de "lock": achter een zuil ben je veilig) · 34–40 terugdeinzen · **R40–52** |
| Ritme | pauze 30 t; optioneel een combo veeg → stoot (stoot-windup 8 t korter, direct uit de doorzwaai) als "vloeiende" reeks |

### Overgang 1 → 2 (64 t, onkwetsbaar)
0–4 blend · 4–14 wankelen · 14–28 oprichten · **28 sluier scheurt** (wolkburst, crack2-crossfade 28–48, alpha 1→0,45 28–48,
fog vanaf 28 in 25 t) · 48–64 overgaan in `idle_mist`. Eerste oplossen ~t84.

### Fase 2 — Hij wordt de mist (60–30 %), cyclus ~150 t
| Stap | Verloop |
|---|---|
| Oplossen (24 t) | T0 zielengeluid · 4–10 lantaarn dimt, slippen gestaffeld omhoog · 10–24 zakken + fade (easeInQuad) · 24 weg + wolkburst |
| Verborgen (40 t) | 0–28 alleen mist · **28** onzichtbaar naar de verschijnplek + draaien (lerp klaar op 31) · **T28–40** mistkolom draait in + lantaarngloed 0→0,6 alpha + zachte bel |
| Slag uit de mist (44 t) | 0 ontsluierd, alpha 0→1 in 10 t (easeOutQuad) · 4–14 oprijzen · 4–26 lantaarn flakkert, fog dunner · **L18** · 26–28 neer + uitval +1,5 · **I28** · H28–30 · **R30–44** |
| Nablijven (50 t) | `idle_mist`, volgt op halve snelheid; alleen in sokkellicht te raken (alpha vloeiend naar 1,0 in het licht) |

### Overgang 2 → 3 (64 t, onkwetsbaar)
0–4 blend · 4–16 terugdeinzen, hand naar het zegel · 16–28 opbouw van het brullen · **28 zegel breekt** (glas + END_ROD op 28),
staf valt 28–40 en is dan weg, crack3-crossfade 28–48, alpha 0,45→1 28–38 · 48–64 `idle_rage`. Instorting: nu
waarschuwing t0–40 en val t40–58; voorstel: start op t28 (waarschuwing 28–68, val 68–86), zodat de vloer valt als
hij weer in beweging komt (open vraag).

### Fase 3 — De gescheurde sluier (30–0 %)
| Actie | Verloop |
|---|---|
| Naderen | `walk_rage` 1,4 s, optrekken in 6 t naar 4,35 blok/s; bewust om de ingestorte strook heen (open vraag) |
| Veeg (rage) | als fase 1, clip met constante factor ×1,15 (I ≈ t25, L 8 t vóór I) |
| Slam (84 t) | T0 brul + cirkel volgt · 4–14 heffen · 14–26 boven het hoofd, trilling · **L18** · 26–28 neer + stap +1,0 · **I28** · H28–30 · **R30–72** gebukt en hijgend, core laag (hitbox volgt de curve) = 2,1 s op de kern · 72–84 afzetten en oprichten |
| Ritme | veeg en slam om de beurt (bestaat al, `turn % 2`); optioneel een echte keten veeg → slam (slam-heffen start in de doorzwaai, pauze overslaan) |

### Ontwaken (80 t) en dood (90 t)
Ontwaken: blend 0 · 0–30 lichtlijnen · 24–30 hoofd trilt · **44** steen springt eraf en sluier waait open (synchroon) ·
44–80 lantaarn omhoog en afronden in idle. Dood: 0–60 `slump` · 60–90 oplossen in mist (alpha → 0, mistslippen) · 90 weg
zonder poef.

---

## 5. Risico's en haalbaarheid in 1.21.1 / GeckoLib 4.9.3
- **Easing-sleutels**: `"easing"` is GeckoLib-specifiek (Blockbench schrijft `"lerp_mode"`; alleen de GeckoLib-plugin kent
  de rest). De generator blijft de bron van waarheid. Wie de JSON in kale Blockbench opent en opslaat kan easings
  kwijtraken. `catmullrom` heeft buur-keys nodig: op de eerste en laatste key valt het terug naar lineair *(afleiding)*.
- **Animatiesnelheid**: `setAnimationSpeedHandler` schaalt de totale verstreken tijd, dus alleen constant per clip
  (gedecompileerd `adjustTick`).
- **Controllers samenvoegen** (P2) verandert de bonelogica. Bones die de actieve clip niet keyt gaan via GeckoLibs bone-
  reset naar rust: tijdens een aanval staan de benen in rust, wat goed is zolang hij dan stilstaat (P5).
- **Lock en tracking** (P4) en **root motion** (P5) veranderen het ontwijkgevoel en de bereiken. Bereiken in config
  (`thrustLength` e.d.) moeten dan opnieuw getuned; de telegraph moet de eindpositie tonen.
- **Procedurele veren** (P6): de status per entity hoort in een client-map; het gedeelde baked model nooit als
  status-opslag gebruiken. Volledig client, dus multiplayer- en dedicated-veilig.
- **Netwerk**: geen nieuwe pakketten nodig. `updateInterval(1)` en de 3-tick lerp blijven. Ping blijft een vaste vertraging
  van server naar beeld voor alle spelers. Een lock 8–10 t vóór de impact geeft daar marge voor.
- GameTests (`gametest/VeilWardenGameTests.java`) leunen niet op actietimings (gecontroleerd met grep). Na P2/P5 wel de
  arena-gametests opnieuw draaien, vanwege glijden en de ROAM-clamp.
- Niets hiervan raakt de andere wachters direct. P1, P2 (offset) en P4 (body-control) horen eigenlijk in
  `SealWarden`/gedeelde code, zodat alle vier de wachters ervan profiteren (afstemmen met m0-basis).

## 6. Open vragen voor de sparring
1. **Tracking tot de lock** (P4): mag de wachter tijdens de windup nog bijdraaien (lock ~8–10 t vóór impact), of blijft
   "richting vast bij de start" de regel? Soulslike-gevoel tegenover maximale voorspelbaarheid.
2. **Root motion**: mogen stoot en slam de ridder echt naar voren zetten (+2 / +1 blok)? Dan worden bereiken en
   telegraphs anders.
3. **Fase 3 en de ingestorte strook**: blijft hij erboven zweven (mistwezen) of loopt hij er als stalen ridder omheen?
4. **Instorting op t28** in plaats van t0: de vloer valt als hij na de wissel weer beweegt.
5. **Combo's** (veeg → stoot, veeg → slam) voor meer vloeiendheid, of per aanval een losse pauze (huidige leesbaarheid)?
6. **Verschijn-telegraph**: is de lantaarngloed + mistkolom 12 t vooraf genoeg, of moet hij langer/korter?
7. **Eén gedeelde motion-basis** (P1/P2/P4/P6-skelet in `SealWarden` + een gedeelde client-veerhelper) voor alle vier de
   wachters, of per wachter?

## Bronnen
- Projectcode op `f4/warden-veil` (bestand:regel hierboven); plaat `docs/design/img/zegelwachter-grens1-2-de-sluierwachter.png`.
- GeckoLib 4.9.3, gedecompileerd met Vineflower uit `geckolib-neoforge-1.21.1-4.9.3.jar` (Gradle-cache):
  `renderer/GeoEntityRenderer` (isMoving uit `getDeltaMovement`), `animation/AnimationController` (`process`, `adjustTick`,
  `tryTriggerAnimation`, `handleAnimationState`), `loading/json/typeadapter/BakedAnimationsAdapter` (`easing`,
  `easingArgs`, `lerp_mode`), `animation/EasingType`, `model/GeoModel` (`setCustomAnimations`),
  `loading/math/MolangQueries` (o.a. `query.ground_speed`, `query.yaw_speed`). Project: https://github.com/bernie-g/geckolib ·
  wiki: https://github.com/bernie-g/geckolib/wiki
- Minecraft 1.21.1 (NeoForge 21.1.252 sources): `ai/control/BodyRotationControl`, `Mob.getMaxHeadYRot()` (75),
  `LivingEntity.aiStep` (travel op beide kanten), `ClientPacketListener` (`lerpTo(..., 3)`).
- Animatieprincipes (anticipatie, follow-through, slow in/slow out): F. Thomas & O. Johnston, *The Illusion of Life* (1981),
  als algemeen kader; de toepassing hier is eigen afleiding.
