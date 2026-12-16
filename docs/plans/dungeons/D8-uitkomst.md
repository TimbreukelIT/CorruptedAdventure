# D8 — uitkomst integratie + formele checks (2026-12-10)

Branch `f4/dungeon-int`, gemeten op de eindcode van D8 (na de reviewfixes). Teststop volgt (`teststop-D.md`); daarna komt hier
ook wat de gebruiker vond.

## 1. Integratie
- Merges in volgorde D5 → D4b → D5c → D7 → D6, zonder codeconflict buiten de gedeelde bestanden (union: `ServerConfig`,
  `DungeonCommand`, CODEBASE, backlog, beslissingenlog). `PROTOCOL_VERSION` blijft "16" (één bump, door D4). Engine-haken
  (`DungeonSystem.close()`, `markDirty`) één keer.
- Koppeling (stap 2): de Onderkerk heeft 2 spawnpunten × 2 golven (D7 maakt per golf zoveel broeders als er punten zijn); het
  beeld in de torennis via roster `veil_brother_statue`; de Sluierpoort beweegt (`slide:0,6,0:50`); het valhek na de review
  ook 6 omhoog. Contracttests: `VeilDungeonBlueprintTest.theEncountersAndGatesNameWhatTheOtherStreamsKnow`,
  `VeilRegionProfilesTest`, GameTest `dungeon_d5_coupled`.

## 2. Testronde
| Check | Uitkomst |
|---|---|
| `runData` | geen diff |
| volle `build` | groen: 324 testklassen, 1804 tests, 0 fouten (incl. `ClientIsolationTest`) |
| GameTests (alles, 2×) | 218 per ronde; alleen de bekende flake `nextToBigWaterItRisesOutOfIt` (Lost Keeper). Dungeon-batches 2× groen. |
| GameTests op de eindcode | 218; alleen de flake `nextToBigWaterItRisesOutOfIt`; alle dungeon-batches groen |
| `runServer` + 2 clients | start schoon (geen client-classfout); beide clients zien de valhek-animatie en de cryptemist; echte lampklikken zetten `lamp.*`, `kapittel.open`, `fog.onderkerk` 0,30; beeld staat in de torennis; Sluierpoort opent na `arena.won`. |
| Kunstmatige latency | niet gedaan: geen tooling (backlog). |

## 3. Formele checks
| Check | Budget | Gemeten | Oordeel |
|---|---|---|---|
| Determinisme (`det.sh --all`, area rond de sluiertempel, seed 20260930) | gelijk | 10/156 chunks gelijk; own 124, other 2195, noise 13 649. Met de dungeon-piece tijdelijk uit: 10/156, own 107, other 2231; 150 van de 156 chunks vallen in dezelfde klasse | **afwijking, niet door de dungeon** (zie onder); **na onderzoek (f4/det-veil): vanilla-gedrag, geen modfout** |
| Dungeon-piece per chunk | p50 ≤ 5 ms, max ≤ 20 ms | p50 1,25 ms, max 9,9 ms (60 chunks) | ok |
| Tempel + dungeon per chunk | gem. ≤ 10 ms, max ≤ 50 ms | gem. 3,6 ms, max 21,4 ms (171 chunks) | ok |
| Plan (eerste keer) | ≤ 250 ms | 0,79–1,22 s over 12 seeds, 1,14–1,25 s op 20260930 | **over** → backlog: vooraf plannen buiten de serverthread vóór D9–D11 |
| Zoektocht Sluierklooster | (doel ~3 s) | 2,5–6,1 s over 12 seeds | over, al in backlog |
| Controller actief | ≤ 0,5 ms/tick | gem. 22–85 µs, max 0,57 ms in één tick (2 spelers, 8 min) | ok |
| Controller leeg | 0 | 3,4 µs/tick | ok (verwaarloosbaar) |
| Waterscan, 12 seeds | 0 vloeistof, 0 onbedoelde lucht | fluid 0, missing 0, lava eronder 0 op alle 12; `cave` 313–361 per seed; `open` ~2360 (info) | vloeistof ok; `cave` = tempelruimtes (zie onder) |
| Embed-sweep | aandeel fallback, slechtste rug, tijd | 12 echte seeds: fallback 5/12; rug zonder fallback 0–2, met fallback −8…10, slechtste −8. `/ca dungeon sweep` (max 64, alleen geldig voor de draaiende seed): 40/64 fallback, 0 gebroken regels, plan gem. 664 ms, max 832 ms | fallback vaak; de begraven boog (rug −8, tegen een klif) is niet op begaanbaarheid getest |

Toelichting bij de afwijkingen:
- **Determinisme.** De verschillen zitten in het hele gebied (13 × 12 chunks), ook ver van de dungeon: dode bomen, gras en dode
  struiken, zandschijven en droge aarde (`own` door de modblokken van ring 2), sculk, bronnen (water/lava) en ertsblobs. Met de
  dungeon-piece uit is het beeld vrijwel gelijk; het enige chunk dat er met de dungeon bij komt (82, −50, bij de boog) verschilt
  ook alleen in dode bomen en gras. Eerdere `det.sh`-runs op andere gebieden waren schoon, dus dit hoort bij de plek van het
  Sluierklooster (verdacht: de feature-guard, de boomvrije zone van de tempel of features over chunkgrenzen in ring 2). Besluit
  nodig vóór D9–D11: oorzaak zoeken (backlog `[worldgen]`); de dungeon zelf is niet de bron.
  **Onderzocht (2026-12-10, `f4/det-veil`, `tools/test/areas/veil-det.txt`): geen modfout, en niet gebonden aan het
  klooster.** Werelden a (vooruit), b (omgekeerd) en c (opnieuw vooruit), telkens 156 chunks:

  | Gebied | a/b (omgekeerd) | a/c (zelfde volgorde) |
  |---|---|---|
  | `veil` (klooster, grens 1\|2) | 10/156 | 123/156, own 0 |
  | `ctl12` (zelfde grens, overkant, geen tempel) | 17/156 | 121/156 |
  | `ctl1` (alleen ring 1, geen tempel) | 3/156 | 115/156 |
  | `veil` op `af47d53a` (vóór de wachters en tempels) | 12/156 | — |
  | dezelfde chunks in de vanilla-overworld (`perftest:vanilla`, zelfde seed) | 3/156 | 120/156, own 0 |

  Vanilla geeft hetzelfde beeld: features over chunkgrenzen (bomen, sculk, bronnen, ertsblobs, ring 2: `bare_patch` en de
  dode bomen, die `minecraft:tree` zijn) hangen af van welk buurchunk eerst decoreert, en dat hangt van de laadvolgorde én van
  de timing van de workerthreads af (ook in dezelfde volgorde verschilt ~22 %). Geen commit heeft het geïntroduceerd; eerdere
  schone runs lagen in ring 4/5 of waren kleine gebieden. INT3 zag in ring 1 al hetzelfde. `own` in ring 2 is vooral
  `loose_sand` ↔ lucht/water onder de grond (een valblok; het mechanisme is niet verder uitgezocht, INT3 noemde het al
  bekend). Wel bij te sturen: zie backlog `[worldgen]` en `[infra]`.
- **Waterscan `cave`.** Alle groepen liggen op hofhoogte (y 73–81 bij 20260930): kloostergangen en -kamers van 6 hoog met dak, die
  `TempleShield` bewust tegen de schil beschermt. De scan kent tempelruimtes niet. Op 20260930: 277 blokken in 19 groepen vóór
  D8, 337 in 23 na de schilfix. De 4 nieuwe groepen zijn de lucht onder de kroonlijst (waar de plaat hing) en in de toren.
  Geen vloeistof, dus geen D3b (aquifermasker) nodig. Eerst de scan tempellucht laten kennen (backlog).

Kanttekeningen bij de metingen:
- De lokale testconfig had nog `syncRange = 32` (oude waarde in `run/config`); de controllermeting liep daarop. Kosten per actieve
  tick hangen daar nauwelijks van af, het aantal actieve ticks wel. De meting telt `MechanismAnimator` en de mob-goals niet mee.
- Laagste oorsprong-Y in de 12 seeds: 53 (20260936), hoogste 106 (20260934) (geen seed met Y 40 gevonden).

## 4. Gevonden en opgelost
- **Schil tegen de torengevel (structures):** de schil nam de kroonlijst van de klokkentoren voor maaiveld en hing een plaat
  rots (1 dik, 16 hoog) tegen de gevel, precies voor het torenvenster: geen glimp van ring 2. Nu nooit boven de natuurlijke vloer
  (`OCEAN_FLOOR_WG` van de proto-chunk) en onder dunne daken door; waar een carver de vloer raakt is die onbekend (oude gedrag).
  Een eerste versie vroeg de generator per kolom (22 ms, chunks > 1 s) en is vervangen.
- **Encounters (mobs):** een ontbrekende mob telde als dood zodra zijn chunk tikte, ook als zijn entities nog van schijf kwamen;
  voor de eenmalige Lantaarndrager was dat een permanente miniboss-vlag zonder gevecht.
- **Valhek (structures):** schoof 5 omhoog bij een poort van 6, de onderste rij verdween aan het eind ineens.
- **Druppels (atmosphere):** speelden achter het pauzemenu.
- **Debugregel boog (structures):** miste de fallback tegen een klif.
- **Displays (infra, review runtime-anim):** een display die met zijn chunk ontlaadt en terugkomt, joint niet meer (was: bevroren
  tot het eind van de track, soms achtergebleven); `DungeonInstance.close()` stopt de tracks van zijn dungeon
  (`MechanismAnimator.stopAll`); de budget-GameTest zet `maxActiveDisplays` terug in een `@AfterBatch`, ook na een fout;
  javadoc `/ca dungeon anim` (alleen reload herstelt). Synchroon laden bij een late settle: gedocumenteerd, backlog.
- **Besluit gebruiker (punt 3):** tijdens een sluitanimatie mag je door de poort glippen (D4b §9, teststop 6.5).
- Eerder in de ronde: GameTest `theMinibossBar…` pakte soms een opgeroepen broeder i.p.v. de Lantaarndrager (`rig.bearer`).
- Review: 7 reviewers (`build/test/review/d8-*.txt`); de rest staat in `docs/backlog.md` § dungeons (D8).

## 4b. Besluiten na D8 (gebruiker, 2026-12-10)
- **Determinisme rond het Sluierklooster:** eerst mergen (gedaan, `d48c24fc`), dan zoeken. De worldgen-agent vond vanilla-gedrag
  (features over chunkgrenzen hangen van de laadvolgorde af), geen modfout (`9adfa2f0`, beslissingenlog).
- **Plantijd:** vóór D9–D11 komt vooraf plannen buiten de serverthread (aparte agent).
- **Vredig:** de eenmalige miniboss telt op Vredig niet als verslagen. Zijn encounter gaat terug naar wachten, de mistpoort
  blijft dicht en hij staat er weer zodra de moeilijkheid hoger is (`EncounterSystem.waitsOutPeace`, GameTest
  `onPeacefulTheMinibossWaitsAndIsNeverLost`). Gewone encounters ruimen zich op Vredig nog steeds zelf op.

## 5. Lijst voor D9–D11 (engine)
1. **Plannen vóór de eerste chunk, buiten de serverthread.** Eén plan kost 1,1–1,25 s; met vier dungeons per wereld wordt dat een
   haperende eerste aankomst. Bij het starten van de wereld of bij de structure-start plannen, en de chunk wachten laten.
   **Gedaan (preplan, branch `f4/dungeon-preplan`, besluit 2026-12-10):** `DungeonPreparation` start bij `LevelEvent.Load` van de
   overworld (vóór `setInitialSpawn` en `prepareLevels`) per soort de plekzoektocht en daarna het plan op eigen threads;
   `DungeonPlans.plan`, `DungeonPiece` en `WardenTempleStructure` wachten op dat future, de feature-guard (`awaitNear`) alleen
   binnen bereik van een plan in de maak (dekt nu ook spawn-/forceload-chunks bij het laden). `WardenSites` (plekken + hoogtes)
   is zaadgebonden (beide sinds de reviewfixes van 2026-12-16 anders, zie onderaan dit punt). De zoektocht van het Sluierklooster vraagt per lijn de eerste 5 monsters van alle kandidaten tegelijk.
   Gemeten op main `bae6f2d3` (met vflip-zoeker en trappen) tegen deze branch, dedicated server, 20260930 / 20260936:

   | | vóór (main) | na (preplan) |
   |---|---|---|
   | plan op de serverthread na `Done` | 764 / 1192 (herstart) / 1213 ms | 0 (geen `waited`-regel) |
   | plan klaar | pas na `Done` | 2,75 / 2,97 s na het laden (nieuw, vóór `Done`), 1,16 s (herstart, op de achtergrond) |
   | zoektocht Sluierklooster | 2670 / 2890 ms | 1977 / 1792 ms (prefetch) |
   | `Done` nieuwe wereld | 10,3 / 11,1 s | 9,4 / 9,2 s |
   | `Done` herstart | 0,97 s | 0,99 s |

   Deze tabel is met 48 hoeken gemeten. Met de strengere zoeker (96 hoeken, `f4/veil-flip`, 2026-12-16) op een belaste machine:
   zoektocht 3303 / 2559 ms, `Done` 11,5 / 11,9 s; 48 in dezelfde sessie 2476 / 3470 ms en 10,6 / 13,2 s. Plek en plan byte-gelijk aan de
   directe berekening op 6 zaden (`D5.md` "Strengere zoeker op de preplan").

   Plannen gelijk: `/ca dungeon export` + `/ca dungeon map` (JSON + 7 verdiepingen png/txt + graaf) byte-gelijk vóór en na (17/17 bestanden), op
   beide zaden en na een herstart, ook op main `bae6f2d3`; `warden_sites.json` gelijk. Wachtpad getest met een kunstmatig laat plan (25 s) en
   forceload-chunks naast de tempelstart: worldgen wachtte 23 s, geen deadlock, alle modblokken van de 9 chunks gelijk aan de
   gewone route (verschillen alleen in vanilla blobs/geode/bron uit buurchunks die in de proef niet opnieuw genereerden).
   **Afgerond (2026-12-16), op de merge met main `dcc28854`** (het byte-bewijs hierboven is op `bae6f2d3` gedaan en niet
   herhaald; het verschil met `dcc28854` is alleen docs):
   - `build`: 1818 unit tests in 327 klassen, 0 fouten (1 overgeslagen); `runData` zonder diff in `src/generated`.
   - `runGameTestServer` (volle suite, 1 run): 220 tests, 219 groen; rood alleen de bekende `nextToBigWaterItRisesOutOfIt`.
     De GameTest-wereld heeft geen `RingChunkGenerator`, dus `DungeonPreparation` loopt daar niet: het wachtpad is alleen op de
     dedicated server bewezen (hierboven), niet door een GameTest of unit test.
   - Rooktest dedicated server + 1 client, nieuwe wereld `smoke161`, 20260930 (andere stromen draaiden tegelijk JVM's): plan
     klaar 3,8 s na het laden van de overworld (plek 3,0 s, plan 782 ms op `ca-dungeon-plan-3`), 3 s vóór
     `Preparing start region` en 8 s vóór `Done` (12,7 s); geen `waited`-regel, geen client-class-fout; client joint,
     `/ca warden tp` + `/ca dungeon tp` door 8 knopen (alle 7 secties betreden), geen WARN/ERROR van de mod in server- of
     clientlog; nette stop.
   - **Wat de rooktest wél liet zien (niet van de preplan):** de eerste tick ná de teleport naar de tempel duurde 6,1 s
     (`dungeon controller: … max 6086137 us`, `Can't keep up … 5992ms`). Dat is niet het plan (geen `waited`) maar de eerste
     `Dungeons.resolve` van de runtime in nog niet gegenereerd terrein; dezelfde piek staat in de logs van D8 en de trappen op
     main zonder preplan (3,7 / 4,6 / 4,9 s). **Uitgezocht en opgelost (2026-12-16, `f4/dungeon-first-resolve`): punt 11.**
   - Review van `origin/main...HEAD` (zelf nagelopen: wachten/publiceren tussen threads, determinisme, server-stop,
     client-classes): geen fout gevonden die het gedrag raakt. Aangepast: een mislukte plekzoektocht telde in de logregel van
     `DungeonPreparation` als "klaar". Vastgelegd in de backlog: geen test op het wachtpad; een wereldwissel binnen dezelfde JVM
     terwijl een zoektocht nog loopt.
   - Worktree `wt/f4-preplan-base` verwijderd.
   - **Open (niet beslist, gebruiker):** een nieuwe wereld wacht ~3,5 s op de tempelplek-zoektocht vóór de eerste chunk
     (backlog §dungeons (preplan)).
   - **Onafhankelijke review van de merge (2026-12-16), drie bevindingen, alle drie tegen de code nagegaan en opgelost** (branch
     `f4/dungeon-preplan-review-fixes`; de tekst hierboven beschrijft de stand vóór deze fixes):
     1. *Oude achtergrondtaak gefilterd op zaad, niet op wereld.* `WardenSiteStore` is één object per wereld (de zoektocht houdt
        het zijne vast; gesloten bij `ServerStopped`), en hoogtes worden onthouden per terrein (de `RandomState` van de overworld,
        gezet bij `LevelEvent.Load`) in plaats van per zaad. Een zoektocht of plan-thread die zijn wereld overleeft, raakt het
        bestand en de hoogtes van de volgende wereld niet meer, ook niet bij hetzelfde zaad.
     2. *`awaitNear` leunde op een regel die alleen waarschuwt.* De afstandstest is weg: `DungeonPlans.awaitPlans(seed)` laat
        elke feature wachten zolang een plan van die wereld in de maak is. Waar een plan reikt, bepaalt dus nooit meer of een
        feature op timing wel of niet geplaatst wordt. (Dit was het tweede open punt van de preplan; het staat niet meer bij Open.)
     3. *Geen thread kunnen starten gaf eeuwig wachten.* `DungeonPlans.start` sluit het plan dan af met de fout, haalt het uit
        `PLANS` en telt `PENDING` af; `WardenSites.search` idem voor de plek.

     Bewijs, 20260930, dedicated server, vóór = main `39b9f65b`, één run elk:

     | | vóór | na |
     |---|---|---|
     | `Done` nieuwe wereld | 11,3 s | 10,9 s |
     | plek Sluierklooster / plan | 3244 / 756 ms | 3105 / 737 ms |
     | plan klaar na het laden van de overworld | 4,0 s | 3,8 s |
     | `Preparing start region` (25 chunks) | 4402 ms | 4291 ms |
     | `waited`-regels | geen | geen |

     In deze route is het plan klaar vóór `Preparing start region` (2–3 s eerder): er wacht geen enkele feature, dus het laten
     vallen van de afstandstest kost hier niets; in een route waar chunks eerder komen kost het hooguit de resterende plantijd
     (~0,75 s). Plek en plan byte-gelijk: `/ca dungeon export` + `/ca dungeon map` + `warden_sites.json` 17/17 bestanden gelijk
     aan main, op een nieuwe wereld en na een herstart (plan op de achtergrond in 1305 ms, `Done` 1,6 s). Unit tests
     `DungeonPlansTest` (4) en `WardenSitesTest` (4); de test op bevinding 3 faalt zonder de fix. `build`: 1828 unit tests
     in 330 klassen, 0 fouten (1 overgeslagen); `runGameTestServer` 220/220; rooktest server + 1 client op de herstarte wereld
     (`/ca warden tp`, `/ca dungeon tp` naar onderkerk en arena): geen WARN/ERROR van de mod, bouwtijd van de 54 dungeonchunks
     gelijk (229 ms tegen 210 ms ervoor, mediaan 1,6 ms: de hoogte-cache werkt ook in worldgen), nette stop. `runData` niet
     gedraaid (geen datagen geraakt).
2. **Spawnpunten = golfgrootte.** D7 maakt per golf zoveel mobs als er spawnpunten zijn (+1 per extra speler). Een spec met 4
   punten voor "2 per golf" geeft er 4. In elke blueprint de punten tellen, niet de wens.
3. **Strings tussen stromen zijn het contract.** Roster-id's, fogprofielen, emitters, vlagnamen en `anim`-args: per dungeon een
   koppeltest zoals `theEncountersAndGatesNameWhatTheOtherStreamsKnow` en `VeilRegionProfilesTest`. Voeg toe: een `slide` is
   minstens zo hoog als de poort.
4. **Schil en tempel.** De schil kent nu de natuurlijke vloer; modules die tegen of in een tempel liggen hebben daarnaast een
   `TempleShield`/`KEEP` nodig voor de tempelruimtes. Noise-grotingangen onder een tempelfundering blijven een open randgeval.
5. **Waterscan moet de tempel kennen.** Zolang de scan tempelruimtes als `cave` telt, zegt hij bij een dungeon onder een tempel
   niets. Eerst de scan aanpassen (tempellucht/`KEEP` als opening), dan pas een cave-budget per dungeon.
6. **Sweep per seed.** `/ca dungeon sweep` klopt alleen voor de draaiende seed; voor echte seeds `dungeon-scan.sh` (per seed een
   wereld) en de debugregels (`veil arch …`, `dungeon planned … in N ms`).
7. **Meten zit erin.** `dungeon controller:` (per 1200 ticks) en `<kind> dungeon, chunk …: N us` + `dungeon_chunks.py`; voor de
   volgende dungeons ook `MechanismAnimator` meten.
8. **Encounters en laden.** Alles wat "weg = dood" afleidt, moet wachten tot de entities van de chunk geladen zijn
   (`areEntitiesLoaded`); eenmalige minibosses verdienen eventueel een echte doodsmelding.
9. **Zichtbaarheid op afstand.** Pluim/fog komt pas binnen `syncRange` (128) van de bounds; een landmark dat verder te zien moet
   zijn, vraagt een eigen kanaal of een grotere syncRange voor alleen de pluim.
10. **Spectators** krijgen geen fog (D6-backlog): de fotowandelingen van D9–D11 in creative doen.
11. **Geladen is niet hetzelfde als een ticket.** `Level.isLoaded` en `hasChunksAt` zeggen ook ja voor een chunk die pas een
    ticket heeft (binnen kijkafstand van een speler, nog in de maak). Een blok lezen in zo'n chunk laat de serverthread wachten
    tot hij gegenereerd of van schijf gelezen is. Wat de runtime uit zichzelf doet (mechanismen, lampen, beelden, spawnpunten)
    vraagt daarom `LoadedChunks.has` (`getChunkNow`, wacht nooit) en komt terug zodra de chunk er is.
    **Oorzaak van de hapering bij eerste aankomst (first-resolve, 2026-12-16):** niet `Dungeons.resolve` en niet het plan,
    maar `DungeonInstance.tick` → `applyMechanisms(true)`: de wachter was `hasChunksAt`, dus `SwapMechanism.place`
    (`updateFromNeighbourShapes` → `getBlockState`) en `VeilLampMechanism.apply` (`getBlockState`) wachtten per mechanisme op
    worldgen. Bewijs: `jstack` van de serverthread om de ~0,35 s (`build/test/firstresolve/*.stacks`): 14 monsters achter
    elkaar in die twee frames, geparkeerd in `ServerChunkCache.getChunk` → `managedBlock`. Het opzoeken zelf
    (`resolveNear`, `DungeonPresence.isGenerated`) kwam nooit boven 50 ms.
    **Fix:** `DungeonInstance.apply` vraagt `LoadedChunks.has(box, 1)` (1 blok marge: een blok plaatsen vraagt de buren om hun
    vorm) en onthoudt met `awaitingChunks` dat er een mechanisme is overgeslagen; de bestaande herhaling (elke 20 ticks,
    instant) past de stand toe zodra de chunks er zijn. Dat geldt nu ook voor een vlagwissel terwijl de chunks van het
    mechanisme niet geladen waren: die bleef vroeger liggen tot de volgende vlagwissel. Hetzelfde voor `VeilDungeonSystem` (lampen, lantaarn), `EncounterSystem` (spawnpunten,
    beelden) en `SummonSpots`. Nieuwe debugregel `dungeon controller: slow tick N ms (lookup and presence …, dungeons …)`
    voor elke tick boven 50 ms.

    Gemeten, dedicated server + 1 client, telkens een nieuwe wereld, 20260930, langste tick van de controller
    (`max` / `slow tick`); andere stromen draaiden tegelijk JVM's:

    | aankomst bij de tempel | vóór (main `d5640487`) | na |
    |---|---|---|
    | `/ca warden tp` | 5255 ms | 21,5 ms |
    | vliegend, 22 blokken/s vanaf 450 blokken | 3367 ms en 1379 ms | 39,8 ms |
    | lopend, 5,6 blokken/s vanaf 300 blokken | 26,3 ms | 15,8 ms |
    | herstart, inloggen bij de tempel | niet gemeten | 28,3 ms |

    Een lopende speler had de piek dus niet (worldgen houdt hem bij); een vliegende (creative, elytra) en elke teleport in nieuw
    terrein wel. De aanloop is nagebootst met `tp`-stapjes van 0,25 s via RCON, niet met een echt vliegende client.
    Plannen gelijk: `/ca dungeon export` + `/ca dungeon map` + `warden_sites.json` 17/17 bestanden byte-gelijk aan het
    preplan-bewijs, ook na een herstart. Blokken: de 56 chunks rond de dungeon in de wereld vóór en na (`detcmp.py`): geen
    enkel dungeonblok verschilt; de 1019 verschillen in modblokken zijn alleen `dead_grass_block`/`withered_dirt`/`dead_log`
    (terrein en bomen, de bekende ruis tussen twee runs van dit gebied, §3), de rest vanilla (bladeren, ranken, ertsen).
    **GameTests:** de marge van 1 blok legde de oorzaak bloot van de bekende flake
    `aCrumblingFloorWarnsFallsAndIsBackAfterTheReset` (`it falls`, time-out; faalde in de eerste run met de fix). De hallen
    van een batch staan boven elkaar in dezelfde chunks, de runner zet de batch elke run op een andere plek, en `Rig.done`
    liet met `setChunkForced(false)` de chunks los onder de tests die nog liepen: lag de vloerbox (+ marge) in een chunk die
    alleen de rig vasthield, dan werd het mechanisme overgeslagen en viel de vloer nooit. In de gefaalde run lag de box op
    z 13–15 van zijn chunk, met marge dus net over de rand. Tegelijk en los hiervan vond `f4/gametest-flakes` dezelfde
    oorzaak en loste hem op main op (`gametest/GameTestChunks`: een test laat zijn chunks nooit los, de runner doet dat aan
    het eind van de batch). Mijn eigen getelde variant (4 volle runs 219/220) is bij de merge met main vervallen.
    **Eindstand:** `build` 1818 unit tests groen; rooktest server + 1 client op een nieuwe wereld (`/ca warden tp`, daarna 9
    knopen, alle 7 secties betreden): langste controller-tick 22,9 ms, geen WARN/ERROR van de mod in server- of clientlog.
    Op de merge met main `32dcf55a`: `build` 1820 unit tests, `runGameTestServer` 220/220, dezelfde rooktest: langste
    controller-tick 56 ms (de eerste tick na de teleport: opzoeken 24 ms, mechanismen 31 ms), geen WARN/ERROR van de mod.
    **Wat blijft, en niet van de dungeon-runtime is:** (a) de teleport zelf wacht 4–6 s op de doelchunk
    (`Entity.setPosRaw` → `getChunk`, NeoForge; elke `/tp` naar nieuw terrein); (b) een vanilla `VaultBlockEntity` (de mod
    plaatst er geen: vermoedelijk een trial chamber onder de route) wacht bij zijn eerste tick ~1,2 s op een buurchunk
    (`setChanged` → `updateNeighbourForOutputSignal`), lopend én vliegend, ~167 blokken vóór de tempel; (c) in de
    vliegproef wachtte het `tp`-stapje zelf 1–2 s op de chunk onder de speler (`TeleportCommand` → `findSupportingBlock` →
    `getChunkForCollisions`): dat komt van de meetmethode; of een echt vliegende speler in vanilla ook zo wacht, is niet
    gemeten. Backlog §dungeons (first-resolve).

## 6. Beeldrapport
`build/test/shots/d8-report/` (niet in git): 01–02 aanloop dag/nacht, 03 valhek met beeld, 04 duiker, 05–06 crypte donker/met
twee lampen, 07 Lantaarndrager in het lamplicht, 08 mistbron, 09 beeld in de torennis, 10 poorthuis met hendel, 11 valhek
schuift open (client 2), 12 Sluierpoort open met oevertrap, 13 boog vanaf ring 2, 14 uitzicht over ring 2 vanaf de boog, 15
glimp door het torenvenster (na de schilfix), 16 plankaarten van 3 seeds.

## 7. Teststop (gebruiker, 2026-12-10)
- **Looprichting (structures, vflip, branch `f4/veil-flip`):** de Onderkerk liep van ring 2 naar ring 1: geul +22, arena +5,
  boog +39 (`/ca ring`, seed 20260930). Oorzaak: de voorkant van het klooster volgt de grens maar op een kwartslag; op de helft
  van de grens helt de geul daardoor naar buiten. Fix: de plekzoeker neemt alleen plekken waar de duikermond aan de ring 1-kant
  ligt en de boog in ring 2 (`VeilSiteFinder.runsOutward`). Na de fix in een nieuwe wereld: geul −38, arena −18, boog +24
  (ring 1 → ring 2); over 12 seeds overal ring 1 → ring 2, zoektijd 3,1–5,8 s (vóór 2,5–6,1). Besluit gebruiker: optie 1.
  Details en opties: `D5.md` "Teststop: looprichting". De andere drie tempels kijken met de voorkant naar
  het centrum (Zon en Ontbonden via `defaultSpot`, Asgezworene van de kloof af, die radiaal naar buiten ligt): geen fout daar.
  **Lijst voor D9–D11:** een dungeon die van ring n naar ring n+1 loopt, legt dat vast met een test op het plan (`node.*` in
  effectieve afstand) op de plek die `locate` kiest, over meerdere seeds.
