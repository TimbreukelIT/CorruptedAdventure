# 09 — Bossgevecht-ontwerp onder Minecraft-beperkingen

Onderzoeksagent, 2026-12-09. Context: `00-brief.md`, `docs/design/fase-4-zegelwachters-concept.md`.
Geen besluiten, wel opties. **Bronnenkanttekening:** de zoekacties leverden vooral ontwikkelaarsblogs op, geen GDC-vault-talks en
geen Mowzie/Cataclysm-broncode. Alles gemarkeerd met **[bron]** komt uit een gevonden pagina (URL erbij); alles met **[eigen]** is
mijn afleiding of algemene kennis van MC/GeckoLib en moet bij de bouw gecontroleerd worden. Frame- en tijdgetallen zijn
vuistregels, geen canon.

**Update 2026-12-09 (verificatie):** de Game Developer-artikelen zijn volledig gelezen en de broncode van Mowzie's Mobs (1.21.1,
GeckoLib 4.8.3) en L_Ender's Cataclysm (1.20.1) is doorgenomen. Geverifieerde punten staan nu als [bron: URL], correcties als
**Gecorrigeerd**. Nieuwe inzichten: sectie 11 "Verificatie 2026-12-09"; uittreksels in `_raw/11-gamedeveloper.md`,
`_raw/11-mowziesmobs.md`, `_raw/11-cataclysm.md`.

---

## 1. Samenvatting

1. Een goed bossgevecht draait om een **leesbare cyclus**: tell (anticipation) → actief → recovery (= punish-venster). Spelers verwijten
   de speler, niet het ontwerp, mits de tell duidelijk is. **[bron]**
2. De huidige "stroefheid" is vermoedelijk geen balansprobleem maar een **animatie-/overgangsprobleem** (harde cuts, geen blend,
   AI-staat los van animatie, kop-snap). **[eigen, hypothese; moet in de testrun gemeten worden]**
3. Minecraft mist een dodge-roll. De speler heeft sprint-jump, strafe, schild, boog, enderpearl. Dus: **ruimte-gebaseerde** ontwijking
   (grondmarkers, brede veilige zones, lange tells), geen i-frame-ontwijking. **[eigen]**
4. Reuzen-mobs (9-11 blokken) werken alleen met **multipart-hitboxes**, eigen reach-berekening vanaf de rand van de hitbox en
   **gecontroleerd pad** (arena zonder smalle gangen voor de boss). **[eigen]**
5. Het meeste "gewicht" zit in **feel**: hitstop, schermschudden (trauma-model), geluid, stofdeeltjes, voetstappen die de camera raken.
   Spaarzaam gebruiken; altijd uitschakelbaar. **[bron: molbv, skills.sh, itch.io]**
6. Fasewissel = spektakel + **reset van de situatie** (korte onkwetsbare cinematic van 2-4 s waarin de arena verandert, speler kan
   herstellen/positioneren), niet alleen "meer HP-balk".
7. Multiplayer: aggro niet op "dichtstbij" laten flippen, schaal ook de *druk* (aantal gelijktijdige area-attacks), niet alleen HP.
8. Dungeon en boss versterken elkaar als de **gimmick van de dungeon in het gevecht getoetst** wordt (sectie 7).
9. Per wachter staan in sectie 6 concrete leesbaarheids- en vloeiendheidsverbeteringen; sectie 5 is de checklist.

---

## 2. Bevindingen: algemeen bossontwerp

### 2.1 Telegraphing en de aanvalscyclus
- Elke gevaarlijke aanval hoort een zichtbare of hoorbare cue te hebben (wind-up-animatie, kleurflits, geluid) **[bron]**
  https://gamedeveloper.com/design/enemy-attacks-and-telegraphing ; https://saschb2b.github.io/game-mechanics/concepts/enemy-intent-telegraph
- Dark Souls 3-analyse (Jerry Zhang, 2022): aanval = anticipation, attack, recovery; het artikel splitst dit in vijf fasen:
  Opening Pose → Attack Signal (hitbox nog uit) → Attack (hitbox 2-4 frames actief) → End Pose → Return (= window of opportunity).
  Minimumduren: Attack Signal + Attack **≥ 340 ms**, End Pose als lokaas **≥ 240 ms**, End Pose vóór Return **≥ 170 ms**
  [bron: https://www.gamedeveloper.com/game-platforms/anatomy-of-an-enemy-attack-in-dark-souls-3]. Details in sectie 11.
- Rhythm = cyclus van attack-, punish- en recovery-vensters; speler leert dit "voelen" **[bron]**
  https://choostgames.com/blog/what-makes-a-good-boss-fight/ (niet opnieuw gelezen)
- ~~Praktijkvoorbeeld: een fase-2-slam met 6 frames wind-up gaf de meeste doden; verlengd naar 14 frames + apart geluid loste het op.~~
  **Gecorrigeerd:** deze anekdote staat **niet** in het genoemde readability-artikel (ook niet in het DS3- of telegraphing-artikel).
  Herkomst onbekend; niet als bron gebruiken.
- Fairness-test: een mislukking moet naar een concrete speler-fout te herleiden zijn; het punish-venster is de beloning voor het
  lezen van het patroon. Readability = telegraphing (vooraf) + expectations (consistente visuele taal, schade past bij het
  gevoel van gevaar) [bron: https://www.gamedeveloper.com/game-platforms/designing-for-difficulty-readability-in-arpgs, Alex Kubodera 2022].
- Telegraph als korte vertraging vóór de aanval ("Can you avoid my damage?"); bij projectielen vooral via VFX/SFX (charge-up)
  [bron: https://www.gamedeveloper.com/design/enemy-attacks-and-telegraphing, Mike Stout 2015].
- Afleiding voor MC (20 TPS = 50 ms per tick): een tell moet minstens ~10-20 ticks (0,5-1 s) zijn voor gewone aanvallen en 30-40
  ticks (1,5-2 s) voor one-shot-achtige area-aanvallen, omdat spelers geen i-frame-ontwijking hebben en door server-ping later reageren.
  **[eigen]**

### 2.2 Variatie, combo-strings, "de boss leert je het"
- Souls-bossen hebben doorgaans minstens ~5 aanvallen die op elk moment gekozen kunnen worden, plus extra per fase **[bron:
  https://www.gamedeveloper.com/design/the-impact-of-dark-souls-on-boss-design, Josh Bycer 2021; geverifieerd: "at minimum five
  different attacks"]**.
- Hollow Knight: False Knight = duidelijke smash met schokgolven die je overspringt; Mantis Lords = fasen waarin eerst één en dan
  drie tegelijk vechten **[bron]** https://kistofe.github.io/Boss-Design
- Eigen principes, algemeen bekend in boss-design-commentaar, hier niet met een specifieke bron gestaafd **[eigen]**:
  - *De boss leert je het*: eerste fase toont elk element van de latere fase in kleine vorm (laag-risico variant).
  - Combo-strings van 2-3 aanvallen met **vaste** volgorde per aanval zijn leesbaarder dan volledig willekeurig; willekeur zit in
    *welke* string, niet in de timing binnen een string.
  - Elke string eindigt in een duidelijk **recovery** (boss is traag/kwetsbaar/uit balans) = beloningsmoment.
  - Pacing: aanval, stilte, aanval. Een constante stroom vermoeit en maakt tells onleesbaar.

### 2.3 Monster Hunter (gewicht, hitzones)
- Hitzones als systeem: zachte delen hebben hoge, harde delen lage waarden; spelers worden beloond voor het staan bij de lucratieve
  zones; kleine verschillen in hitboxes worden sterk gevoeld **[bron]** https://hotpockethpe.neocities.org/essays/mhcohost ;
  https://gamestegy.com/post/monster-hunter-world-iceborne/275/hit-zone-values.-how-do-they-work
- Hitzones kunnen tijdens het gevecht veranderen (modder maakt kwetsbaarder voor water) **[bron]** (zelfde zoekresultaten).
- Monsters worden met de hand geanimeerd, gameplay-idee eerst, uiterlijk daarna **[bron]**
  https://www.siliconera.com/challenges-designing-animating-monsters-monster-hunter/ (snippet; interview-details niet geverifieerd).
- **Afleiding:** gewicht = lange anticipation + zware impact + trage recovery. Een groot wezen dat even snel switcht als een zombie leest
  als "schaduwbokser", niet als kolos. De vier wachters zijn ~9,5-11 blokken: hun acties moeten per stap/zwaai zichtbaar tijd nemen.

### 2.4 Shadow of the Colossus (klimmen)
Geen bron gevonden in de zoekacties. Uit eigen kennis **[eigen]**: de kolos is de arena; je ontdekt zwakke plekken door erop te klimmen
en vast te houden terwijl hij schudt (stamina als spanning). Voor MC is "op de boss klimmen" mogelijk maar duur (zie risico's); de
bruikbare afleiding is *de boss als terrein*: de speler moet een bepaalde plek bereiken (rug, hand, lantaarn) in plaats van alleen
naar hem toe te slaan.

### 2.5 Game feel
- Swink: "real-time control of virtual objects in a simulated space"; de term heeft geen formele definitie **[bron]**
  https://Www.wikipedia.org/wiki/Game_feel
- Hitstop ~40-60 ms bij schade of fasebreuk; veelgebruikte standaard 0,08 s; houd onder ~0,15 s **[bron]**
  https://molbv.github.io/blog/2025-06-24-juice-polish.html ; https://skills.sh/gamedev-skills/awesome-gamedev-agent-skills/game-feel
- Schermschudden: kort (0,1-0,3 s), liefst met een vervallende "trauma"-waarde zodat kleine treffers weinig doen en grote hard
  aankomen **[bron]** zelfde. Overdaad (shake + hitstop op elke voetstap) veroorzaakt misselijkheid; bied "reduce shake/flashing" aan
  **[bron]** zelfde.
- Muziek/audio: per fase een eigen laag, stilte vlak voor een zware aanval, een duidelijke geluidscue per aanvalstype **[eigen,
  algemene praktijk; geen specifieke bron gevonden]**.

---

## 3. Bevindingen: de Minecraft-kant (alles [eigen], te verifiëren in 1.21.1 tenzij anders vermeld)

| Onderwerp | Wat dit betekent voor het ontwerp |
|---|---|
| Geen dodge-roll | Ontwijking = bewegen uit een gemarkeerd gebied. Sprint-jump geeft ~5-7 blokken snelheid; schild blokkeert maar wordt door bijlen uitgeschakeld; boog/enderpearl geven afstand. Maak veilige zones groot en tells lang. |
| Attack-cooldown (1.9+) | Volle damage vraagt volle cooldown, dus de speler kan niet "hit en weg" in 0,3 s. Punish-vensters moeten ~1,5-3 s zijn (1-2 volle zwaaien) om bevredigend te zijn. Het `attack_speed`-attribuut geldt in praktijk alleen voor spelers **[bron]** https://bugs.mojang.com/browse/MC-271703 / NeoForge-docs https://docs.neoforged.net/docs/entities/attributes |
| Speler-reach | `entity_interaction_range` standaard 3 blokken (spelerbereik) **[bron]** zelfde NeoForge-docs. Een boss van 11 blokken heeft een hitbox waarvan de rand pas bij ~4 blok van het midden ligt; melee op benen/voeten is mogelijk, op de kop niet. Geef de boss daarom lage, aanraakbare "gewaagde" zones of laat hem zich bukken/neerknielen (recovery). |
| Hitbox | Een MC-entity heeft één axis-aligned doos (geen rotatie). Een 9-11 blok hoge mob met breedte 4-5 is een rechte kolom; zwaaien met armen zijn geen hitbox. Oplossing in de mod-wereld: **multipart** (zoals de Ender Dragon: `PartEntity` met eigen kleinere dozen, NeoForge `isMultipartEntity`/`getParts`) voor armen/hoofd/zwaard; schade per deel vermenigvuldigen = Monster Hunter-hitzones. Kost: server-sync, positie per tick, en `hurt` op het part doorsturen. **Geverifieerd:** Mowzie's Wroughtnaut (2,5×3,5) en Frostmaw (4×4) gebruiken géén multipart; de zwakke plek van de Wroughtnaut is een **hoektest** in `hurt()` (alleen schade van achteren, buiten de voorste 220°) tijdens een kwetsbaar-venster. Cataclysm's Netherite Monstrosity (3×5,75) heeft één extra part (hoofd 1,6×2,5) via Forge-multipart [bron: `_raw/11-mowziesmobs.md`, `_raw/11-cataclysm.md`]. |
| Aanvalsbereik van grote mobs | Vanilla-melee-AI meet vanaf het midden en is op een grote mob bijna nutteloos. Eigen berekening: afstand van de speler tot de rand van de hitbox / het aanvalsdeel, en zijn aanvallen zijn **vlakken** (cirkel, kegel, lijn) die per tick op spelers in dat vlak testen, niet op "target in reach". **Geverifieerd:** zo doet Mowzie het: op één vaste tick alle wezens in een doos ophalen, dan horizontale afstand − halve breedte van het doel ≤ `range` en hoek binnen `arc` t.o.v. `yBodyRot` (Wroughtnaut: range 5, arc 100°; Frostmaw-veeg: range 6,5, hoogte 6, arc 135°) [bron: https://github.com/BobMowzie/MowziesMobs-Public/blob/main/src/main/java/com/bobmowzie/mowziesmobs/server/ai/animation/AnimationAreaAttackAI.java]. |
| Knockback | Spelers vliegen ver weg van zwaar damage; stel knockback per aanval in en ruim vallen op (void/putrand in 4→5). Boss krijgt `knockback_resistance` 1; hitstop-effecten niet via knockback maar via animatie. |
| Vastlopen | Grote mobs lopen vast op randen, kolommen en de rand van sokkels. Houd de **vechtvloer vlak en zonder smalle doorgangen**; pillars zijn obstakels die de boss niet hoeft te omzeilen (hij mag er doorheen "breken" als arena-event) of staan buiten zijn pad. Mogelijk eigen `MoveControl` die rechtstreeks beweegt zonder pathfinding in de arena. |
| Door muren | Een grote hitbox hangt in wanden. Houd de boss bewust binnen een rond, vlak vechtveld; zet de arenarand op hitbox-straal + marge. |
| Spelervrijheid | In een arena van Ø 39-63 kan de speler pearlen, bouwen (nu verboden: tempel beschermd), vliegen (geen elytra tot latere fasen). Beperk lopen op de rand niet kunstmatig, maar zorg dat de rand zelf onaantrekkelijk is (geen cover achter randen waar de boss niet kan). |
| Ranged-exploit | Een boog uit de verte tegen een stilstaande boss maakt elke melee-tell irrelevant. Mitigaties: boss sluit af met een **dash/teleport/grondslag** naar de verste speler; ranged-schade krijgt een debuff/lagere multiplier of alleen op bepaalde "open" momenten. |

### 3.1 Wat Cataclysm, Mowzie, Bosses of Mass Destruction doen
**Update 2026-12-09:** de broncode van Mowzie's Mobs en Cataclysm is inmiddels gelezen; zie sectie 11. De alinea's hieronder zijn
de oorspronkelijke stand. Wat de gevonden pagina's wel melden **[bron]**:
- Mowzie's Mobs: cinematisch gevecht met met de hand gemaakte bosses en slimme AI; voorbeeld: de Ferrous Wroughtnaut moet zijn bijl in
  de grond slaan, waarna je naar zijn rug moet rennen om te slaan (vaste kwetsbaarheidsmoment)
  https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs
- Blombosses: de vuistklap van Blom is een **kegelvormige schokgolf** die staan vlak voor de boss straft
  https://www.curseforge.com/minecraft/mc-mods/blombosses
- Omni Mobs: melee-bereik van een aanval is gekoppeld aan de hitbox bij de afstandsberekening (reach 3)
  https://modrinth.com/mod/omni-mobs/version/0.2.2

Eigen kennis, voor verificatie in de spelletjes zelf **[eigen]**: Mowzie en Cataclysm gebruiken GeckoLib-/eigen animatiesystemen,
animatie-gedreven aanvallen (schade op keyframe of vaste tick-offsets), grondmarkers/deeltjes voor area-aanvallen,
projectielpatronen (rijen, spiralen, ring), en vrijwel altijd een lang uitgesproken "staggered/stunned"-moment na zware aanvallen.
**Gecorrigeerd na broncode (2026-12-09):** schade valt in beide mods op **vaste server-tick-offsets**, niet op keyframes. Mowzie
gebruikt twee systemen naast elkaar (LLibrary-animaties met servertick-teller voor Wroughtnaut/Frostmaw; GeckoLib 4.8.3 + een eigen
"Ability"-systeem met STARTUP/ACTIVE/RECOVERY-secties voor de nieuwere mobs). Cataclysm 1.20.1 gebruikt voor de nieuwere bosses
**geen GeckoLib** maar vanilla `AnimationState` + keyframe-animaties op een `HierarchicalModel`, gestuurd door één gesynchroniseerde
int `ATTACK_STATE`. Het kwetsbaar-venster na een zware aanval is bevestigd (Wroughtnaut: ~3 s na de verticale slag).

---

## 4. Waarom voelt de motion "stroef"? (hypotheses, volgorde van waarschijnlijkheid) [eigen]

1. **Harde animatiewissels**: GeckoLib-controllers met transitielengte 0 laten de pose springen. Zet per controller 4-8 ticks
   overgang, en laat aanvallen terugvloeien naar idle/walk via dezelfde overgang.
   **Nuance na broncode:** Mowzie start aanvallen juist **met transitie 0** (harde start, ook buiten beeld) en gebruikt 4-10 ticks
   alleen voor idle/lopen. Hun vloeiendheid komt uit de geanimeerde anticipatie zelf plus procedurele lagen (zie sectie 11). Een
   transitie op de aanvalsstart vertraagt de tell en verschuift hem t.o.v. de server-ticks; de overgang terug naar idle/lopen is wél een
   blend.
2. **Server-tick (20 Hz) tegenover client-weergave**: positie/rotatie worden geïnterpoleerd, maar `yBodyRot`/`yHeadRot` springen als de
   AI het doel wisselt. Draaien moet **gelimiteerde hoeksnelheid** hebben (bv. 8-15 graden/tick, minder tijdens zware aanvallen).
3. **AI-staat ≠ animatiestaat**: als de AI-goal de aanval start maar de animatie pas na een client-sync (`triggerAnim`) begint,
   zie je glitches en schade vóór de zwaai. Beter: één bron van waarheid, de server zet een staat + tickteller; de client speelt de
   animatie af op basis van die staat en teller; schade volgt op **vaste tick-offsets** die bij de keyframe-tijden horen
   (of GeckoLib-keyframes met `customInstructionKeyframeHandler`; alleen client, dus de server moet dezelfde offsets kennen).
   **Geverifieerd:** precies dit doen Mowzie (server stuurt "use ability"/"animation"-packet, beide kanten tellen dezelfde
   sectie-ticks) en Cataclysm (`ATTACK_STATE` + `attackTicks`, entity-event zet de client-teller op 0).
4. **Loopcyclus niet gekoppeld aan snelheid**: walk-animatie met vaste speed op variabele beweging laat de voeten glijden. Koppel
   `animationSpeed` aan snelheid of laat de boss alleen met vaste stap-snelheid bewegen.
   **Geverifieerd:** Mowzie (Elokosa) schrijft de loop als code op `limbSwing` (de vanilla loopfase, die met echte verplaatsing
   meeloopt) en mengt vier looprichtingen op gewicht; Cataclysm gebruikt vanilla `animateWalk(limbSwing, limbSwingAmount)`.
5. **Geen anticipation/follow-through**: modellen die direct in de aanvalspose springen, zonder de tegenbeweging (terugtrekken,
   inademen, doorzwaaien) lezen als goedkoop. Plan per aanval 3 poses: tell, strike, settle.
6. **Aanvalsbeslissingen elke tick**: de boss kiest elke tick opnieuw, dus hij wisselt tussen idle/lopen/draaien. Gebruik een
   **staatsmachine** met minimale duur per staat en een "global cooldown" tussen aanvallen.
7. **Hitstop en camera ontbreken**: zonder impactfeedback voelt alles drijvend (sectie 2.5).

Concrete meetvraag voor de gebruiker/agent: in welke van de bovenstaande ziet de gebruiker de stroefheid (springen van poses, draaien,
voeten, aanvalstiming)?

---

## 5. Checklist "goed bossgevecht in deze mod"

**Leesbaarheid**
- [ ] Elke schadegevende aanval heeft een tell van ≥ 10 ticks (klein) / ≥ 30 ticks (zwaar), met uniek geluid én uniek deeltje/kleur.
- [ ] Elke area-aanval toont **vooraf** zijn vorm op de grond (marker-deeltjes, glowing blokken, ring die zich vult) en blijft zichtbaar tot de impact.
- [ ] Marker-kleuren per betekenis gelijk in alle vier de gevechten (bv. wit = schokgolf, oranje = vuur/stortzone, groen = gif).
- [ ] Het schadevlak komt overeen met wat de animatie toont (geen onzichtbare reach).
- [ ] Er is altijd een **veilige plek** die in redelijke tijd (sprint-jump) bereikbaar is.
- [ ] Eerste fase bevat alle bouwstenen die in fase 2/3 worden gecombineerd (de boss leert het je).

**Ritme en eerlijkheid**
- [ ] Aanval = tell → actief → recovery; recovery ≥ 1,5 s bij zware aanvallen (punish-venster).
- [ ] Pauzes tussen strings (stilte) van 1-2 s, anders is er geen ademruimte.
- [ ] Geen aanval die bij normale reactie onvermijdelijk is, behalve met bewuste eis ("schild omhoog" is een geldige oplossing).
- [ ] Schade-pieken per aanval gebonden: niet meer dan ~40-50% van een volle-iron-speler HP in één klap (config-afstelbaar).
- [ ] Geen "tweede aanval tijdens recovery van de eerste" zonder tell (geen verborgen chains).

**Feel en gewicht**
- [ ] Hitstop 3-5 ticks (60-100 ms) op zware speler-treffers en bij fasewissels; ≤ 3 ticks bij gewone treffers; optioneel uit te schakelen.
- [ ] Camera-trauma bij impact in een straal rond de impact; schaalt met afstand; instelbaar/uit te zetten.
- [ ] Voetstappen en landingen met stof/stenen en lage geluiden bij de grote vorm.
- [ ] Boss draait met begrensde hoeksnelheid; geen kop-snap; geen glijdende voeten.
- [ ] Alle animatiewissels hebben overgangen; geen pose-sprongen.

**Fases en arena**
- [ ] Fasewissel = 2-4 s cinematic: boss onkwetsbaar of gestaggerd, arena verandert zichtbaar en hoorbaar, spelers krijgen herstel-/positioneertijd.
- [ ] Arena-veranderingen worden 3-5 s vooraf aangekondigd (scheuren, trillen, geluid), nooit instant.
- [ ] Vloer-/platformveranderingen zijn tolerant: val/uitworp is geen dood (voorlopig besluit 4→5).
- [ ] De boss kan niet vastlopen: vlakke vloer, pillars buiten het pad of "breekbaar" scripted.

**Multiplayer**
- [ ] Aggro verwisselt niet elke tick; richtkeuze blijft ≥ 3-5 s op een speler, tenzij een aanval ("charge naar de verste speler") dit bewust doorbreekt.
- [ ] Schaling +50% HP per extra vechter; daarnaast ook meer **gelijktijdige** area-aanvallen of marker-aantallen, anders blijft het gevecht te makkelijk in groep.
- [ ] Dode spelers staan buiten de arena en kunnen kijken (spectator-achtig) of niet storen; credit blijft (besluit 6).
- [ ] Alle staat server-side; marker-deeltjes en geluid via netwerkpakket/gesyncte staat, geen client-beslissingen.

**Dungeon-koppeling**
- [ ] De gimmick van de dungeon (sectie 7) wordt in de baas getoetst; nuttige spelersbouwstenen uit de dungeon werken in het gevecht.

---

## 6. Per wachter: concrete verbeterideeën (leesbaarheid en vloeiendheid)

Alle ideeën zijn **[eigen]** voorstellen, afgeleid van het concept-doc; uitwerking en getallen via sparring/config.

### 6.1 De Sluierwachter (grens 1→2, ~9,5 blok, mistridder met lantaarn)
- **Leesbaarheid:** de lantaarn is de natuurlijke telegraaf. Elke aanval start met de lantaarn die op een vaste manier beweegt
  (hoog = overhead/zwaard, laag = mist-aanval, schommelend = teleportatie in mist). Kleur van het lantaarnlicht = type aanval.
- **Zwaardzwaai:** brede halve cirkel als grondmarker (witte rand) 15 ticks vooraf; recovery: ridder steunt op zijn zwaard (1,5-2 s open).
- **Fase 2 (hij wordt de mist):** het "alleen in sokkellicht vast"-idee is al een leesbare regel; maak het zichtbaar door de
  sokkelcirkels als vaste, gloeiende vlakken te tekenen, en laat de mist-vorm een **herkenbare silhouet** houden (lantaarn blijft
  zichtbaar zodat de speler altijd weet waar hij is).
- **Vloeiendheid:** rijden/stappen met grote, trage pasjes; geen lopen als zombie. Laat de mantel als secundaire beweging
  (follow-through) meeslepen, ook als de boss stilstaat.
- **Fase 3 (middenvloer stort in):** instortscheuren 3-4 s vooraf; de val is een uitworp naar de galerij, geen dood.
- **Multiplayer:** teleport-in-mist nooit direct naast een speler die net geraakt is (min. afstand en minimaal 20 ticks tell met lantaarnflits).

### 6.2 De Zonnewachter (grens 2→3, ~11 blok, vierarmige zandsteen-schildwacht)
- **Leesbaarheid:** vier armen = vier "kanalen". Elk gebruikt een eigen aanvalsrol met herkenbare houding: boven-links schild (blokkeren/
  druk), boven-rechts glaive (lijn/boog), onder-armen (grond-stampen/zandstorm). Zo leest de speler wat er komt aan de arm die oplicht.
- **Hitzones:** gebroken zonneschijf op de rug of borst als zwakke plek (hoog schadevermenigvuldiger) die alleen open is na een
  schildslag-recovery; het schild is een hoge-resistentie-deel. Dit maakt "waar sla ik" expliciet (Monster Hunter-principe, sectie 2.3).
- **Schild-gimmick:** wat speler-schild doet tegen zijn glaive-slag (halve schade, geen knockback) of pareren met timing (optioneel).
- **Fase 2 (duinen stijgen, zuilen storten):** vallende zuilen met rode/gele marker vooraf; dit is zowel hindernis als wapen (kan de
  boss ook raken? **vraag voor sparring**).
- **Fase 3 (stormmuur kruipt r 15 → 8):** de muur zichtbaar en traag; ranged-exploit gesloten omdat de arena krimpt en de boss in de
  kern staat. Zichtbare "veilige" cirkel op de grond.
- **Vloeiendheid:** zware, langzame stappen met trillende bodem (kleine camera-trauma in 8 blok); armen hebben eigen animatie-lagen
  (GeckoLib bone-groups), zodat hij met de ene arm slaat terwijl de andere nog aan het terugkomen is.

### 6.3 De Asgezworene (grens 3→4, ~11 blok, bronzen askoning, lavazwaard, lege bronkruik)
- **Leesbaarheid:** de lege bronkruik is zijn "tell-orgaan": druppelend/dampend = zijn water-fase bijna aan; lavazwaard gloeit rood
  vlak voor een slag. Oranje = vuur, grijs = as (zicht), blauw = water (fase 3).
- **Aswolk als zichtprobleem:** de aswolk **mag nooit de tells verbergen**. Hou de marker-deeltjes lichtgevend/zichtbaar door as,
  en beperk de fog tot een niveau waarin de boss en de grondmarkers zichtbaar blijven (gelijke eis aan alle fogs: mist 1→2).
- **Lavakanalen/koudlavabruggen:** kanaalrichting wijzigt alleen op een **vaste ritme** (bv. elke 10 s, met 3 s waarschuwing), anders
  voelt de arena onbeheersbaar.
- **Zwaard-strings:** 2-3 slagen met telkens zwaardgloeien; laatste slag laat lavaplas achter (blijft 4-5 s), recovery 2 s.
- **Fase 3 (water breekt in, glad):** glad = ijs-/natte-vloerphysics is lastig in MC (vanilla "gladheid" van blokken is er voor ijs);
  alternatief: **sterke stroming/duw** (water-particles + knockback) in plaats van glad. Vraag: hoe belangrijk is "glad"?
- **Vloeiendheid:** zware, trage zwaai; gewicht komt van lange wind-up en korte, harde impact + hitstop op de grond.

### 6.4 De Ontbonden Wachter (grens 4→5, ~11 blok, kettingridder, void)
- **Leesbaarheid:** kettingen zijn natuurlijke telegraaf: zwaaiende ketting = lijnaanval, strakke ketting = draai/grijp. De ketting
  krijgt vooraf een lijn als grondmarker.
- **Platforms/void:** de speler heeft geen dodge-roll en platformovergangen zijn kostbaar; maak tussenplatforms **altijd breed
  genoeg** (min. 5-7 blokken) en laat de breek-timing precies 3 s zijn met zichtbare scheuren (uit het concept).
- **Lage zwaartekracht (fase 2):** hier vervalt sprint-jump-ritme; maak aanvalsvensters een fractie langer en geef een zichtbare
  "zweef"-indicatie. Test dit expliciet op misselijkheid/controle; lage zwaartekracht met schildspelers kan vastlopen.
- **Gif → glitch:** glitchruis als echte client-fog/shader kan leesbaarheid vernietigen. Houd de **tells los van het glitch-effect**
  (marker-vlakken blijven helder; glitch is vooral op de randen van het beeld en op de boss zelf).
- **Fase 3 (midden krimpt Ø 15 → 7):** hier is het grootste ranged-exploit-risico opgelost (krimp dwingt melee). Maar bij meerdere spelers
  wordt Ø 7 krap voor 4 spelers; schaal de kern met spelersaantal (bv. Ø 7 + 2 per extra speler).
- **Vloeiendheid:** de ridder is "bijeen gehouden" door kettingen; animeer dit als een samenstel: romp, hoofd en armen reageren met
  vertraging op elkaar (secundaire beweging), wat tegelijk gewicht én onrust uitstraalt.

---

## 7. Dungeon en boss versterken elkaar: de gimmick wordt getoetst

Principe **[eigen]**: het gevecht test wat de dungeon geleerd heeft; de boss gebruikt een zwaardere, gecombineerde versie van een
mechanic die de speler onderweg ontmoette. Spelers die de dungeon overgeslagen hebben (er is geen overslaan, maar een speler die
passief mee-liep) merken dat.

| Grens | Mogelijke dungeon-gimmick (voor sparring met de andere researchers 06/07) | Hoe het gevecht dit toetst |
|---|---|---|
| 1→2 Sluierwachter | Mist en licht: gangen waar je alleen via lantaarn/lichtbronnen kunt zien; sokkellicht als veilige zone | Fase 2 "alleen in sokkellicht vast" is dezelfde regel; de speler kent het principe uit het klooster |
| 2→3 Zonnewachter | Zon/schaduw: zonlicht-puzzels, schilden/spiegels die licht doorgeven; instortende zuilen | Fase 2 zuilen storten in; fase 3 zon/storm met de schild-rol; speler gebruikt dezelfde schild-/dekkingsregels |
| 3→4 Asgezworene | Lava/koud-lava: kanalen en bruggen, stoomkamers (zichtbaarheid) | Fase 2 lavakanalen en bruggen; ritme van open/dicht dat de speler in de dungeon leerde |
| 4→5 Ontbonden Wachter | Kettingen/platforms/void: touwwerk-passage; lage zwaartekracht; zelf ontbindend pad | Fase 2-3 platforms en lage zwaartekracht; uitworp bij vallen is dezelfde als in het voorhof |

Concrete regels:
- **Toets, niet straf:** de dungeon introduceert de mechanic veilig; het gevecht combineert het met dreiging.
- **Voorbereiding telt:** items/bouwstenen uit de dungeon (sleutelmaterialen zijn al zo'n koppeling) werken in het gevecht.
  Bijv. zielkristal lichtbronnen die de speler bewust kan bijplaatsen? (Beperkt door "niets plaatsen in de tempel": **vraag**: mag een
  speler *tijdelijke* lichtbronnen plaatsen, of alleen mechanisch geactiveerde sokkels?)
- **Terugkeer-handeling:** na het gevecht opent de poort, en de dungeon toont zichtbaar het "gebroken" resultaat (muur valt weg voor
  jou). Het zegel breken is het slotakkoord; maak de eerste stap daarna zichtbaar.
- **Herbevechten:** de dungeon hoeft niet opnieuw doorlopen; wel de sokkels (besluit 4). Overweeg een korte "sneltoegang" na de eerste
  winst (open vraag).

---

## 8. Risico's en haalbaarheid in MC 1.21.1

| Risico | Impact | Mitigatie |
|---|---|---|
| Multipart-hitboxes | Meer netwerk-/tickkosten; parts positioneren per tick; bugs met tracking van `PartEntity` | Alleen 2-4 parts per wachter; testen op dedicated server; fallback = enkele doos met vaste "zwakke-plek-hoogte" via hit-hoogte-check |
| Per-keyframe schade | Keyframes zijn client-only in GeckoLib; server moet eigen tick-offsets kennen | Eén datatabel per aanval (tell/active/recovery in ticks) die zowel server-goal als animatie-JSON voedt (Mowzie: `AbilitySection`-track per aanval) |
| Grondmarker-deeltjes in grote aantallen | Client-FPS en netwerk (veel deeltjes bij 4 spelers) | Marker als gesynct gebied (type + vorm + tijd) en client tekent lokaal met begrensde dichtheid; of echte "marker-entiteiten" met korte levensduur |
| Fog/glitch-effecten | Leesbaarheid, misselijkheid, shader-conflicten | Altijd een leesbare tell-laag; gebruikersoptie "reduce effects" |
| Echte-blok-arenaveranderingen | Chunk-updates, lichtberekening, terugzetten bij disconnect | Reeds in besluit 13; batch blokupdates per tick en begrens het aantal per tick |
| Lage zwaartekracht | Lastig te voorspellen voor spelers, schild-/boogballistiek verandert | Alleen in fase 2 van 4→5; visuele aanduiding |
| Aggro-wisselingen | Boss draait steeds om; chaos met 4 spelers | Aggro-timer + "tel-gewicht" (schade, nabijheid) met hysterese |
| Ranged-exploits | Alle tells irrelevant | Zie sectie 3 mitigatie; wachter reageert op afstand met "jacht"-aanval |

---

## 9. Open vragen voor de sparring

1. Waar zit de stroefheid precies volgens de gebruiker (sprong tussen poses, draaien, voeten, timing van schade)? Dit stuurt
   welke maatregelen uit sectie 4 eerst moeten.
2. Mag de boss een **gestaggerd/neerknielend** moment hebben waarin hij laag staat (punish-venster, bereikbaar voor melee)? Hoe
   expliciet mag dit zijn?
3. Multipart-hitboxes (zwakke plekken, schildarm) ja/nee? Kost vs. leesbaarheid.
4. Mogen speler-schilden pareren (timing) of alleen blokkeren? Hoe belangrijk is de schildspeler als archetype?
5. Hitstop/camerashake: standaard aan met opt-out, of standaard uit? Moet het in de client-config komen?
6. Ranged-uitbuiting: is het een geldige speelstijl, of dwingt de boss melee? (bv. vaste "jacht-aanval" voor ranged)
7. Fasewissel als cinematic van 2-4 s: mag de speler ondertussen schade doen (nee voorstel), of alleen positioneren?
8. Schaling voor multiplayer: alleen HP (+50 % per extra vechter) of ook aanvalsdruk en kerngrootte?
9. Dungeon-gimmick-keuze per grens (afstemmen met researchers over puzzels/omgeving): welke mechanic neemt de boss over?
10. Mag een speler tijdelijk dingen plaatsen in de arena (bv. lichtbron, schild-dekking) ondanks "tempel beschermd"?

---

## 10. Bronnenlijst (gevonden in de zoekacties; inhoud alleen als snippet gezien, niet alles volledig gelezen)
- https://choostgames.com/blog/what-makes-a-good-boss-fight/
- https://www.gamedeveloper.com/game-platforms/designing-for-difficulty-readability-in-arpgs
- https://gamedeveloper.com/design/enemy-attacks-and-telegraphing
- https://saschb2b.github.io/game-mechanics/concepts/enemy-intent-telegraph
- https://www.gamedeveloper.com/game-platforms/anatomy-of-an-enemy-attack-in-dark-souls-3
- https://www.gamedeveloper.com/design/the-impact-of-dark-souls-on-boss-design
- https://kistofe.github.io/Boss-Design
- https://hotpockethpe.neocities.org/essays/mhcohost
- https://gamestegy.com/post/monster-hunter-world-iceborne/275/hit-zone-values.-how-do-they-work
- https://www.siliconera.com/challenges-designing-animating-monsters-monster-hunter/
- https://molbv.github.io/blog/2025-06-24-juice-polish.html
- https://skills.sh/gamedev-skills/awesome-gamedev-agent-skills/game-feel
- https://docs.neoforged.net/docs/entities/attributes
- https://bugs.mojang.com/browse/MC-271703
- https://www.curseforge.com/minecraft/mc-mods/mowzies-mobs
- https://www.curseforge.com/minecraft/mc-mods/blombosses
- https://modrinth.com/mod/omni-mobs/version/0.2.2

Volledig gelezen op 2026-12-09 (zie sectie 11):
- https://www.gamedeveloper.com/game-platforms/anatomy-of-an-enemy-attack-in-dark-souls-3 (Jerry Zhang, 2022)
- https://www.gamedeveloper.com/game-platforms/designing-for-difficulty-readability-in-arpgs (Alex Kubodera, 2022)
- https://www.gamedeveloper.com/design/enemy-attacks-and-telegraphing (Mike Stout, 2015)
- https://www.gamedeveloper.com/design/the-impact-of-dark-souls-on-boss-design (Josh Bycer, 2021)
- https://github.com/BobMowzie/MowziesMobs-Public (broncode, 1.21.1, licentie All Rights Reserved)
- https://github.com/lender544/new1.20.1 (Cataclysm-broncode, 1.20.1, licentie CC BY-NC-ND 4.0)

---

## 11. Verificatie 2026-12-09

Uittreksels: `_raw/11-gamedeveloper.md`, `_raw/11-mowziesmobs.md`, `_raw/11-cataclysm.md`. Animatietechniek uitgebreider in
`docs/research/boss-motion/11-mowzie-cataclysm-bron.md`.

### 11.1 Gecorrigeerd
- De anekdote "slam 6 → 14 frames wind-up" (§2.1) staat in geen van de drie Game Developer-artikelen; doorgestreept.
- "Schade op keyframe" (§3.1): in Mowzie én Cataclysm valt schade op **vaste server-ticks**; keyframes worden server-side niet gebruikt.
- "Cataclysm gebruikt GeckoLib" (§3.1, impliciet): de nieuwere Cataclysm-bosses (1.20.1) draaien op vanilla `AnimationState` +
  keyframe-animaties; oudere op LLibrary.
- "Multipart is de oplossing voor reuzen" (§3): Mowzie's Wroughtnaut/Frostmaw doen het zonder multipart (hoek- en afstandstest);
  Cataclysm gebruikt bij de Monstrosity één extra part. Multipart is dus een optie, geen vereiste.
- "Transitie 4-8 ticks per controller" (§4.1): Mowzie gebruikt **0** op de aanvalsstart en 4-10 alleen voor idle/lopen.

### 11.2 DS3-fasen omgerekend naar Minecraft-ticks (eigen afleiding uit het artikel van Jerry Zhang)
| DS3-fase (artikel) | Minimum (artikel) | In ticks (20 TPS) | Opmerking voor MC |
|---|---|---|---|
| Opening Pose | geen getal; herkenbaar silhouet | — | Hier hoort de lange tell (§2.1: 10-40 ticks) |
| Attack Signal + Attack | ≥ 340 ms | **≥ 7 ticks** | Gelijk aan het commit-moment in Mowzie/Cataclysm (zie 11.3) |
| Attack (hitbox actief) | 2-4 frames | 1-2 ticks | Mowzie/Cataclysm: precies 1 tick |
| End Pose als lokaas | ≥ 240 ms | ≥ 5 ticks | Bait-pose vóór een vervolgaanval |
| End Pose vóór Return | ≥ 170 ms | ≥ 4 ticks | Speler moet het einde kunnen zien |
| Return (WoO) | langste fase | — | Wroughtnaut: ~57 ticks na de verticale slag |

Menselijke reactie volgens het artikel ~240 ms (waarnemen 100 + denken 70 + handelen 70), voor nieuwe moves langer; daar komt in
multiplayer de ping bij. Dit ondersteunt de ondergrens van 10 ticks voor kleine tells in §5.

### 11.3 Zo doen Mowzie en Cataclysm het (feit, broncode)
- **Eén waarheid op de server:** een gesynchroniseerde staat (Mowzie: ability + sectie, Cataclysm: `ATTACK_STATE`) en een tick-teller
  op beide kanten. De client start de clip op hetzelfde tick.
- **Volgen, dan vastleggen:** tijdens de tell draait de boss max 30°/tick naar het doel; op een vast tick bevriest de rotatie.
  Wroughtnaut verticaal: volgt tot tick 21, impact 28. Monstrosity smash: volgt tot 12, impact 19. Beide **7 ticks vóór impact** =
  ~350 ms, in lijn met de 340 ms uit DS3 (eigen observatie).
- **Treffertest:** horizontale afstand − halve breedte van het doel ≤ bereik, binnen een boog rond `yBodyRot`, op één tick.
- **Kwetsbaar-venster:** Wroughtnaut neemt alleen schade tijdens ticks 27-84 na de verticale slag en dan alleen van achteren
  (buiten de voorste 220°). Buiten het venster: "undamaged"-geluid.
- **Escalatie:** combo-vervolgen alleen bij lagere HP (≤ 90% tweede slag, ≤ 60% derde); keuze tussen aanvallen via afstand, kijkrichting,
  telling (verticale slag na 3-5 gewone) en cooldown (stomp hooguit eens per 200 ticks).
- **Feel:** camerashake als kort server-entity met radius en kwadratisch verval, client-config om uit te zetten; geluid op vaste ticks
  in de tell (kraak, whoosh) als tweede telegraaf.
- **Geen stotteren:** hurt-animatie onderbreekt een aanval alleen boven een schadedrempel.

### 11.4 Toepassing op dit project (eigen afleiding)
- De checklist in §5 klopt met de praktijk van beide mods; aanvullen met: "rotatie vast vanaf ≥ 7 ticks vóór impact" en
  "hurt onderbreekt alleen boven een drempel".
- Per wachter het Wroughtnaut-patroon voor het punish-venster: na de zwaarste aanval (Sluierwachter: zwaard in de grond;
  Zonnewachter: schildslag; Asgezworene: lavaslag; Ontbonden: ketting vast) een venster van ~2-3 s met een eenduidige zwakke kant.
- De Ontbonden Wachter (kettingen) en de Sluierwachter (mantel) zijn kandidaten voor client-only veerketens; zie `boss-motion/11-...`.

### 11.5 Nog niet geverifieerd
Choostgames, saschb2b, kistofe, Monster Hunter-bronnen, Siliconera, molbv/skills.sh (game feel), NeoForge-docs en MC-271703 zijn in
deze ronde niet opnieuw gelezen; hun labels blijven zoals ze waren.
