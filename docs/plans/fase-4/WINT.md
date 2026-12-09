# WINT — integratie van de zegelwachters (2026-12-07 / 2026-12-09)

Scope: `mobs` (integratie van W0–W4 plus hun tempels). Worktree `P:/Projecten/Java/wt/f4-wint`, branch `f4/warden-int`,
stroom `WINT` (n = 96). Ontwerp: `docs/design/fase-4-zegelwachters-concept.md`; voorlopige keuzes:
`voorlopig-zegelwachters.md`.

## Gemerged
| Branch | Commit | Wanneer | Conflicten |
|---|---|---|---|
| `f4/warden-base` (W0) | a54e0819 | 2026-12-07 | — |
| `f4/warden-sun` (W2) | 28c0f529 | 2026-12-07 | — |
| `f4/warden-ash` (W3) | a2b30914 | 2026-12-07 | — |
| `f4/warden-unbound` (W4) | 3aed629b | 2026-12-07 | — |
| `f4/warden-veil` (W1) | f4a7ec05 | 2026-12-09, merge 955af72f | alleen "beide houden": `CorruptedAdventure`, `CorruptedAdventureClient`, `ServerConfig`, `CODEBASE.md` (W1-blok vóór W4) |
| `main` | 000b7101 | — | zat al in `f4/warden-int` (main kan fast-forwarden) |

- `ModNetwork.PROTOCOL_VERSION = "15"` (payload `warden_arena`, W0). W1 voegt geen payloads toe.
- 2026-12-07: drie flaky tests gerepareerd (711a08b4: chunk-tickets van de wachters, isolatie van de Risen-test,
  tolerantie van de burst-plek).
- `runData` na de veil-merge: geen wijzigingen (de gegenereerde output van W1 kwam schoon mee).

## Tests (2026-12-09)
| Wat | Uitslag |
|---|---|
| `build` (alle unit tests), na de merge en na de fix | 2× groen: 273 klassen, 1585 tests, 0 rood, 1 overgeslagen |
| GameTests, 142 verplicht, na de merge | 2× alles groen |
| GameTests op de eindcode (3 runs) | 1× groen, 2× alleen `nexttobigwateritrisesoutofit` rood (bekende flaky, De Verloren Hoeder) |
| Gerichte tests na de fix (`*warden*`, `*temple*`, `ClientIsolationTest`) | groen |

- Flaky `nexttobigwateritrisesoutofit`: één fixpoging (de wisps-test een eigen batch) maakte hem juist altijd rood
  ("it starts in the water"): de test leunt op het zwembad van de buurtest. Teruggedraaid; in `docs/backlog.md`.
- De andere bekende intermitterende reds (`adispensershootsglitcharrows`, `fourkeyswake…`, Risen-lava, Nightmare 1024 vs
  1125) kwamen in deze 7 runs niet voor.

## Dedicated server + 2 clients (wereld `wint3`, seed 20260930; fix gecontroleerd in `wint4`)
Fases met `/data merge ... {Health:…}`, wekken met `/ca warden wake`; speler in survival met weerstand.
- **Plekken:** Sluierwachter 1174 77 -991 (N), Zonnewachter 2900 92 -2054, Asgezworene 3917 97 -4485,
  Ontbonden Wachter 2679 68 -7607.
- **De Sluierwachter:** beeld → ontwaken → fase 1 (zwaardveeg/lantaarn met vloeraankondiging), fase 2 (witte mist, zicht
  ~3, ook op client 2), fase 3 (middenstrook ingestort met trappen, zuilen af, kern). Overwinning: "You broke the seal",
  100 XP, na 8 s hof hersteld en een nieuw beeld (400 HP).
- **De Ontbonden Wachter:** fase 1 (kettingen, mantelgolf), fase 2 (platen, lage zwaartekracht), fase 3 (hangt aan de
  noordrand, sokkelplatforms vallen N-O-W-Z om de 8 s, midden krimpt). Val in de put = uitworp naar het voorhof; was
  iedereen eruit, dan reset na 2 s. Overwinning: zegel + 320 XP, arena hersteld, nieuw beeld.
- **Herstart midden in fase 3 (beide):** na de start geeft de arena het gevecht na 15 s op: strook/zuilen resp. alle
  sokkelplatforms terug, de wachter genezen (400 / 1024 = 1500 virtueel), fase 1, slapend op het beeld (zodra zijn chunk
  tickt). Server start in 1,2–1,4 s.
- **Twee spelers:** HP 400 → 600 (+50 %), mist op beide clients, beide krijgen zegel en XP.
- **Tempelbescherming (survival):** breken (direct-mijnen met haast) en plaatsen in de tempel geweigerd, buiten de tempel
  lukt beide (controle); 2× TNT op de hofvloer, de westmuur, het middenplatform en het voorhof van De Geketende Put: 0 blokken
  weg. 2× TNT 2,5 blok vóór de uitgang van het klooster: 55 blokken weg, allemaal buiten de beschermde doos
  (`PROTECT_Z` = muur + 10).
- **Logs:** geen client-class-fouten op de server (`RuntimeDistCleaner`, `NoClassDefFound` e.d.: niets), geen excepties in
  server- of clientlogs.

## Gevonden en opgelost
1. **De zoektocht naar het Sluierklooster liet de server ~1 minuut hangen, na elke start.** `VeilSiteFinder` vraagt tot
   288 kandidaten × 25 punten × 2 hoogtes aan de generator (57 s op de testseed). `WardenSites` vergat de plekken bij
   `ServerStoppedEvent`, dus na elke herstart zocht de eerste nieuwe chunk opnieuw; meerdere worldgen-threads deden dat
   tegelijk. Gevolg in de test: de server-thread stond 54 s stil (`Can't keep up! 53795ms`) en beide clients vlogen eruit.
   Nieuwe wereld: "Done" in 66 s (was 9 s vóór de veil-merge). Fix:
   - `temple/WardenSiteStore`: de plekken per wereld in `<wereld>/corruptedadventure/warden_sites.json` (met seed), gelezen
     bij `ServerAboutToStartEvent`, geschreven zodra een plek gevonden is;
   - `WardenSites.spot`: één zoektocht per soort tegelijk (de andere threads wachten);
   - `VeilSiteFinder.score`: eerst alle oppervlakken (midden en hoeken voorop), de bodem alleen voor kandidaten die nog
     meedoen. Elke term groeit alleen, dus dezelfde uitkomst: 1174 -991, unevenness 36, nu in 27 s.
   Resultaat (wint4): nieuwe wereld "Done" in 37 s; herstart: "Loaded 4 warden temple site(s)", 121 nieuwe chunks zonder
   zoektocht.
2. In `run/config/corruptedadventure-server.toml` stond nog `absentSeconds = 600` van de vorige INT-sessie (alleen de
   testmap, niet in git); terug op 15.

## Generatietijd per tempel (121 chunks rond het midden, 3×3-blokken via forceload; controle = zelfde straal, 25° verder)
| Tempel | Tempel | Controle | Verschil | Slechtste 3×3 (tempel / controle) |
|---|---|---|---|---|
| Sluierklooster | 24,6 s (2e meting 26,0) | 14,0 s (17,5) | +10,6 s (+8,5) | 9,3 / 6,2 s (7,9 / 7,7) |
| Zonnewachter | 19,2 s | 17,8 s | +1,4 s | 8,3 / 8,6 s |
| Asgezworene | 12,3 s | 10,9 s | +1,4 s | 5,0 / 4,9 s |
| De Geketende Put | 11,7 s | 8,5 s | +3,2 s | 5,8 / 3,4 s |

De Asgezworene liet hier geen ~18 s-stall zien (+1,4 s, slechtste 3×3 5,0 s); het Sluierklooster is de duurste
(gespreid over het gebied, geen grote losse stall). Server-log:
"Can't keep up" van 2,5–6,2 s komt bij tempels én controles voor (worldgen-druk van forceload, geen tempeleffect).

## Screenshots (`build/test/shots/wint-report/`)
- Overzicht: `sheet-veil.png`, `sheet-unbound.png`.
- Sluierwachter: `the_veil_warden-arrival{,-top,-side}.png`, `-0-statue`, `-p1-{a,b,c,top}`, `-p2-{a,b,pedestal,circle,outside-circle,top}`,
  `-p3-{a,b,top,pit}`, `-restart-restored{,-top}`, `-victory`, `-after-victory`, `-2p-{dev1,dev2,p2-dev2}`.
- Ontbonden Wachter: `unbound_warden-arrival{,2,-high,-top,-side}.png`, `-0-statue`, `-p1-{a,b,top}`, `-p2-{a,b,top}`,
  `-p3-{a,b,c,top,before-restart}`, `-victory`.
- De bovenaanzichten van fase 1–2 van De Geketende Put zijn groen: de putdamp geldt ook hoog boven de arena. Fase 3 van
  lager (y 95) is wel leesbaar.

## Open punten
1. **Vraag (W1/main): de eenmalige zoektocht van het Sluierklooster (27 s bij het aanmaken van een wereld).**
   - *(aanbevolen)* Grover zoeken (bijv. 32 kandidaten per ring en 3×3 punten): ~3 s, maar het klooster verschuift per
     seed (ook op de testseed) en W1-screenshots kloppen dan niet meer met een nieuwe wereld.
   - Zo laten: 27 s extra "Preparing spawn area" bij een nieuwe wereld, daarna nooit meer.
   - De zoektocht na de start op de achtergrond: complex (worldgen moet toch op de plek wachten).
2. **Vraag: de aanloop vóór de poort van het klooster is niet beschermd** (de doos eindigt 1,5 blok voorbij de uitgang;
   TNT daar sloopt de geul). *(aanbevolen)* zo laten (geul = terrein, de tempel zelf is dicht); alternatief: `PROTECT_Z`
   een paar blokken groter.
3. Mist van fase 2 (#14): in het sokkellicht ziet het zicht er maar iets ruimer uit (far 18 tegen ~7), de wachter was op
   mijn opnames ook daar niet te zien. Bij de teststop bekijken.
4. Generatiekosten Sluierklooster (+9–10 s) en de flaky Hoeder-test: in `docs/backlog.md`.
