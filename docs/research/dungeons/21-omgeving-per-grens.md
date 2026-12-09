# 21 — Omgeving per grens: waar een dungeon mee kan spelen

Onderzoek voor de dungeon-engine (brief: `00-brief.md`). Alleen gelezen, niets gewijzigd. Stand: `main` (000b7101) voor
de design-docs, worktree `P:/Projecten/Java/wt/f4-wint` (branch `f4/warden-int`, d4c16831) voor de tempelcode.

## Samenvatting

1. Elke grens heeft al een eigen, deterministisch terreinverhaal: **1→2** verdorde vlakte (meestal zacht, soms een steilrand
   tot ~75 hoog naar het ring 2-plateau), **2→3** drooggevallen rivierbeddingen met vulkanen aan de horizon, **3→4** een
   256 brede afdaling met hoefijzerkloven en watervallen tot een voetrivier, **4→5** een 256 brede breukzone met spleten en schotsen.
2. De tempels gebruiken dat verschillend: alleen De Asgezworene zoekt een echt terreinkenmerk (de dichtstbijzijnde
   hoefijzerkloof); De Sluierwachter zoekt de vlakste droge plek; Zon en Ontbonden nemen een seed-punt op de grenslijn en
   brengen hun eigen terrein mee.
3. Horizontaal zitten de tempels al (bijna) aan de grens van één structure (`TempleLayout.MAX_REACH` = 112, 8 chunks):
   ruimte voor een dungeon zit vooral **onder** de tempel (100–170 blokken rots) of in een tweede, gekoppelde structure.
4. Twee tempels hebben al een as "binnen → buiten" die een echte poort kan worden: **2→3** (kloof naar de vulkanen) en
   **3→4** (waterpoort boven de kloof; voetrivier = ring 4). 1→2 (geul *langs* de grens) en 4→5 (put *omlaag*) niet.
5. Ondergrond: 4→5 is droog en tunnelvrij, de ring 3-helft van 2→3 en 3→4 is onder Y 63 dichte rots (`ring3Seal`);
   1→2 en de ring 2-kant hebben vanilla-grotten, aquifers en (ring 2) instortende zandplafonds.
6. Op elke grenslijn wisselt de conditie hard; een dungeon-interieur is nu overal een schuilplaats, tenzij hij bewust
   bronnen (lava, gas, gifpoel) of de ring 5-regel "licht houdt de void weg" inzet. Bruikbare gedragsblokken bestaan al.

## 0. Bronnen

Alle bronnen zijn repo-bestanden (voor dit onderwerp geen web-bronnen). Notatie: een bewering met bronpad = **feit**;
regels die met *Afleiding:* beginnen zijn mijn eigen conclusies.

| Afkorting | Bestand |
|---|---|
| [OV] | `docs/design/00-overzicht.md` |
| [F1] | `docs/design/fase-1-wereld.md` (§1.3, §1.5, §1.6, §1.9, §1.15, ringsecties 1–5) |
| [ZW] | `docs/design/fase-4-zegelwachters-concept.md` (tabel "Haken in de bestaande wereld", besluiten 14, 17, 18) |
| [NM] | `docs/design/fase-4-nightmares-concept.md` |
| [VF] | `docs/plans/ring-4/verdant-falls.md` §2.1–2.4 (profiel zone 3→4, kloven, richels, nissen) |
| [BL] | `docs/backlog.md` (ringmonsters, prestatie `steam_fens`) |
| [VZ] | `wt/f4-wint/docs/plans/fase-4/voorlopig-zegelwachters.md` |
| [T] | `wt/f4-wint/src/main/java/nl/timtoys/corruptedadventure/temple/` (`WardenSites`, `SiteSpot`, `SpotContext`, `TempleLayout`, `TempleDesign`, `veil/`, `sun/`, `ashsworn/`, `unbound/`, `structure/`) |
| [S] | Screenshots: `build/test/shots/walk1/zone45_*.png` (main), `wt/f4-w1/build/test/shots/w1-report/` (Sluier), `wt/f4-wint/build/test/shots/wint-report/` (Zon, Asgezworene, Ontbonden) |

---

## 1. Gemeenschappelijk kader

### 1.1 Grenzen, zones, ruis
- Grenzen (config, per wereld als snapshot): 1.500 / 3.500 / 6.000 / 8.000, buitenrand 9.700, void-rand 10.200. Verruisd
  met **±96 blokken** (golven ~600, rimpels ~150) [F1 §1.3, OV].
- Overgangszone **~128** breed bij 1→2 en 2→3, **256** bij 3→4 en 4→5 (`transitionWidthOverrides`); Nether ÷4 (32/32/64/64)
  [F1 §1.3, Ring 4 "verdant_falls"].
- Biome: één overgangsbiome vult de **hele zone** (ook onder water); gameplay (conditie, gameplay-weer) wisselt **hard op de
  grenslijn** (gewicht 0,5) [F1 §1.3, §1.6, §1.9]. Weerweergave mengt ruimtelijk over de zone [F1 §1.6].
- Omtrek van de grenslijn: ~9.400 / ~22.000 / ~37.700 / ~50.300 blokken. *Afleiding:* er is veel keuze waar de ene tempel
  per grens komt; een dungeon kan dus een "goede plek" zoeken zoals `VeilSiteFinder` dat al doet.

### 1.2 Hoe een tempel nu zijn plek kiest (code [T])
- `WardenSites.spot(kind, seed)`: pure functie van seed + ringlayout + ontwerp, gecachet; worldgen, arena en (fase 5) het
  kompas vinden zo dezelfde plek zonder SavedData.
- `SpotContext`: `onBoundary(hoek, offset)` (bisectie op de verruisde grens), `surface`/`floor` (generator-hoogte, gecachet),
  `islands()` (ring 4-veld met de kloven), `defaultSpot()` = seed-hoek op de grenslijn, voorkant naar het wereldmidden.
- `WardenSitePlacement`: precies één startchunk per wereld; `WardenTempleStructure` bouwt in `top_layer_modification`
  (na alle features, niets groeit erin).
- `TempleLayout.MAX_REACH = 112`: "Vanilla references a structure from at most 8 chunks away from its start chunk."
  Alles wat de generator schrijft moet binnen ±112 van het midden liggen.
- `WardenSites.keptClear(...)`: worldgen houdt bomen weg uit de `treeClearance`-box van elke tempel.
- Bescherming en herstel: `TempleLayout.protect` (survival: niets breken/plaatsen) en `restore` (boxen die na het gevecht
  exact terugkomen) [T, ZW besluit 13, 15].

### 1.3 Grensmuur: status
- Ontwerp: per grens een eigen muur die het zicht op de volgende ring vaag houdt, **per speler**, client-side gerenderd in
  de overgangszone, staat server-side; bouw in fase 5 (`progression`) [F1 §1.5]. Open vraag: hoe hard (voorstel "zachte
  muur") [OV].
- Nu gebouwd: alleen de per-speler-vlag `BROKEN_SEALS` (`entity/warden/SealProgress`) [T]. Er wordt **geen** muur
  gerenderd. Wat de zone nu "anders" maakt is sfeer per biome (zie per grens) en, binnen de arena's, de client-fogs van de
  wachters (`client/entity/warden/veil/VeilMistFog`, `ashsworn/AshswornFog`, `unbound/UnboundPitAtmosphere`).
- *Afleiding:* het muur-element volgt het weer van de binnenring (2→3 zandstorm = ring 2-weer, 3→4 aswolk ≈ ring 3-asregen,
  4→5 gifdamp = ring 4-gifregen → ring 5-glitchstorm); 1→2 (witte mist) heeft geen ringweer als bron (weertypen in [F1 §1.6],
  muren in [ZW]). Een dungeon kan dus het ringweer (`RingWeather.stateAt`) als "de muur die binnendringt" gebruiken.
- *Afleiding:* de tempel staat ín de muurzone. Een dungeon die van binnen naar buiten loopt, is letterlijk de doorgang door
  de muur; fase 5 moet dan de muur rond/in de dungeon onderdrukken of juist daar laten "openscheuren".

### 1.4 Overzicht per grens

| | 1→2 | 2→3 | 3→4 | 4→5 |
|---|---|---|---|---|
| Zone (biome) | ~128, `withered_expanse` | ~110–180, `dry_riverbeds` | 256: `steam_fens` (~60, ring 3) + `verdant_falls` | 256, `sundered_reach` (breukzone) |
| Hoogte | vanilla (Y ~64–100) → ring 2 vlakte Y 66–74 of plateau Y 125–139 | ring 2 (Y ~70 / ~132) → ring 3 (Y ~70–150, gem. ~113) | rand Y 92–108 → treden 64+8k → voetrivier Y 63 | grond Y ≥ 64, schotsen +8–30, spleten 30–60 diep |
| Water/lava | vanilla aquifers, rivieren/meren | geen water boven Y 60; ring 3: lava via aquifer, water alleen < Y 0 | eigen meren boven Y 64, vastgelegde vallen, voetrivier | **droog** (geen water, geen lava) |
| Ondergrond | vanilla-grotten, carvers | ring 2: noise-grotten, diepe carvers, zandplafonds; ring 3-helft dicht < Y 63 | ring 3-helft dicht < Y 63; geen ring 4-tunnels in de zone | deepslate-overgang Y 0–8 (ring 4), `corrupted_stone` (ring 5) |
| Conditie | geen → uitdroging | uitdroging → hitte | hitte → (mythisch: vrijwel geen gif) | gif → void |
| Weer (binnen → buiten) | vanilla regen → zandstorm/hittegolf | zandstorm/hittegolf → asregen/uitbarsting | asregen/uitbarsting → dikke mist/stormwind | gifregen → glitchstorm/omgekeerde regen/stilstand |
| Muur (fase 5) | witte mist | zandstorm | aswolk met vonken | gifdamp → glitchruis |
| Tempel | Sluierklooster | Zonnetempel | Tempel van de Gebroken Bron | De Geketende Put |
| Plekkeuze | vlakste droge plek (96 × 3 kandidaten) | seed-punt op grenslijn | dichtstbijzijnde hoefijzerkloof | seed-punt op grenslijn |

---

## 2. Grens 1→2 — `withered_expanse` (De Sluierwachter)

### 2.1 Terrein en sfeer (feit)
- **Vorm:** ring 1 is vanilla-terrein (oceanen, rivieren, bergen blijven); ring 2 begint met vlaktes (Y 66–74) of het
  plateau (Y 125–139). "Overgang 1 → 2 mengt vanilla en het plateau: steil (tot ~75 blokken)" [F1 ring 2, change 23].
  Hoodoovloer Y 85–91 met een steilrand van ~45 [F1 ring 2, change 30].
- **Biome:** dood gras, grove en verdorde aarde, zandsteen op hellingen; kale bomen (kans 1,0 → 0,2 van ring 1 naar
  ring 2), zandsteenkeien (0,1 → 1,0), zandvlekken (0 → 0,8). Klimaat als savanne, geen neerslag. Lucht/fog/water 40 %
  naar grijs. 's Nachts vanilla-monsters, konijnen [F1 ring 1, change 11/13].
- **Ondergrond:** vanilla noise-grotten en carvers, volle vanilla-ertsen, ertsaders lopen uit [F1 §1.11, ring 1].
  Grotgeluid "vreemd" over de hele kolom (`ambient.ring_1.strange_cave`, "Er beweegt iets in het donker") [F1 ring 1].
- **Ring 2 net erachter:** kloofsteenlagen (rood/oranje/crème), spleetkloven (3,5–6 breed, 25–45 diep), tafelbergen,
  hoodoos (15–45 hoog), nissen en richels in kloofwanden, wandbronnen; blikvangers rotsbrug, reuzenhoodoo (55–74 hoog),
  zoutkoepel **met kristalgrot**, half begraven reuzenskelet, reuzenpalm [F1 ring 2, G2].
- **Weer/conditie:** ring 1 alleen vanilla regen; ring 2 zandstorm (zicht, lichte duw) en hittegolf; uitdroging alleen
  in direct zonlicht overdag in ring 2, schaduw/nacht/water/oase laten zakken [F1 ring 2, "Conditie: uitdroging"].
- **Horror-motief ring 1:** kale plekken met dode bomen naar de rand toe; onnatuurlijke 1×2-tunnels, kaarsrecht (niet in
  `withered_expanse` zelf) [F1 ring 1].

### 2.2 De tempel nu (feit, [T] `veil/`, [VZ] 9–14, [S] `w1-report/4_overview.png`)
- `VeilSiteFinder`: 96 kandidaten rond de hele grens vanaf een seed-hoek, op de lijn en op ±32 (een halve halve zone);
  score = hoogteverschil over 5 × 5 punten om de 34 (~136 × 136) + straf voor water en voor land onder zee + 16. Stopt bij
  een spreiding ≤ 10.
- Klooster 47 × 47, binnenhof Ø 39, **14 diep verzonken** in een eigen droge geul (oude rivierbedding) die **langs de
  grens** loopt: één oever kijkt naar ring 1, de andere naar ring 2. Voorpoort met klokkentoren, achterpoort; beide op de
  geulas. Bereik ±78 (dwars) × ±111 (langs de geul). Fase 3: strook 9 × 31 stort 6 diep in.
- Screenshot: dood gras met zandvlekken, een meer aan één kant, aan de andere kant al ring 2-hoodoos op oranje zand; de
  zonerand is zichtbaar als bodemwissel.

### 2.3 Wat een dungeon ermee kan (afleiding)
- **Ingang/drempel:** de geul is een natuurlijke afdaling (helling 0,3 over ~45 blokken) naar beide poorten. Een dungeon
  kan de geul voortzetten als **overwelfde bedding/duiker onder het land** (het "oude rivierwater" van ring 1), zodat de
  tocht al begint vóór de poort.
- **Verticaliteit:** onder het klooster (oorsprong ≥ Y 40, in de praktijk ~Y 65+) liggen ~105–140 blokken rots. De instortende
  strook van fase 3 wijst al naar beneden: de dungeon kan een **onderkerk/krypte** zijn waar de bedding eens doorliep.
- **Poort naar ring 2:** de geul ligt langs de grens; "naar buiten" is de ring 2-oever (een zijwand). Een uitgang naar
  ring 2 vraagt een nieuwe as dwars op de geul, bijv. een trap/tunnel die in de ring 2-steilrand of een hoodooveld uitkomt.
  Waar het plateau achter de zone ligt, kan die uitgang hoog in een kloofwand eindigen = **uitzichtpunt** over ring 2.
- **Elementen:** mist (de muur) als echte fog in gangen (`VeilMistFog`-techniek bestaat al); dode bomen/wortels door het
  plafond; de "vreemde" grotgeluiden zijn al biome-ambient in de hele kolom; kristalgrot-motief van ring 2 als voorproef.

### 2.4 Risico's
- Vanilla-aquifers en rivieren in ring 1: een uitgegraven gang kan een waterzak raken (vloeistof naast lucht → stroming).
- Vanilla-grotten en carvers snijden onvoorspelbaar door een dungeon heen (seed-afhankelijk).
- De finder vermijdt steilranden; een dungeon die een ring 2-uitzicht wil, moet een plek zoeken die juist *wel* reliëf
  heeft binnen ±112 — dat botst met "vlak en droog" van het klooster.
- Ring 2-zandgrotten (`loose_sand`-plafonds, 25 % van ring 2) storten in bij een buur-update [F1 ring 2, change 26]; aan
  de ring 2-kant mag een dungeon daar niet tegenaan graven.

---

## 3. Grens 2→3 — `dry_riverbeds` (De Zonnewachter)

### 3.1 Terrein en sfeer (feit)
- **Beddingen:** meanderend netwerk (~1 per 200 blokken), bodem 20–30 breed en 5 diep, oevers met twee treden; vol tot
  80 % van de zone, uitdovend vóór ring 3. Geen water boven Y 60 in de zone; ondergrondse reservoirs blijven [F1 ring 2,
  change 31].
- **Bodem en leven:** gebarsten klei, grove aarde, rood zand, `scorched_sandstone` op steile oevers; half begraven fossielen
  (~1 per 25 chunks), losse botten (~1 per 5 chunks), keien, dode bomen; richting ring 3 geblakerde vlekken van as met
  verkoolde stronken [F1 ring 2/3]. Kleur 35 % ontzadigd en 10 % donkerder.
- **Overgang:** ring 3's hoogte mengt met w² naar ring 2 (helling max. ~0,75–1,3); het ring 3-reliëf groeit pas over
  240 blokken achter de zone [F1 ring 3, change 39/39d].
- **Wow-moment:** horizonreuzen (vulkanen, rand Y 230–260) in een band achter zone 2→3, in elke regio behalve de zeekom,
  boven de wolkenlaag (Y 192) met gloed en rookpluim (zichtbaar tot 512 blokken); op de grens slaat de lucht om naar
  asrood met opstijgende vonken [F1 ring 3].
- **Ondergrond:** ring 2-helft: vanilla noise-grotten, carvers alleen diep (start-Y ≤ 40), zandgrotten in de nieuwe ring 2-
  biomes (lijst uit changes 30/31), geen lokale lava. Ring 3-helft: **`ring3Seal`** — open ruimte onder Y 63 blijft rots,
  grotten en carvers verdwijnen in die strook [F1 ring 2 "Grotten", ring 3 change 39].
- **Weer/conditie:** uitdroging (ring 2, zon) → hitte (ring 3: zon of binnen 4 blokken van lava, magma, smeulsteen,
  fumarole, kokende modder; daalt 's nachts, onder een dak en in water) [F1 "Conditie: hitte"]. Weer: zandstorm/hittegolf →
  asregen/uitbarsting.

### 3.2 De tempel nu (feit, [T] `sun/`, [VZ] 15–19, [S] `sun_warden-arrival-side.png`)
- Standaardplek: seed-hoek op de grenslijn, voorkant naar het wereldmidden.
- Brengt een eigen **geërodeerd rotsmassief** mee (terrassen tot +14, richels tot +36, onregelmatige rand) met een
  verzonken amfitheater (vloer Ø 47, 5 tribunetreden, nissen, colonnade, vier kolossen in de wanden). Vloer = land − 18,
  geklemd op **Y 64–92**; bergen erboven worden tot +90 weggesneden. Bereik ±111 (zit dus op `MAX_REACH`).
- **Assen:** gevel en hal aan de wereldmiddenkant (ring 2), een **kronkelende kloof naar buiten, naar de vulkanen**
  (poort Z); tweede ingang van boven via twee trappen in de westwand, galerij en hal (poort N). Uitgeworpen spelers landen
  in de kloof achter poort Z.
- Screenshot: het massief leest als kloofsteenlagen; links grijs ring 3-terrein.

### 3.3 Wat een dungeon ermee kan (afleiding)
- **De kloof is al de poort naar ring 3.** Een dungeon kan de kloof verlengen tot een **slot-canyon/hal** die onder de
  geblakerde helft van de zone doorloopt en in ring 3 uitkomt; ingang via de hal aan de ring 2-kant. Dat geeft de
  volgorde: ring 2 → hal (dungeon) → arena → kloof → ring 3.
- **Verticaliteit:** de ring 3-helft is onder Y 63 gegarandeerd dichte rots: daar kan een diepe laag (krypte, lavabuis)
  zonder grotten die erdoor snijden. De ring 2-helft is minder voorspelbaar.
- **Uitzichtpunt:** de bovenste richels van het massief (+36) en een uitgang hoog in de kloofwand kijken over de
  beddingen naar de horizonvulkanen; dat is het sterkste "kijk, daar ga je heen"-moment van alle grenzen.
- **Elementen:** zand dat binnenstroomt (zandstorm als muur; `loose_sand` stort echt in), droge watervallen/lege
  bronnen (het gestolen water), fossielen en botten in de wanden, zonnesteen hoog in kloofwanden (gloeiend erts), lava
  pas aan de ring 3-kant (hitte binnen 4 blokken van een bron telt ook ondergronds).

### 3.4 Risico's
- Hoogte is per seed sterk verschillend: rond Y ~70 (vlakte/zout/duin) of ~132 (plateau) aan de ring 2-kant; de klem
  64–92 betekent een amfitheater van 6 tot ~50 diep onder het land. Een dungeon-indeling moet met beide kunnen.
- De grenslijn snijdt de tempel in tweeën: ring 2-helft met aquifers/zandplafonds, ring 3-helft dicht. Een dungeon die
  diep gaat, kan beter naar de ring 3-kant uitwijken.
- Geen ruimte meer binnen `MAX_REACH` horizontaal.

---

## 4. Grens 3→4 — `steam_fens` + `verdant_falls` (De Asgezworene)

### 4.1 Terrein en sfeer (feit)
- **Profiel over de zone (u = 0 … 256)** [VF §2.1]:

  | u | Deel | Inhoud |
  |---|---|---|
  | 0–60 | `steam_fens` (ring 3) | ring 3-terrein; kookpoelen boven Y 63, modderpoelen, geisers met eigen ritme, stoomventen; modder, klei, zwavelkorst, tuf op steile wanden |
  | 60–~216 | afdaling `verdant_falls` | bovenste trede = ring 3-hoogte aan de rand (p10 92, mediaan 100, p90 108), treden op 64 + 8k, stootborden te voet te nemen |
  | ~216–236 | voet | **voetrivier** Y 63 (bed 57), 12–18 breed, bevaarbaar rond de hele ring |
  | 236–256 | aansluiting | menging naar ring 4 |

  Afdaling ~28–45 blokken [F1 ring 4, VF].
- **Hoefijzerkloven (om de ~700 blokken, ~50 rondom)** [VF §2.3, F1 ring 4]: halfrond amfitheater R 45–75, achterwand
  25–40 na de rand; kloofmeer (typ. Y 72) met wanden van 20–40 (typ. ~28); **12–20 vallen** langs de boog (om de 10–14);
  een **richelpad achter de vallen** op halve wandhoogte (3 breed, 3 diep in de wand); **nissen achter 1 op 3 vallen**
  (3 breed, 4 hoog, 5–8 diep); armen met droge oever (4–6), uitloopgeul 20–30 breed, natuurlijke rotsboog in 50 %
  (overspanning 14–30, 8–14 boven het water).
- **Getrapte bassins (elders langs de ring):** meren op treden, beken in geulen, vallen; grotten achter 1 op 4 bassinvallen,
  bij 1 op 3 daarvan een korte tunnel (3 × 3) naar de trede erboven; rotsbruggen; klimroutes van wortels/lianen
  [VF §2.2, §2.4, F1 ring 4].
- **Flora/sfeer:** eigen tropische flora (`verdant_`-boom 14–22 en boomvaren, ~10 plantensoorten, gloeiende orchidee en
  bromelia), papegaaien, kikkers, schildpadden; particle `waterfall_mist`, geluid van verre watervallen [F1 ring 4].
- **Water- en vloeistofregels:** alleen vallen uit de codelijst stromen (waterscan-regel); `ring3Seal` en dammen onder Y 63
  en −54 gelden in de ring 3-helft; geen ring 4-tunnels in deze zone [F1 ring 4, golf 2].
- **Condities:** ring 3-helft hitte, maar het ring 3-deel van `verdant_falls` is een **afkoelplek** (`heat_refuges`) en daar
  verdampt geplaatst water niet (`evaporation_refuges`); ring 4-helft mythisch, vrijwel gifvrij [F1 ring 3/4].
- **Weer:** asregen/uitbarsting (ring 3) → dikke mist (met een **hook zodat wezens in fase 4 tijdens mist bovengronds
  komen**) en stormwind (ring 4 mythisch) [F1 ring 4 weer].

### 4.2 De tempel nu (feit, [T] `ashsworn/`, [VZ] 20–26, [S] `ashsworn-arrival*.png`)
- `AshswornGorge.near`: vanaf een seed-punt op de grens zoekt hij per boogcel van 700 (tot 8 cellen elke kant) de
  dichtstbijzijnde kloof via `IslandField.gorgesNear`; de tempel staat 36 blokken achter de kloofrand, gedraaid naar de
  kloofas, **voorkant van de kloof af** (naar ring 3). Valt terug op de standaardplek als er geen kloof is.
- Arena Ø 55 met podiummuur, drie tribunes, arcademuur (20 hoog), luifel tot 40; **hoofdpoort** aan de ring 3-kant met een
  weg van 26; aan de kloofkant een **waterpoort met een stuwbekken dat over de kloofrand hangt** (fase 3: het water breekt
  in). Bereik x ±63, z −63…74.
- Screenshot: links zwavel/as van ring 3, rechts het turquoise kloofmeer met vallen en tropische bomen.

### 4.3 Wat een dungeon ermee kan (afleiding)
- **Sterkste natuurlijke poort van de vier.** Ingang bij de tempel op de rand (ring 3, heet, as); de dungeon daalt **in de
  kloofwand** af, achter de vallen langs (het richelpad en de nissen bestaan al en zijn per seed te vinden via
  `IslandField`), arena op of onder meerhoogte, uitgang = de voetrivier, letterlijk ring 4 in.
- **Verticaliteit:** rand Y ~100 → kloofmeer ~72 → voetrivier 63: 30–45 blokken natuurlijke daling plus dichte rots onder
  Y 63 in de ring 3-helft.
- **Uitzichtpunten:** de rand en het stuwbekken kijken over de afdaling naar ring 4 (eilanden, soms een wereldboom of
  reuzenboom); vanuit een nis achter een val zie je ring 4 door het water heen.
- **Elementen:** het gestolen water dat binnenstroomt (verhaal van de Gebroken Bron), stoom/geisers (`geyser`,
  `boiling_mud`), lava als hittebron die ook ondergronds telt, het contrast heet (boven) → koel en groen (onder).

### 4.4 Risico's
- **Water:** de kloofmeren liggen boven Y 64 en de vallen zijn vastgelegd; een gang die een meer of valkolom raakt, laat
  water vrij stromen (breekt de waterscan-regel). Een afsluitende schil rond elk dungeondeel is nodig.
- **Prestatie:** de zone 3→4 was de duurste meting (`steam_fens` 1,90× vanilla, budget 1,75×; laatste notitie in [BL],
  hermeting op de eindstand open). Extra werk in deze zone is het gevoeligst.
- De kloof en zijn wanden komen uit `IslandField` (terrein). De dungeon moet dezelfde pure functies lezen, anders snijdt
  hij verkeerd; de koppeling bestaat al (`SpotContext.islands()`).
- Kloofwanden zijn maar 20–40 hoog: een complete dungeon ín de wand is krap; de diepte moet onder de rand of onder het
  meer gezocht worden.

---

## 5. Grens 4→5 — `sundered_reach` (De Ontbonden Wachter)

### 5.1 Terrein en sfeer (feit)
- **Breukzone (V7-A/V8-A, pakket 85):** 256 breed, één veld ná de blend (`ZoneFracture`). ~75 % dichte grond (Y ≥ 64,
  gemeten 76–79 %), een netwerk van **droge spleten 2–8 breed en 30–60 diep** met ruwe puinbodem, langs en schuin op de
  ring; **opgeheven en gekantelde schotsen** (8–30 omhoog, ≤ 30°); losse brokken vooral in de buitenste helft; langs elke
  spleet om de 24–34 blokken een dichte oversteek. Patroon: vast → breuk → vast → uiteenvallen [F1 ring 4 "Grens 4→5"].
- **Blikvanger:** gespleten rots op een opgeheven, vlakke schots (top Ø ≥ 16) om de ~650 (± 100) langs de zone
  (`ZoneFracture.landmarksWithin`) [F1].
- **Blokken:** buitenste helft loopt in ring 5: `corrupted_grass_block` op `corrupted_dirt`, kale `corrupted_stone`-vlekken
  die naar ring 5 groeien; breukwanden blijven steen; deepslate-overgang Y 0–8 (ring 4-biome) [F1 ring 5 walk 1].
- **Vloeistof:** geen water, geen lava in breukzone, spleten of void (V9-B); ring 4-tunnels stoppen ≥ 32 vóór de zone
  [F1 ring 4/5].
- **Sfeer:** kleuren naar grijs, geluiden vallen weg, alleen een lage drone en gekraak, eerste glitch-particles en
  flikkerende stukjes lucht [F1 ring 4 "Sfeer en geluid"].
- **Binnen (ring 4, bedorven band):** `drowned_forest`, `peat_moors` (zinkgaten, gifpoelen, moerasgas), `reed_marsh`
  (riet hoger dan de speler), eilanden naar buiten dichter, groter en hoger (`withered_gardens`); gif uit gifpoel (+3/s),
  moerasgas (+2/s), gifregen alleen in deze band onder open lucht (+0,5/s) [F1 ring 4].
- **Buiten (ring 5, binnenband):** golvend dood land Y ~65–120, corrupte plekken ~elke 210 blokken (16 × 16-kolommen
  ±8–30 verschoven, één chunk naar de void weggevallen); grotten: **onmogelijke gangen** op vaste niveaus (Y 48/32/16/0/
  −16/−32, rasters 3 × 3 of 2 × 1, lussen en doodlopers), **void-grotten** (Y −40…10, gaten tot in de void), gekopieerde
  en gespiegelde grotten, gespiegelde dubbelgangers van terrein [F1 ring 5, besluiten 93].
- **Conditie ring 5:** void-meter stijgt overal langzaam, sneller bij void-scheuren, glitchblokken, 's nachts en in
  ringweer; **daalt in licht ≥ 12 van eigen lichtbronnen** ("licht houdt de void weg"); drempels: visuals → korte teleports
  (alleen veilige plek) → darkness + void-schade [F1 "Conditie: void/glitches"].
- Screenshots `walk1/zone45_*` (2026-10-24): vlak land met diepe grijze spleten, schotsen en een zwevend brok in valige mist.

### 5.2 De tempel nu (feit, [T] `unbound/`, [VZ] 27–33, [S] `unbound_warden-arrival.png`)
- Standaardplek op de grenslijn (midden van de zone: binnen ring 4, buiten ring 5), voorkant naar het wereldmidden;
  hoogte = middenwaarde van 16 punten rond de put.
- Een zelf uitgesneden put (straal 40,5 + 7 rafel, scheuren tot 74,5) **tot in de void**, platforms aan kettingen
  (arenastraal 31,5), ruïnes en losgekomen grondbrokken rond de rand; ophaalbrug-poort en voorhof aan de binnenkant.
  Bereik x ±85, z −85…99. Vallen = uitworp naar het voorhof.

### 5.3 Wat een dungeon ermee kan (afleiding)
- **De meest voorspelbare ondergrond:** droog, geen tunnels, geen aquifers; alleen de spleten (tot ~60 diep) snijden van
  boven. Een dungeon onder Y ~0 is vrijwel ongestoord.
- **Ingang/drempel:** een natuurlijke spleet of een gekantelde schots als ingang ("de grond is al open"); de gespleten
  rots (om de ~650) als baken bij de ingang.
- **"Poort" = omlaag:** de put is de as; de dungeon kan als **spiraal rond/onder de put** naar de arena leiden, met de void
  zichtbaar als onderkant. Naar ring 5 kan een uitgang via een schots of een onmogelijke gang in de buitenste helft.
- **Elementen met bestaande taal:** onmogelijke gangen (te perfect, rasters, lussen), gekopieerde/gespiegelde kamers,
  verschoven chunk-kolommen en een weggevallen chunk, voidsteen-randen, glitchblokken, en de lichtregel van de void-meter
  als **dungeonmechaniek** (fakkels/lantaarns als overlevingsmiddel). Aan de ring 4-kant: moerasgas (kettingontploffing),
  gifpoelen, zuigmodder.
- **Verticaliteit:** gegarandeerd; de put zelf gaat tot −64 en dieper (void).

### 5.4 Risico's
- Spleten 30–60 diep en schotsen 8–30 hoog zijn seed-afhankelijk: een dungeon net onder het oppervlak wordt door
  spleten opengesneden; beter onder de spleetbodem (Y ~0–30) blijven of `ZoneFracture` lezen.
- De grenslijn ligt midden in de tempel: binnen gif (gifregen), buiten void-meter. Twee condities in één dungeon kan
  verwarrend zijn; de wissel is hard op de lijn.
- Teleports van de void-meter (drempel 2) zijn in de binnenband actief en kunnen een speler door een puzzel heen zetten
  (alleen naar een "veilige plek", maar wel 1–5 blokken).

---

## 6. De Nether-kant (kort)

- Nether-zones zijn ÷4: ~32 (1→2, 2→3) en ~64 (3→4, 4→5) breed, **zonder overgangsbiomes** (harde wissel) [F1 §1.3, §1.14].
- Voorlopig **geen tempels in de Nether**; de Nether-grensmuur volgt dezelfde per-speler-vlag [ZW "Voorlopig"].
- Elke Nether-ring levert het sleutelmateriaal voor de 4 zegelsokkels: zielkristal (N1, crimson-bodem en netherrack),
  dauwkristal (N2, zwamkathedralen), oerijs (N3, bevroren lavazee, ijspilaren, gletsjerkloven met ijsbruggen),
  hemelglas (N4, bottenduinen met zeewezen-fossielen, kristalzuilen, geodes) [F1 §1.12, ringsecties].
- Lavaniveaus wisselen per ring (N1 32, N2/N3 22, N4 10, N5 geen; vloer van spiegelsteen op Y 31) met dammen op de
  treden [F1 Nether-3/4/5].
- *Afleiding:* omdat de Nether ×4 korter is, is de Nether-grens een sluiproute; zolang daar geen dungeon staat, hangt de
  "poort"-ervaring volledig aan de overworld-tempel. Een Nether-voorkamer (bijv. een schrijn die het sleutelmateriaal
  "toont") past bij de tegenpool-gedachte, maar raakt fase 3-ruimte (de holle fossielen in N4 zijn al voor fossiele
  tempels gereserveerd [BL]).

---

## 7. Hoeveel ruimte is er?

| Grens | Zonebreedte | Huidige tempelbox (x × z, rond het midden) | Over binnen `MAX_REACH` ±112 | Oorsprong (Y) | Rots eronder (tot Y −64) |
|---|---|---|---|---|---|
| 1→2 | ~128 | ±78 × ±111 | alleen dwars, ~34 | ≥ 40; *afleiding:* land ≥ ~Y 79 → ~Y 65+ | ~105–140 |
| 2→3 | ~110–180 | ±111 × ±111 | vrijwel niets | vloer 64–92 | ~130–155 (ring 3-helft < Y 63 dicht) |
| 3→4 | 256 | ±63 × (−63…74) | ~49 dwars, ~38–49 langs | rand ~92–108 | ~150–170 (ring 3-helft < Y 63 dicht) |
| 4→5 | 256 | ±85 × (−85…99) | ~13–27 | putrand = middenhoogte van de grond (~Y 64–100) | put tot de void; ernaast ~120–160, droog |

*Afleiding:*
- Bij 1→2 en 2→3 is de tempelbox (Ø ~225) **groter dan de zone** (~128): hij reikt al in beide ringen. Een dungeon van
  binnen naar buiten past daar zonder extra ruimte, mits hij omlaag gaat.
- Bij 3→4 en 4→5 is de zone breder (256) dan de box; daar kan een tweede, gekoppelde structure (eigen startchunk, zelfde
  `WardenSites`-plek als anker) de aanloop of uitgang dragen zonder de 8-chunk-grens te breken.
- Verticaal is er overal ruimte genoeg (overworld Y −64…320).

---

## 8. Mobs, condities en mechaniek die in een dungeon terug kunnen komen

### 8.1 Bestaande blokken met gedrag (feit: registry in `wt/f4-wint/.../registry/ModBlocks.java`, gedrag in [F1])
| Grens | Blokken | Gedrag |
|---|---|---|
| 1→2 / 2→3 | `loose_sand`, `cracked_clay` | los zand valt en neemt een plafond in een kettingreactie mee (gemeten 548 blokken) |
| 2→3 / 3→4 | `geyser`, `boiling_mud`, `smoldering_ash`, `smoldering_stone`, zwavelmodder | geiser-ritme en duw, hittebronnen (binnen 4 blokken, ook ondergronds) |
| 3→4 | `wet_basalt` (wachter-blok, glad) | vloer van fase 3 van De Asgezworene |
| 4→5 (ring 4) | `swamp_gas`, `toxic_pool`, `sucking_mud`, `updraft` | kettingontploffing via scheduled ticks (cap per tick), gif +3/s, dodelijk drijfzand, lift zoals een bubble column |
| 4→5 (ring 5) | `glitch_block`, `voidstone`, `glitch_shard_block` | void-meter sneller, void-particles |

### 8.2 Monsters per ring (feit: [BL], [NM])
- **Gewone ringmonsters zijn nog niet ontworpen.** Nu: ring 1 vanilla; ring 2 en 3 de woestijnset (husks); ring 3 ook
  geiten op de pieken en striders zonder ruiter; placeholder `ash_walker` (zombie met husk-renderer) [BL, F1 ring 3].
- Backlog-ideeën: ring 2 zandwormen (duinen), **schorpioenen die op richels klimmen, nesten in nissen**, mummies bij begraven
  skeletten, ring 2-mobs ook in `dry_riverbeds`; ring 3 aswandelaars (uit as-afgietsels), **magmawezens in lavabuizen**;
  ring 4 **tunnelwezens**, **mist-mobs** die bij dikke mist bovengronds komen (hook bestaat); ring 5 glitchwezens,
  **schaduwen die alleen bewegen als je niet kijkt** [BL].
- Nightmares (uniek, rondzwervend) horen niet in een dungeon, maar hun sporen wel: klauwkrassen (r2), smeulende as (r3),
  mistflard (r4), stilhangende regen (r5); as-afgietsels; de "herinneringen" van ring 5 [NM].
- *Afleiding:* een dungeon is een logische eerste plek voor de gewone ringmonsters (mobs-scope), omdat hun backlog-
  omschrijving al dungeon-achtig is (nissen, lavabuizen, tunnels).

### 8.3 Condities in een dungeon (afleiding op basis van [F1] §1.9 en de conditiesecties)
| Grens | Binnenkant (ring N) | Buitenkant (ring N+1) | Binnen een dungeon nu |
|---|---|---|---|
| 1→2 | geen | uitdroging (alleen direct zonlicht) | geen effect: schaduw laat zakken |
| 2→3 | uitdroging | hitte (zon of bron ≤ 4) | alleen hitte bij lava/smeulsteen; anders schuilplaats |
| 3→4 | hitte | ring 4 mythisch (vrijwel geen gif) | afkoelplek; hitte alleen bij bronnen |
| 4→5 | gif (bronnen, gifregen) | void-meter (overal, licht ≥ 12 laat zakken) | gif alleen bij gas/gifpoel; void stijgt ook binnen → lichtbeheer |

---

## 9. Risico's en haalbaarheid (overkoepelend)

- **Determinisme:** alle hier genoemde terreinkenmerken zijn pure functies van de seed en hebben (deels) Java-toegang:
  `SpotContext.surface/floor` (generator-hoogte), `IslandField` (kloven, richels, vallen in zone 3→4), `ZoneFracture`
  (spleten, schotsen, blikvangers in zone 4→5). Voor 1→2 en 2→3 is er alleen de generator-hoogte (beddingen en
  steilrand zitten in JSON-density functions). *Afleiding:* een dungeon-plekzoeker zoals `VeilSiteFinder` is haalbaar;
  hoe meer hij moet weten, hoe duurder de eerste aanroep (cache per wereld bestaat al).
- **Vloeistoffen:** 1→2 en de ring 2-kant van 2→3 hebben vanilla-aquifers; 3→4 heeft meren boven Y 64 en vastgelegde
  vallen; 4→5 is droog. Het project heeft al een "geen vloeistof naast lucht"-discipline (waterscan, `ring3Seal`, dammen);
  een dungeon heeft een eigen afsluitende schil nodig.
- **Grotten die erdoor snijden:** vanilla-grotten in ring 1/2, ring 5-netten op vaste niveaus vlak achter de zone. De
  ring 3-helft onder Y 63 en de breukzone zijn het veiligst.
- **8-chunk-grens:** de tempels vullen hun box al grotendeels; een dungeon gaat omlaag of wordt een gekoppelde tweede
  structure.
- **Prestatie:** zone 3→4 was boven het noise-budget [BL]; een structure die in `top_layer_modification` per chunk bouwt,
  telt bij de chunkgeneratie op. De generator moet per chunk goedkoop en puur blijven (eis van `TempleDesign.build`).
- **Multiplayer:** bescherming (`protect`) en herstel (`restore`) bestaan; een grotere dungeon vergroot de te beschermen en
  te herstellen boxen (geheugen en tijd bij het terugzetten).

---

## 10. Open vragen voor de sparring

1. **Richting van de poort:** moet elke dungeon fysiek van ring N naar ring N+1 lopen (ingang binnen, uitgang buiten)?
   Bij 1→2 vraagt dat een nieuwe as dwars op de geul; bij 4→5 is "buiten" de void.
2. **Omlaag of opzij:** dungeon onder de tempel (past binnen de huidige box) of een tweede, gekoppelde structure als aanloop
   of uitgang (meer ruimte, meer bouwwerk)?
3. **Plekkeuze:** mag een dungeon de tempel naar een betere plek trekken (bijv. 2→3 naar een kloofwand, 4→5 naar een
   gespleten rots), of blijven de huidige seed-plekken vast?
4. **Muur en dungeon:** moet fase 5 de grensmuur in/rond de dungeon onderdrukken, en is de dungeon-uitgang het moment
   waarop de muur voor jou "openscheurt"?
5. **Condities binnen:** willen we binnen een conditie laten gelden (hitte bij 2→3/3→4 via bronnen, void bij 4→5 via
   licht), of blijft de dungeon een schuilplaats?
6. **Ringmonsters:** worden de gewone monsters (schorpioenen in nissen, magmawezens in lavabuizen, tunnelwezens,
   schaduwen) samen met de dungeons ontworpen, of blijft de dungeon zonder mobs (huidig voorlopig punt)?
7. **Water bij 3→4:** mag de dungeon het kloofmeer en de vallen echt raken (richelpad, nissen), met de waterscan-regel
   als harde eis, of blijft hij er met een rotsschil van weg?
8. **Nether:** blijft de Nether zonder tempel/dungeon, of krijgt elke grens een kleine Nether-tegenhanger?
