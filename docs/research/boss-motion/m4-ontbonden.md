# Boss-motion M4 — De Ontbonden Wachter (`unbound_warden`, grens 4→5)

Onderzoek 2026-12-09, alleen lezen. Codebasis: worktree `P:/Projecten/Java/wt/f4-wint` (integratie-branch). Paden hieronder zijn
afgekort: `java/…` = `src/main/java/nl/timtoys/corruptedadventure/…`, `py` = `tools/textures/unbound_warden_animations.py`
(genereert `animations/entity/unbound_warden.animation.json`). Regelnummers gelden voor de stand van vandaag.

## Samenvatting

1. **Het model kijkt niet waar de server kijkt.** De Wachter staat in fase 1 stil en draait alleen. Op de client volgt het
   lichaam het vanilla-`BodyRotationControl`: het blijft tot 75° achter, en pas als de kop 10 ticks stilstaat haalt het in 10
   ticks in. Omdat `turnsHead=false` is, zie je die eerste fase helemaal niet. Gevolg: hij "bevriest" en zwaait dan ineens om,
   en aanvallen gaan af in een richting die het model nog niet aankijkt. Dit is de grootste oorzaak van de stroefheid, met een
   oplossing van omvang S (het patroon van De Onvoltooide en The Lost Keeper).
2. **Schade komt vóór het beeld.** De action-controller heeft een transition van 4 ticks. Volgens GeckoLib loopt die transition
   *vóór* de animatie, dus elk zichtbaar contactmoment valt 4 ticks plus de netwerklatentie (samen 5–7 ticks) ná de schade op de
   server.
3. **Fase 2 glijdt.** Er is geen loop- of zweefanimatie (alle andere wachters hebben `walk`). Optrekken en stoppen gaan zonder
   versnelling. Rond 5,0 blok is er geen hysterese. Langs de rand van zijn loopcirkel schuift hij zijwaarts weg.
4. **Alle keyframes zijn lineair** (0× `lerp_mode`; Sun, Asgezworene en Risen gebruiken catmullrom). Er is geen anticipatie,
   geen overshoot en geen gewichtsverplaatsing: heupen en benen bewegen in geen enkele aanval.
5. **De fasewissels haperen.** De renderer overschrijft de baan van de platen (snelheid en spreiding springen meteen, en de
   hoek springt willekeurig). De kettingen verdwijnen op t=0 in plaats van bij het "springen". De afdaling naar fase 3 is een
   rechte glijlijn door de vloer: eerst 32 ticks rechtop, daarna remt hij af van 0,2 naar 0,08 blok/tick.
6. **Fase 3 gebruikt staande animaties vanuit de hangende pose**, wat bij begin en eind een pose-sprong geeft. Bij de slag kan
   het merkteken overal liggen, maar het zwaard komt altijd recht vóór hem neer.
7. **Secundaire beweging ontbreekt grotendeels.** De kettingen zijn star. De geworpen plaat komt niet uit de baan (er blijven 6
   platen draaien). De kettingworp is alleen stof-particles. Platforms verdwijnen in één tick.

---

## 1. Bewegings- en aanvalsinventaris

Controllers: `body` (transition 8) en `action` (transition 4, alleen triggerbaar), `java/entity/warden/unbound/UnboundWarden.java:429-438`.
Sync: staat en fase via `SynchedEntityData` (`SealWarden.java:65-70`). Aanvallen gaan via `EntityAnimTriggerPacket` naar watchers
(`SealWarden.java:569-594`). Positie en rotatie gaan via vanilla tracking met `updateInterval` **3** (standaard; niet gezet in
`java/registry/ModUnboundWarden.java:31`; Veil heeft 1, Sun 2). De zegelslot-hitbox wordt op beide kanten elke tick geplaatst
(`UnboundWarden.java:135-149`).

| Beweging / aanval | Trigger (server) | Animatie (controller) | Duur anim ↔ server | Sync / timing | Bestand:regel |
|---|---|---|---|---|---|
| Ontwaken | 4e sokkel → `awaken()` | `wake` (body, play+hold) | 5,0 s ↔ `WAKE_TICKS` 100 | `DATA_STATE`; body-transition +8 t vertraging | `UnboundWarden.java:57`, `SealWarden.java:197-205,246-251`; py:85-107 |
| Ophaalbrug | tijdens WAKING, elke 6 t een rij | geen (blokken weg) | rijen tot `DRAWBRIDGE_FROM_Z` | blokupdates | `UnboundArenaScript.java:53-70` |
| Draaien (f1–2) | doel ≠ kijkrichting | geen (`idle` loopt door) | 3,5°/t constant | rot. elke 3 t; **client-lichaam via BodyRotationControl** | `UnboundWarden.java:324-325,353-358` |
| Snap bij aanvalsstart | `start()` → `faceNow` | — | tot 40°/t | idem | `UnboundAttacks.java:148`, `UnboundWarden.java:361-365` |
| Zwaardboog `SWEEP` | doel ≤ 14 blok, f1–2 | `sweep` (action) | 2,4 s, contact 1,4 s ↔ hit t28, eind t48 | trigger t0; client-contact ≈ t32–35 | `UnboundAttacks.java:150-153,173-196`; py:130-141 |
| Kettingworp `CHAIN` | doel ver (f1–2), of f3 | `chain_throw` (action) | 2,4 s, worp 1,0 s ↔ release t20 (aim vast vanaf t14), eind t48 | idem; ketting = stof-particles | `UnboundAttacks.java:154-157,199-230`; py:144-152 |
| Mantelgolf `MANTLE` | alle fases | `mantle_sweep` (action) | 3,0 s, worp 1,5 s ↔ warn t30, golf 1,1 b/t tot 36 → eind ≈ t61 | idem; golf = per-punt particles | `UnboundAttacks.java:158-161,233-266`; py:155-168 |
| Plaatworp `PLATE` | f2–3 | `plate_throw` (action) | 2,0 s, worp 1,05 s ↔ release t20, eind t40 | plaat-entity 1,3 b/t, `updateInterval` 2 | `UnboundAttacks.java:162-165,268-285`; `UnboundPlate.java:42-78`; py:171-177 |
| Slag uit de put `SLAM` | f3 | `slam` (action) | 2,8 s, contact 1,5 s ↔ hit t30 (merkteken vast vanaf t20), eind t56 | idem | `UnboundAttacks.java:166-169,288-312`; py:224-237 |
| Lopen (f2) | doel > 5,0 blok | **geen** (`idle`) | 0,22×0,35 = 0,077 b/t, binnen r 4,9 rond thuis | `setPos`, delta 0 | `UnboundWarden.java:326-328,338-347` |
| Fase 1→2 `UNBIND` | HP ≤ 60 % | `unbind` (action) | 3,0 s ↔ 60 t transition | `DATA_PHASE` meteen 2 → renderer verbergt kettingen en zet de baan op t0 | `UnboundWarden.java:229-238`; `UnboundWardenRenderer.java:59-75`; py:180-195 |
| Fase 2→3 `SINK` | HP ≤ 30 % | `sink` (action) + body `idle_sunk` | 3,0 s ↔ 60 t; glijden 0,2 b/t, daarna 0,08 | `setPos` | `UnboundWarden.java:315-323,333-336`; py:198-212 |
| Hangen (f3) | midden krimpt | `idle_sunk` (body, 4,0 s loop) | volgt de rand met 0,08 b/t | `setPos` | `UnboundWarden.java:316-322` |
| Cirkelende platen | altijd (wakker) | renderer, niet de animatie | 0,008 rad/t (≈39 s/omw.) → 0,075 (≈4,2 s/omw.), spreiding 1,0 → 1,35 | puur client, afgeleid van `tickCount` | `UnboundWardenRenderer.java:65-74` |
| Kettingen (4) | — | alleen `dormant`/`wake`-positie | star | renderer `setHidden` vanaf fase 2 | `UnboundWardenRenderer.java:63-64` |
| Lichtbundel | om de 160 t de volgende sokkel | geen | lijn-particles elke 4 t | `DATA_BEAM` | `UnboundWarden.java:282-299` |
| Platforms breken | f2: tussenplatforms (60 t waarschuwing, daarna elke 100 t); f3: sokkels (elke 160 t), middenringen (elke 200 t) | geen | in **1 tick** weg; 1 op 7 vloerblokken wordt FallingBlock | blokupdates | `UnboundArenaScript.java:91-116,160-186` |
| Lage zwaartekracht | f2+ | — | spelers `GRAVITY` ×0,55, +4 safe fall | attribuut-sync (client voorspelt mee) | `UnboundWarden.java:247-249,261-271` |
| Dood | HP 0 | `death` (body, hold) | 5,0 s ↔ `DEATH_TICKS` 100 | action wordt **niet** gestopt | `UnboundWarden.java:441-443`; `SealWarden.java:240`; py:240-259 |

Ritme: na elke aanval een vaste pauze van `attackGapTicks` 30 (`UnboundAttacks.java:109`). Na een fasewissel komt eerst 60 t
transition en dan nog 30 t pauze, want de cooldown telt niet af zolang `mayAttack()` false is (`UnboundAttacks.java:79-84`).

---

## 2. Oorzaken van stroefheid, gerangschikt op impact

Per oorzaak: **feit** (code/bron) → **effect** (eigen afleiding) → **zekerheid**.

### O1 — Client-lichaamsrotatie ≠ server-rotatie (hoog, fase 1 en 2 de hele tijd)
- **Feit:** de server zet `yRot`, `yBodyRot` en `yHeadRot` tegelijk (`UnboundWarden.java:353-358`). `yBodyRot` wordt niet
  gesynct. Op de client roept `Mob.tickHeadTurn` → `BodyRotationControl.clientTick()` aan (vanilla 1.21.1, gecontroleerd in
  `build/moddev/artifacts/neoforge-21.1.252-sources.jar`). Bij stilstand blijft het lichaam tot `getMaxHeadYRot()` = **75°**
  achter de kop. Het draait pas bij als de kop > 10 ticks stilstaat (`DELAY_UNTIL_STARTING_TO_FACE_FORWARD`), en dan in 10 ticks
  (`HOW_LONG_IT_TAKES_TO_FACE_FORWARD`). Zodra er beweging is (`isMoving`), springt het lichaam meteen naar `yRot`. GeckoLib
  rendert met `yBodyRot`. De kop-bone draait niet mee (`turnsHead=false`, `UnboundWardenRenderer.java:29`).
- **Effect:** bij draaien in fase 1 staat het model eerst ~10–20 ticks stil terwijl de server al draait, en zwaait daarna in
  ~10 ticks om. Bij `faceNow` (40°/t) en bij het meevolgen tijdens de wind-up van ketting en plaat (elke tick) wordt de kop nooit
  "stabiel". Het lichaam blijft dan achter terwijl de ketting of plaat al vertrekt, met de handpositie van de *server*
  (`UnboundWarden.java:379-383`). In fase 2 wisselen lopen en stilstaan elkaar af, en dan springt het lichaam in één tick tot 75°.
  Ook de baan van de platen draait mee met het lichaam (child van `root`) en springt dus mee.
- **Precedent in de repo:** De Onvoltooide (`java/entity/unfinished/TheUnfinished.java:351-355`, "body and head follow the synced
  yaw") en The Lost Keeper (`TheLostKeeper.java:179-194`) lossen precies dit op. De Wachter mist het.
- **Zekerheid:** hoog (vanillacode gelezen). Bevestigen in-game met F3+B: de hitbox staat recht, het model draait later.

### O2 — Schade vóór het zichtbare contact (hoog, alle aanvallen)
- **Feit:** `action`-controller transition = 4 (`UnboundWarden.java:432`). Volgens GeckoLib-wiki geldt de transitionLength "when
  starting an animation". In GeckoLib 4 lerpt de controller eerst naar keyframe t=0 en speelt daarna vanaf 0. Alle
  actie-animaties beginnen in de rustpose (py: elke track start met `ZERO` of `SUNK`), dus die 4 ticks zijn pure vertraging.
  Daar komt de netwerklatentie van het triggerpakket bij (1–3 ticks).
- **Effect:** sweep-contact (1,4 s) is zichtbaar rond t32–35, maar de schade valt op t28. Bij de slag (1,5 s) is dat t34–37
  tegenover t30. Ketting en plaat vertrekken uit de hand nadat de server al heeft gegooid: de plaat verschijnt al terwijl de arm
  nog omhoog staat. Voor een Soulslike-gevoel is dit fataal: "ik werd geraakt door iets dat nog niet bij me was".
- **Zekerheid:** hoog voor de transition-vertraging (GeckoLib-gedrag). De precieze latentie meten.

### O3 — Fase-2-beweging zonder animatie en zonder versnelling (hoog, fase 2)
- **Feit:** `bodyAnimation` kent alleen `idle`/`idle_sunk` (`UnboundWarden.java:444-448`). Sun, Asgezworene en Veil kiezen `walk`
  via `state.isMoving()` (`SunWarden.java:411`, `AshswornWarden.java:250`, `TheVeilWarden.java:327`). `walkTowards` zet elke tick
  een vaste stap van 0,077 blok (`UnboundWarden.java:340`). Lopen begint en stopt hard op `> 5.0` (`:326`). Boven `WALK_REACH`
  (4,9 blok, `:60,343-345`) wordt hij op de cirkel teruggezet.
- **Effect:** een ridder van 11 blok die schaatst. Hij start en stopt meteen op volle snelheid, en rond 5 blok afstand flikkert
  hij tussen lopen en staan, wat via O1 ook lichaamssnaps geeft. Een cirkelende speler trekt hem zijwaarts langs de rand
  ("krabbengang") terwijl hij die speler aankijkt.

### O4 — Lineaire, gewichtloze keyframes (hoog, alles)
- **Feit:** `keys()` schrijft kale arrays (py:22-23), dus GeckoLib interpoleert lineair. Er staat 0× `lerp_mode` in
  `unbound_warden.animation.json`; de generators van Asgezworene en Sun hebben al een catmullrom-helper
  (`ashsworn_animations.py:30`, `sun_warden_animations.py:75-80`). In `sweep`, `chain_throw`, `mantle_sweep`, `plate_throw` en
  `slam` bewegen alleen torso, armen, kop en mantel. `hips`, `leg_*` en `shin_*` doen niets. De zwaardslag gaat in 4 ticks
  (1,2→1,4 s) met constante snelheid, het herstel naar `ZERO` lineair in 12 ticks.
- **Effect:** knikken op elk keyframe (snelheidssprongen). Een draai van 50° in de torso boven heupen die "op rails" staan. Geen
  aanloop of uitloop, geen settle. Het reuzengewicht ontbreekt.

### O5 — Fasewissels haperen (middel-hoog, 2 momenten per gevecht, maar die blijven hangen)
- **Baan van de platen:** de renderer zet `orbit.rotY = (tickCount+pt) × speed` en de schaal elke frame
  (`UnboundWardenRenderer.java:65-73`). Bij fase 2 springt `speed` van 0,008 naar 0,075. De hoek springt dan met
  `tickCount×0,067 mod 2π`: een willekeurige sprong van de hele ring. De spreiding springt van 1,0 naar 1,35, en dat overschrijft
  de `orbit`-schaalkeys van `unbind` (py:194: 0,7 → burst → 1,0), die dus nooit te zien zijn.
- **Kettingen:** `setHidden(unbound)` gaat op t0 van de wissel, terwijl het "springen" in `unbind` pas op ~1,5–1,7 s valt
  (py:183-194). Hij trilt dus 1,5 s tegen kettingen die er al niet meer zijn.
- **Afdaling fase 3:** de server glijdt vanaf t0 met 0,2 b/t in een rechte lijn naar `sunkSpot` (5,5 omlaag, 12,6 noord; vanuit
  het midden 13,75 blok, `UnboundWarden.java:318-321,333-336`). Na 60 t daalt de snelheid naar 0,08, dus aankomst ≈ t82; stond
  hij in f2 op 4,9 blok zuid, dan ≈ t139. `sink` houdt alle SUNK-bones tot 1,4 s (+4 t) op `ZERO`. Hij zakt dus 32 ticks
  **rechtop** schuin door de vloer weg en buigt daarna pas voorover. Aanvallen mogen al na t60, terwijl hij nog glijdt.
- **Zekerheid:** hoog (code gelezen).

### O6 — Fase 3 speelt staande animaties vanuit de hangende pose (middel)
- **Feit:** in f3 kunnen ook `CHAIN`, `PLATE` en `MANTLE` gekozen worden (`UnboundAttacks.java:118-123`). Die animaties beginnen en
  eindigen op `ZERO` voor torso en armen, terwijl `idle_sunk` op torso 12°, `arm_left` (-50,0,-24)+pos enz. staat (py:61-71).
- **Effect:** bij de start trekt hij zich in 4 ticks "rechtop" uit de put. Aan het eind springt de pose in ~1 tick terug naar
  SUNK, omdat de body-controller het weer overneemt. Daarnaast: de mantelgolf start in het midden van het platform
  (`floorCentre`, `UnboundAttacks.java:236`), niet bij hem aan de noordrand.
- **Slag:** het merkteken volgt het doel tot t20 (`:292-294`), maar `faceNow` doet niets in f3 (`UnboundWarden.java:361-365`) en
  `slam` heeft geen yaw. Het zwaard komt recht vóór hem neer, ook als de cirkel 10 blok opzij ligt.

### O7 — Draaien zonder massa (middel)
- **Feit:** `approachDegrees` met constant 3,5°/t, en tot 40°/t bij `faceNow` (`UnboundWarden.java:61,363`). Tijdens de wind-up
  van ketting en plaat volgt hij elke tick perfect (`UnboundAttacks.java:203-206,273-276`). De plaat heeft geen lock-moment.
- **Effect:** draaischijf-gevoel: de voeten staan vast, de hele reus roteert om zijn as. Daarbij "turret-aim" zonder
  leesbaar lock-moment voor de plaat.

### O8 — Secundaire beweging en leesbaarheid van projectielen (middel)
- De geworpen plaat spawnt op een vast punt (9 omhoog, 2,5 vooruit; `UnboundAttacks.java:271`) en niet uit de hand of de baan.
  Er blijven 6 platen draaien (`UnboundWardenRenderer.java:65-74`). Docstring py:13 noemt een `UnboundWardenModel` die niet
  bestaat; de baan zit in de renderer.
- De ketting bestaat niet als object: er is alleen een stoflijn (`UnboundAttacks.java:211-228`), en "trekken" is een directe
  `setDeltaMovement` van de speler.
- De 4 kettingen aan zijn lijf hebben in `idle` geen enkele beweging (py:110-127): geen spanning, geen zwaai, geen klinken.
- De baan van de platen is een stijve draaischijf: geen eigen bob of tilt per plaat.

### O9 — Arena-beweging is "pop" in plaats van instorten (middel, f2–3)
- `collapse` haalt een heel platform in één tick weg. Alleen 1 op 7 vloerblokken valt als FallingBlock
  (`UnboundArenaScript.java:160-173`). De waarschuwing bestaat uit witte particles en kettinggeluid, maar het platform zelf
  beweegt niet (`:143-158`). De ophaalbrug "trekt op" door rijen te wissen (`:53-70`).

### O10 — Kleinere oorzaken
- **Dood tijdens een aanval:** `fightTick` stopt als `!isAlive()` (`SealWarden.java:240`), dus `attacks.cancel()` en
  `stopTriggeredAnim` gebeuren niet. De lopende actie overschrijft torso en armen in de eerste seconde(n) van `death`.
- **Particle-vloed:** `UnboundEffects.burst/line/arc` sturen **één pakket per punt per speler** met `force=true`
  (`UnboundEffects.java:21-45`). Volgens de vanilla-javadoc van `LevelRenderer.addParticleInternal` negeert `force` zowel de
  afstand als de particle-instelling. Schatting: de mantelgolf geeft gemiddeld ~100 pakketten per tick per speler (piek ~190),
  de sweep-hit 131 in 1 tick, de ketting-release ~100. Mogelijke frame- of netwerkpieken; **meten** (afleiding).
- **Geen reactie op treffers:** alleen de rode flits (`SealWardenRenderer.java:46-48`). Geen schok, flinch of camerashake bij
  dubbele treffers op het slot of in de lichtbundel. Er is al een `CameraShake` in `java/client/weather/CameraShake.java`, maar
  die is package-private.
- **`updateInterval` 3:** positie en rotatie komen in stappen van 3 ticks binnen, met een lerp over 3 stappen. Dat is acceptabel,
  maar Sun (2) en Veil (1) zijn strakker. Na de O1-fix weegt dit zwaarder mee.
- **Zegelslot-hitbox:** volgt de pose-tabel (rechtop, geknield, gezonken), niet de torso-twist van een aanval
  (`UnboundWarden.java:136-140`). Dat is een klein verschil.

---

## 3. Verbeterplannen

Omvang: **S** ≤ ½ dag, **M** 1–2 dagen, **L** > 2 dagen. Client/server-impact staat per plan. Alles blijft multiplayer-veilig:
gameplay op de server, cosmetiek op de client vanuit staat die al gesynct is.

### 3.1 Snelle winst (aanbevolen eerste pakket, samen ±1 dag)

| # | Wat | Waar | Omv. | Server/client |
|---|---|---|---|---|
| P1 | **Lichaam = gesyncte yaw.** Override `createBodyControl()` met een lege `clientTick` en `tickHeadTurn` → `yBodyRot = yHeadRot = getYRot()`, zoals De Onvoltooide (`TheUnfinished.java:351-355`) en The Lost Keeper. Optioneel `.updateInterval(2)` (zoals Sun). | `UnboundWarden.java` (tick/overrides), `ModUnboundWarden.java:31` | S | beide (zelfde code); geen nieuw pakket; iets meer tracking-verkeer bij interval 2 |
| P2 | **Action-transition 0** (animaties beginnen al in rust), en contact-keyframe en server-hit gelijktrekken: server-hit 1 tick ná het contactframe als latentiebuffer, of het contactframe 1 tick vroeger. Body-transition 8 → 5. | `UnboundWarden.java:430-432`; py (timings); `UnboundWardenConfig` defaults in het commentaar | S | client (transition) + server (1 tick) |
| P3 | **Catmullrom-generator:** `keys(pairs, smooth=True)` zoals in `sun_warden_animations.py:75-80`. Smooth voor wind-up, herstel en idle; lineair of "step" alleen op het slagframe zelf. | py:22-34 | S | client |
| P4 | **Baan van de platen zonder sprong:** client-side een geaccumuleerde hoek bijhouden (`orbitAngle += orbitSpeed`; `orbitSpeed` versoepelt naar het doel in ~20 t; spreiding idem). Hoek in wereldruimte (min `yBodyRot`), zodat lichaamsdraaiingen de ring niet meetrekken. Schaal niet overschrijven zolang `unbind` speelt (of de schaal-keys uit `unbind` verwijderen en alles in de renderer doen). | `UnboundWardenRenderer.java:59-75`; client-velden op de entity of een `WeakHashMap` in de renderer | S | client |
| P5 | **Kettingen verbergen ná het springen:** de client noteert `phaseChangedAt` in `onSyncedDataUpdated(DATA_PHASE)`. De renderer verbergt de kettingen pas na 1,6 s; tot dan doet `unbind` het werk (P9). | `UnboundWarden.java` (client-veld), renderer :63-64 | S | client |
| P6 | **Actie stoppen bij de dood:** `stopTriggeredAnim(ACTION, null)` in `die()` (server, gaat via de watchers). | `UnboundWarden.java` | S | server → client-pakket |
| P7 | **Draaien met massa:** hoeksnelheid met versnelling (max 0,5°/t², top 3,5°/t) in plaats van constant. `faceNow` alleen bij aanvalsstart met max 12°/t. Tijdens de wind-up meevolgen op max 6–8°/t. De plaat krijgt een lock 6 t vóór de worp (zoals de ketting). | `UnboundWarden.java:353-365`; `UnboundAttacks.java:203-206,273-276` | S | server |
| P8 | **Hysterese en versnelling bij lopen:** starten boven 7,0 blok, stoppen onder 4,5. De snelheid versoepelt over ~10 t. 8 t vóór een aanval "plant" hij (afremmen). Niet langs de rand schuiven: als de stap buiten `WALK_REACH` valt, stoppen. | `UnboundWarden.java:326-347` | S | server |

### 3.2 Animatiewerk (M, generator en/of Blockbench)

Er zijn twee manieren. **(a) Code:** de Python-generator uitbreiden (sneller itereren, deterministisch, past bij de rest van de
repo). **(b) Blockbench:** de JSON importeren en de sleutelposes met de hand zetten (beter voor organisch gewicht, zoals
mantelgolven en loopcycli). Advies: lopen/zweven en `unbind`/`sink` in **Blockbench** (veel bones, timing op gevoel); aanvallen
en sunk-varianten in de **generator** (afgeleid van bestaande poses). De Blockbench-MCP was in deze sessie niet bereikbaar
(ECONNREFUSED).

| # | Animatie | Lengte | Keyframe-idee | Omv. |
|---|---|---|---|---|
| P9 | `unbind` (herzien) | 3,0 s | 0–0,4 stagger (torso +10°, kop -8°, root -2 px); 0,4–1,4 spanning: `chain_1..4` schaal Y 1,0→1,08, rotatie-jitter ±2° met oplopende amplitude, root-shake; **1,5 snap:** ketting-bones zwiepen naar buiten (rot ±50–70°, pos +6–10 px), schaal → 0 vóór 1,75 (ease-in); 1,5–2,0 rug hol, armen open (bestaand); orbit-burst via de renderer (P4: spreiding 0,7 → 1,55 → 1,35, ease-out-back); 2,0–3,0 settle in de f2-houding (heupen +2–4 px bij zweven). Timeline-keyframe op 1,5: geluid "chain_break" plus camerashake. | M |
| P10 | `sink` (herzien, synchroon met het serverpad, zie §4) | 3,0 s | 0–0,5 wankelt achteruit (heupen -3 px, linkerbeen stap); 0,5–1,0 twee stappen naar de rand; 1,0–1,6 val (armen omhoog, ease-in); **1,6 grijp** de rand (armen klappen op het platform, torso 20°); 1,6–1,8 impact (schok); 1,8–3,0 settle in SUNK; helm splijt 2,0–2,4. | M |
| P11 | `walk` **of** `drift` (fase 2; keuze bij de sparring) | walk 4,8 s (2 stappen à 2,4 s bij 0,077 b/t) / drift 3,0 s | **walk:** contact 0,0/2,4 (been ±22°, scheen 10°, heupen -3 px), passing 1,2/3,6 (heupen +1 px), torso-tegentwist ±6° yaw, armen ±8°, mantel 0,15 s na-ijlend; snelheid via `setAnimationSpeedHandler` = werkelijke snelheid / 0,077; timeline-voetstappen voor geluid en lichte shake. **drift (ontbonden, gewichtloos):** benen hangen (dij -8°/+4°, scheen 12–18°, tenen omlaag), heup-bob ±3 px sinus over 3 s, torso 6–10° voorover in de looprichting (procedureel uit de snelheid in de renderer), mantel sleept 8–14° achteraan. | M |
| P12 | `sweep` (herzien) | 2,4 s | 0–0,9 opbouw (ease-in-out): torso yaw +46, **heupen yaw +15**, gewicht op het achterbeen (heupen -3 px, rechterknie 15°); 0,9–1,25 hold met tremor ±1°; 1,25–1,4 slag (lineair, snel); **1,4 contact**: torso -34, heupen -20, voorknie 20°, heupen -4 px; 1,4–1,8 doorzwaai met overshoot -42 (ease-out); 1,8–2,4 herstel (catmullrom), mantel 2–3 t later dan de torso. | S–M |
| P13 | `chain_throw` (herzien) | 2,4 s | 0–0,7 indraaien (arm achter, heupen tegen); 0,7–1,0 lock-pose met tremor (lees-moment); 1,0 worp; 1,0–1,3 doorgaan; **1,3–1,9 terugrukken** (torso draait terug, hand naar de borst; maakt het "trekken" zichtbaar); 1,9–2,4 herstel. | S |
| P14 | `plate_throw` (herzien) + bone `held_plate` in `hand_left` | 2,0 s | 0–0,5 hand reikt in de baan; **0,5** `held_plate` schaal 0→1 en de dichtstbijzijnde baanplaat schaal → 0 (renderer kiest de index uit de baanhoek); 0,5–0,8 aantrekken; 0,8–1,0 wind-up; **1,0** worp: `held_plate` → 0 in hetzelfde frame waarin de entity spawnt. De spawnpositie volgt de hand: server `handPosition()` + omhoog. De plaat "groeit" na ~3 s terug in de baan. | M |
| P15 | `chain_throw_sunk`, `mantle_sweep_sunk`, `plate_throw_sunk` | 2,4 / 3,0 / 2,0 s | Gegenereerd: elke keyframe van de staande versie **+ SUNK-offset** per bone, en SUNK-constante tracks voor de bones zonder keys. Eerste en laatste frame = de `idle_sunk`-pose. Server kiest de naam op fase. | S |
| P16 | `slam` met reikwijdte | 2,8 s | Server in f3: draaien binnen ±50° van de `facing` van de arena toestaan (`faceNow` met een limiet). Daarbuiten: het merkteken klemmen naar die kegel, of een "ketting/void-kling" die op het merkteken neerslaat (client-effect op hetzelfde frame). Contact 1,5 s; 1,5–2,1 **zwaard blijft steken** (strafvenster). | S–M |
| P17 | `idle` met kettingen | 5,0 s | `chain_1..4`: rotatie ±2–3° met verschillende periodes (5,0/2,5/1,67 s), zodat het gespannen trekken zichtbaar is; catmullrom. | S |
| P18 | `flinch` (aparte controller `react`, alleen bones die de acties niet raken: `chest_plate_*`, `seal_lock`, `crown`, `helm_*`) | 0,4 s | Schok bij een dubbele treffer (slot/bundel): platen +2 px naar buiten, kroon tilt 4°, glow-puls. Server-trigger in `modifyDamage`, met een throttle van max 1 per 10 t. | S |
| P19 | `turn_step` (of procedureel) | 1,2 s | Bij een yaw-verschil > 45° in f1: een voetverzet. Procedurele variant: de renderer leidt de hoeksnelheid af (`yBodyRot - yBodyRotO`) en draait `hips`/`leg_*` met 40 % tegen, met een vertraging van 3–4 ticks. | S (procedureel) |
| P20 | `roar` bij de start van het gevecht | 1,5 s | Na `wake`: borst open, armen gespreid, kop omhoog; timeline-shake. Kan `onFightStart` dekken. | S |

### 3.3 Arena en secundaire effecten (M)

| # | Wat | Waar | Omv. | Server/client |
|---|---|---|---|---|
| P21 | **Ingestorte platforms laten vallen in plaats van verdwijnen:** in de laatste 20 t van de waarschuwing zakt de buitenrand (eerste ring als FallingBlock). Bij `due` vallen de vloerblokken **gespreid over 6–10 ticks** van de verankeringskant naar binnen, met een kleine beginsnelheid en tilt. Alternatief: `BlockDisplay`-entities met `interpolation_duration` (vloeiende client-side kanteling en val, daarna discard). Daarvoor is NBT-load of een AT nodig; **niet geverifieerd** in deze sessie. | `UnboundArenaScript.java:160-186` | M | server (entities); client interpoleert |
| P22 | **Zichtbare ketting bij de kettingworp:** een kleine `UnboundChain`-entity (zoals `UnboundPlate`) of een client-renderer die schakel-quads tekent van de `hand_left`-bone naar het doel. Uitschieten in 3 t, terugtrekken 1,3–1,9 s (P13). Geen gameplay-wijziging. | nieuw; `UnboundAttacks.java:199-230` | M | server spawnt cosmetische entity of trigger; client rendert |
| P23 | **Minder particle-pakketten:** het ring- of lijneffect als één gesynct gegeven (vrij slot in `WardenArena.VALUES`, 3 van 8 in gebruik), of één eigen payload `(centrum, starttick, snelheid, bereik)`. De client tekent de ring zelf, met `force=false` zodat de particle-instelling gerespecteerd wordt. Snelle tussenstap: de puntafstand verdubbelen en om de tick sturen. | `UnboundEffects.java`; client nieuw | S (tussenstap) / M | beide |
| P24 | **Impact-feedback:** GeckoLib-timeline (custom instruction) op elk contactframe → client-camerashake (de bestaande `CameraShake` generaliseren naar `client/`) en een kort hitstop van 2 ticks met animatiesnelheid 0,2. Altijd synchroon met het beeld, puur client. | `UnboundWarden.registerControllers`, client | S–M | client |
| P25 | **Ophaalbrug echt optrekken:** rijen als `BlockDisplay` om het scharnier draaien (zie P21), daarna weghalen. | `UnboundArenaScript.java:53-70` | M | server + client-interpolatie |

---

## 4. Ideale choreografie per fase (telegraph → actie → herstel, in ticks)

Uitgangspunten (eigen afleiding uit Soulslike-ritme): elke telegraph is ≥ 15 t zichtbaar. Er is een **lock-moment**
(houding bevriest, kleine tremor) van 6–10 t vóór de schade. Schade = het zichtbare contactframe (+1 t buffer). Na elke grote
slag volgt een **strafvenster** van ≥ 12 t waarin hij open staat. De pauze varieert (24–40 t) in plaats van vast 30.

### Fase 1 — De wachter (100–60 %), geketend, staat stil
| Beweging | Telegraph | Lock | Actie (schade) | Herstel | Totaal |
|---|---|---|---|---|---|
| Draaien | — | — | hoekversnelling 0,5°/t², max 3,5°/t; bij > 45° een voetverzet (P19) | settle 6 t | — |
| Zwaardboog | t0–18 opbouw, arc-particles vanaf t6, geluid t0 + "trek" t14 | t18–25 tremor, kettingen klinken | t25–28 slag, **contact en schade t28** (+1) | t28–36 doorzwaai, t36–48 herstel (**strafvenster t36–48**) | 48 |
| Kettingworp | t0–14 indraaien, meevolgen ≤ 8°/t | t14–20 lock, richtlijn licht op | t20 worp, ketting schiet uit t20–23, trek bij treffer t23 | t26–38 terugrukken, t38–48 herstel | 48 |
| Mantelgolf | t0–24 verzamelen (mist trekt naar binnen, mantel zwelt, heupen +2 px) | t24–30 indrukken (anticipatie-dip) | t30 worp, golf t30–61 (springen kan) | t40–60 staat open terwijl de golf loopt | 60 |
| Pauze | 24–40 t (willekeurig); wisselen is al geregeld (`previous`) | | | | |

### Fase 1→2 — Ontbinden (60 t, onkwetsbaar)
t0–8 stagger (de drempelslag), t8–28 spanning (kettingen rekken en trillen, geluid zwelt aan), **t30 snap** (kettingen zwiepen weg,
ijzer-particles langs de kettinglijnen, camerashake, baan barst open), t30–40 hol en brul, t40–52 platen zoeken hun ruimere baan
(snelheid versoepelt), t52–60 settle in de f2-houding (zwevend of loopklaar). Daarna 30 t pauze.

### Fase 2 — Ontbonden (60–30 %), loopt/zweeft in het midden, lage zwaartekracht
| Beweging | Telegraph | Lock | Actie | Herstel | Totaal |
|---|---|---|---|---|---|
| Lopen/zweven | start boven 7 blok, versnelt 10 t | — | 0,077 b/t met animatie gesynct aan de snelheid | stop onder 4,5 blok; 8 t afremmen vóór een aanval | — |
| Plaatworp | t0–10 hand in de baan (plaat licht op), t10–16 plaat naar de hand | t14–20 lock (richting vast) | t20 worp uit de hand; vlucht ~15–25 t | t20–40 herstel; plaat groeit terug na ~60 t | 40 |
| Zwaardboog / ketting / mantel | als f1; optioneel ±15 % sneller (sparring) | | | | |
| Tussenplatform | waarschuwing 60 t: scheuren + kettingzwaai, oplopend; −20 t buitenrand zakt | — | val gespreid over 8 t | puin en stof 20 t | — |

### Fase 2→3 — Het krimpende midden (60 t; pad op de server gelijk aan `sink` P10)
t0–10 wankelt achteruit (server: 0 → 0,15 b/t terug), t10–20 twee stappen naar de rand (horizontaal naar de rand boven
`sunkSpot`), **t20–32 val** (server: alleen verticaal, ease-in als zwaartekracht, 5,5 blok), **t32 grijp** (impact, shake, stof
op het platform), t32–60 settle in SUNK. Aanvallen pas als hij **aangekomen** is (niet al op t60 tijdens het glijden). Hij
glijdt niet door de vloer: het pad loopt over de rand.

### Fase 3 — Hangend aan de noordrand (30–0 %)
| Beweging | Telegraph | Lock | Actie | Herstel | Totaal |
|---|---|---|---|---|---|
| Slag uit de put | t0–20 zwaard omhoog, merkteken volgt het doel (binnen een kegel van ±50° of met een void-kling) | t20–30 merkteken vast en wit, tremor | **t30 contact = schade** | **t30–42 zwaard blijft steken = beste moment op het zegelslot**, t42–56 herstel | 56 |
| Ketting / plaat / mantel | sunk-varianten (P15); de mantelgolf start **bij hem** (rand), niet in het midden | | | | |
| Midden krimpt / sokkels vallen | als f2, met gespreide val; de wachter "volgt" de rand met een greep-verplaatsing (korte animatie) in plaats van 0,08 b/t te glijden | | | | |

---

## 5. Risico's en haalbaarheid in MC 1.21.1 / GeckoLib 4.9.3

- **P1 (yaw):** laag risico, al bewezen in de repo (De Onvoltooide, The Lost Keeper). Let op: `placeLock()` en `handPosition()`
  gebruiken `yBodyRot`; na P1 zijn client en server daarin gelijk, en dat is beter.
- **P2 (transition 0):** een triggered animatie die midden in een andere start, snapt dan. Dat gebeurt hier niet, want aanvallen
  wachten op elkaar (`busy`). Bij een fasewissel tijdens een aanval wel; daar de transition van `unbind`/`sink` lokaal 4 laten
  door een aparte controller, of het accepteren.
- **Controllervolgorde:** de GeckoLib-wiki spreekt zichzelf tegen over welke controller wint bij dezelfde bone
  (`_raw/10-geckolib-wiki-fetch.md`). Een nieuwe `react`-controller (P18) daarom alleen op bones die de acties niet raken.
- **Catmullrom op slagframes** kan overshoot geven (bv. arm door de helm). Het slagsegment lineair of in "step" houden.
- **Lopen versus de snelheid:** bij een snelheid uit de config hoort `setAnimationSpeedHandler`, anders gaan de voeten
  alsnog glijden.
- **FallingBlock-aantallen** (P21): een sokkelplatform heeft r ≈ 6,2 en zo'n 120 kolommen. Gespreid over 10 t is dat
  acceptabel; voor meer zijn BlockDisplays goedkoper (geen fysica). De arena-restore ruimt `warden_temp`-tags al op; die tag
  ook aan de nieuwe entities hangen.
- **Dedicated server:** alle voorstellen houden de client-code in `client/` (renderer, shake, kettingrender). Op de server
  komen alleen timings, pad en triggers bij. Geen `Minecraft.getInstance()` buiten `client/`.
- **GameTest:** `UnboundWardenGameTests` (1 test, 900 t timeout) gebruikt geen tick-constanten, maar test na P8/P10 opnieuw
  de fase-3-aankomst.
- **Niet geverifieerd in deze sessie:** de exacte netwerklatentie, de frame-impact van de particle-vloed, de toegang tot de
  `BlockDisplay`-API (setter is mogelijk private) en de exacte package van `EasingType` in 4.9.3. Allemaal meten of opzoeken vóór
  de bouw.

---

## 6. Open vragen voor de sparring

1. **Fase-2-voortbeweging:** echte loopcyclus (zwaar, voetstappen, shake) of **zweven** (ontbonden, gewichtloos, past bij de lage
   zwaartekracht en verbergt voetglijden)? Advies: zweven. Dat is goedkoper en thematisch sterker.
2. **Slag in fase 3:** mag hij binnen een kegel draaien en reiken (±50°), of komt er een void-kling of ketting op het merkteken,
   zodat het merkteken overal mag liggen?
3. **Geworpen platen:** groeien ze terug, of wordt de baan leger naarmate fase 2 vordert (een zichtbare "klok" voor de fase)?
4. **Ritme:** vaste pauze van 30 t, of variatie plus combo's (bv. zwaardboog → direct kettingworp op wie wegrent)?
5. **Instortende platforms:** FallingBlocks (eenvoudig, fysiek) of BlockDisplays (vloeiend kantelen, iets meer techniek)?
6. **Impact-feedback:** camerashake en hitstop bij elke grote slag, of alleen bij treffers op het slot of in de bundel?

---

## Bronnen

- GeckoLib 4-wiki (geverifieerd door de hoofdsessie, zie `docs/research/boss-motion/_raw/10-geckolib-wiki-fetch.md`):
  https://github.com/bernie-g/geckolib/wiki/The-Animation-Controller-(Geckolib4) (transition "or when starting an animation"),
  https://github.com/bernie-g/geckolib/wiki/Triggerable-Animations-(Geckolib4),
  https://github.com/bernie-g/geckolib/wiki/Keyframe-Triggers-(Geckolib4) (sound/particle/custom-instruction keyframes),
  https://github.com/bernie-g/geckolib/wiki/Geckolib-4-Changes (easing, `setOverrideEasingType`, `setAnimationSpeedHandler`).
- Vanilla 1.21.1 (NeoForge 21.1.252, decompiled sources in `build/moddev/artifacts/neoforge-21.1.252-sources.jar`):
  `BodyRotationControl` (75°, 10+10 ticks), `Mob.tickHeadTurn` → `bodyRotationControl.clientTick()`, `Mob.getMaxHeadYRot()` = 75,
  `ServerEntity.sendChanges` (rotatie en kop-rotatie per `updateInterval`), `EntityType.Builder.updateInterval` = 3,
  `LevelRenderer.addParticleInternal` (javadoc over `force`).
- Projectcode (feiten): de bestanden en regels hierboven. Precedenten in de repo: `TheUnfinished.java:351-355`,
  `TheLostKeeper.java:179-194`, `sun_warden_animations.py:75-80`, `ashsworn_animations.py:30`.
- Eigen afleiding (geen bron): de schattingen van tick-vertraging, de particle-pakketschattingen, de choreografie-ticks, de
  stap- en cyclusmaten voor de loopanimatie en de Soulslike-ritmeprincipes.
