# INT-M — integratiecheck motion van de vier zegelwachters (2026-12-10)

Stroom `mint`, n = 135, worktree `P:/Projecten/Java/wt/f4-mint`, branch `f4/motion-int`, vanaf main `54ac8023` (M1–M4
staan al op main: M2 `b75a2c10`/`e142235d`, M3 `83d96145`, M1 `af77876b`, M4 `54ac8023`). Geen merges nodig. Niet naar
main mergen (dat doet main). Bouwplan: `MOTION.md` §4 ("INT-M").

## 1. Build en runData

| Stap | Tijd | Resultaat |
|---|---|---|
| `./gradlew build --no-daemon` (alle unit-tests) | 13:53–13:59 (5 min 54 s) | groen: 315 testklassen, 1766 tests, 0 rood, 2 overgeslagen (`NoDirectYawTest.noWardenSetsTheYawItself`, nu aan, zie §4; `RingColumnsExportTest`, bewust) |
| `./gradlew runData --no-daemon` (aparte aanroep) | 14:09 (39 s) | geen diff |
| `./gradlew build --no-daemon` na de review-fixes (§5) | 14:56–15:02 (5 min 25 s) | groen: 315 testklassen, 1766 tests, 0 rood, 1 overgeslagen (`RingColumnsExportTest`) |
| unit-tests wachters na de tweede ronde (`entity.warden.*`, `client.entity.warden.*`, `ClientIsolationTest`) | 15:06 (35 s) | groen |

De fixes raken geen datagen; `runData` is daarna niet opnieuw gedraaid.

## 2. GameTests (`runGameTestServer`, hele suite, 2×)

| Run | Tijd | Resultaat |
|---|---|---|
| 1 | 14:10–14:12 (Gradle 2 min 4 s, tests 37,5 s) | 196 tests, 195 groen; rood alleen `nexttobigwateritrisesoutofit` (bekende flaky, De Verloren Hoeder) |
| 2 | 14:27–14:28 (Gradle 1 min 21 s, tests 44,1 s) | idem: alleen `nexttobigwateritrisesoutofit` rood |
| 3, na de review-fixes (§5) | 14:55–14:56 (Gradle 1 min 14 s, tests 37,0 s) | 197 tests (+ `motion_base_reset`), alle groen |
| 4, na de tweede ronde fixes | 15:07–15:08 (Gradle 1 min 5 s, tests 36,8 s) | 199 tests (+ `motion_sun_reload_change`, `motion_ash_still`); rood: de twee Hoeder-flaky's en `whenItsFightersDieTheArenaIsRestoredAndItSleepsHealed` (`warden` null direct na `wake`, vóór enige motion-code) |
| 5, zelfde code | 15:09–15:10 (Gradle 1 min 10 s, tests 38,4 s) | 199 tests; rood alleen `nexttobigwateritrisesoutofit` en `itsWispsLieOnTheWaterAndStayBounded` (bekend). De give-up-test is dus flaky (backlog `infra`) |
| bewijs, code van vóór de fixes (zie onder) | 15:11–15:18 (4 runs) | de nieuwe tests rood, zie onder |
| 6, eindstand | 15:18–15:20 (Gradle 1 min 23 s, tests 38,4 s) | 199 tests; rood alleen dezelfde twee Hoeder-flaky's |

**Bewijs dat de nieuwe tests hun bug vangen** (M2-review-les 7): `SealWarden`, `AshswornRhythm` en `AshswornFightGoal`
terug op `54ac8023`, de inhaalslag van de Zon eruit, de tests van de eindstand. Rood:
`aStunPlantsItAndSleepStopsItsClip` ("the stun plants it: 1.0"), `aReloadInThePhaseChangeStillBringsThePillarsDown`
("the pillar falls") en `whatHePicksHitsAPreyThatStandsStill` ("attack 2 (sweep) from 7.5 missed"). De eerste versie
van die laatste slaagde twee keer tegen de oude code: zijn eerste keus viel vóór de prooi stond (een greep, die raakt),
en 1 schade van nabranden telde als treffer. Nu staat de prooi er vóór het ontwaken, wordt hij gedoofd en telt alleen
een klap (≥ 4); met vier klappen op 7,5 slaagt de oude code nog in < 1 %.

Alle 38 motion-batches groen in beide runs (`motion_base_*` 10, `motion_veil*` 7, `motion_sun*` 6, `motion_ash*` 7,
`motion_unbound*` 8), plus de oudere wachter-batches. De andere bekende flaky's (`itsWispsLieOnTheWaterAndStayBounded`,
`lost_keeper_arrival_water`, `aCrumblingFloorWarnsFallsAndIsBackAfterTheReset`) waren deze keer groen.

## 3. Server-smoke met twee clients

`server.sh start mint --fresh --client both` (seed 20260930), `client.sh start 1` (Dev) en `2` (Dev2), beide creative
binnen de arena (geforceerd gevecht via `/ca warden wake`, zonder deelnemers), `/tick freeze` voor de vergelijkingen.

| Stap | Tijd | Resultaat |
|---|---|---|
| server | 14:28:44 → "Done" in 34,9 s | geen client-class-fouten, geen `ERROR` in de serverlog |
| client 1 / 2 | joined na 46 s / 51 s | beide in de wereld; alleen "moved too quickly" van de teleports |
| Sluier | `tp`, `wake`, `sweep` (bevroren, 3 stappen), daarna `thrust`, `flash`, `slam`, `rear_sweep`, `strike`, `sweep_rage` | alles "strikes", geen fouten |
| Zon | `sweep` (bevroren), daarna `sweep_string`, `throw`, `spikes`, `storm_call`, `rear_strike`, `lunge_sweep`; fase 2 via `Health 300` | idem; faseclip `phase_2` bevroren vergeleken |
| Asgezworene | `sweep` (bevroren), daarna `slam`, `grab`, `grab_string`, `grab_to_slam`, `backhand` | idem |
| Ontbonden | `sweep` (bevroren), `chain`, `mantle`, `plate`; fase 2 (`unbind` bevroren), fase-2-aanvallen; fase 3 (`sink`), `slam` ×2, `mantle` | idem; `slam` in fase 1 terecht geweigerd |

- **Geen desync:** op elk bevroren moment (vier aanvallen op of vlak na het contact, `unbind` en `phase_2`) tonen beide
  clients dezelfde pose, dezelfde zwaard-/glaivestand en dezelfde fase-skin (de halve zonneschijf na de breuk). Ook
  de plaats van het blad klopt tussen de twee kijkhoeken (in de eerste Asgezworene-opname liep het blad precies door
  de camera van Dev2, die op de baan van de punt stond: `build/test/shots/int-m-scratch/ash-sweep-dev2-blade-at-camera.png`).
- **Schermschok:** niet met stilstaande shots te bewijzen; de `shake:`-markers zitten in de clips (`AnimationContactTest`)
  en `WardenFxClientTest` dekt de verwerking. Bekijken bij de teststop.
- **Latency-client** (`MOTION.md` §4): niet gedaan, er is geen tooling voor een vertraagde verbinding.
- **Na de review-fixes** is de smoke niet herhaald; de GameTest-server van run 3 (dedicated, `runGameTestServer`) laadde
  de gewijzigde classes zonder client-class-fout en zonder `ERROR`, en `ClientIsolationTest` is groen.
- **Clientlogs:** één fout, op beide clients, van vóór motion: `the_veil_warden_veil.png` (512 × 3200, 8 frames van
  512 × 400) heeft een `.mcmeta` zonder `height`, dus GeckoLib verwacht frames van 512 × 512 ("is not multiple of frame
  size"). Sinds W1 (`b5c0946f`); categorie `textures`, naar `docs/backlog.md`.
- Shots (HUD uit, F2-fallback want het scherm stond uit): `build/test/shots/int-m-report/`
  `{veil,sun,ash,unbound}-sweep-dev{1,2}.png` (8). Extra vergelijkingen in `build/test/shots/int-m-scratch/`
  (`unbound-unbind-dev{1,2}`, `sun-phase2{,-s12}-dev{1,2}`, `veil-t25-dev{1,2}`).

## 4. Kruiscontroles

- **M2-review-lessen voor alle vier** (guard bovenaan het fight goal, vechtstaat wissen in `onSleep`/`onWakeStart`,
  cooldown bij de echte start, fase tellen vanaf `onPhaseStart`, geen herstelclip over een faseclip, NBT-round-trip):
  - Guard `attackRunner().isRunning() || !mayStrike()` bovenaan `tick()` van `VeilFightGoal`, `SunWardenFightGoal`,
    `AshswornFightGoal` en `UnboundFightGoal`; elk heeft een `motion_<w>_goal`-GameTest.
  - `onSleep` wist de vechtstaat bij alle vier; `onWakeStart` ook bij Sluier (`clearFight`), Asgezworene
    (`forgetFight`) en Ontbonden (`resetFight`). De Zon wist in `onWakeStart` alleen `wasStunned` + arena: genoeg,
    want elke weg naar SLEEPING loopt door `SealWarden.sleep()` → `onSleep()` en een geladen wachter begint met lege
    velden.
  - Fase tellen: Sluier, Zon en Ontbonden `phaseAge = 0` in `onPhaseStart`; Asgezworene `-1` en `fightTick` telt in
    dezelfde tick op naar 0.
  - Herstelclip: alleen de Zon heeft er een (`rise`, achter `isChangingPhase()`); de andere drie geven bij STUN `null`.
  - Reload- en reset-GameTests (`motion_<w>_reload`, `_reset`) bestaan voor alle vier en zijn groen.
- **`NoDirectYawTest`:** `NOT_YET_MOVED` was leeg, dus de twee tests waren gelijk en de strenge stond nog uit. Samengevoegd
  tot één actieve test `noWardenSetsTheYawItself` zonder uitzonderingslijst (groen).
- **`AnimationContactTest`** dekt alle vier (`WARDENS`: Zon, Sluier, Ontbonden, Asgezworene, met hun controllers).
- **Config-keys:** geen dubbele sleutels in `WardensConfig`/`WardenConfig`, `VeilWardenConfig` (`[veilWarden]`),
  `SunWardenConfig` (`[sunWardenFight]`), `AshswornConfig` (`[warden_ashsworn]`), `UnboundWardenConfig`
  (`[unbound_warden]`); elke wachter een eigen sectie. De server schreef de config zonder klacht.
- **Lang-keys:** `en_us`/`nl_nl` elk 790 sleutels, geen dubbele, geen wachtersleutel zonder Nederlandse vertaling.

## 5. Review

Vier reviewers (één per wachter) op `git diff b75a2c10^1..54ac8023` over `entity/warden` en `client/entity/warden`, met
de nadruk op de wisselwerking met de gedeelde basis (`SealWarden`, `WardenAttackRunner`, `ClipPhase`). Geen hoge
bevindingen. Opgelost in deze branch (regressietests erbij waar het kon):

| # | Waar | Bevinding | Oplossing |
|---|---|---|---|
| 1 | gedeeld (Sluier 2, Zon 7) | Een reset (`sleep`) tijdens een faseclip of stagger stopte niets: `cancel(SLEEP)` stopt alleen de clip van een lopende aanval, dus het stenen beeld speelde de rest af (bij de Sluier valt de staf). Regressie t.o.v. de oude `onSleep` | `SealWarden.sleep()` stopt ook de getriggerde clip van `attackController()` |
| 2 | gedeeld (Zon 2, Asgezworene 3) | `WardenMoveControl.fraction` bleef staan na stun/fase/slaap (de move control tikt niet terwijl hij onbeweeglijk is): daarna liep hij ~0,5 blok door op zijn oude pas | `breakOffAttacks` remt ook de move control (`brake()`) |
| 3 | Zon 1 (middel) | Een dauwgolf tijdens de fasewissel stunde hem, verving de faseclip door `stagger_in` en at tot 64 van de 80 stun-ticks op in de onkwetsbare overgang; een tweede sokkel tijdens een stun startte `stagger_in` opnieuw vanuit de knielpose | `useDew` doet niets (en verbruikt niets) tijdens `isChangingPhase()`; `SealWarden.stun()` verlengt alleen als hij al verdoofd is |
| 4 | Ontbonden 1 (middel) | De frames van `unbind`/`sink` (knap, brul, grijp, kettingen weg, zakbaan, plaatspreiding) telden vanaf de trigger, de clip pas na de blend van 4: alles 4 t te vroeg, en het einde van de clip werd afgekapt | `UnboundTimings.clipTick(phaseAge)`; fase- en doodsduur + `PHASE_BLEND` |
| 5 | Asgezworene 1 (middel) | De veeg miste een stilstaande prooi: de keuzeband (7–9) was gemeten vanaf waar hij ná zijn stap van 1 blok staat | gemeten vanaf waar hij staat: veeg op 8,7–9,8, daaronder de slag (`UNDER_BLADE`/`MELEE`); unit-test `theBandsMatchTheMeasuredBlade` legt de banden op de gemeten boog |
| 6 | Asgezworene 2 (middel) | De draai-slag werd op elke afstand ≤ 9 gekozen, maar raakt pas vanaf ~7,6 | alleen op 7,7–9,0 (`reachesBehind`, ook in `rearDue`); dichterbij draait hij en slaat na zijn pauze |
| 7 | Sluier 3 | Mislukte de tweede slag van een string (prooi weg, stun op de overdrachtstick), dan liep hij meteen terwijl de client nog 10 t de opener toonde | `stillUntil` vóór het vervolg zetten |
| 8 | Sluier 4 | Na een tijd zonder doelwit verscheen hij in één tick: teleport, zichtbaar en strike, zonder mistkolom | slaat pas een volle `APPEAR_LEAD` na het innemen van zijn plek |
| 9 | Zon 4 | `DATA_RUNES` alleen in SLEEPING bijgewerkt: na herladen midden in het gevecht bleven de runen donker | wakker altijd alle vier (zoals `onWakeStart`) |
| 10 | Zon 6 | De vlammen van `lunge_sweep` lagen rond zijn beginplek, de schade valt per boog een blok verder (root motion): tot 4 blok verschil | de vlammen per boog `index × LUNGE_DISTANCE / 4` langs de aim verschoven |
| 11 | Ontbonden 2 | Een randblok met steen of ketting eronder viel als FallingBlock terug op zijn eigen plek | breekt dan weg met stof |
| 12 | Sluier 1 | Een stapje omhoog werd twee keer afgevlakt (eigen `drawnY` + de gedeelde `StepSmoother`): de laatste halve blok in één tick | de Sluier vlakt alleen nog omlaag af |
| 13 | Zon 3 | De inhaalslag na herladen zette alleen `arenaPhase`: herladen in de wissel 1 → 2 vóór de breuk liet de zuilen staan, 2 → 3 de duinen liggen | `SunArenaChanges.catchUp`: zuilen vallen als ze nog staan, vanaf fase 3 geen duinen; GameTest `motion_sun_reload_change` |
| 14 | Zon 5 (bestond al) | `spent` en `nextStormCallTime` niet opgeslagen: na opslaan en afsluiten alle vier dauwstuns terug, stormoproep meteen klaar | in NBT (`DewSpent`, `NextStormCall`); dezelfde GameTest |

`SealWarden.java` (bestand van MB-S) is hiervoor aangepast (rij 1–3). Regressietest voor rij 1–3:
`WardenMotionGameTests.aStunPlantsItAndSleepStopsItsClip` (batch `motion_base_reset`); `DummyWarden` houdt daarvoor
ook `stopped()` bij. Rij 2 dekt ook `sleep()`: dat loopt via `breakOffAttacks(SLEEP)`. Rij 5–6: GameTest
`motion_ash_still` (het echte goal tegen een stilstaande prooi op 7,5 en 9,2; elke klap moet raken).

Afwijkend van de voorstellen in de rapporten, met reden:
- **Asgezworene-banden 8,7 / 7,7 i.p.v. 8,5 / 7,5:** uit de gemeten bogen (`theBandsMatchTheMeasuredBlade`). De
  voorste boog raakt een staande speler op 7,7–8,8 na de stap, dus 8,7–9,8 vanaf waar hij staat; de draai-slag raakt op
  hoofdhoogte pas vanaf 7,63 (boog 1 op −170°).
- **Runen (Zon 4):** wakker altijd alle vier (15), niet `filledPedestals()`: `onWakeStart` zet ze ook op 15, ook bij een
  geforceerd gevecht zonder volle sokkels. Zo verandert er niets aan het beeld van een lopend gevecht.

Niet opgelost, naar `docs/backlog.md` (INT-M): de schaduw van de gesluierde Sluier (bestond al) en Asgezworene 5 (geen
padvinding rond de pilaren, twijfel).

## Open punten

- **Schermschok en latency** zijn niet met twee clients bewezen (zie §3): bekijken bij de teststop.
- **Clientlogfout** `the_veil_warden_veil.png` (`.mcmeta` zonder `height`): bestond al, backlog `textures`.
- **Backlog uit de review** (zie §5): twee lage punten, geen blokkade voor de merge.
- **Flaky:** `whenItsFightersDieTheArenaIsRestoredAndItSleepsHealed` was één keer rood (run 4), de run erna groen;
  backlog `infra`.
- **Smoke en volledige build** zijn niet herhaald na de tweede ronde fixes (alleen de unit-tests van de wachters en de
  GameTest-suite, 3×).
- **Voorlopige keuzes:** de 49 punten hieronder; punt 29 en 38 zijn in INT-M bijgesteld (de banden van de Asgezworene).

## Voorlopige motion-keuzes voor de teststop (verzameld)

Bron per regel tussen haakjes; details en alternatieven in dat planbestand. Getallen staan in de config.

**Gedeeld (MB-S, MB-C)**
1. Draaien 9 / 8 / 6 °/t (naderen / volgen / herstel), versnelling 2,5 °/t²; optrekken 12 t, afremmen 7 t, eerst draaien
   boven 60° (MB-S 1).
2. Een aanval plant direct (`brake()`), geen 6–8 t afremmen; root motion komt alleen uit de spec (MB-S 2).
3. Vanilla-stapgeluid blijft tot een wachter `stepsFromClips()` aanzet (MB-S 4).
4. Hoofd ±30°, 35° omlaag, gewicht 1 (Asgezworene 0,5); hoofd volgt na de lock in ≈ 6 t de romp (geen snap) (MB-C).
5. Veren: mantel `cloth`, achtermantel Ontbonden `heavyCloth`, lantaarn/kruik `pendulum`; bindkettingen zonder veer (MB-C).
6. Schok 12 t, stof 8 deeltjes, flinch 3° / 1,8° (MB-C).

**De Sluierwachter (M1)**
7. Raakmodel: lijn hand → punt per schadetick (± 0,4); dichterbij dan het blad op lijfhoogte raakt de arm (M1 1).
8. Diepe uitvallen: 50–62° voorover, heupen 1,25 omlaag bij veeg, strike, rugveeg en stoot (M1 2).
9. Strike uit de mist: verschijnt op 5 blok, valt 1,0 uit (M1 3).
10. Strings: fase 2 strike → veeg/stoot, fase 3 woede-veeg → slam (2, niet 3) (M1 4).
11. Rugveeg na 40 t achter hem; alleen het goal start hem (M1 5).
12. Slag pas bij pas ≤ 25 % en prooi binnen 20° (M1 6).
13. Fase 3: pauze 8–20 t, om de gevallen strook heen (M1 7).
14. Slam-punt 5,6 blok voor hem, kern zakt naar ~4 blok (M1 8).
15. Lantaarn bij de flits 11,8 hoog, 1,9 rechts, 2,1 voor (M1 9).
16. Pas `walk` 0,10 / `walk_rage` 0,16 blok/t (M1 10).
17. Onder het blad: arm en gevest raken voor de helft (`underBladeShare` 0,5); alternatieven B–D in M1 (M1 11).

**De Zonnewachter (M2)**
18. Raakmodel veeg: schuin blad hand (~5) → punt (~0,9); dichtbij over je hoofd, bij de punt over te springen (M2 1).
19. String vanaf fase 2: veeg + backhand; fase 3 uitval vanaf ≥ 9 blok (M2 2).
20. Pauzes 24–40 / 16–30 / 8–20 t (M2 3).
21. Achterwaartse stoot vanaf fase 2 na 40 t achter hem: kegel 60°, bereik 7 (M2 4).
22. Naderen: stop op 7, lopen vanaf 10 (`approachStop/Go`) (M2 5).
23. Pieken volgen tot de lock, dan 6 t om weg te stappen (M2 6).
24. Faseclips: breuk 22 / 18, gebrul 34 / 30; scherven vliegen niet weg (M2 7).
25. Opstaan: 24 t geen aanval en geen stap na de stun (M2 8).
26. Veeg zonder backhand: blijft staan tot de clip af is (M2 9).
27. Stormoproep: hart open op 4, windstoot op 30 (M2 10).

**De Asgezworene (M3)**
28. Schokgolf rond de bladpunt (6,5 voor hem), r 3 → 11 over t 33–38, alleen op de grond (M3 1).
29. Raakmodel veeg/draai-slag: alleen de laatste ~1,5 blok voor de punt (≈ 7,5–9,8 na de stap); sinds INT-M kiest hij
    de veeg op 8,7–9,8 vanaf waar hij staat en de draai-slag op 7,7–9,0 (M3 2).
30. Draai-slag als eigen clip: antwoord op 40 t achter hem (vanaf fase 2) en tweede slag van de fase-3-string (M3 3).
31. `grab_to_slam` als één clip, greep 32 → slag (M3 4).
32. Faseclips `plant` 75 / `roar` 66; kanalen als golf vanaf 39, vloed op 30 (M3 5).
33. Dood = oude clip + blend 4 (M3 6).
34. Pauzes 30–40 / 25–30 / 15–20 t (M3 7).
35. Besluipen schuin (25°) op 0,4× pas; greep volgt 2°/t tot de lock (M3 8).
36. Stap mee 1 blok in 4 t bij veeg en slag (M3 9).
37. Mantel als overlay-loop; voetstappen op de server (M3 10).
38. Onder het blad slaat hij: < 8,7 altijd de slag, 8,7–9,8 70 % veeg (INT-M; was < 7 / 7–9) (M3 11).

**De Ontbonden Wachter (M4)**
39. Draaien met de gedeelde 9/8/6 i.p.v. 3,5/0,5 uit het plan (M4 1).
40. Fase-2/3-aanvallen als gegenereerde varianten `_drift`/`_sunk` (M4 2).
41. Merkteken van de slag in de kegel op 6–10 blok op de platformvloer, anders ketting of plaat (M4 3).
42. Kettingen weg op tick 35 van het ontbinden (M4 4).
43. Leunen uit de renderer, niet uit bones (M4 5).
44. Flinch-kanalen: borstplaten, kroon, slot pulseert (M4 6).
45. Platforms: 8 t van buiten naar binnen, 1 op 3 zichtbaar, rand 20 t eerder (M4 7).
46. Zwaardboog laag (enkel–borst); dichterbij gaat hij over je heen, daar vooral de mantelgolf (M4 8).
47. Fase 2 afstand houden 7,8 / 8,6 (`driftStop/Go`) (M4 9).
48. Slag uit de put met één hand; zwaard 30–42 in de vloer (M4 10).
49. Plaatworp zonder plaat-bone; baanplaat krimpt nog niet (M4 11).
