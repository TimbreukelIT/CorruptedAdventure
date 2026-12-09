# 08 — Pacing, encounters en co-op in zegeltempel-dungeons (2026-12-09)

Onderzoeksnotitie voor de sparring. Geen besluiten; opties en eigen afleidingen zijn als zodanig gemarkeerd.
Bronstatus: de zoekresultaten waren deels dun (secundaire artikelen, wiki's). Waar een bron een claim niet zelf bevestigde, staat dat erbij.
Ringmonsters: in `docs/design/` staat nog geen vaste monsterlijst per ring (fase 4 monsters is niet gespard). Het enige vaste feit: ring 2 heeft husks en vleermuizen
(`fase-1-wereld.md:616`). De monstertypen hieronder zijn dus **voorstellen**, geen projectbesluiten.

## Samenvatting

1. Pacing is een golfvorm, geen vlakke moeilijkheid: opbouw, piek, rust, opnieuw. L4D's director cycleert Build Up / Peak / Relax; Resident Evil bouwt bewust safe rooms als adempauze.
2. Voor een horrorproject is het sterkste gereedschap **dreiging die je hoort of ziet voordat ze er is**, en rust die écht rust is (zelden misbruikt, anders blijft de speler op zijn hoede).
3. Een zegeltempel hoeft geen pad van 60 minuten te zijn: richtlijn 8-12 min (grens 1-2) tot 20-25 min (grens 4-5), clear-tijd voor een gemiddelde speler.
4. Structuur-sjabloon: aanloop, drempel, leer-sectie, variatie, miniboss/toets, rust/checkpoint, boss-drempel, boss, poort/uitzicht. Elke grens gebruikt dezelfde ribbe, maar andere lengte en dichtheid.
5. De wachter geeft geen loot. Beloning van de dungeon moet dus komen uit: de poort zelf (uitzicht, het zegel breekt), lore, optionele zijkamers (materialen, voorbereiding op de boss, geen vervanging van ringprogressie), en het ritueel (de 4 sleutelmaterialen zijn al "ingebracht" door de Nether-tocht).
6. Meest kritieke ontwerpvraag: wat gebeurt er als je sterft in een lange dungeon vlak voor de boss. Voorstel: **zegelhaard** (een in de tempel gebouwd checkpoint per speler) plus gedeeltelijk bewaarde voortgang van deuren/mechanismen per speler.
7. Mob-spawning: vaste, bij betreden getriggerde "encounter-nodes" (zoals trial spawners en Dungeon Crawl-achtige triggers), geen vrije spawners. Seed-deterministisch plaatsen, server bepaalt activatie, per speler schaalbaar.
8. Co-op: schalen met het aantal spelers *in de encounter* (trial spawner-model), niet met het aantal spelers online. Hulpspelers (herbespelen) moeten niet geboeid worden door een lege dungeon: houd optionele moeilijkheid, snelkoppelingen en variatie in de encounter-selectie.
9. Moeilijkheid per grens: 1-2 kort en leerzaam (één mechaniek tegelijk), 4-5 lang, met verdelingen van mechanieken en een echte miniboss.

## 1. Bevindingen met bronnen

### 1.1 Intensiteitscurves en AI-directors
- **Feit (bron):** Michael Booth's GDC-presentatie "The AI Systems of Left 4 Dead" noemt als doel van de AI onder meer "generating dramatic game pacing" (Valve-PDF: https://cdn.fastly.steamstatic.com/apps/valve/2009/ai_systems_of_l4d_mike_booth.pdf; mijn zoekresultaat gaf alleen de doelen, niet de mechanica; slides zelf niet gelezen).
- **Feit (secundair):** de Director cycleert via een intensiteitsmaat door Build Up, Peak en Relax. In Build Up zoeken gewone besmette je niet actief; Peak begint als de horde gealarmeerd is; daarna stopt de Director met extra spawns zodat je in Relax rolt (TechRaptor: https://techraptor.net/content/10-years-of-left-4-dead). Specifieke drempelgetallen uit andere artikelen (0,75 stress, -60% special infected) zijn niet geverifieerd; niet overnemen.
- Overzichtsartikelen: https://www.gamedeveloper.com/design/the-discomfort-zone-the-hidden-potential-of-valve-s-ai-director en https://shacknews.com/article/82787/how-evolve-assures-action-peaks-and-valleys (alleen titels uit de zoekresultaten; niet gelezen).
- **Eigen afleiding:** in Minecraft is een echte dynamische director (per speler stress meten) mogelijk server-side (health, recent geleden schade, tijd sinds laatste gevecht), maar voor een handgebouwde dungeon met vaste volgorde is dat overkill. Een **lichte variant** is genoeg: per speler een "spanning"-waarde die encounter-selectie in optionele kamers en de rustpauzes bepaalt (zie 3.5).

### 1.2 Kishōtenketsu en Zelda-structuur
- De zoekopdracht vond geen bron die kishōtenketsu expliciet op Zelda-dungeons toepast; **die koppeling blijft onbevestigd**. Het idee zelf (introductie, ontwikkeling, wending, afronding; een mechaniek wordt geïntroduceerd, verdiept, omgedraaid) is bekend uit Mario-level design, maar in deze run niet met een bron gestaafd. Gebruik als eigen afleiding, niet als citaat.
- **Feit (secundair):** Zelda-dungeons zijn item-gedreven: het item van de dungeon maakt puzzels mogelijk en leidt naar de boss; de boss is een toets van wat je onderweg leerde (Game Developer, o.a. https://gamedeveloper.com/design/depicting-the-level-design-of-a-legend-of-zelda-dungeon; zoekresultaat-samenvatting).
- **Feit (secundair):** minibosses halverwege komen voor (Twilight Princess); ze verbeteren de pacing volgens dat artikel. Twilight Princess zelf wordt elders als pacing-probleem genoemd (zeldadungeon.net, titel "The History of Pacing in the Zelda Series": https://zeldadungeon.net/?p=22331).
- **Eigen afleiding (toepassing):** wij hebben geen "item van de dungeon". Vervanging: de **zegelmechaniek van de ring** (mist, zandstorm, as, gif/glitch) is het "item"; de dungeon leert die mechaniek in de leersectie en test hem in de boss.

### 1.3 Horror-pacing
- **Feit (secundair):** Resident Evil-safe rooms zijn bewust ontworpen als adempauze omdat constante spanning uitputtend is, en dienen als uitvalsbasis; ze herken je aan een eigen muziekstuk (PC Gamer: https://www.pcgamer.com/the-art-of-crafting-the-perfect-videogame-safe-room).
- **Feit (secundair):** spelers veilig laten voelen en dat daarna omkeren werkt, maar spaarzaam; te vaak misbruikt houdt de speler permanent op zijn hoede (Game Developer-artikel "Beyond Stealth - Keeping Horror Fresh": https://gamedeveloper.com/design/beyond-stealth-keeping-horror-gaming-fresh; via zoeksamenvatting).
- **Feit (secundair):** Resident Evil-lay-outs ontzeggen vroege waarschuwing door krappe hoeken (Dread Central: https://www.dreadcentral.com/editorials/481530/pathways-to-ruin-the-masterful-design-of-resident-evils-doors/); Amnesia (Frictional) ontwerpt bewust weg van gevechtscentrische horror (Den of Geek: https://www.denofgeek.com/games/amnesia-horror-history-interview/).
- **Eigen afleiding:** "geluid voor beeld" past goed in MC (sounds zijn al server-getriggerd): ketting- en klokgeluid, zandfluisteringen, drip van lava-as, glitchruis die door muren komt. Een hoorbare dreiging in kamer N die pas in kamer N+1 uitkomt is goedkoop en horror-effectief.
- **Let op voor dit project:** het concept zegt "nooit schattig". Rust in de dungeon mag dus geen "gezellige" kamer zijn; het is een **verstilde** kamer (zegelhaard met zacht licht, koude stenen, geen mobs, lore).

### 1.4 Elden Ring-catacombs (dichtstbij onze art direction)
- **Feit (wiki):** catacomben hebben meestal één Site of Grace aan de ingang en de boss aan het einde; sommige hebben een **nepbossruimte** (Leyndell Catacombs: gesloten bosskamer bij de grace en een decoy met Omens in de tegenovergestelde richting) (https://eldenring.wiki.gg/Leyndell_Catacombs, https://eldenring.wiki.gg/wiki/Unsightly_Catacombs). In Consecrated Snowfield Catacombs: trap vanaf de grace, een put naast de route die je kan doden (https://eldenring.wiki.gg/wiki/Consecrated_Snowfield_Catacombs).
- Looptijd per catacombe: **niet gevonden in een bron**. De "10-20 min" uit de opdracht is mijn aanname uit algemene kennis; behandel als schatting, niet als feit.
- **Eigen afleiding:** het catacombmodel (één checkpoint bij de ingang, boss aan het einde, zijkamers met decoy/valstrik, soms een korte-weg die je later opent) is een goede basis, maar Elden Ring kan het zich veroorloven omdat dood weinig kost (runes terugpakken). In MC kost dood **al je items** (tenzij gamerule/graf-mod), dus we hebben meer checkpoint nodig dan Elden Ring (zie 3.4).

### 1.5 Mob-spawning in dungeons (vanilla en mods)
- **Feit (bron, geverifieerd via minecraft.wiki, doorgegeven door de teamlead; ruwe notitie `_raw/08-trial-spawner-fetch.md`; https://minecraft.wiki/w/Trial_Spawner en /w/Ominous_Trial_Spawner):** standaard 6 mobs totaal en 2 tegelijk; per extra speler +2 totaal en +1 tegelijk (2 spelers: 8 totaal, 3 tegelijk). Spawn-interval 40 ticks; activatieradius 14 blokken met zichtlijn naar een survival/adventure-speler; na activatie hoeft de speler niet te blijven. Mobs spawnen binnen 4 blokken met zichtlijn naar de spawner. Cooldown 30 min (36000 ticks), **één timer per spawner (niet per speler)**, loopt ook door als de chunk niet geladen is. Spelersaantal = spelers die tijdens de cyclus in bereik kwamen; weggaan verlaagt het niet. Ominous: getriggerd door Trial Omen binnen 14 blokken, bestaande mobs verdwijnen, spinnen/zilvervisjes dubbel totaal en +1 tegelijk (rest waarschijnlijk standaard; inferentie in de bron). Loot: 30% Ominous Trial Key, anders per speler een item uit een gewogen tabel. Eerdere secundaire bronnen (g-portal, beebom) zijn hiermee vervangen; hun "cooldown per speler" was onjuist.
- **Feit (mod-pagina's):** Dungeon Crawl (Forge 1.20.1) biedt een trigger-conditie-functie-systeem: gebied betreden, mob gedood, blok gebruikt, daaruit uitgangen sluiten, golven spawnen, boss spawnen, **checkpoint zetten na de boss** (https://www.curseforge.com/minecraft/mc-mods/qwen-dungeon-crawl). Arenas_LD: spawners activeren bij betreden radius; entry/exit-portalen openen als boss gereed/verslagen is (https://modrinth.com/mod/arenas_ld). Boss Area Woof: bosses in volgorde, cooldown daarna (https://modrinth.com/mod/boss-area-woof). Dungeon Now Loading: "Dungeon Director" en "Spawn Node"-blokken, spawnen pas bij betreden van de kamer (om lag te beperken) (https://modrinth.com/mod/dungeon-now-loading/version/ejP7ljqP).
- De bekendste dungeon-mods (Dungeons Arise, YUNG's, Cataclysm) zijn niet in de zoekresultaten teruggekomen; **ik kan niets over hun spawnmechaniek beweren**. Zie ook de modcases-notitie (r04).
- **Eigen afleiding:** het patroon is overal hetzelfde: *vaste node + trigger bij betreden + schaling per aanwezige speler + cooldown/reset*. Dat is ook wat wij willen, en het past op een server-side encounter-systeem in de `temple/`-package.

### 1.6 Co-op en herbespelen
- **Feit (secundair, ander spel):** in Realm of the Mad God schalen gewone vijanden +10% HP per extra speler (RealmEye: https://realmeye.com/wiki/hp-scaling). Dit is bewijs dat HP-per-speler-schaling gangbaar is, geen bewijs over MC Dungeons of Destiny; die zoekopdracht leverde niets op, dus **Minecraft Dungeons en Destiny-dungeons zijn onbehandeld in dit rapport**.
- **Feit uit het project:** +50% HP per extra vechter bij Nightmares en zegelwachters (`fase-4-zegelwachters-concept.md`, besluit 7).
- **Eigen afleiding:** het project heeft al besloten dat herbevechten "dient om anderen te helpen". Dat betekent dat de dungeon voor een **helper** (zegel al gebroken) niet saai moet zijn, maar ook niet opnieuw het hele ritueel. Zie 3.6.

## 2. Pacing-sjabloon voor een zegeltempel (voorstel)

Tijden zijn "clear-tijd voor een voorbereide solospeler" (eigen schatting, niet uit bron). Ze gelden bovenop de tocht naar de tempel.

| # | Fase | Doel | Intensiteit | Tijd (grens 1-2 / 4-5) |
|---|---|---|---|---|
| 1 | **Aanloop** (buiten, terrein dat naar de tempel loopt) | landschap, ruïnes, eerste lore, hoorbare hint van de wachter | laag, oplopend | 1 / 2 min |
| 2 | **Drempel** (de eerste poort/hal) | mechaniek van de ring wordt voelbaar (mist dikker, zand, as, gif) | laag, spanning | 0,5 / 1 min |
| 3 | **Leer-sectie** | één mechaniek, één vijandtype, veilige fout | laag-midden | 2 / 4 min |
| 4 | **Variatie** (2-3 ruimtes) | mechanieken combineren, nieuwe vijand, optionele zijkamer, hinderlaag | midden, golvend | 3 / 8 min |
| 5 | **Miniboss / toets** (halverwege) | "bewijs dat je het geleerd hebt", sluit de weg naar diepte | piek 1 | 2 / 4 min |
| 6 | **Rust / checkpoint (zegelhaard)** | stilte, lore, opnieuw uitrusten, spelers hergroeperen | minimum | 1 / 2 min |
| 7 | **Boss-drempel** (eindgang) | langzame opbouw, geluid van de wachter, vooruitblik op de arena, optionele zijroute naar uitkijk | laag, hoge spanning | 1 / 2 min |
| 8 | **Boss** (bestaande arena, 2-3 fases) | piek 2 | piek | 5 / 8 min (is bestaand ontwerp) |
| 9 | **Poort open / uitzicht** | de grensmuur valt weg; je ziet de volgende ring | catharsis | 1 / 1 min |

Totaal (zonder boss): ~11 min grens 1-2, ~23 min grens 4-5; met boss 16 / 31 min. Dit is een voorstel om te toetsen bij playtest; het getal komt niet uit een bron.

Waarom die volgorde (eigen afleiding op basis van 1.1-1.4):
- Piek 1 (miniboss) hoort niet vlak voor rust 6 te vallen als je de rust wilt laten voelen als verlossing; hij hoort **vóór** de zegelhaard, zodat de haard iets is wat je verdient.
- De boss-drempel is bewust laag in actie en hoog in spanning (RE-principe: veiligheid dan schok; Amnesia-principe: dreiging zonder gevecht).
- Rust 6 en rust 7 zijn niet hetzelfde: 6 is veilig, 7 is **verstild maar bedreigend** (de wachter slaapt, maar je hoort hem). Zo wordt het veilige-kamer-effect niet verspild (1.3).

### 2.1 Vijandtypen per ring (voorstel, niet besloten)
Aansluiting op bestaande ring-thema's (`00-overzicht.md`, `fase-1-wereld.md`); alleen husks/vleermuizen zijn al vastgelegd.

| Grens | Wachterthema | Dungeonvijanden (voorstel) | Rol in de dungeon |
|---|---|---|---|
| 1→2 | mist | gevallen kloosterlingen in de mist (zombie-achtig, traag), skeletten met lantaarn die alleen in licht bestaan | leren: licht = veilig, mist = onzichtbare dreiging |
| 2→3 | zandstorm | husks, zand-geesten die in dunen verdwijnen, vleermuizen in kloofwanden | leren: dekking zoeken, zicht beperkt |
| 3→4 | as/vonken | bronzen standbeelden/skeletten die ontbranden, magma-achtigen | leren: grond die warmte afgeeft, brandschade timen |
| 4→5 | gif → glitch | gif-gedrenkte drowned-achtige, kettingruiters, glitch-echo's (mob die zichzelf herhaalt/flikkert) | leren: platforms en afgronden, ruimte-glitches |

Regel (eigen afleiding): **een vijandtype per leer-kamer**, daarna combineren. Dit is het "ontwikkeling" van kishōtenketsu in toepassing.

## 3. Encounters en spawning

### 3.1 Typen encounter (vocabulaire)
| Type | Wat | Gebruik |
|---|---|---|
| **Gang-hinderlaag** | 2-4 mobs, uit nissen/achter je, pas actief als je voorbij een trigger bent | variatie, horror (je rug) |
| **Arena-kamer** | deuren sluiten, golven, deuren open bij einde | leer-sectie eind; miniboss |
| **Patrouille** | 1 sterke mob in een lus | stealth/vermijden (optioneel) |
| **Statische bewaker** | vaste mob die niet beweegt tot je dichtbij bent (beeld dat ontwaakt) | thematisch voor "zegelwachters"; hoorbaar in boss-drempel |
| **Miniboss/toets** | 1 unieke mob met 1 mechaniek van de ring | sectie 5 |
| **Mechaniek-zonder-mob** | val, strakke stuk, gif/zand/ as, tijdsdruk | afwisseling zodat niet alles vechten is |

Regel (afleiding): niet meer dan **twee** arena-kamers per dungeon, anders voelt het als een reeks arena's, en dat is precies de klacht van de gebruiker (`00-brief.md`).

### 3.2 Gang versus arena
Gangen ontzeggen vroege waarschuwing en geven spanning, maar zijn slecht voor gevechtsplezier in MC (smalle ruimte = knockback-gedoe, rangeraanvallen niet te ontwijken). Arena's geven ruimte maar voelen als gevecht. Aanbeveling (afleiding): gangen voor spanning en lore, **brede kamers met dekking en hoogte** voor gevechten, nooit een kale vierkante doos.

### 3.3 Spawnen: "node + trigger + schaling + reset"
Voorstel om de patronen uit 1.5 in één systeem te gieten (eigen ontwerp):
- Elke encounter is een **node** (positie uit de procedurele layout, dus seed-deterministisch) met een lijst vijanden en een triggerzone.
- Trigger: speler betreedt zone, **server-side** check (bij voorkeur gerate-limited, niet elke tick voor alle nodes).
- Activatie telt de spelers in de zone; aantal en HP schalen daarmee (zie 3.6). Spawnposities vooraf vastgelegd, niet random in de wereld (geen willekeur zonder seed).
- Status per speler óf per groep? Zie open vragen. Trial spawners gebruiken **één cooldown per spawner** (1.5, bron), dus een gedeeld model; "al opgeruimd voor jou" per speler zou een eigen systeem zijn (eigen afleiding, attachment per speler).
- Geen vrije, herhalende spawners (`MobSpawner`-blokken): ze vragen om farmen en maken de dungeon een grind. Eén keer spawnen per run en per node is horror-vriendelijker.
- Mobs buiten een bepaalde afstand van een speler wegzetten/despawnen niet toestaan midden in een encounter (anders raakt de golf kwijt als iedereen even weg is).

### 3.4 Checkpoint en respawn (kern van de vraag)
Probleem: lange dungeon, dood vlak voor de boss = alle items kwijt (vanilla) en 15 minuten terug lopen. Dat is vermoeiend en zal de dungeon-ervaring zuur maken.

Opties (afleiding; sommige komen in mods voor, bv. Dungeon Crawl "checkpoint na boss", 1.5):
1. **Alleen bed/wereld-spawn (vanilla).** Eenvoudig, maar straf. Past slecht bij een lange dungeon; speler loopt weer 5+ min en moet zijn graf zoeken.
2. **Zegelhaard per speler (aanbevolen als startpunt).** Een blok in de tempel (sectie 6) dat, bij aanraken, het respawnpunt van die speler binnen de tempel zet (`setRespawnPosition`, server-side, geen client-code). Respawn: bij de haard, niet in de wereld. Items blijven op het sterfpunt liggen (vanilla) of via bestaande graf-regel van het project; **dat is een open vraag** (zie §6). Complexiteit laag-midden.
3. **Respawn-anker-model.** Vanilla respawn anchor werkt alleen in de Nether; niet bruikbaar in de overworld. Een eigen "zegelanker" is hetzelfde als optie 2.
4. **Automatisch checkpoint na elke sectie.** Mind spelerswerk, maar minder "verdien de rust" en moeilijker te balanceren (kan boss triviaal maken door altijd direct naast de boss te respawnen). Aanbevolen: haard alleen bij sectie 6, plus een tweede, verborgen haard in lange dungeons (4-5).
5. **Vlak bij de boss geen haard in de boss-drempel.** (afleiding) Als de haard in sectie 6 zit, is de loop van haard naar bossarena kort (1-2 min) en niet vervelend. Dat voorkomt dat sterven in de bossfight leidt tot opnieuw 15 min lopen.

Wat sterven *binnen* de bossarena doet staat al in het concept: "Wie sterft staat buiten" (besluit 6). Dit sluit aan: de speler respawnt bij de haard, loopt terug, en kan als meevechter weer joinen als het gevecht nog loopt (let op: `arena sluit bij ontwaken`: dat besluit lijkt terugkomen uit te sluiten; dat is een expliciete ontwerpvraag, niet mijn besluit).

### 3.5 Resetregels in multiplayer
Per node en per mechaniek moet beslist worden wat "opgeruimd" betekent. Opties:
- **A. Per speler:** elke speler heeft zijn eigen staat (attachment), net als de "zegel gebroken"-vlag in het concept. Voordeel: helpers komen telkens in een verse dungeon; nadeel: spelers in dezelfde ruimte zien verschillende dingen (deuren open voor A, dicht voor B), technisch lastig en verwarrend.
- **B. Per groep/instantie (gedeelde staat in de tempel):** alles is globaal; zodra iemand een deur opent, is hij open. Eenvoudig, maar de tweede speler heeft een lege dungeon, en rovers kunnen de dungeon "opgebruiken" voor anderen (trial spawner heeft juist één gedeelde cooldown per spawner, 1.5, dus daar kan wel "opgebruikt" worden; per-speler-staat zou een eigen oplossing zijn).
- **C. Hybride (aanbevolen als startpunt):** *mechanismen* (deuren, bruggen, sleutels) zijn globaal en blijven open (zodat vrienden elkaar kunnen volgen en niemand vastzit), *encounters* (mobs) resetten per sessie: na X minuten zonder spelers in de tempel, of na een boss-gevecht, worden alle nodes gereset. Dit past bij besluit 13/6 (arena na gevecht terug, wachter slaapt weer en is genezen).
- Een **reset-trigger** moet server-side en deterministisch zijn: "geen speler in de tempel gedurende N minuten" of "boss ontwaakt/verslagen". Geen reset zolang er een speler in zit (anders verlies je voortgang midden in de run).

### 3.6 Co-op schaling
- **Aantal spelers = spelers in de zone**, niet online (trial spawner-model, 1.5: telt spelers die tijdens de cyclus in bereik kwamen, weggaan verlaagt niet; bron). Anders kan een server met 10 spelers online een solospeler in een dungeon gooien met 10x HP.
- **Formule (voorstel):** extra spelers ≥ 2 → +X% mobaantal én +Y% HP per extra speler. Het project gebruikt al +50% HP per extra vechter voor bosses; voor gewone dungeonmobs is die waarde te hoog (zware wolf-pack). Stel voor: mobaantal +25-33% per extra speler (afronden), HP +15-25% (RealmEye gebruikt +10% in een ander spel, 1.6). Alle getallen in config (project-eis).
- **Hoge uitrusting:** hoewel de wachter geen loot geeft, lopen spelers in verschillende gear de dungeon in. Een helper met sterke gear (zie ringprogressie) verveelt zich. Opties: (a) accepteren, helpers zijn er om te helpen; (b) schalen met de gemiddelde gear (complex en fragiel, **afraden**); (c) hogere variatie in encounter-selectie zodat het nieuw voelt. Aanbeveling: (a)+(c).
- **Herbespelen (helper):** het ritueel kost 4 sleutelmaterialen. Voor de dungeon is het logisch dat een helper ook de dungeon moet doorlopen; dat is waarvoor "snelkoppelingen" bestaan. Voorstel: de eerste keer een "gesloten" binnenpoort die je opent door de dungeon te doorlopen; daarna een **shortcut** (zoals bij Elden Ring: een deur/lift die je van binnenuit opent, en die voor iedereen beschikbaar is, B/C-model). Dit houdt herbespelen onder ~5 min voor helpers. **Eigen afleiding; niet uit bron.**
- **Spelersgroei:** minimaal 1 optionele zijroute per dungeon die niet nodig is (geheim/uitkijkpunt/lore); mensen die al klaar zijn kunnen die meenemen zonder vechten.

## 4. Loot en beloning

Beperking uit het concept: de wachter geeft **geen** drops en geen uniek item; alleen grens openen + XP (besluit 8). De dungeon zelf mag dus wel iets geven, maar dat is een **afwijking van of aanvulling op** dat besluit en moet gespard worden. Opties:
1. **Geen loot** (puristisch). Beloning = voortgang en lore. Risico: de dungeon voelt als lege omweg (grote tocht, geen reden om zijkamers te zoeken).
2. **Geringe consumabele loot** in zijkamers (voedsel, brandstof, pijlen, voorbereiding op de boss, geen permanente items). Geeft zoekplezier zonder ringprogressie te omzeilen. **Aanbevolen om te bespreken.**
3. **Lore-objecten** (leesbare dagboeken, runenstenen) als beloning voor ontdekkers. Past bij `progression`/fase 5-lore; zet op backlog.
4. **Geheim = uitkijkpunt of shortcut** (geen items). Past het best bij het huidige besluit en bij horror (je beloning is begrip).

Plaatsingsregels (afleiding uit Elden Ring-catacomben 1.4 en RE-safe rooms 1.3):
- Zijkamers staan **na een risico** (een val, een kleine hinderlaag, een put naast de route), niet gratis.
- Een nepbossruimte (decoy) is een goedkope manier om geheugen en verrassing te geven (Leyndell: https://eldenring.wiki.gg/Leyndell_Catacombs).
- Loot nooit op de enige route; spelers die niets zoeken moeten niets missen van de progressie.

## 5. Moeilijkheid en lengte per grens (voorstel)

| | 1→2 Sluierwachter | 2→3 Zonnewachter | 3→4 Asgezworene | 4→5 Ontbonden Wachter |
|---|---|---|---|---|
| Doel | leren: licht, mist, de regels van de tempel | combineren: zicht + terrein | beheersen: hitte/tijd, schade timen | uitputten: lang, hoogte, void |
| Clear-tijd (zonder boss) | ~8-12 min | ~12-16 min | ~16-20 min | ~20-25 min |
| Leer-sectie | 1 mechaniek, 1 vijand | 1 mechaniek, 2 vijanden | 2 mechanieken | geen aparte leersectie; mechanieken van tevoren geleerd |
| Variatie-kamers | 2 | 3 | 3-4 | 4-5 |
| Arena-kamers (niet boss) | 1 | 1-2 | 2 | 2 |
| Miniboss | zwakke miniboss, 1 mechaniek | miniboss + 1 hulpmob | miniboss met fase | echte miniboss (2 fases) |
| Zegelhaarden | 1 | 1 | 1 + 1 verborgen | 2 |
| Valstrikken/zijkamers | 1-2 optioneel | 2-3 | 3-4 | 4-5, ook onvermijdelijke valkuilen |

De tempel van grens 4→5 (put tot de void) is verticaal; lengte hier betekent vooral **diepte/afdalen** en niet gangen. Voor 3→4 (waterval-kloof) en 2→3 (kloofwand) is lengte hoogte of uitgehouwen gangen; voor 1→2 (half verzonken klooster) zijn het kloosterzalen. Zie c21 (terrein) voor haalbaarheid van de lay-outs; dat valt buiten dit rapport.

Het huidige "voorlopig" punt (kort voorhof, geen vallen of mobs) is volgens deze tabel **alleen nog houdbaar als verwijderen van de dungeon-laag in grens 1→2**; voor de rest is het in conflict met de feedback van de gebruiker. Dat is aan de sparring.

## 6. Risico's en haalbaarheid in MC 1.21.1

- **Encounter-nodes (server):** realistisch (BlockEntity of SavedData-gebaseerde node-registratie, `ServerTickEvent` met afstandcheck; Minecraft trial spawners tonen dat het kan). Risico: veel nodes per tempel = tick-last; mitigatie: chunk-gebaseerde lookup, check alleen elke 10-20 ticks.
- **Per-speler respawnpunt:** `ServerPlayer.setRespawnPosition` bestaat in 1.21.1 (**niet getest** in deze run; afleiding uit kennis van de API). Het wist het bedspawn-punt; dat moet het project expliciet beslissen (of terugzetten bij verlaten van de tempel).
- **Procedureel en seed-deterministisch:** node-posities en vijandkeuze via een seeded RNG van de tempelpositie. Geen `new Random()`.
- **Beschermde tempel (besluit 15):** nodes en deuren moeten via eigen server-code werken (blokken die alleen door het systeem veranderen); creative mag alles.
- **Mob-lag:** pre-spawnen is duur; spawnen bij betreden is wat Dungeon Now Loading ook doet (1.5, uit de modbeschrijving).
- **Multiplayer-staat:** staat per speler (attachment) is al in het project gebruikt voor de "zegel gebroken"-vlag; meer per-speler staat vergroot de synchronisatie-omvang en foutgevoeligheid (desync bij disconnects).
- **Gebruiker wil snellere/beter bewegende bossfights** (zie brief). Een langere dungeon vergroot de kans op "slijtage voor het gevecht"; houd het gevecht zelf strak.

## 7. Open vragen voor de sparring

1. **Loot in de dungeon:** puristisch (niets), consumabele zijloot, of lore/uitkijk? Past dit bij besluit 8 ("geen eigen drops")?
2. **Wat gebeurt er met items bij dood** in de tempel? Vanilla (items liggen op sterfpunt, ontzettend vervelend in een lang pad) of een graf/bewaar-regel? Dit raakt `infra`/`conditions`; hier alleen als randvoorwaarde.
3. **Zegelhaard:** zetten we daarmee het respawnpunt (en overschrijven we het bed)? Een haard of twee? Mag je na een dood nog meedoen aan een gevecht dat al loopt (strijdig met "arena sluit")?
4. **Resetmodel:** hybride (aanbevolen) of per speler? Welke tijd zonder spelers = reset?
5. **Schaling:** getallen voor mobaantal/HP per extra speler; telt iedereen in de tempel of alleen in de zone?
6. **Helpers en shortcuts:** accepteren we dat helpers de hele dungeon moeten lopen, of komt er een shortcut zodra iemand hem een keer gedaan heeft (per wereld of per speler)?
7. **Aantal arena-kamers in de dungeon** (max 2 voorgesteld) en of de miniboss een apart ontwerp per grens krijgt (extra werk voor `mobs`/`textures`).
8. **Ringmonsters:** er is geen monsterlijst per ring besloten; de lijst in §2.1 is een voorstel. Moeten dungeonvijanden unieke dungeon-mobs zijn of varianten van wat in de ring zwerft?
9. **Past dit in de bestaande tempelomvang?** (arena Ø 39-63 is al groot; de dungeon is extra bouwwerk voor de procedurele engine; zie c21 en r01/r03/m0-m4 voor de technische kant.)
10. **Wie bepaalt de lengtedoelen** (tabel §5): acceptabel voor de gebruiker die eerder "te langzaam" zei (zie geheugennotitie "Speed over ceremony")? Voor spelers is lengte niet gratis.

## Bronnenlijst (gebruikt)
- Valve/Booth, AI Systems of L4D: https://cdn.fastly.steamstatic.com/apps/valve/2009/ai_systems_of_l4d_mike_booth.pdf
- TechRaptor, 10 years of Left 4 Dead: https://techraptor.net/content/10-years-of-left-4-dead
- PC Gamer, safe rooms: https://www.pcgamer.com/the-art-of-crafting-the-perfect-videogame-safe-room
- Den of Geek, Amnesia: https://www.denofgeek.com/games/amnesia-horror-history-interview/
- Dread Central, RE-deuren: https://www.dreadcentral.com/editorials/481530/pathways-to-ruin-the-masterful-design-of-resident-evils-doors/
- Game Developer, Beyond Stealth: https://gamedeveloper.com/design/beyond-stealth-keeping-horror-gaming-fresh
- Game Developer, Zelda-dungeonanalyse: https://gamedeveloper.com/design/depicting-the-level-design-of-a-legend-of-zelda-dungeon
- ZeldaDungeon, pacing: https://zeldadungeon.net/?p=22331
- Elden Ring wiki (Leyndell, Unsightly, Consecrated Snowfield Catacombs): https://eldenring.wiki.gg/Leyndell_Catacombs ; https://eldenring.wiki.gg/wiki/Unsightly_Catacombs ; https://eldenring.wiki.gg/wiki/Consecrated_Snowfield_Catacombs
- Trial spawner (geverifieerd): https://minecraft.wiki/w/Trial_Spawner ; https://minecraft.wiki/w/Ominous_Trial_Spawner
- Mods: https://www.curseforge.com/minecraft/mc-mods/qwen-dungeon-crawl ; https://modrinth.com/mod/arenas_ld ; https://modrinth.com/mod/boss-area-woof ; https://modrinth.com/mod/dungeon-now-loading/version/ejP7ljqP
- RealmEye HP-scaling (ander spel): https://realmeye.com/wiki/hp-scaling

Niet gedekt (geen bron gevonden): Destiny-dungeons, Minecraft Dungeons-schaling, Elden Ring-looptijden, kishōtenketsu-in-Zelda, interne werking van Dungeons Arise/YUNG's/Cataclysm.
