# Case studies: dungeons en bossarena's in Minecraft-mods en -spellen (2026-12-09)

**Betrouwbaarheid, eerst lezen.** Dit document is dunner onderbouwd dan de brief vraagt. De WebSearch-resultaten gaven vooral mod-beschrijvingen en korte reviews, bijna geen kritiek-threads. De fetch-subagents voor de Twilight Forest-wiki, het Mojang-artikel "Chamber secrets" en de Cataclysm-wiki leverden geen leesbaar rapport op. Wat hieronder staat is dus in twee labels gesplitst:
- **[bron]** = staat in een zoekresultaat of paginasnippet (URL genoemd).
- **[eigen kennis]** = uit mijn trainingskennis van deze mods/spellen, niet in deze sessie geverifieerd. Behandel als hypothese en controleer voor een ontwerpbesluit.
Verzonnen citaten zijn er niet; kritiekpunten van spelers zijn grotendeels [eigen kennis] en dus indicatief.

**Update 2026-12-09 (verificatie):** Twilight Forest, Cataclysm en Mowzie's Mobs zijn nagelezen in hun **broncode** op GitHub,
Trial Chambers op de Minecraft Wiki (wikitext) en het Mojang-artikel "Chamber of Secrets" is alsnog gelezen. Geverifieerde punten
staan nu als [bron: URL]; correcties zijn gemarkeerd met **Gecorrigeerd**. Details en nieuwe inzichten: sectie
"Verificatie 2026-12-09" onderaan en de uittreksels `_raw/11-*.md`.

## Samenvatting
1. **Twilight Forest is het directe voorbeeld** van boss-gebonden progressie: een lineaire keten van bosses, elk gebied "op slot" tot de vorige boss dood is [bron: GTNH-notities, minecraft-guides]. Het slot heeft twee lagen: per biome een straf (darkness, hunger, vuur, frost, zure regen) en per structuur een bescherming per speler (niet breken, niet plaatsen, geen interactie, geen schade aan monsters), beide gekoppeld aan vanilla advancements en aan/uit via gamerule `tfEnforcedProgression` [bron: https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/events/ProgressionEvents.java].
2. **Dungeon en boss zijn bij de goede voorbeelden één ervaring**: een tocht die de boss aankondigt, middelen of sleutels onderweg, dan een arena die al in de tocht is gezien (Labyrinth, Ruined Citadel).
3. **Cataclysm** staat bekend om boss-mechanieken en arena-interactie (o.a. vloer die breekt in fase 2 bij de Ender Guardian) [bron: wiki-snippet], minder om de dungeons zelf: de community maakt add-ons die de structuren uitbreiden (Integrated Cataclysm) [bron: CurseForge-listing; mijn afleiding: de basis werd als schraal gezien].
4. **Schaal-kritiek is het terugkerende patroon** bij grote dungeon-mods: veel lege gang, herhaalde prefab-kamers, loot-inflatie [eigen kennis]. Runtime-gegenereerde indeling (Dungeon Crawl) wordt als remedie tegen herhaling genoemd [bron: zoekresultaat].
5. **Graven om de dungeon heen** is in vrijwel alle mods het zwakste punt; oplossingen zijn onbreekbare blokken (Cataclysm: `dungeon_block` met hardheid −1 [bron: https://github.com/lender544/new1.20.1/blob/master/src/main/java/com/github/L_Ender/cataclysm/init/ModBlocks.java]), mining fatigue [eigen kennis], of een bescherming per structuur (Twilight Forest, per speler tot de advancement er is [bron: zie 1]). Dit project heeft al gekozen voor volledige bescherming (besluit 15), wat sterker is dan Cataclysm en vergelijkbaar met Twilight Forest.
6. **Vanilla Trial Chambers** zijn het beste vanilla-voorbeeld van een dungeon met schaling per speler en sleutel-loot [bron: https://minecraft.wiki/w/Trial_Spawner, https://minecraft.wiki/w/Vault, https://www.minecraft.net/en-us/article/chamber-secrets].
7. **Les voor de vier tempels:** maak de tocht naar de poort zelf het spel (gevarieerde ruimtes, één herkenbare "poort"-ervaring per grens, optionele zijpaden), en laat de dungeon de sokkels/sleutels, de lore en de arena voorbereiden.

## Bevindingen per bron

### The Twilight Forest
- [bron: https://crazedd0ge.github.io/gtnhnotes/twilight-forest, https://www.minecraft-guides.com/mod/the-twilight-forest/] Lineaire boss-volgorde (Naga, Lich, Minoshroom, Hydra, Knight Phantom, Ur-Ghast, Yeti, Snow Queen, Giant Miner in oudere builds); gebieden zijn afgesloten tot de voorgaande boss dood is. Highlands en Final Castle straffen met zure regen (echte schade). Final Castle vereist een speciaal item (Lamp of Cinders) om doornige barrières te verbranden. De bronnen spreken elkaar op details tegen (welke boss welk gebied opent); versie-afhankelijk.
- [bron: https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/init/custom/Restrictions.java, .../events/ProgressionEvents.java] De progressie is een zachte eis: je kunt er fysiek komen, maar de wereld straft je (darkness, hunger, vuur, frost of zure regen per biome; in de structuur kun je niet breken, plaatsen of monsters raken tot je de advancement hebt). Waarschuwingen zijn een toast met icoon, een zichtbare "protection box" rond het stuk en een hint-mob die een hintboek droppt. Dit is vrijwel dezelfde ontwerpvraag als hier, met als verschil dat dit project een harde muur per speler heeft.
- **Gecorrigeerd/aangevuld:** de schakelaar is een **gamerule** (`tfEnforcedProgression`, standaard aan), geen config-optie; in de config staat alleen `portalUnlockedByAdvancement` voor het portaal. "Boss verslagen" = een advancement die ook via items (trophy, scepters) of **deelname aan het gevecht** (`was_in_fight`) gehaald wordt [bron: https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/generated/resources/data/twilightforest/advancement/progress_lich.json]. Lamp of Cinders verbrandt de doornen tot `burnt_thorns` [bron: .../item/LampOfCindersItem.java].
- [eigen kennis] Wat spelers roemen: elke boss heeft een eigen dungeon-type (Labyrinth = doolhof met Minoshroom, Lich Tower = verticale toren met Lich-fases, Naga Courtyard = open hof met Naga die door de arena glijdt, Hydra Lair = gat/hol, Dark Tower = verticale, vijandige toren met mechanische kamers). Variatie in vorm per baas, niet één sjabloon.
- [eigen kennis] Kritiek: sommige dungeons zijn leeg of verwarrend (Labyrinth-doolhof), Final Castle is groot en saai, mod-balans verschilt per versie; boss-arena's zijn soms te omzeilen met ranged of graven als de bescherming uit staat.

### L_Ender's Cataclysm
- [bron: https://moddex.gg/mod/lendercataclysm, CurseForge-pagina, minecraft-guides.com/wiki/cataclysm] Positieve reviews noemen de bosses als kern. Structuren: Cursed Pyramid, Frosted Prison, Acropolis, Ruined Citadel e.a. over Overworld, Nether en End. Ender Guardian in de Ruined Citadel: sterker dan de Ender Golem, immuun voor projectielen en breekt de arenavloer in fase 2.
- [bron: https://www.minecraft-guides.com/wiki/cataclysm/ (W), CurseForge-pagina (CF), via fetch, ruwe notitie in `_raw/04-cataclysm-fetch.md`] Per structuur, geverifieerd:
  - **Ancient Factory (Harbinger):** ondergronds, dak van onbreekbare Dungeon Blocks (dus alleen van de zijkant te betreden); ~12 Watchers + Prowler patrouilleren, EMP-blokken in de vloer; boss slaapt en wordt met een Nether Star gewekt; EMP stunt hem; onder 50% HP immuun voor pijlen; Boss Respawner + Eye geeft herbevechten.
  - **Burning Arena (Ignis):** altaar bovenin, twee Ignited Revenants op de vloer eronder droppen elk Burning Ashes (geen respawn), dus de tocht levert de wek-items; 3 fases; schild blokkeert frontale treffers tot 3 teruggekaatste Abyss Fireballs.
  - **Soul Forge (Netherite Monstrosity):** slaapt in een lava-nis, wordt wakker binnen ~16 blokken; in berserk (~33-40% HP) breekt hij omringende blokken; herstelt door lava te zuigen.
  - **Ruined Citadel (Ender Guardian):** Altar of Void; pijlen kaatsen tot de helm breekt bij 50%; fase 2 breekt de vloer.
  - **Sunken City (Leviathan):** drielaagse stad op de oceaanbodem, Abyssal Sacrifice op altaar in een ondergelopen arena; boss kan niet buiten water geraakt worden; schade per treffer begrensd op 20.
  - **Acropolis (Scylla):** zwevende tempel op Y~200; wachters gooien spelers van de rand.
  - **Frosted Prison (Maledictus):** miniboss Aptrgangr droppt een herbruikbare Strange Key, die de Door of Seal onderaan opent; daar summont een Cursed Tombstone de boss. Dit is het dichtst bij "dungeon levert de sleutel voor de poort".
  - **Cursed Pyramid (Ancient Remnant):** vallende vloeren, vuurvallen, gifpijlen, meerdere moblagen; wek-item (Necklace of the Desert) haal je uit Suspicious Sand; charge, dan stun-venster.
  - **Bescherming:** alleen expliciet gedocumenteerd: Dungeon Blocks zijn onbreekbaar (Ancient Factory). Geen config gevonden. Dit is dus een lokale oplossing (dak), geen structuurbrede bescherming. **Geverifieerd in de broncode:** `dungeon_block` en `door_of_seal` hebben `strength(-1, 3600000)`; de Door of Seal opent alleen met de `strange_key`; `BreakEvent`/`EntityPlaceEvent` worden alleen geannuleerd als de speler het stun-effect heeft, er is dus geen structuurbrede bescherming [bron: https://github.com/lender544/new1.20.1/blob/master/src/main/java/com/github/L_Ender/cataclysm/event/ServerEventHandler.java].
- Afleiding: sterke punten zijn (a) een mini-boss of mobs onderweg die het wek-item/de sleutel opleveren, (b) een telegraphed stun-venster per boss, (c) een arena-element dat vloer/blokken breekt. Zwakte: bescherming alleen via een onbreekbaar dak; de overige structuren zijn dus in principe uit te graven.
- [eigen kennis, niet geverifieerd] Algemeen: arena-mechanieken zijn per boss uniek, geen generiek "kamer met baas".
- [eigen kennis] Kritiek: bosses zijn zwaar voor het tempo van de modpack, dungeons zijn soms ruim en leeg, veel structure-lag/generatie-issues (zie ook de "Cataclysm Fixer"-mod voor een generatiefout in de Ruined Citadel [bron: CurseForge-listing]).

### The Aether, Blue Skies, Bosses of Mass Destruction, Mowzie's Mobs, Ice and Fire
- [bron: https://www.minecraft-guides.com/mod/mowzies-mobs/wiki/frostmaw/ via zoekresultaat] Mowzie's Mobs: bosses genereren als wereld-structuren (Frostmaw slaapt tot je dichtbij komt, boss bar verschijnt; Ferrous Wroughtnaut in ondergrondse kamers). [bron: CurseForge Respawner-mod] er bestaat een aparte mod om boss-structuren te resetten, wat wijst op een gat in multiplayer-reset bij de basis-mod.
- [eigen kennis] The Aether: Bronze/Silver/Gold dungeons zijn voorbeelden van een tiered-dungeon: elke dungeon kleiner en moeilijker, met sleutel + beloning. Bosses (Slider, Valkyrie Queen, Sun Spirit) hebben een eigen arena die dichtgaat bij ontwaken en een deur die opengaat bij winst. Dit is vrijwel hetzelfde patroon als "arena sluit bij ontwaken" hier.
- [eigen kennis] Bosses of Mass Destruction: de arena's zijn compact en de gevechten zijn animatie-sterk (Lich, Void Blossom, Gauntlet, Obsidilith); geen echte dungeon eromheen. Spelers roemen de bewegingsmoves en telegraphing, niet de structuur.
- [eigen kennis] Ice and Fire: draken/cyclopen leven in de wereld; weinig echte dungeons; bijv. de Fire/Ice Dragon grotten zijn "lair-in-het-landschap". Relevant voor het "opgaan in het landschap"-besluit 18.

### YUNG's Better Dungeons / Strongholds / Desert Temples, When Dungeons Arise, Dungeons and Taverns, Integrated Dungeons
- [bron: https://curseforge.com/minecraft/mc-mods/yungs-better-dungeons, https://www.curseforge.com/projects/631016, https://www.curseforge.com/minecraft/mc-mods/yungs-better-strongholds] YUNG: herontwerp van vanilla-structuren met puzzels, vallen, parkour, betere loot; Better Dungeons voegt Catacombs, Fortresses of the Undead en Spider Caves toe. Geen uitgesproken ontwerpfilosofie gevonden.
- [bron: https://sportskeeda.com/minecraft/5-best-minecraft-mods-dungeons-2022; https://modrinth.com/collection/kYuiz5qP] When Dungeons Arise: schaal is het verkoopargument (grote, vijandige roguelike-dungeons).
- [bron: zoekresultaat] Dungeon Crawl genereert indeling en kamers op runtime (groot, tot ~13 chunks); dat adresseert herhaling.
- [eigen kennis] Kritiek op de grote varianten: te veel leegte, lange wandelingen, lag bij generatie, loot die de balans in modpacks breekt, kamers die je herkent. YUNG's is juist geroemd om compact en herkenbaar vanilla-achtig, met traps en secrets.

### Minecraft Dungeons (spel)
- [bron] Alleen fanprojecten in de zoekresultaten. [eigen kennis] Structuur: korte levels, duidelijke tocht, set pieces, boss aan het einde; geen graven. Relevant als pacing-voorbeeld (korte, ritmische afwisseling), niet voor open-world.

### Vanilla Trial Chambers en Ancient Cities
- [bron: https://www.minecraft.net/en-us/article/chamber-secrets, gelezen 2026-12-09] Ontwerpproces: mob-metrics gemeten, moeilijkheid = "stress plus time", kolommen/oneffen terrein en U-bochten geven mobs kansen, encounters voor elke groepsgrootte, Atrium als ademruimte, per bouwer een geheim. Zie Verificatie 2026-12-09.
- [bron: https://minecraft.wiki/w/Trial_Chambers, https://minecraft.wiki/w/Trial_Spawner, https://minecraft.wiki/w/Vault] Trial Chambers: jigsaw-structuur, twee corridors in L-vorm naar chambers; trial spawners schalen per speler in bereik (standaard +1 tegelijk en +2 totaal per extra speler, chamber-spawners +2/+2), werpen loot uit per gedetecteerde speler en gaan 30 minuten in cooldown. Bouwmateriaal is gewoon koper en tuff bricks, dus de structuur is uit te graven [eigen afleiding uit de materialen].
- **Gecorrigeerd:** vaults hebben **geen cooldown**: elke speler kan een vault **één keer** openen (`rewarded_players`-lijst met UUID's). De cooldown van 30 minuten hoort bij de trial spawner.
- [eigen kennis] Ancient City: Warden-tempo (stilte/trilling), sculk-sensoren als "stealth-dungeon"; de stad is vooral sfeer, geen boss-arena.

## Terugkerende patronen (afleiding uit bovenstaande)
| Thema | Wat goed werkt | Valkuil |
|---|---|---|
| Tocht naar de boss | Verschillende ruimtetypes, een duidelijke spanningsboog, een "kijkvenster" op de arena vóór de strijd | Lange lege gangen, kopieer-kamers |
| Poort/gate | Fysiek, zichtbaar, met eigen ritueel; boss "ontwaakt" | Poort die met een pickaxe te omzeilen is |
| Graven | Onbreekbaar of structuur-brede bescherming, plus ontwerp dat niets te graven overlaat | Alleen mining fatigue (spelers werken eromheen) |
| Multiplayer | Schalen per speler, credit voor iedereen in de arena, reset zonder handmatige actie | Eénmalige bossen die niet resetten; credit alleen voor de killer |
| Loot | Eén duidelijke beloning, geen loot-inflatie | Dungeons met kisten vol modpack-breaking items |
| Dungeon-boss-koppeling | Sleutels/lore/arena-voorbereiding uit de tocht | Dungeon en boss als twee losse dingen |

## Toepassing op dit project
Vertaling naar de tempel-ontwerpen; alles hier is een optie voor de sparring, geen besluit.

| Idee | Bron | Past bij grens | Complexiteit |
|---|---|---|---|
| Tocht-in-delen: voorhof, 2-3 zalen met een eigen mechaniek, dan de poort (arena) | Twilight Forest (Labyrinth/Lich Tower), Minecraft Dungeons | alle; schaal de lengte op met de grens | M |
| Elke dungeon een eigen vormtype (mist-klooster, zand-amfitheater, kloof-tempel, put) en eigen ruimte-mechaniek, geen gedeeld sjabloon | Twilight Forest | alle (stemt al met de vier thema's) | M per grens |
| Muur-element als hindernis in de dungeon (mist beperkt zicht, zandstorm duwt, as + vonken brandt, gif/glitch keert de zwaartekracht) | Twilight Forest: zure regen/hazards | 1 mist, 2 zandstorm, 3 as, 4 gif/glitch | M (conditions bestaat al per ring) |
| Sokkel-sleutels worden gevonden door/verbonden met het dungeon-deel, niet alleen meegebracht (bv. de sokkels staan in zijzalen die je eerst opent) | Aether (sleutels), Trial Chambers (vault-keys) | 3, 4 | M |
| Kijkvenster op de arena vanuit de tocht (galerij, brug, glas) om dreiging op te bouwen | eigen afleiding; BOMD telegraphing | alle | L-M |
| Poort die de boss pas ontwaakt bij het ritueel en daarna dichtgaat (staat al in besluit 6) | Aether | alle | L (bestaat) |
| Shortcut/lock-and-key ontgrendelen: een zijpad dat na de boss een snelle terugweg opent | Elden Ring-stijl [eigen kennis], Twilight Forest | 3, 4 | M |
| Per-speler credit en schaling in de dungeon (mobs schalen met aantal spelers in de zalen) | Trial Chambers | alle | M-H |
| Runtime-variatie in lay-out (seed-deterministisch) i.p.v. vaste prefab-kamers | Dungeon Crawl | alle | H, maar de engine is al procedureel |
| Tocht levert de sleutel: mini-boss of mobs onderweg droppen wek-items; sleutel opent de zegeldeur (Frosted Prison: Aptrgangr, Strange Key, Door of Seal) | Cataclysm (bron geverifieerd) | 2-4 | M |
| Wachters in de tocht met telegraphed stun/zwakte-venster; patrouilles in plaats van statische mobs | Cataclysm Ancient Factory (EMP, Watchers) | 3, 4 | M |
| Onbreekbare "dak"-blokken om een zone, ingang alleen van de zijkant (we gaan verder: hele tempel beschermd) | Cataclysm Ancient Factory | alle | L (bestaat) |
| Beperkt aantal zijpaden met een kleine, thematische beloning (lore-tablet, geen gear) | YUNG's secrets | alle | L-M |

### Per grens (eigen afleiding)
- **1 Sluierklooster**: mist als zichtmechaniek in de cellen en kruisgang; lantaarns als oriëntatie; poort = het kapittelhuis. Dit is de kortste, het moet de speler leren wat een zegeltempel is.
- **2 Zonne-amfitheater**: afdaling door de kloofwand, zandstorm tegenwind; kolossen als zichtbare "boss-voorbode" langs de route.
- **3 Gebroken Bron**: de tocht volgt het water dat ontbreekt (droge kanalen, stoom), lava/koudlavabruggen alvast in de zalen.
- **4 Geketende Put**: verticaal; de dungeon is de afdaling zelf (platforms aan kettingen), de poort onderaan; hier past een lang, spannend traject het best.

## Risico's en haalbaarheid in 1.21.1
- Procedurele dungeon met meerdere zalen vraagt een layout/canvas-aanpak per chunk; chunk-grenzen en generatielag zijn het bekende probleem bij grote mods. Beperk de footprint en gebruik de bestaande `temple/`-canvas.
- Per-speler mob-schaling en per-speler vlaggen zijn server-side en passen bij de attachment-aanpak; test op dedicated server.
- Beschermde structuur blijft de belangrijkste bescherming tegen graven; vrijwel alle andere mods die dit slecht doen lopen hier tegenaan. Let op: vloeistoffen, zuigers, explosies zijn al in besluit 15 gedekt.
- Uitbreiding van de tocht verandert besluit "kort voorhof, geen vallen of mobs"; dat staat al ter discussie.

## Open vragen voor de sparring
1. Hoeveel mobs/uitdaging mag de tocht hebben, of blijft de "tocht" vooral omgeving (muur-element) en puzzel?
2. Moeten de sokkel-sleutels uit het dungeon komen (extra zijzalen), of blijft het Nether-sleutelmateriaal de enige eis?
3. Optionele zijpaden/geheimen: ja of nee, en met welke beloning (besluit 8 zegt: geen eigen drops)?
4. Hoeveel verschil in lengte tussen grens 1 en grens 4?
5. Is er een kijkvenster op de arena nodig, of voelt de verrassing van de arena beter?
6. Wil je dat de dungeon-vloer na de boss open blijft voor terugkeer, of dichtgaat?

## Aanbeveling voor verdere verificatie
Voordat dit als fundament dient: de Twilight Forest-wiki (progression/protection), het Mojang-artikel "Chamber secrets", en de Cataclysm-wiki opnieuw lezen en de [eigen kennis]-punten afvinken.
**Stand 2026-12-09:** TF-progressie, Cataclysm-bescherming, Trial Chambers en het Mojang-artikel zijn afgevinkt (zie hieronder). Nog niet
geverifieerd: The Aether, Bosses of Mass Destruction, Ice and Fire, YUNG's en de spelerskritiek (alles [eigen kennis]).

## Verificatie 2026-12-09
Bronnen gelezen met `gh api`/`curl` (broncode en wikitext), uittreksels in `_raw/11-twilightforest.md`, `_raw/11-cataclysm.md`,
`_raw/11-mowziesmobs.md`, `_raw/11-minecraftwiki-trial-chambers.md`.

**Twilight Forest (branch 1.21.1): hoe het slot technisch werkt** [bron: https://github.com/TeamTwilight/twilightforest/tree/1.21.1]
- *Data-driven per biome:* registry `Restriction(structuur-hint, enforcement, multiplier, toast-icoon, advancements)`. Voorbeelden:
  Dark Forest = darkness tot `progress_lich`; Fire Swamp = vuur (8 s) tot `progress_labyrinth`; Highlands = zure regen 0,5/5 ticks tot
  `progress_merge` (Hydra + Ur-Ghast + Snow Queen); Final Plateau = zure regen 1,5 tot `progress_troll`. Check elke 20 ticks, server-side.
- *Structuurbescherming per speler:* `ProgressionEvents.isAreaProtected` zoekt de landmark-`StructureStart` in de chunk, test of de positie in
  een beschermd stuk (`ProgressionPiece`) ligt en of de speler de advancement mist. Creative, spectator en `FakePlayer` zijn vrij.
  Uitzonderingen via tags: `progression_allow_breaking` (bv. skull chest) en `structure_banned_interactions` (lever, knoppen, kisten).
- *Feedback:* client krijgt de bounding boxes en tekent een tijdelijke `ProtectionBox`; een hint-mob spawnt (max eens per 1200 ticks);
  bij een vergrendelde biome eigen weer-rendering (`BLIZZARD` bij frost) en een toast.
- *Fysieke poorten:* `StrongholdShieldBlock` is van de voorkant bijna onbreekbaar; een trophy op de `TrophyPedestalBlock` verwijdert alle
  schilden binnen 5 blokken als een speler binnen 16 blokken `progress_lich` heeft.
- *Multiplayer-credit:* attachment `MultiplayerInclusivityAttachment` onthoudt iedereen die de boss raakte; bij de dood krijgt elke
  deelnemer `hurt_boss` (= criterium `was_in_fight`). Loot-functies schalen met het aantal deelnemers.
- *Na de boss:* `markStructureConquered` markeert de structuur; loot gaat in een kist; op Peaceful zet de boss een spawner terug.

**Wat dit voor dit project betekent** (eigen afleiding)
- Onze aanpak (muur per speler via `ringAt` + tempel beschermd) is functioneel hetzelfde als TF's laag 2, alleen per grens in plaats
  van per biome. Twee TF-details zijn direct bruikbaar: (1) **credit voor iedereen die schade deed**, niet alleen de killer;
  (2) **zichtbare feedback** bij een geweigerde actie (een omlijning van het beschermde volume) in plaats van een stille annulering.
- TF's "schade aan monsters geannuleerd in een vergrendeld gebied" is een extra slot dat je hier niet nodig hebt (de muur houdt al tegen),
  maar het is een optie voor de voorhof-mobs vóór het ritueel.
- TF test per blokactie tegen alle structure pieces (TODO in hun code: cache als VoxelShape). Voor onze tempels: de beschermde
  volumes vooraf als een set boxen per tempel opslaan.

**Cataclysm (1.20.1 Forge, publiek op GitHub, licentie CC BY-NC-ND 4.0)** [bron: https://github.com/lender544/new1.20.1]
- Broncode is publiek, maar de licentie verbiedt afgeleide werken: alleen als referentie gebruiken.
- Sleutel-deur bevestigd: Door of Seal (onbreekbaar) opent met de Strange Key uit de Frosted Prison. Boss Respawner geeft een rematch.
- Boss-blokschade per boss via tags (`*_immune`); fasewissels breken echte blokken (Monstrosity: 8×8×8 bij de fasewissel).

**Trial Chambers en het Mojang-ontwerpverhaal** [bron: https://www.minecraft.net/en-us/article/chamber-secrets, minecraft.wiki]
- Mojang mat eerst **mob-metrics** (bereik, snelheid, HP) en de tijd die spelers nodig hebben om muren op te klimmen en **door blokken te
  minen**, en stemde daarop de afstanden af. Moeilijkheid = **"stress plus time"**.
- "Opportunities for mobs to succeed": kolommen, oneffen vloer, U-bochten en hoeken. Encounters moeten werken voor solo én groep.
- Atrium als ademruimte; elke chamber heeft een eigen gimmick (Eruption + water, powder-snow-val, skeleton-infighting); bouwers
  voegden elk een geheim toe. "Knowledge traps" (een gevaar dat je kent maar steeds moet meewegen) als sandbox-instrument.
- Per-speler-mechaniek: spawners schalen per speler in bereik (en schalen niet terug); loot uit spawners per gedetecteerde speler;
  vault eenmalig per speler. Ominous trial = opt-in moeilijkere versie via Bad Omen.

**Nieuwe opties voor de sparring** (eigen afleiding)
- Afstanden in de dungeon ontwerpen op gemeten mob- en spelercijfers (sprint-jump, klimtijd, graaftijd). Dat past bij de
  procedurele `temple/`-engine: maak ze parameters van de layout.
- Een "ademruimte" (atrium) tussen de tocht en de poort; een eigen gimmick per zaal.
- Loot of beloning per speler (vault-model) als de dungeon optionele zijpaden krijgt; credit voor iedereen in het gevecht (TF-model).
- Opt-in "ominous" moeilijkheid voor herbevechten.
