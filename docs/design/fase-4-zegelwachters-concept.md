# Fase 4 — Zegelwachters (ringbewakers) en hun tempels

**Status:** sparring 2026-11-03; schetsen (conceptplaten) volgen in `docs/design/img/zegelwachter-grensN-<naam>.png`. Scope: `mobs` (wachters) en `structures` (tempels, naar voren gehaald uit fase 3).

## Rolverdeling
- **Nightmares** = Herobrines legioen, dreiging die jou vindt, optioneel (`fase-4-nightmares-concept.md`).
- **Zegelwachters** = poortwachters op een vaste plek; jij gaat naar hen toe. Verslaan is de progressie-eis voor de volgende ring.
- Herobrine blijft de enige die "persoonlijk" is.

## Beslissingen (sparring 2026-11-03)
1. **Identiteit:** oude zegelwachters van vóór de corruptie. Elk bewaakt het zegel van één grens (1→2, 2→3, 3→4, 4→5) en is half door de corruptie aangetast. Verslaan = het zegel breken; dat is lore-haak voor fase 5.
2. **Thema en kracht:** de wachter houdt de **grensmuur van zijn grens** in stand en vecht met dat element: 1→2 dichte witte mist, 2→3 wervelende zandstorm, 3→4 zwarte aswolk met vonken, 4→5 groene gifdamp die overgaat in glitchruis (bevestigd 2026-11-03). Versla hem en de muur valt weg (per speler; de muur zelf bouwt fase 5).
3. **Art direction:** oud en edel, half aangetast. Kolossale, statige wachters van steen/metaal met zegelrunen, harnas of mantel; de corruptie breekt erdoorheen (scheuren met witte gloed, Herobrines witte ogen waar de corruptie het wint). Elden Ring-niveau zoals de Nightmares, maar "gevallen ridder/beeld" in plaats van monster. Nooit schattig of speelgoedachtig.
4. **Slapen en wekken:** de wachter slaapt altijd in zijn tempel (als beeld). Hij ontwaakt via een **ritueel met 4 zegelsokkels** rond hem in de arena: in elke sokkel gaat één sleutelmateriaal van de Nether-ring van die ring (1→2 zielkristal, 2→3 dauwkristal, 3→4 oerijs, 4→5 hemelglas), dus 4 stuks; bij de vierde ontwaakt hij. Herbevechten kost opnieuw 4 stuks. De sokkels mogen in het gevecht meedoen.
5. **Gevecht:** echte poortbaas met **2–3 fases** (fasewissel bij HP-drempels), en **de arena doet mee** (zuilen breken, element stijgt, vloer valt weg e.d.).
6. **Arena sluit af:** bij het ontwaken gaan de poorten dicht; wie binnen is doet mee en krijgt de credit. Wie sterft staat buiten. Na winst, of als iedereen weg/dood is, gaan de poorten open; de wachter slaapt weer en is genezen.
7. **Sterkte:** tussen Nightmare N en N+1: richtwaarde **400 / 700 / 1000 / 1500 HP** (grens 1→2 … 4→5), +50% per extra vechter (zoals de Nightmares). Alles in de config.
8. **Beloning:** **alleen de grens openen** (per speler, voor iedereen die meevocht) plus XP; geen eigen drops, geen uniek item. Herbevechten dient om anderen te helpen.
9. **Tempels:** **precies één tempel per grens** (4 in totaal), elk een uniek ontwerp, ergens op zijn grens (seed-afhankelijke plek). Vinden is een tocht; het bewakerskompas (fase 5) wijst ernaar. Dit vervangt het besluit van 2026-09-30 (4 structures per grens).
10. **Fasevolgorde:** de tempels worden **nu in fase 4 volledig** ontworpen en gebouwd, samen met hun wachter (structure-werk naar voren gehaald), zodat arena en gevecht op elkaar passen.

## Haken in de bestaande wereld
| Grens | Muur (fase 1-ontwerp) | Sleutelmateriaal | Plek / terrein |
|---|---|---|---|
| 1→2 | dichte witte mist | zielkristal (Nether-1) | overgangszone `withered_expanse` (verdorde vlakte, vanilla → droog) |
| 2→3 | wervelende zandstorm | dauwkristal (Nether-2) | overgangszone `dry_riverbeds`; canyons → horizon-vulkanen, lucht slaat om naar asrood |
| 3→4 | zwarte aswolk met vonken | oerijs (Nether-3) | overgangszone `steam_fens` (bovenrand, ring 3) + `verdant_falls` (afdaling, ring 4, hoefijzerkloven om de ~700 blokken; verving de klif op 2026-10-15): het gestolen water stort naar beneden |
| 4→5 | groene gifdamp die overgaat in glitchruis (zoals fase 1; bevestigd 2026-11-03) | hemelglas (Nether-4) | breukzone `sundered_reach` (~256 breed, ~75 % dichte grond, sinds V7-A geen afgrond meer): de wereld valt uit elkaar |

## Beslissingen na de schetsen (2026-11-03)
11. **Alle vier de schetsen goedgekeurd**, met naam: De Sluierwachter (`the_veil_warden`), De Zonnewachter (`sun_warden`), De Asgezworene (`ashsworn`), De Ontbonden Wachter (`unbound_warden`). Uiterlijk, ritueel, fases en tempel zoals op de platen.
12. **Grensmuur 4→5** blijft zoals in fase 1: groene gifdamp die overgaat in glitchruis; de mantel van De Ontbonden Wachter volgt dat.
13. **Arena-veranderingen met echte blokken**; de server zet de arena na het gevecht (winst, of iedereen weg/dood) terug vanuit een opgeslagen staat, zodat herbevechten altijd gelijk is.
14. **Elke tempel brengt zijn eigen terrein mee** (geul, kloof, put) op een seed-plek op zijn grens; De Asgezworene zoekt de dichtstbijzijnde hoefijzerkloof van `verdant_falls` (om de ~700 blokken).

## Beslissingen bij de start van de bouw (2026-12-07)
15. **De hele tempel is beschermd:** in survival niets breken of plaatsen binnen de tempel (ook niet via explosies, vloeistoffen, zuigers of mob-griefing). Niemand graaft om de gesloten poorten heen; creative mag alles.
16. **Previews:** modellen en tempels worden getoond zodra ze klaar zijn, de bouw loopt intussen door.
17. **Arena's groot en rijk:** de vechtvloer groeit met de grens: ongeveer **39 / 47 / 55 / 63** blokken doorsnee (1→2 … 4→5); dit vervangt de maten op de platen. Echt arenagevoel met hoogte (galerijen/tribunes, zuilen, bogen), een vloer met zegelmotief, veel detail, en materialen en sfeer van de eigen ring.
18. **Opgaan in het landschap:** een tempel mag nooit als los, opeengeplakt blok op het terrein staan. Onregelmatige voetafdruk, terrein dat met hellingen en terrassen naar de tempel loopt, materialen en lagen van de omliggende grond, puin en verval aan de buitenkant, begroeiing die terugkomt; architectonisch één samenhangend geheel.

## Voorlopig (bevestigen bij de teststop, zoals in fase 2/4)
- Vallen in de put van De Ontbonden Wachter = uitworp naar het voorhof (geen dood, geen itemverlies, credit blijft); de put loopt tot de void.
- Lage zwaartekracht in fase 2 (4→5) via het `gravity`-attribuut, server-side.
- Aswolk (3→4) en mist (1→2) als echte client-fog binnen de arena (staat gesynct); bellen/zichtcirkels rond de sokkels zichtbaar.
- Dauwgolf van een gevulde sokkel (2→3): één keer per sokkel per gevecht, zonder extra kosten.
- Tempelopbouw: kort voorhof met de poort, geen vallen of mobs (de tocht is de uitdaging).
- Geen tempels in de Nether; de Nether-grensmuur volgt dezelfde per-speler-vlag.
- Grens openen in fase 4: per speler een vlag (attachment) "zegel N gebroken"; het grenssysteem van fase 5 leest die.
- HP-drempels per fase, maten en bouwvoorstellen zoals op de platen; alle getallen in de config.

## Schetsen (2026-11-03)
| Grens | Werktitel | Plaat | Kern |
|---|---|---|---|
| 1→2 | **De Sluierwachter** (`the_veil_warden`) | ![](img/zegelwachter-grens1-2-de-sluierwachter.png) | gevallen mistridder ~9,5 blok, sluiermantel = mist, lantaarn met zielkristal; fasen: zwaard/lantaarn → hij wordt de mist (alleen in sokkellicht vast) → sluier gescheurd, middenvloer stort in. Tempel: Sluierklooster half verzonken in een droge geul van `withered_expanse`, binnenhof 31×31 |
| 2→3 | **De Zonnewachter** (`sun_warden`) | ![](img/zegelwachter-grens2-3-de-zonnewachter.png) | vierarmige zandstenen schildwacht ~11 blok, gebroken zonneschijf, glaive van zonnesteen; fasen: de wacht → duinen stijgen, zuilen storten in, sokkel geeft dauwgolf → stormmuur kruipt naar binnen (r 15 → 8). Tempel: uitgehouwen in een kloofwand, arena Ø 31 op de kloofbodem |
| 3→4 | **De Asgezworene** (`ashsworn`) | ![](img/zegelwachter-grens3-4-de-asgezworene.png) | zwartgeblakerde bronzen koning ~11 blok, lavazwaard, lege bronkruik (het gestolen water); fasen: aswolk (bellen rond de sokkels) → lavakanalen, koudlavabruggen bij de sokkels → het water breekt in (stoom, glad). Tempel van de Gebroken Bron: op de rand van een hoefijzerkloof (`steam_fens` → `verdant_falls`), arena Ø 31 |
| 4→5 | **De Ontbonden Wachter** (`unbound_warden`) | ![](img/zegelwachter-grens4-5-de-ontbonden-wachter.png) | half ontrafelde ridder ~11 blok, door kettingen bijeen, void in de kieren, hemelglaslens als zegelslot; fasen: de wachter → platen cirkelen, tussenplatforms breken (3 s vooraf), lage zwaartekracht → sokkelplatforms vallen, midden krimpt Ø 15 → 7. Tempel De Geketende Put: platforms aan kettingen in een zelf uitgesneden put tot de void in de breukzone; mantel en put: groene gifdamp die uiteenvalt in glitchruis |

## Motion van de gevechten (2026-12-09)
Na feedback "stroef" en vijf analyses (`docs/research/boss-motion/`) is het bouwplan `docs/plans/fase-4/MOTION.md`. Besluiten:
19. **Draaien:** middel (8–10°/tick), volgen tijdens de waarschuwing, richting vast 7 ticks vóór de klap; lichaamsrichting gelijk op server en client.
20. **Schade = beeld:** schade valt op server-ticks die samenvallen met het contactframe, als venster dat het blad volgt; slam = uitdijende schokgolf.
21. **Gewicht:** korte root-motion-stappen in aanvallen; subtiele camerashake (≤ ~2°) en 2-tick hitstop; hoofd volgt de speler.
22. **Ritme:** fase 1 losse aanvallen, fase 2 combo's van 2, fase 3 max 3; één rugaanval vanaf fase 2; duidelijke strafvensters.
23. **Zweven:** Sluierwachter zweeft alleen in fase 2 (mist), Ontbonden Wachter zweeft in fase 2; anders lopen met passende loopcyclus.
24. **Zonnewachter:** de glaive maait laag (te overspringen).
25. **Animatiebron:** alles in Blockbench; geen bezier-easing (GeckoLib 4.9.3 maakt die stil lineair).

## Zegeldungeons (sparring 2026-12-09)
Feedback gebruiker: de tempels zijn nu vooral arena's; ze moeten voelen als **dungeon** en als **echte poort naar de volgende ring**.
Onderzoek en opties: `docs/research/dungeons/` (00-brief, 01–09 literatuur, 20–21 code/terrein, 30 engine-voorstel, 31–34 concepten per grens).
Dit vervangt het voorlopige punt "kort voorhof met de poort, geen vallen of mobs".
26. **Concept per grens:** 1→2 **De Onderkerk** (31 A: mistbron onder het klooster, duiker de diepte in, "licht maakt mist vast", + torenklok
    als waarschuwingstaal en lage eigen rug onder de uitzichtboog); 2→3 **Onderwereld van het Zonnetheater** (32 A: slotkloof → gevel met
    zicht op het beeld → hypogeum onder de arena, zon/schaduw met lenzen en spiegels, vier liften brengen de sokkels terug; + windvlagen in
    de slotkloof, één dauwbron); 3→4 **Het Koninklijk Aquaduct** (33 C: boogbrug over de kloof in een eigen aswolk, vuurschalen maken bellen,
    miniboss "De Bronhoeder" geeft het water terug, na de zege de herstelde Koningsval); 4→5 **Het Gespiegelde Huis** (34 C: het zegelhuis
    twee keer, zoals het was en gespiegeld/gekopieerd, ketting over de void, licht sluit valse deuren, miniboss "Het Afgietsel",
    uitgang = vertrouwensval in het gebroken zegel naar de Herinnering).
27. **Ritueel blijft in de arena** (besluit 4 en 6 intact); de dungeon leert de mechaniek die het gevecht toetst.
28. **Poort:** doorloop-uitgang achter de arena naar de kant van ring N+1 met uitzichtpunt; opent bij de eerste zege voor iedereen en blijft
    open; de grensmuur (fase 5) blijft het slot per speler. 3→4: vanaf de voet van de Koningsval een stapstenenpad tot echt in ring 4
    met een zegelsteen op de grens.
29. **Lengte (zonder boss) groeit:** ~8–12 / ~13 / ~15–18 / ~23 min.
30. **Mobs:** 2–4 vaste encounters per dungeon (activeren bij betreden, schalen met spelers in de zone, Trial-Spawner-patroon) + één
    miniboss per dungeon; placeholders tot de ringmonsters gespard zijn.
31. **Falen:** vallen altijd getelegraphed met beperkte schade; val in afgrond/void = uitworp naar de laatste zegelhaard (paar harten, geen
    itemverlies).
32. **Beloning:** kleine consumabele zijloot in optionele zijkamers (van de tempel, niet van de wachter); **besluit 8 geldt verder** (de
    wachter zelf geeft geen drops).
33. **Checkpoint:** zegelhaard in de dungeon (vóór de boss, bij lange dungeons ook halverwege); sterven in dungeon/arena = respawn bij de
    haard, je eigen bedspawn blijft bewaard (vult besluit 6 aan: wie sterft staat buiten de arena, bij de haard).
34. **Staat en reset:** hybride; mechanismen en shortcuts gedeeld en blijvend; encounters en vallen resetten als de dungeon een tijd leeg is
    (nooit met spelers binnen); de eerste die uitspeelt opent een shortcut voorhof → arenadrempel voor iedereen.
35. **Plaatsen:** alleen lichtbronnen mogen in de tempel; ze verdwijnen bij een reset; breken blijft verboden (vult besluit 15 aan).
    Sinds 2026-12-10 alleen **hangende lantaarns** (lantaarn/zielenlantaarn onder een plafond): geen fakkels (ook niet aan de muur),
    geen staande lantaarns, dus niets om op te stapelen en mee te klimmen.
36. **Zicht:** eerst zien, later bereiken: venster op de arena en een glimp van de volgende ring onderweg, eigen drempelvorm per grens.
37. **Engine (techniek, alles volgens 30 §3):** één dungeon-piece met chunk-index naast het tempelpiece; tempels blijven als arena-module
    (`ports()`); rotsschil + feature-guard tegen grotten/vloeistof (aquifer-masker alleen als escalatie); bewegende delen = blokwissel +
    display-animatie, geen dragende platforms; enderparel/chorus verboden in dungeon en arena; fog/geluid per regio gesynct; paletten als
    Java-records; binnen alleen bestaande condities; lore strikt visueel; geen retrofit van bestaande werelden; Nether voorlopig zonder dungeon.
    Synchronisatiebereik (`[dungeons] syncRange`) **128 blokken** (2026-12-10): de mistpluim van een dungeon (D6) is van ver te zien;
    binnen dat bereik blijft de dungeon ook wakker.
38. **Proef:** engine + De Onderkerk (1→2) eerst, met teststop voor de gebruiker; daarna 2→3, 3→4, 4→5 parallel.
    *Sfeer De Onderkerk (D6, bevestigd 2026-12-10):* de mist is wit-grijs en dimt met het licht bij de camera (donker asgrijs,
    bij een lamp bleek); in de mist klinken een lage vanilla-wind en verre druppels; de pluim boven de geul staat dag en nacht met
    een zwakke eigen gloed; de regiotabel gaat op 128 blokken rond de dungeon naar de client (`syncRange`), zodat de pluim ver te zien is.
