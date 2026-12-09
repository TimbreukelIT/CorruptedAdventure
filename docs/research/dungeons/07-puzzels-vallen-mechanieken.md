# Research 07 — Puzzels, vallen en interactieve dungeon-mechanieken (2026-12-09)

Onderzoeksnotitie voor de sparring over de dungeon-engine. Geen besluiten; opties met afweging.

**Bronstatus (bijgewerkt na verificatieronde):** zie hoofdstuk 10 voor wat per claim is geverifieerd (markering **[bron]**) en wat
eigen afleiding blijft (**[afleiding]**). Alles zonder markering in de hoofdstukken 2-8 is **[afleiding]** of niet-geverifieerde
kennis, tenzij hoofdstuk 10 het anders zegt. De oorspronkelijke eerste tekst: de bronnen hieronder zijn bekende,
publieke werken/pagina's die ik uit kennis noem; ik geef geen letterlijke citaten. Wat "feit (bron)" is, is de algemeen bekende
strekking van die bron; alles onder **Afleiding** is mijn eigen redenering. URL's zijn niet opnieuw geopend: controleer ze voor je
ze als referentie vastlegt. Technische claims over MC 1.21.1/NeoForge zijn gebaseerd op bekende vanilla-/NeoForge-API's en horen
in een prototype gecontroleerd te worden (zie risico's).

---

## 1. Samenvatting

1. Beste puzzels hebben **één inzicht** dat de speler zelf ontdekt; de ruimte leert het aan (veilige kamer, dan variatie, dan toets).
2. Voor ons: per grens een **leerboog van 3 stappen** (aanleren → variëren → combineren in de dungeon) en een **4e stap in het bossgevecht** (het inzicht wordt een gevechtsmechaniek).
3. Vallen moeten **eerlijk** zijn: telegraph (geluid, particle, blok-animatie), vaste herhaalbaarheid, geen insta-death zonder waarschuwing. Een val die schade doet, doet beperkte schade en kost nooit items.
4. Het robuuste Minecraft-fundament is **server-side blok-state + `BlockEntity`/`SavedData` per kamer-instantie**, niet redstone. Redstone is zichtbaar, breekbaar en moeilijk te resetten.
5. Alle puzzelstaat hoort in **één "kamerstaat"-object** (opgeslagen in SavedData, sleutel = dungeon-id + kamer-id) met expliciete reset, zodat soft-locks door uitloggen/dubbel oplossen opgelost worden op één plek.
6. Cheesing (graven, bouwen, pearls, elytra) wordt vooral afgedekt door de al besloten **tempelbescherming** (besluit 15), aangevuld met: bounding-boxen per kamer die teleport/pearl/elytra begrenzen, `NoBuild`-zone, en puzzels die niet van lijn-van-zicht of afstand afhangen.
7. Multiplayer-keuze die de hele engine bepaalt: **gedeelde kamerstaat (iedereen ziet hetzelfde) vs. per-speler-staat**. Aanbeveling: gedeeld in de dungeon zelf, per-speler alleen voor het eind-resultaat (zegel/poort), zoals de fase-4-vlag al is.
8. Per grens zijn 4–6 mechaniek-ideeën uitgewerkt (hoofdstuk 5), elk met complexiteit S/M/L. Een goede basis voor de eerste bouw: de **S/M-ideeën die op één herbruikbare primitive leunen** (hoofdstuk 4).
9. Grootste risico's: **soft-locks bij uitloggen/dood midden in puzzel**, **client-sync van state** (fog/zicht), en **performance van veel tickende BlockEntities**.
10. Trial Chambers (vanilla 1.21) tonen al een bruikbaar patroon: spawner met per-speler-schaling, vaults met per-speler-claims, en "ominous" varianten. Dit kan hergebruikt/nagebootst worden.

---

## 2. Bevindingen: ontwerptheorie

### 2.1 Eén inzicht per puzzel, aanleren zonder tekst
- **Portal / Portal 2** (Valve): bekende ontwerpfilosofie is een nieuwe mechaniek in een **veilige, leesbare testkamer** introduceren waar je hem haast niet fout kunt gebruiken, daarna variatie, daarna combinatie. Valve's GDC-praatjes en de Portal 2-commentary beschrijven dit ("teach, test, twist"-achtig). Bron: GDC-talks over Portal-leveldesign (zoek "Portal 2 GDC level design"), Valve developer commentary.
- **The Talos Principle** (Croteam): puzzelsets met een beperkt gereedschapsarsenaal; elke wereld introduceert één tool, gevolgd door steeds lastiger combinaties; stille leerkamers. Bron: Croteam-interviews/postmortems (Gamasutra/Game Developer).
- **The Legend of Zelda (Zelda-dungeons)**: dungeon heeft een **kernitem/mechaniek**; eerste kamers leren de mechaniek, midden varieert, baas **toetst** ze. Bron: Mark Brown, *Game Maker's Toolkit*, "How Zelda Dungeons Work / Boss Keys" (YouTube-serie) en analyses van de "Zelda dungeon-structuur".
- **The Designer's Notebook** (Ernest Adams, Gamasutra-column) bespreekt o.a. puzzelkwaliteit en het onderscheid tussen puzzels die "eerlijk" zijn (alle benodigde informatie aanwezig) en puzzels die gokken eisen.
- Jonathan Blow (*The Witness*, *Braid*): "puzzels waar het inzicht de beloning is"; vermijd rommel die het inzicht verdunt. Bron: Blow-lezingen ("Design Reboot", "Puzzle design").

**Afleiding voor ons:** een Minecraft-spelers heeft geen UI-tekst nodig als de mechaniek *zichtbaar* is (dingen bewegen, lichten, geluid). Ons "element-gimmick per grens" is precies zo'n kernitem: mist, zand, as, gif/glitch.

### 2.2 Leerboog (aanleren → variëren → toetsen)
Standaardstructuur (Zelda/Portal, zie 2.1):
1. **Introductie:** kamer waar het element zichtbaar is en niets kan misgaan (of een fout kost alleen tijd).
2. **Variatie:** zelfde regel, nieuwe context (hoogte, tijdsdruk, twee tegelijk).
3. **Combinatie/climax:** mechaniek + risico, vlak voor de baas.
4. **Toets:** het bossgevecht gebruikt het element als mechaniek (hier: de fase-ontwerpen van de zegelwachters doen dit al: sokkellicht in mist, dauwgolf, koudlavabruggen, tussenplatforms).

### 2.3 Eerlijkheid van vallen
- Algemeen game-ontwerpprincipe (Mark Brown/GMTK "Why Does Indiana Jones…"; Dark Souls-analyses): **telegraph → tijd om te reageren → herhaalbaar → consequentie evenredig**. Insta-death zonder waarschuwing wordt als oneerlijk ervaren, behalve als reset goedkoop is (Super Meat Boy-stijl).
- Minecraft-context: er is **hardcore/itemverlies**; een val die dood veroorzaakt = verlies van uitrusting = oneerlijk. Daarom besluit "vallen in de put = uitworp naar voorhof, geen itemverlies" past in dit principe.
- Vanilla voorbeelden: Jungle Temple-tripwire, woestijntempel-TNT-val (drukplaat). Vaak geroemd om "ik trapte erin en leerde"; ze doden een onvoorzichtige speler wel, wat hier niet gewenst is bij 1-voor-1 progressie.

**Afleiding:** *recoverable failure* = valt de speler in een val, dan moet de dungeon hem terugzetten naar een bekend punt ("checkpoint") met alleen tijdverlies; schade wel, dood nooit door de val alleen (HP-vloer, of uitworp bij lage HP).

### 2.4 Wat Minecraft-spelers waarderen
(Algemene observatie uit communities; geen enkele bron met cijfers.)
- **Adventure maps** (bijv. *Herobrine's Mansion*, *Diversity*, parkour- en escape-maps): geprezen om **leesbare puzzel-ruimtes**, thematische sfeer, geluid/atmosfeer, en variatie. Gehaat: pixel-hunting, "zoek de verstopte knop", onduidelijk wat interactief is, commandblock-lag.
- **Hypixel Skyblock Dungeons**: puzzelkamers (bijv. *Three Weirdos*, *Blaze*, *Water Board*, *Tic Tac Toe*, *Boulder*, *Teleport Maze*, *Creeper Beams*, *Ice Path*, *Quiz*) zijn kort, herhaalbaar, en hebben **één regel**. Sterk punt: ze zijn **snel uit te voeren** (speedrun-bare) en hebben **expliciete feedback**; zwak punt: ze zijn opgelost met community-wiki's (spoilers), dus het "inzicht" verdwijnt snel. Bron: Hypixel Skyblock Wiki (wiki.hypixel.net, "Dungeon Puzzles").
- **Trial Chambers (vanilla 1.21)**: *trial spawners* schalen mobs/lootbeloning met aantal spelers in de buurt; *vaults* geven **per-speler-claim** (eenmalig per speler per vault); *ominous*-variant verhoogt de moeilijkheid. Bron: Minecraft Wiki "Trial Chambers", "Trial Spawner", "Vault".
- Mods met dungeon-puzzels (algemeen): *Dungeon Crawl*, *YUNG's* structuren, *Ice and Fire* dungeons, *Blue Skies*: veel gebruik van **drukplaten, levers, custom blocks, locked doors, sleutels**; kritiek is meestal "te veel kisten, te weinig puzzel".

---

## 3. Bevindingen: technisch robuuste mechanieken (MC 1.21.1 / NeoForge)

Per mechaniek: werking, multiplayer-effect, risico. (Eigen afleiding op basis van vanilla/NeoForge-kennis.)

| Mechaniek | Implementatie | Sterk | Zwak / let op |
|---|---|---|---|
| **Drukplaten / tripwire** | Vanilla `PressurePlateBlock` of eigen `Block` met `BlockState` (`powered`) + `entityInside` | Eenvoudig, overal bekend | Alleen spelers laten triggeren (filter op `Player`); mobs/items kunnen ongewild activeren; redstone-lekken (zet `isSignalSource` uit, gebruik eigen event) |
| **Custom blocks met state** | Eigen `Block` + `BlockState`-properties (`active`, `charge`, `facing`) + `BlockEntity` voor kamerlink | Volledig server-side, saveable, datagen-vriendelijk | BlockEntity-tick kost performance bij veel exemplaren: gebruik **event-gedreven** state i.p.v. tick |
| **Lichtgevoelige blokken** | Server leest `level.getBrightness` / eigen "light source"-blokken met state; of ray-trace van eigen "beam"-entities | Visueel sterk (zon in zandtempel) | Lichtberekening op server is niet gegarandeerd tickprecies; beter: **eigen state-model** ("stralen" als set blokposities) i.p.v. echt licht |
| **Display-entity-platforms** | `Display.BlockDisplay` of `ItemDisplay` + interpolatie; collision via onzichtbare `Interaction`/`Shulker`-entities of via echte blokken die per tick verplaatst worden | Zeer vloeiend, geen blokflikker | Collision is de grote beperking: Display-entities hebben **geen** collision. Standaardtrucs: onzichtbare shulker (platform) of "echte blok + display eroverheen" (blok verplaatst per stap) |
| **Rijzend/dalend water of lava** | Echte `FluidState` laag voor laag opzetten (server-side scheduler) of "vloeistoflaag" als eigen `Block` (placeholder) | Echt gevoel, spelers zwemmen/branden echt | Vloeistof stroomt (spreiding, `LiquidBlock` ticks): gebruik **bron-blokken met `FLOWING` onderdrukt**, of eigen "static fluid"-blok; reset = laag voor laag terug (batch, geen 1000 blokken in 1 tick) |
| **Instortende vloeren (met waarschuwing)** | Per blok: state `stable → cracking (particles+sound, 20–40 ticks) → fall` (laat `FallingBlockEntity` spawnen of verwijder blok) | Telegraph ingebouwd, eerlijk | `FallingBlockEntity` kan schade doen/items droppen: zet `dropItem=false`, `cancelDrop` |
| **Mist/zicht** | Server houdt "fogzone"-staat; client rendert fog/limitedvisibility via synced `SavedData`/attachment + `ViewportEvent.RenderFog` | Past bij ring-1-thema; reeds in fase-4 voorlopig plan | Alleen client-visueel; **server mag nooit afhangen van wat de client ziet** (cheats): gebruik server-side "zichtbaarheid" (afstand/LOS) voor gameplay |
| **Geluid (sculk-achtig)** | `GameEvent`-trilling (`VibrationSystem`) of eigen proximity-check op `Player#isSteppingCarefully` / sprinting / item-use | Elegant voor sluip-puzzel, mogelijkheid voor stealth | `VibrationSystem` is vanilla-complex; **eigen simpele radius-check per tick** is robuuster |
| **Magneet-/richtingspuzzels** | Eigen blok met `facing`-property; interactie via `useWithoutItem` roteert; kamer-controller checkt combinatie | Robuust, simpel, leesbaar | Rotatie-volgorde moet **deterministisch en zichtbaar** zijn (geen verborgen combinaties) |
| **Element-sokkels** | Reeds in fase-4: 4 sokkels + sleutelmateriaal; uitbreidbaar als puzzeldeel (andere sokkel = ander materiaal) | Hergebruik bestaand systeem | Sokkelstaat moet **per dungeon-instantie** gereset kunnen worden |
| **Spiegels/lichtstralen** | Eigen "mirror"-blok met `facing`; server loopt het pad af bij elke wijziging (grid-trace) en zet doelblokken `lit` | Visueel indrukwekkend, deterministisch | Pad herberekenen alleen bij wijziging; maximale padlengte begrenzen; client: particle-lijn via packet |
| **Ketting-/hang-platforms** | Echte blokken (Chain-block verticaal) + bewegende platform-blokken | Past bij De Geketende Put | Spelers op bewegend blokplatform: zorg dat ze meebewegen (`setPos` aanpassen of platform in kleine stappen verplaatsen) |

### 3.1 Cheesing en bescherming
- **Breken/plaatsen:** besluit 15 beschermt al de hele tempel (ook explosies, vloeistoffen, zuigers, mob-griefing). Implementatie-ideeën (afleiding): `BlockEvent.BreakEvent`/`EntityPlaceEvent` cancel binnen de tempel-`BoundingBox`, `ExplosionEvent.Detonate` leegmaken, `PistonEvent.Pre` cancel, `FluidPlaceBlockEvent` cancel, `EntityMobGriefingEvent` false binnen box. Controleer **ook** `FarmlandTrampleEvent`, `BlockEvent.EntityMultiPlaceEvent`, `Fire spread`, `piston-extend`, `dispenser`.
- **Graven rond (bypass):** puzzelkamers die door *andere kamers* te omzeilen zijn (door muren heen) zijn alleen veilig als de **hele dungeon** beschermd is, niet alleen de kamer. Grens: is de dungeon groot (bv. 200×200), dan is de beschermde box groot; dat is ok, maar de **omringende wereldgrond** (rots/zand) is buiten de box en dus doorgraafbaar. Oplossing: **bedrock-achtige schil** (ontbreekbaar "unbreakable" blok) *of* box + 1–2 blokken buffer waar breken geblokkeerd is.
- **Enderpearls/chorus/ender-chests:** `EntityTeleportEvent.EnderPearl` en `ChorusFruit` cancel als bestemming buiten kamer-box (of ongeoorloofde kamer) ligt. Dit voorkomt skippen van puzzels via teleport.
- **Elytra:** moet niet tot verrassingen leiden zolang het dak/ruimte gesloten is; overweeg `Player#stopFallFlying` binnen de dungeon-box.
- **Vliegen (creative/mods):** buiten scope; creative mag alles (besluit 15).
- **Poort/arena-sluiting:** de grens "poort dicht bij ontwaken" is al besloten; hier komt het patroon van **kamer-deuren die enkel server-side openen** op staat, zonder collision-lekken (hang deuren als echte blokken).

### 3.2 Soft-locks en multiplayer
Typische faalscenario's (afleiding), met bijpassende maatregelen:

| Scenario | Risico | Maatregel |
|---|---|---|
| Twee spelers lossen tegelijk iets op (race) | Dubbele trigger, state corrupt | Alle kamerstaat-wijzigingen via **één server-side methode** met `synchronized`-achtige gedragsgaranties (server is single-threaded per level-tick, dus volstaat "idempotente transities" in één tick) |
| Speler logt uit midden in puzzel | Kamer blijft half-opgelost; volgende speler kan niet verder | **Kamer-reset-timer**: als geen speler in de kamer is gedurende N seconden → reset; of **checkpoint-per-kamer** (kamerstaat blijft behouden, geen verlies) |
| Speler sterft in kamer | Spawnpoint ver weg; kamer staat nog op "bezet" | Bij dood: uitworp-/respawn naar de ingang; kamer markeert "speler weg" en reset volgens regel hierboven |
| Voor de volgende groep | Kamer is al opgelost door eerdere groep | **Beslissing nodig:** gedeelde staat (kamer blijft open voor iedereen na eerste oplossing) of per-speler (bijv. via attachment "kamer X opgelost voor jou"). Aanbeveling: **gedeeld per dungeon-instantie, plus per-speler-attachment voor het eindresultaat**. |
| Item nodig (sleutel) wordt verloren/gegooid | Soft-lock | Sleutels als **kamerstaat (geen item)**, of item met gegarandeerde respawn bij de bron |
| Puzzelkamer wordt dichtgebouwd/dichtgespamd | Soft-lock | Tempelbescherming (besluit 15) + `BlockEvent.EntityPlaceEvent` cancel; items droppen mag |
| Mob/entity blokkeert beweging | Platform kan niet verplaatsen | Platform "duwt" entiteiten (teleport iets omhoog) of `canMove` = false met melding; **nooit** blokken in entiteiten zetten zonder check |
| Server herstart midden in kamer | Staat weg | Alle staat in `SavedData`; bij laden: kamerstaat herstellen of gecontroleerd resetten |
| Chunk-unloading midden in puzzel | Tickers stoppen | Kamerstaat is **data**, geen lopend proces; tick alleen als chunk geladen is en speler aanwezig |

**Kernprincipe (afleiding):** puzzelstaat = pure data (SavedData) + transities; **geen** "lopende" processen die van loaded chunks of aanwezige spelers afhangen. Reset = staat terugzetten naar `initial`.

---

## 4. Herbruikbare primitives (voorstel voor de engine)

Als de dungeon-engine procedureel is, moeten puzzels uit een **klein aantal bouwstenen** bestaan (afleiding):

1. **`Room`** met `RoomState` (data, in SavedData, per dungeon-instantie + kamer-id), `reset()`, `onPlayerEnter/Leave`.
2. **`Trigger`-blokken** (plate/lever/target/orb) die een `Room`-event versturen, nooit direct redstone.
3. **`Gate`-blokken** (deur, rooster, bridge) die van `RoomState` afhangen en visueel animeren (state → blokken).
4. **`Telegraph`-helper** (particles + sound + visuele animatie vooraf, vaste duur) voor alle gevaren.
5. **`Hazard`-helper** (schade/uitworp met HP-vloer en itemverlies-uit).
6. **`ElementField`** (mist/zand/as/gif als zone-staat + server-side effecten + client-fog via sync).
7. **`CheckpointAnchor`**: waarheen een speler teruggezet wordt na een val.

Met deze 7 is het grootste deel van onderstaande ideeën opbouwbaar. Dit is ook de natuurlijke interface voor de procedurele generator.

---

## 5. Toepassing: mechaniek-ideeën per grens

Complexiteit: **S** = enkele klasse/blok, **M** = een controller + 2–3 blokken + sync, **L** = nieuw subsysteem of zware entity-/animatielogica.
Leerboog per grens: idee 1–2 = aanleren, 3–4 = variëren, 5–6 = combineren; de **toets** staat in het bossgevecht (zie ook zegelwachter-fases).

### 5.1 Grens 1→2 — Sluierwachter (witte mist; zielkristal, lantaarn)

Kern-gimmick: **zicht**. Mist beperkt wat je ziet; licht (lantaarn/zielkristal) legt vast of onthult.

1. **Zichtcirkel-lantaarns (S).** Lantaarn-blokken met `lit`-state creëren een zichtbare cirkel in dichte mist; buiten de cirkel is de mist "ondoordringbaar" (client-fog dicht; server: geen gameplay-afhankelijkheid). Aanleren: speler ontdekt dat lichtpunt = veilig/zichtbaar. *Multiplayer:* gedeelde staat per lantaarn; *reset:* terug naar `lit=false` bij kamer-reset. Leert het sokkellicht-principe van fase 1 van het gevecht ("alleen in sokkellicht vast").
2. **Verborgen pad in de mist (M).** Een loopbrug/stenen pad is alleen zichtbaar als je een lantaarn draagt of er één activeert (blokken `visible`-state; ze **bestaan altijd** als echte blokken maar zijn bij `visible=false` visueel een mist-/schaduwmodel). Telegraph: pad pulseert bij activeren. Server: blokken zijn *echt* aanwezig (geen vervalsing) zodat er geen desync is. *Reset:* licht dooft na N seconden (timer in kamerstaat).
3. **Geluidspuzzel "belletje in de mist" (M).** Onzichtbare bronnen zingen; speler volgt geluid naar de juiste nis (positioneel geluid, richting-feedback). Server: `playSound` naar spelers in kamer; oplossing = in juiste nis staan/een zegel activeren. Geen client-afhankelijkheid voor logica. *Multiplayer:* alleen de eerste die het activeert telt; staat gedeeld.
4. **Spiegel-lantaarn (L→M).** Lichtstraal (lantaarnlicht) wordt door draaibare spiegels naar een doelsokkel geleid; stralen traceren door mist als zichtbare particle-lijn. Variatie: mist blokkeert straal tenzij "mistvrije" gang. Complex door raytrace, maar deterministisch en leesbaar.
5. **Mistgolf-timing (M).** Periodiek trekt een mistgolf (client-fog + server "ondoordringbare" zone) door een gang; wie erin staat kan niet zien/is gedesoriënteerd (lichte blindness/slowness, nooit dood). Telegraph: horen, zien aankomen, ~3 s. Eerlijk en herhaalbaar.
6. **Sluier-poortslot (M).** De poort vraagt dat alle lantaarns in de dungeon branden tegelijk (of een patroon dat uit de leerkamers volgt). Combineert 1+2+4. *Soft-lock check:* lantaarnstaat is data, niet itemgebonden.

**Toets in boss:** fase 2 "hij wordt de mist, alleen in sokkellicht vast" is exact idee 1 onder druk.

### 5.2 Grens 2→3 — Zonnewachter (zandstorm; dauwkristal, 4-armige schildwacht)

Kern-gimmick: **beweging van zand en zon**: duinen verplaatsen, schaduw/zon, stormmuur.

1. **Zonnestraal-sokkel (S).** Gat in het dak laat een zonnestraal op de vloer vallen (statische, server-side "beam"-blokken met `lit`); een spiegel/schijf draaien richt de straal. Aanleren: licht → activeert sokkel. Deterministisch (grid-trace).
2. **Zandstroom-brug (M).** Een zandlaag stroomt (client-animatie + server "pad bestaat enkel als zand-state `solid`"); speler moet de bron blokkeren/openen zodat een pad ontstaat. Realiseer met echte blokken in kleine stappen (`sand`-achtig custom blok zonder zwaartekracht) i.p.v. echte falling sand. *Reset:* stappen terugzetten.
3. **Dicht/open duin-gang (M).** Duinen (blokgroepen) verschuiven op een timer of na een schakelaar en openen/sluiten gangen; vaste cyclus (bijv. 12 s), met geluid/particles vooraf. Variatie van 1/2: tijdsdruk zonder dood.
4. **Schaduwpuzzel (M).** Pilaren werpen schaduw (modelleer als vaste blok-"schaduwzones" i.p.v. echte lichtberekening). Speler plaatst/roteert pilaren zodat de schaduwzone over een drukplaat valt. Veilig voor cheesing: pilaren zijn eigen blokken met `facing`, plaatsen/breken geblokkeerd.
5. **Stormmuur-chase (L).** Een zandstorm-wand kruipt door een lange gang (vaste snelheid, zichtbaar en hoorbaar); de speler moet door een reeks kamers voordat de muur hem inhaalt; inhalen = uitworp naar het laatste checkpoint, geen dood. Verbindt met fase 3 van de boss (stormmuur r 15 → 8).
6. **Dauwgolf-sokkel-combo (M).** Een dauwkristal-sokkel stuurt een koele golf die zandvlaktes tijdelijk "bindt" (verandert zand → vast pad voor 10 s); combineert 2 en 3. Hergebruikt de bestaande sokkel-mechaniek uit fase 4.

**Toets in boss:** duinen stijgen, zuilen storten in, stormmuur naar binnen = ideeën 3, 4, 5 in vechtvorm.

### 5.3 Grens 3→4 — Asgezworene (aswolk met vonken; oerijs, lavazwaard, lege bronkruik)

Kern-gimmick: **hitte en as**: vonken, lava, verstikkende aswolk, glad/stoom wanneer water terugkomt.

1. **Aswolk-bellen (S/M).** Rond sokkels/lantaarns zijn "schone zones" (bellen) waar de as wegblijft; buiten bel geldt een verzwakkend effect (langzaam, nooit dood) en slecht zicht. Client: fog + particles; server: simpele radius-check per zone. Aanleren: "blijf in de bel". (Staat al als voorlopig voor de boss.)
2. **Vonkenregen met telegraph (S).** Vonken vallen langs vaste, herkenbare banen (rooster-gaten in het plafond met glimmen 1 s vooraf). Schade klein, vast patroon, ontwijkbaar.
3. **Koudlava-brug (M).** Lavakanalen stollen tijdelijk (`lava → obsidian-achtig koud blok`) wanneer een oerijs-sokkel geladen is; brug is begaanbaar 15 s, daarna smelt hij terug (met sound/particle-waarschuwing). Server: stapsgewijze blokwissels met een vaste timer.
4. **Stoomschakelaars (M).** Bronwater uit de kloof levert stoom (zichtlimiet + glad); een ventiel-blok stuurt stoom naar een gang; stoom duwt een drijvend platform (platform = echte blokken in stappen). Variatie: water+hitte = nieuwe regel.
5. **Rijzend water (M/L).** Water stijgt langzaam in een kamer (laagsgewijs, bronblokken zonder stroming) en blust vlammen/maakt bruggen drijvend; speler moet een plaat/vlot gebruiken voor de uitgang. Reset: laag voor laag terug. Past bij "het water breekt in" in boss-fase 3.
6. **Brandstapel-puzzel (S).** Meerdere "bronzen" bakken moeten in volgorde ontstoken worden (zichtbare volgorde uit de eerdere kamer); verkeerde volgorde = reset van de bakken met geluid, geen schade. Eerlijk: patroon is eerder gedemonstreerd.

**Toets in boss:** bellen rond sokkels, lavakanalen/koudlavabruggen, water breekt in = ideeën 1, 3, 5.

### 5.4 Grens 4→5 — Ontbonden Wachter (gifdamp → glitch; hemelglas, kettingen, void)

Kern-gimmick: **instabiliteit van de wereld**: gif, glitch, kettingen, platforms, lage zwaartekracht, "de vloer is niet wat hij lijkt".

1. **Kettinglift (M).** Platform aan kettingen gaat omhoog/omlaag door een hendel of door gewicht (spelers op een plaat); platform = echte blokken in stappen, entiteiten worden meegenomen. Aanleren: platform-beweging + void-risico (valt = uitworp naar checkpoint).
2. **Gifdamp-zone met filter (S/M).** Gifdamp-gebieden geven vergiftiging/zwakte; "filter"-nissen (hemelglas-lenzen) maken een veilige corridor. Server: simpele zone-check; client: groene fog.
3. **Glitch-vloer (M).** Delen van de vloer "flikkeren" in een vast patroon (blok aanwezig/afwezig, met glitch-particles en dof geluid 1 s vooraf). Leesbaar patroon, herhaalbaar; val = checkpoint-uitworp. Cheesing: platform-blokken zijn beschermd; pearls geblokkeerd.
4. **Zwaartekracht-schakelaar (L).** Zones met lage zwaartekracht (via `gravity`-attribuut, server-side) voor lange sprongen over de put; tijdelijke effecten met telegraph en vaste duur. Risico: attribuut moet bij verlaten/uitloggen/dood **altijd** teruggezet worden (zie risico's).
5. **Ketting-snijpuzzel (M).** Kettingen houden platforms; schakelaars "ontbinden" één ketting zodat een platform valt of juist een brug vormt. Volgorde telt, maar toestand is zichtbaar; reset door kamer.
6. **Echo-pad (L).** Een deel van de put toont een "glitch-echo" van een eerder pad; alleen de juiste route is solide (echt pad = echte blokken; echo = display-model zonder collision). Speler leert verschil tussen glitch-visuals en echte blokken (geluid + particle verschil). Complex door display-sync en leesbaarheid, maar thematisch sterk.

**Toets in boss:** platen cirkelen, tussenplatforms breken (3 s vooraf), lage zwaartekracht, midden krimpt = ideeën 1, 3, 4.

---

## 6. Toepassing op het huidige uitgangspunt

- Het voorlopige punt "kort voorhof, geen vallen of mobs (de tocht is de uitdaging)" lijkt na de gebruikersfeedback te verwijderen: de tocht naar de tempel is een **buitenervaring**, het gevoel van "dungeon" ontstaat **binnen** de tempel. Optie: **voorhof (aanleren)** → **tussenzalen (variëren)** → **poortkamer (combineren)** → **arena**.
- Een natuurlijke indeling per grens: **3 puzzelkamers + 1 gevarenkamer + poort**, elk met een element-mechaniek (voor lengte ~5–10 min); de leerboog zit in de volgorde van de ideeën hierboven.
- **Poort-gevoel:** de laatste kamer voor de arena is een "zegelkamer": de 4 zegelsokkels (reeds besloten) worden hier **gebruikt als eindpuzzel**, niet alleen als gevecht-trigger. Optie: pas na het oplossen van de dungeon kun je de sleutelmaterialen in sokkels plaatsen.
- **Multiplayer-model (keuze nodig):** gedeelde dungeon-staat (iedereen in dezelfde instantie ziet hetzelfde) vs. per-speler-staat. Per-speler is vriendelijker bij sterk uiteenlopende speeltijden, maar complexer (alle blokken moeten per speler gerenderd worden, wat in MC niet kan zonder packet-trucs). **Aanbeveling:** gedeeld, met per-speler-vlag alleen voor het resultaat.

---

## 7. Risico's en haalbaarheid in MC 1.21.1

| Risico | Impact | Mitigatie |
|---|---|---|
| Display-entities zonder collision | Platforms voelen "vloeiend" maar spelers zakken erdoor | Echte blokken voor collision; display alleen als sfeerlaag, of onzichtbare shulker/`Interaction`-hacks (fragiel) |
| Veel BlockEntity-ticks | TPS-verlies | Event-gedreven state; sluimer-state als geen speler binnen radius |
| Client-fog sync | Server/clientverschillen, serverhost met veel spelers | Sync alleen *state* (niet frames); client rendert, server beslist |
| `gravity`-attribuut blijft hangen | Speler blijft "licht" na uitloggen | Attribuutmodifier **tijdelijk** en met expliciete verwijdering bij `PlayerLoggedOut`, dood, kamer verlaten, server stop |
| Batch-blokwissels (rijzend water, platforms) | Tick-spike | Spreiden over ticks (N blokken per tick), chunk-delta efficiënt versturen |
| Fluid-spreiding | Onbedoeld vloeien in dungeon | Eigen statische vloeistofblokken, of source blokken met `FLOWING` geblokkeerd; of "watermarker" als eigen blok met watertextuur (placeholder) |
| Tempelbescherming te grof | Puzzels kunnen niet werken door eigen mechanieken (platforms) | Bescherming werkt op **spelergedrag**; interne puzzel-wijzigingen lopen via de engine met eigen API-pad (bypass flag) |
| Procedureel genereren van puzzels | Onoplosbare puzzels | Puzzels uit **templates met bewezen oplossing**, parameters seed-deterministisch; **solver-check** in `runData`/test tijdens generatie |
| Onduidelijkheid (spelers weten niet wat interactief is) | Frustratie | Consistente visuele taal (runenglans voor interactief), geluid op hover/gebruik |
| Hardcore-spelers | Itemverlies bij dood | Vallen veroorzaken geen dood (HP-vloer of uitworp) |

---

## 8. Open vragen voor de sparring

1. **Hoe lang moet een dungeon duren?** (5 min / 15 min / 30+ min) en **hoeveel kamers** per grens?
2. **Gedeelde of per-speler puzzelstaat?** Wat gebeurt er met speler B als speler A de dungeon al deels oploste? Reset-timer of blijvend?
3. **Mag een val schade doen** (en hoeveel), of altijd alleen uitworp/checkpoint? Mag er hardcore-dood optreden?
4. **Zijn er mobs in de dungeon** (en zo ja welke: thematische bewakers, geen Nightmares) of puur puzzels + gevaren?
5. **Moeten de 4 zegelsokkels eindpuzzel worden** (in de dungeon) of blijven ze arena-ritueel?
6. **Hoe belangrijk is puzzel-herhaalbaarheid** (voor herbevechten, helpen van anderen)? Skippen na eerste keer, of altijd opnieuw?
7. **Mag er een kleine hoeveelheid tekst/lore** in de dungeon (runen, murals) als hint, of strikt wortelloos aanleren?
8. **Welke ideeën zijn must-have** per grens (aanbeveling: het S/M-idee 1–3 per grens) en welke L-ideeën zijn bonus?
9. **Gravity-attribuut in de dungeon** (grens 4→5): akkoord om dit buiten het bossgevecht te gebruiken?
10. **Solver-validatie bij generatie:** wil je een automatische oplosbaarheids-check in de generator (extra werk, veel veiliger)?

---

## 9. Bronnenlijst (niet opnieuw geverifieerd in deze sessie)

- Mark Brown, *Game Maker's Toolkit* (YouTube): o.a. "How Zelda Dungeons Work", "Boss Keys"-serie.
- Valve: Portal / Portal 2 developer commentary; GDC-praatjes over Portal-level- en puzzelontwerp.
- Croteam: *The Talos Principle* interviews/postmortems (Game Developer / Gamasutra).
- Ernest Adams, *The Designer's Notebook* (Gamasutra-column).
- Jonathan Blow: lezingen over puzzelontwerp (*Braid*, *The Witness*).
- Hypixel Skyblock Wiki — "Dungeon Puzzles" (wiki.hypixel.net).
- Minecraft Wiki — "Trial Chambers", "Trial Spawner", "Vault" (minecraft.wiki).
- NeoForge docs (docs.neoforged.net) — events (`BlockEvent`, `ExplosionEvent`, `EntityTeleportEvent`, `PistonEvent`), `SavedData`, attachments, payloads.

---

## 10. Verificatie van bronnen (2026-12-09, via WebSearch; pagina's zelf niet geopend)

Alleen zoekresultaat-samenvattingen zijn gelezen, geen volledige pagina's of video's. Dit is dus zwakker dan "bron gelezen".

| Claim | Status | Toelichting / URL |
|---|---|---|
| GMTK *Boss Keys* is een Zelda-dungeonanalyse per spel (ALttP, Link's Awakening, OoT, TP, ALBW, SS, MM, Oracle, Zelda II) | **[bron, bevestigd via zoekresultaten]** | Ondertitelpagina's: https://amara.org/v/C3BF1 (OoT), https://amara.org/v/C3BF5 (ALttP); achtergrond: https://www.zeldadungeon.net/?p=24248 |
| "Hub and spoke"-dungeonlayout besproken door GMTK | **[bron, indirect]** | https://www.zeldadungeon.net/check-out-this-video-exploring-the-zelda-series-puzzle-box-dungeons/ |
| Mijn stelling "kernitem: aanleren, variëren, baas toetst" | **[afleiding]**, niet letterlijk in de gevonden samenvattingen; de video's zelf niet bekeken | |
| Vaults: één opening per speler per vault; activering binnen 4 blokken; sleutel wordt verbruikt; ominous vaults bestaan | **[bron, secundair]** (G-Portal-gids) | https://www.g-portal.com/wiki/en/minecraft-trial-chamber/ ; officieel: https://www.minecraft.net/en-us/article/vault (inhoud niet gelezen) |
| Limiet van 128 spelers per vault in de claim-lijst | **[bron, secundair]** (feedback-post) | https://feedback.minecraft.net/hc/en-us/community/posts/23643626960141-Let-s-talk-about-Vaults?page=4 |
| Trial spawners schalen met aantal spelers | **[niet geverifieerd]** in deze ronde; de wiki-pagina https://minecraft.wiki/w/trial_chamber gaf alleen een structuurlijst | blijft kennis uit eerdere bronnen; controleer op de Trial Spawner-wikipagina |
| Hypixel Skyblock-wiki heeft een pagina "Dungeon Puzzle Rooms" met per puzzel vloer, beschrijving en of hij kan falen; puzzelstatus staat in het tabmenu; falen wordt aan een speler toegeschreven; Quiz-puzzel vanaf vloer 4; puzzels geven altijd blessing V; Master Mode-score telt gefaalde puzzels | **[bron]** | https://hypixelskyblock.minecraft.wiki/w/Dungeon_Puzzle_Rooms , https://hypixelskyblock.minecraft.wiki/w/Dungeon_Blessing , https://hypixelskyblock.minecraft.wiki/w/Master_Mode (wiki verhuisd van Fandom op 2026-04-20). **Let op:** mijn eerdere puzzelnamen (Three Weirdos, Blaze, Water Board, Tic Tac Toe, Boulder, Teleport Maze, Creeper Beams, Ice Path, Quiz) zijn niet allemaal in deze ronde bevestigd; alleen Quiz is bevestigd. De rest is **[niet geverifieerd]** |
| Mijn oordeel "snel, één regel, spoilers via wiki" | **[afleiding]** | |
| Display-entities (`block_display`, `item_display`, `text_display`) bestaan sinds Java 1.19.4; Java-only; zonder NBT onzichtbaar; block_display toont de meeste blokken via `block_state`, behalve vloeistoffen; geen hitbox in F3+B | **[bron, wiki-samenvatting]** | https://minecraft.wiki/w/Item_display , https://minecraft.fandom.com/wiki/Display , snapshot 23w06a: https://feedback.minecraft.net/hc/en-us/articles/12944917768589-Minecraft-Java-Edition-Snapshot-23w06a |
| "Display-entities hebben geen collision" (hoofdstuk 3) | **[afleiding]**, consistent met het ontbreken van een hitbox in F3+B, maar niet expliciet bevestigd | testen in prototype |
| `Interaction`-entity als klikbare hitbox, en onzichtbare shulker als collision-truc | **[niet geverifieerd]**; de Interaction-pagina is niet gevonden/gelezen | controleer https://minecraft.wiki/w/Interaction |
| NeoForge-eventnamen (`BlockEvent.BreakEvent`, `ExplosionEvent.Detonate`, `EntityTeleportEvent`, `PistonEvent` ...) | **[niet geverifieerd]** in deze ronde | controleer tegen de NeoForge 21.1-javadoc voor je ze vastlegt |

**Gevolg voor de inhoud:** niets in de ideeën hangt af van de ongeverifieerde claims, maar twee dingen moeten in een prototype
vóór het ontwerp vastligt: (1) collision van platforms (echte blokken versus display), (2) de exacte NeoForge-events voor
tempelbescherming en teleport-blokkade.
