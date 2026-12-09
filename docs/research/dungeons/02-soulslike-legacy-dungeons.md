# Onderzoek 02 — Soulslike "legacy dungeons" en de tempel als poort (2026-12-09)

Scope: `structures`/`mobs` (onderzoek, geen besluiten). Bronnen: webzoekacties van 2026-12-09. **Feit (bron)** en **afleiding (eigen)** zijn gescheiden gemarkeerd. De zoekresultaten bleken vooral editorials en wiki's; er is geen developer-interview of GDC-talk gevonden die ik hier als citaat durf te gebruiken. Waar een bron dun is, staat dat erbij.

## 1. Samenvatting

1. FromSoftware-dungeons zijn **opgevouwen ruimtes**: een route die zich over zichzelf heen buigt, met shortcuts die terugkoppelen naar een checkpoint. De shortcut bewijst achteraf dat het een ontworpen circuit was.
2. Het eerste checkpoint is een **hub** waar de rest van het level en de shortcuts aan hangen (Undead Burg).
3. **Verticaliteit** wordt aangeleerd door vroege plaatsing van items/vijanden boven je (Stormveil), en door lagen: dak, binnenhof, kelder, crypte.
4. Het doel is **eerst zichtbaar, later bereikbaar** (Anor Londo; het pad ernaartoe is eerst geblokkeerd). Dat geeft richting zonder kompas.
5. Een dungeon heeft een **rustig deel (checkpoint) vlak voor de bossdrempel** en een duidelijk herkenbare drempel (mist/gouden mistpoort). Het levelontwerp "stroomt" naar de bossdeur toe.
6. **Het kasteel als poort**: Stormveil is letterlijk de doorgang naar het volgende gebied; Sen's Fortress is de "deurmat" voor Anor Londo.
7. Optionele zijpaden en geheime routes belonen oplettendheid; nooit verplicht, wel rijk.
8. Vijanden worden gebruikt als **hinderlaag en leerles**, plaatsing doet het werk (hoogte, flankroutes, patrouilles), niet het aantal.
9. Voor Minecraft ontbreekt de dodge-roll; het equivalent van een checkpoint is een **eigen zegelaltaar-blok** dat het spawnpunt zet (server-side, per speler), want bed en respawn anchor werken niet betrouwbaar (zie 4.2).
10. Aanbeveling voor de sparring: tempel = **drie bedrijven** (aanloop met landmark en uitzicht, dungeon met shortcut-lus en checkpoint, drempel met arena), en een **uitgang aan de andere kant** die de nieuwe ring toont zodra de wachter valt.

## 2. Bevindingen met bronnen

### 2.0 Bronstatus (herziening 2026-12-09, na echt openen)
Legenda per bewering hieronder: **[G]** = uit een daadwerkelijk geopende pagina; **[Z]** = alleen uit een zoekresultaat/snippet, niet geverifieerd; **[A]** = eigen afleiding.

| Bron | Status |
|---|---|
| A.V. Club, Stormveil-essay (<https://www.avclub.com/elden-ring-one-year-anniversary-stormveil-castle-1850158135>) | geopend [G] |
| Den of Geek, Anor Londo/Sen's Fortress (<https://www.denofgeek.com/games/dark-souls-anor-londo>) | geopend [G] |
| GamesRadar/Edge, Anor Londo (<https://gamesradar.com/dark-souls-famous-city-beautiful-deadly>) | geopend [G] |
| Spawning Point, FromSoft-designanalyse (<https://spawningpoint.com/article/why-fromsoft-games-keep-landing-design-discipline-analysis>) | geopend [G] (essay van 2 aug 2026) |
| Royal Blue Simple, Leyndell (<https://royalbluesimple.pages.dev/posts/elden-ring-why-leyndell-capital-is-the-game-s-best-legacy-dungeon>) | geopend [G], opinie-blog |
| Game Developer, "Cutting Through the Fog of Dark Souls part two" (<https://www.gamedeveloper.com/design/cutting-through-the-fog-of-dark-souls-part-two->) | geopend [G], speler-blog, geen developer |
| Escapist "Anatomy: Stormveil" (<https://www.escapistmagazine.com/elden-ring-stormveil-castle-game-design-tutorial-anatomy/>) | geopend, maar de pagina is **alleen een videoverwijzing** zonder tekst; inhoud niet te citeren. Mijn eerdere zin "onzichtbaar conditioneren" kwam uit een Wikipedia-snippet [Z] |
| GameSpot Stormveil, Boss Keys-transcript (amara), Fextralife/wiki.gg (Raya Lucaria, Volcano Manor), Gamerant fog walls | **niet te openen** (403/blokkade) of niet gelukt; hun inhoud blijft [Z] |
| GMTK, GDC-talk, developer-interview | **niet gevonden/niet geopend**; er is dus geen primaire developerbron in dit doc |

Gevolg: de uitspraken over Raya Lucaria en Volcano Manor blijven dun en worden hier niet als feit gebruikt; voor die twee zijn alleen [A]-lessen te trekken (zie 2.6). Kijk voor een primaire bron nog naar de Boss Keys-video zelf of een GDC-vault-talk als de gebruiker dat wil.

### 2.6 Nieuw uit geopende bronnen
- **[G] Stormveil, poort eerst dicht:** de kasteelpoorten staan "intimidatingly shut"; een gatekeeper zegt dat open gaan je de dood in jaagt door ballistavuur en wijst een achterroute via de gebroken muren aan, die klimmen/springen vraagt. De route is tegelijk "trap" en "pad". Kernles volgens het essay: "Look up, dummy!" (verticale geheimen). Bijna alles is te doen over het hoofdpad, maar wie aan de randen duwt krijgt beloning (schat, veiligere route, lore). Het kasteel loopt van buitenmuren via torens, keukens, kapellen en bibliotheken naar een binnenhof met troepen als laatste dreiging vóór de heer; onder het kasteel liggen geheimen. Bron: A.V. Club.
- **[G] Stormveil als poort:** de eerste serieuze baas (Margit) is "gatekeeper" vóór het kasteel; het kasteel zelf is de eerste echte dungeon, met de open wereld als "connective tissue". Bron: A.V. Club. De afleiding dat Stormveil de weg naar de volgende regio's afsluit, blijft [A]/algemene spelkennis.
- **[G] Leyndell:** "step out"-moment: bij de overgang over de rampart zie je de hele stad, en vrijwel alles wat je ziet is later te bezoeken. Hoofdroute plus optionele achterstraten; non-lineair maar met een "golden path". Het gebouw verandert na een gebeurtenis in de "Ashen Capital" (staat van het gebied verandert na een mijlpaal). Bron: Royal Blue Simple. Spawning Point noemt dat Leyndell verticaliteit tot druk maakt.
- **[G] Anor Londo, poort in de ruimte:** je komt er na een baas op het dak van Sen's Fortress (Iron Golem) door een cutscene waarin je door gevleugelde demonen langs een klif omhoog naar de stad wordt gedragen; dat breekt met de gewone naadloze overgangen. Anor Londo is een contrast: licht en pracht na het grauwe, vervallen Sen's Fortress. Vanaf de eerste blik is het doel duidelijk (grote kathedraal in het midden). Bron: GamesRadar; Den of Geek (Sen's Fortress is de "doormat" vol vallen, en het is ook de plek waar de beloning de overgang is).
- **[G] Sen's Fortress shortcut:** een grote shortcut laat je vanaf bij de bosskamer terugvallen naar het begin van het level. Een speler merkt op dat shortcuts elders in de wereld te weinig zijn en dat heen en weer rennen naar bonfires frustreert. Bron: Game Developer (speler-blog).
- **[G] Contract-ontwerp:** FromSoft werkt omdat falen leesbaar is; Undead Burg leert hoeken, hinderlagen en vijandherstel; zuilen in de Ornstein-en-Smough-arena zijn "informatie-instrumenten"; shortcuts bevestigen dat de route een ontworpen circuit was; Elden Ring-gebieden gebruiken "authored sequence design" binnen het open veld. Bron: Spawning Point.
- **[G] Tree Sentinel:** een sterke vijand die je ziet, met ruimte om weg te gaan, leert "vertrekken is ook een geldige keuze". Bron: Spawning Point.

### 2.7 Raya Lucaria, Volcano Manor (dun, [Z]/[A])
Alleen uit zoekresultaten [Z]: Raya Lucaria heeft een gesloten poort (sleutel), mini-baas, eindbaas Rennala; Volcano Manor heeft meerdere ingangen en veel voortgang buiten het gebouw. Voor ons zijn dit **[A]-lessen**: (a) een poort met een voorwaarde (sleutel) is leesbaar als drempel, en (b) meerdere ingangen/routes naar dezelfde dungeon maken van een tempel geen smalle gang. Dit moet bij de sparring niet als FromSoft-feit worden gepresenteerd.

### 2.1 Stormveil Castle (Elden Ring)
- **Feit:** Een analyse noemt Stormveil de oude FromSoft-methode op groter formaat, met flankroutes, vergrendelde deuren, daken en patrouilles; shortcuts bevestigen dat de route een ontworpen circuit is en niet een reeks kamers. Bron: <https://spawningpoint.com/article/why-fromsoft-games-keep-landing-design-discipline-analysis>
- **Feit:** Het begin van Stormveil leert verticaliteit door items en vijanden (bv. vogels) boven de speler te plaatsen; A.V. Club noemt het een speeltuin voor klimmen/springen. Bronnen: <https://wikipedia.com/wiki/Stormveil_Castle>, <https://www.avclub.com/elden-ring-one-year-anniversary-stormveil-castle-1850158135>
- **Feit:** JM8 (The Escapist) noemt het de "echte tutorial": level en vijanden conditioneren de speler onzichtbaar. Bron: <https://www.escapistmagazine.com/elden-ring-stormveil-castle-game-design-tutorial-anatomy/>
- **Feit:** De crypte onder het kasteel vereist een oplettend oog en enkele lastige sprongen, met meerdere routes naar beneden. Bron: <https://gamespot.com/articles/how-stormveil-castle-embodies-the-brilliance-of-elden-ring/1100-6510147/>
- **Dun:** een gedetailleerde analyse van het shortcut-netwerk of een developer-interview is niet gevonden.
- **Afleiding (kasteel als poort):** In het spel ligt Stormveil op de weg van Limgrave naar Liurnia en Altus; het gebied erachter is voor het eerst bereikbaar nadat de kasteelheer (Godrick) is verslagen. Dit is algemene spelkennis, hier niet met een specifieke bron gestaafd.

### 2.2 Raya Lucaria, Leyndell, Volcano Manor
- **Feit:** Raya Lucaria heeft een gesloten poort (sleutel nodig), een mini-boss en eindbaas Rennala. Bron: <https://eldenring.wiki.gg/Academy_of_Raya_Lucaria>, <https://www.thegamer.com/elden-ring-raya-lucaria-academy-legacy-dungeon-guide/>
- **Feit:** Volcano Manor heeft meerdere toegangswegen (brug, uitnodiging, een route onder de academie) en veel voortgang vindt buiten het gebouw zelf plaats. Bron: <https://gamerguides.com/elden-ring/database/locations/legacy-dungeons/volcano-manor>
- **Feit (opinie):** Leyndell wordt door een criticus gezien als beste legacy dungeon, een "greatest hits" van de omgevingsvormgeving. Bron: <https://royalbluesimple.pages.dev/posts/elden-ring-why-leyndell-capital-is-the-game-s-best-legacy-dungeon>
- **Dun:** geen diepgaande analyse van ingang/bossdrempel gevonden; onderstaande lessen voor deze drie zijn deels afgeleid.

### 2.3 Dark Souls: Undead Burg, Sen's Fortress, Anor Londo
- **Feit:** De wereld vertakt en lust zichzelf terug via shortcuts en liften; het is een metroidvania-achtig netwerk zonder fast travel in het begin. Bronnen: Boss Keys, "The World Design of Dark Souls" (transcript: <https://amara.org/subtitles/4zZSGmv4Qxsz/en/1/download/The%20World%20Design%20of%20Dark%20Souls%20%20Boss%20Keys.en.txt>); <https://www.thegamer.com/dark-souls-1-fromsoftwares-magnum-opus-of-interconnected-level-design/>
- **Feit:** Het eerste vuur in Undead Burg is de hub waaruit de rest van het gebied en de shortcuts voortkomen. Bron: <https://www.thegamer.com/dark-souls-1-fromsoftwares-magnum-opus-of-interconnected-level-design/> (zelfde artikel/zoekresultaat).
- **Feit:** Anor Londo is vanaf vroeg zichtbaar, dus het doel is vanaf de eerste blik duidelijk; het voor de hand liggende pad is geblokkeerd om te laten voelen dat je er nog niet hoort. Sen's Fortress wordt de "doormat" genoemd. Bronnen: <https://gamesradar.com/dark-souls-famous-city-beautiful-deadly>, <https://en.wikipedia.org/wiki/Anor_Londo>, <https://www.denofgeek.com/games/dark-souls-anor-londo>
- **Feit:** Het Spawning Point-artikel beschrijft hoe vijandplaatsing, vergrendelde deuren, "muttering windows" en routecompressie de enscenering doen. Bron: zie 2.1.

### 2.4 Mistpoorten en checkpoints
- **Feit:** Mistmuren scheiden kamers; in Elden Ring hebben bossdeuren een eigen gouden mist, anders dan de witte mist van kamerscheiding. Bron: <https://gamerant.com/fromsoftware-games-fog-walls-dark-souls-elden-ring-bloodborne/>
- **Feit:** Demon's Souls-kritiek: de levels stromen rond de hoofdpoort waar de baas zit. Bron: zoekresultaat Giant Bomb (<https://giantbomb.com/dark-souls/3030-32697/forums/dark-souls-design-works-translation-creating-the-world-part-22-567717/>), dun.
- **Niet gevonden:** een bron die een regel "toon de baas eerst op afstand" expliciet stelt. De Anor Londo-vista is wel gedocumenteerd (2.3). Behandel "eerst zien, later bereiken" als **afgeleid ontwerppatroon**, niet als bevestigde regel van de studio.

### 2.5 Minecraft-modpraktijk (kort)
- **Feit:** Een dungeonmod gebruikt een entreebarriere die de speler naar adventure mode zet; terug door de barriere, de baas doden of sterven herstelt survival. Bron: <https://www.curseforge.com/minecraft/mc-mods/austinsupercars-dungeons-and-bosses>
- **Feit:** Aether heeft drie dungeonbazen als ruggengraat van de voortgang, met herkansing en multiplayer. Bron: <https://www.curseforge.com/minecraft/mc-mods/custom-boss-rematch> (rematch-mod; Aether-claim komt uit het zoekresultaat CurseForge-blog <https://blog.curseforge.com/best-minecraft-boss-mods/>).
- Geen bron over Cataclysm of respawn anchors in dungeons; hieronder eigen afleiding uit vanilla-kennis.

## 3. Ontwerpprincipes, vertaald (afleiding)

| FromSoft-principe | Betekenis voor een tempel in deze mod |
|---|---|
| Opgevouwen ruimte + shortcut | Dungeon met lagen die in een lus terugkomen bij het checkpoint; één deur die pas van binnenuit opent |
| Hub-checkpoint | Zegelaltaar bij de ingang (eerste) en één vlak voor de bossdeur (tweede) |
| Eerst zien, later bereiken | Landmark van ver zichtbaar; de tempel toont de muur/de volgende ring door een venster of van een balkon, maar het pad is dicht |
| Kasteel als poort | De tempel ligt dwars op de grensmuur; de enige route erdoor is de dungeon |
| Drempel | Herkenbare mistboog/zegelpoort voor de arena; de arena sluit pas bij het ritueel (bestaand besluit 4/6) |
| Vijandplaatsing | Weinig maar goed geplaatste vijanden: hinderlaag op een trap, patrouille op een brug, een "wachter" die je in het voorbijgaan ziet |
| Optionele zijpaden | Zijkamer met sleutelmateriaal-hint, lore, of verkorting; nooit nodig voor de kernroute |
| Omgevingsverhaal | Vaste details per ring: skeletten bij de poort, gebroken zegelmotief, sporen van eerdere pogingen |

## 4. Toepassing op dit project

### 4.1 Drie bedrijven per tempel
1. **Aanloop (buiten, 50-150 blokken):** landmark (toren, vuurkorf, wolk, kloofrand) is van ver zichtbaar; terrein stijgt of daalt richting poort; ruïnes en puin wijzen de weg. Plekken met uitzicht (balkon/klif) tonen de grensmuur en de tempel als doel.
2. **Dungeon (binnen, loopt in lagen):** 3-5 secties, een shortcut-lus, optionele zijpaden, een hinderlaag, een kleine mini-uitdaging (parkour, brug, valstrik die geen dood is). Eindigt in een rustruimte met altaar vlak voor de arena.
3. **Drempel + arena:** bestaand ontwerp (ritueel met 4 sokkels, arena sluit). De drempel krijgt een herkenbare mistboog in het thema van de grens.
4. **Afloop (bestaat nog niet):** na de overwinning opent de tempel aan de **andere kant** een uitgang; zicht op en doorgang naar de volgende ring. Vanuit de arena een trap/gang/val naar buiten, aan de ringzijde voorbij de muur.

### 4.2 Checkpoint-equivalent (Minecraft)
- **Afleiding uit vanilla-regels (te verifiëren in de code, niet in een bron nagekeken):** een bed zet spawn maar werkt niet in alle dimensies; respawn anchor werkt alleen in de Nether (elders ontploft hij). Spelers kunnen ook gewoon een bed buiten de tempel plaatsen.
- **Optie A (aanbevolen):** eigen **zegelaltaar-blok**. Interactie zet per speler het spawnpunt (server-side attachment, `ServerPlayer.setRespawnPosition`-achtig) op het altaar; rustgeluid, kleine heling, genezing van tijdelijke vermoeidheid. Multiplayer-veilig, geen exploit-oppervlak, past bij sites of grace.
- **Optie B:** alleen vanilla bed binnen een dungeon-bedkamer toestaan. Eenvoudig, maar bedden worden beschermd en spelers kunnen er niet in slapen mid-dungeon; onduidelijk voor spelers.
- **Optie C:** geen checkpoint; sterven = terug naar het wereldspawnpunt. Dit past niet bij een lange tocht en wordt frustrerend.
- Extra: na sterven in de dungeon weer spawnen op het laatst gebruikte altaar; een pad terug (shortcut) maakt de tweede poging korter (soulslike-gevoel).

### 4.3 Per grens: concrete ideeen (afleiding, geen besluit)

**1→2, Sluierklooster (mist, lantaarn)**
- Aanloop: een lantaarnlicht in de mist dat van ver zichtbaar is; de droge geul leidt er naartoe.
- Dungeon: klooster in lagen (kruisgang, kapittelzaal, crypte) met een lus: de crypte opent een deur terug naar de kruisgang. Mist en lantaarnlicht bepalen zicht; hinderlaag door een beeld dat ontwaakt.
- Poort: de achterzijde van het klooster staat open naar de witte mist; na de baas trekt de mist op zodat het droge land zichtbaar wordt.

**2→3, Zonne-amfitheater in een kloofwand**
- Aanloop: kolossen langs de kloof; een uitkijkpunt toont de vulkanen en de stormmuur.
- Dungeon: gangen uitgehouwen in de kloofwand, bovenin galerijen, een lus via een trap naar de kloofbodem. Zandstormvlagen als omgevingsgevaar.
- Poort: na de overwinning zakt/valt een deel van de kloofwand zodat het pad naar ring 3 (asrood licht) openligt.

**3→4, Tempel van de Gebroken Bron (hoefijzerkloof)**
- Aanloop: rook en stoom; een leeg bronkanaal loopt van de tempel af (het gestolen water).
- Dungeon: bronzen hallen met kanalen en lavasplitsingen; lus langs de kloofrand. Uitzicht op `verdant_falls` is zichtbaar maar de afdaling is geblokkeerd tot de baas valt (eerst zien, later bereiken).
- Poort: het water stort weer door; trap/brug naar de waterval en ring 4.

**4→5, De Geketende Put**
- Aanloop: kettingen en breuken in de grond; kleurverschuivingen (glitch) nemen toe.
- Dungeon: de put zelf is de dungeon: stijgen en dalen over platforms en kettingen, shortcut-lift/ketting terug naar boven. Voorlopig besluit "vallen = uitworp naar het voorhof" werkt hier als checkpoint-vangnet.
- Poort: na de baas breken de kettingen en opent de put een route naar de glitchzone.

### 4.3b Aanvullingen uit geopende bronnen (afleiding [A] op basis van 2.6)
- **Gesloten voorpoort + achterroute (Stormveil):** de hoofdpoort van elke tempel staat dicht en toont gevaar (ballista/golem/beeld); een NPC-loze hint (kapotte muur, trap) wijst de klim-route. Minecraft-vertaling: klim-/springroute over puin, geen dodge nodig, "look up" via items/gloed boven je.
- **Doorgangs-cutscene-equivalent (Anor Londo):** na de baas draagt een mechanisme je naar de nieuwe ring: bv. 1→2 mistlift, 2→3 kloofwand-lift, 3→4 waterstroom/brug, 4→5 ketting-lift naar boven door glitch. Server-side via een korte teleport of lift-platform; geen client-cutscene nodig.
- **Contrast na de poort:** de nieuwe ring moet visueel meteen anders zijn (Anor Londo na Sen's Fortress); dit is wat de uitgang betekenis geeft.
- **"Step out"-moment (Leyndell):** de uitgang opent op een uitkijkplek met zicht over de nieuwe ring, en wat je ziet is bereikbaar.
- **Shortcut van boss naar begin (Sen's Fortress):** na het ritueel/de baas valt of daalt een lift naar het eerste altaar; terugkeer na een dood is dan kort.
- **Hubaltaar bij de ingang:** altaar bij de ingang is de hub; shortcuts komen daar terug.
- **Leesbaar falen (Spawning Point):** vijanden, vallen en arena-onderdelen moeten leren wat ze straks eisen; zuilen/hoogte zijn informatiemiddel.
- **Status na mijlpaal (Leyndell Ashen Capital):** de tempelzone kan na het breken van het zegel veranderen (mist weg, nieuwe uitgang open), per speler of globaal; keuze voor de sparring.

### 4.4 Wat verandert er in het besluit "geen vallen of mobs"
Het voorlopige punt "kort voorhof, geen vallen of mobs" botst met een dungeon. Voorstel: bewaar **geen dood door vallen** (uitworp-regel), maar sta vijanden en uitdagingen toe; de tocht is dan de uitdaging in plaats van het ontbreken ervan. Dit is aan de gebruiker.

## 5. Risico's en haalbaarheid in MC 1.21.1
- **Multiplayer:** spelers kunnen de dungeon omzeilen door te graven of te bouwen. Besluit 15 (hele tempel beschermd) dekt dit voor de tempel zelf, maar de **aanloop** buiten de tempel niet. Mitigatie: aanloop ook beschermen, of de tempelzone royaal definieren (inclusief poort).
- **Hoogte-/breedtecijfers:** een dungeon van 3-5 secties plus arena kost veel Java-bouwcode (`temple/`-package); gebruik herbruikbare secties (kamer, gang, trap, brug) met per grens eigen materialen en voor een seed-deterministische indeling.
- **Dungeon-in-de-tempel en ringgrens:** de uitgang aan de andere kant staat in het gebied van de volgende ring; worldgen/blend aan beide zijden moet kloppen met `ringAt`. Risico bij de grens: wereldgen kan tempel en muur laten botsen.
- **Dodge-roll ontbreekt:** vijanden en vallen moeten telegraphed zijn en met bestaande MC-bewegingen (loopen, springen, schild) te ontwijken; vermijd hordes en snelle projectielen.
- **Checkpoint en afwijkingen:** een spawnpunt bij een altaar zet per speler staat; dat is `Attachment`-werk (infra), niet in het onderzoek zelf uitgewerkt.
- **Rust en balans:** te veel vijanden of een te lange dungeon drukt tegen "speed over ceremony"; houd de dungeon kort (5-10 minuten eerste keer, 1-2 minuten via shortcut).
- **Vloeistof- en blokverplaatsing in dungeons:** lava/water dicht bij loopzones; wees voorzichtig met server-side tick-kosten.

## 6. Open vragen voor de sparring
1. Mag de dungeon vijanden bevatten (soulslike), of blijft het bij vallen en puzzels? En hoeveel?
2. Checkpoint: eigen zegelaltaar (aanbevolen), bed-gebaseerd, of geen?
3. Is de tempel een **doorloop** (uitgang aan de andere kant, in de volgende ring) of blijft het "grens opent, jij loopt zelf door de muur"?
4. Hoeveel van de aanloop (landmark, uitzichtpunt, route) valt onder de beschermde tempelzone?
5. Mag de tempel zicht geven op de volgende ring voordat de baas valt (eerst zien, later bereiken), of juist niet voor de spanning?
6. Zijpaden: welke beloning past (lore, sleutelmateriaal-hint, kosmetisch), gezien besluit 8 (geen eigen drops)?
7. Zijn shortcuts permanent per speler (attachment) of per tempel (SavedData)?
