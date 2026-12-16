# De Onderkerk — routegids (teststop D, ronde 2)

Scope: `structures`. Opgesteld 2026-12-16 naar aanleiding van de teststop-feedback van 2026-12-10: *"hoe kom ik door de veil
mist en wat is onder de dungeon arena, ik snap niet hoe ik door de dungeon moet."*

**Status: fase 2 (2026-12-16).** Route gereconstrueerd uit de code en de plannen, daarna per stap bekeken (teleport + screenshot, niet gelopen) in een nieuwe wereld op main
`0dd07835` (seed 20260930, wereld `teststop-d2-prep`, dedicated server + 1 client). Screenshots op ooghoogte staan in
`shots/teststop-d2/` (`contactvel.jpg` = alles op één blad; `kaart_*.png` = plankaarten van deze wereld). Genomen in **creative**
(spectators krijgen geen dungeonmist), helderheid 50 %, overdag; `11` en `26` in survival. Wat **niet** is gedaan staat in §7.

**Deze wereld.** Sluierklooster op **316 93 −1445**, voorkant naar het westen. Looprichting klopt (`/ca ring`): geul
272 96 −1447 = ring 1, **−38**; arena 308 93 −1445 = ring 1, **−18**; boog 316 100 −1486 = ring 2, **+24**.

Coördinaten in de gids zijn **lokaal** (`VeilDungeonLayout`): +z = voorkant (klokkentoren), −x = ring 2-oever, +x = ring 1-oever,
y 0 = de hofvloer. In deze wereld: **wereld = (316 − z, 93 + y, −1445 + x)**. Links/rechts zijn gezien in de looprichting.

| Plek | Wereld (deze seed) |
|---|---|
| Duikermond | 272 96 −1447 |
| Voor het valhek | 286 93 −1445 |
| Onderkerk, binnenkomst | 305 73 −1455 |
| Vóór de kapitteldeur (start miniboss) | 324 73 −1427 |
| Mistpoort | 303 73 −1432 |
| Poorthuis (haard, hendel) | 291 93 −1445 |
| Sluierpoort (binnenkant) | 316 93 −1467 |
| Voet van de aardverschuiving (ring 2-kant) | ~334 99 −1491 |

## 1. De twee vragen, kort

**"Hoe kom ik door de mist?"** De witte wand in de onderkerk is de **mistpoort**. Die lost pas op als **De Eerste
Lantaarndrager** (de miniboss in de kapittelzaal) verslagen is. Hij verschijnt alleen voor een speler in **survival of
adventure** en niet op Vredig. In creative gebeurt er dus niets en blijft de mist dicht; dat was de situatie bij ronde 1.
Zonder gevecht testen: `/ca dungeon flag the_veil_warden miniboss.lanternbearer.dead on true`.

**"Wat is er onder de arena?"** Drie lagen, zonder verbinding met het hof:

| Hoogte | Wat | Wanneer zie je het |
|---|---|---|
| y 0 | het hof (arena, 39 × 39) met het beeld en de vier sokkels | via het poorthuis |
| y −7 | de oude rivierbedding onder de middenstrook (9 × 31) | alleen in fase 3 van het gevecht: de strook stort in, je valt 6 diep, aan beide einden treden omhoog |
| y −12…−9 | ≥ 4 blokken rots | nooit |
| y −20 | **de onderkerk** (31 × 23, 7 hoog), recht onder het hof; de middenzuil staat onder de sokkel van het beeld. Oostelijk de kapittelzaal (onder de lantaarnkapel), westelijk het knekelhuis (onder de aardverschuiving) | via de duiker |
| y −35 | de **mistbron** (Ø 17), onder de klokkentoren en de voorpoort; daaruit klimt de torentrap naar het poorthuis | via de mistpoort |

Je kunt niet van het hof naar de onderkerk of andersom: er zijn geen roosters of trappen tussen (de roosters uit het concept
zijn bewust niet gebouwd, `D5.md` §6). De enige weg naar het hof loopt onderdoor: duiker → onderkerk → mistbron → torentrap →
poorthuis → binnenpoort.

## 2. Kaart (schematisch)

```
 Boven = voorkant (+z, de geul waar je vandaan komt). Links = ring 2 (−x), rechts = ring 1 (+x).

                         GEUL (bodem y +3)
                           [D]  duikermond (−2, +44), witte pluim erboven
                            |   10 treden omlaag (4 open, dan het portaal)
              +-------------+   bordes y −6: broeder 1
              |  bocht naar links
              |  lange trap, 16 treden       ====[ VALHEK z +28 ]====   <- dicht; van binnen open met de hendel
              o  kijkgat (rooster)              POORTHUIS y 0: haard, hendel, torenklim
              |                              (   MISTBRON y −35   )
              |                              (  torentrap in het  )<--- font-deur
              |                              (  midden, 32 omhoog )      |
              |                                                        mist-trap (wentel, 15 omlaag)
   +----------+----L------------L--------------[M]---+     M = mistpoort (dicht tot de Lantaarndrager valt)
   |        |                                         |
   | KNEKEL-|        ONDERKERK  y −20                 |
   | HUIS   |             [zuil + lege nis]           |
   | (val,  =                                         =K===[  KAPITTELZAAL  y −20  ]   K = kapitteldeur
   |  kist) |                                         |    [  L   miniboss    L   ]       (2 lampen tegelijk)
   +--------+------L------------L---------------------+
                                                             L = sluierlamp (4 in de onderkerk, 2 in het kapittel)

 Daarboven, op hofhoogte:   POORTHUIS -> binnenpoort -> HOF (arena) -> na de zege: SLUIERPOORT in de linkermuur
                            -> oevertrap naar links omhoog -> uitzichtboog -> ring 2
```

## 3. Spelersgids (leg deze naast je)

Speel in **survival**, niet op Vredig. Doel: 8–12 minuten tot aan het hof.

1. **Zoek de toren en de witte pluim.** De klokkentoren steekt boven de vlakte uit; in de geul ervoor stijgt een witte
   mistpluim op. Loop de geul in en naar de toren toe. *(shots 00–03)*
2. **Het valhek is dicht.** Door de tralies zie je het poorthuis, het hof en het slapende beeld. Hier kun je niets openen: de
   hendel zit aan de binnenkant. *(04)*
3. **De ingang is de duiker, onder de pluim.** Loop van het valhek ~16 blokken terug de geul in, iets links van het midden als
   je naar de toren kijkt. Een open trap met een laag boogportaal leidt de grond in, richting de toren. *(05–09)*
   **In deze wereld (main `0dd07835`) staat de mond 3 blokken boven de geulbodem** en kom je er van voren niet in: loop
   vanaf het valhek over het getrapte dak van de duiker omhoog en stap van bovenaf de open trap in. Fix onderweg
   (`f4/stair-headroom`).
4. **Duiker.** Tien treden omlaag naar een bordes. Daar verschijnt één gesluierde broeder als mistwolk: je slagen gaan er
   doorheen. Niet blijven vechten; ga links en dan de lange trap af (16 treden). Halverwege rechts een nis met een rooster in
   de vloer: je kijkt in de mistbron, waar je later komt. *(10–13)*
5. **Onderkerk (de hub).** Je komt binnen door de muur aan de voorkant, links van het midden. Een lage zuilenhal in mist.
   Er komen twee golven van twee broeders. Het is er erg donker. *(14)*
6. **Steek de sluierlampen aan** (rechtsklik; een item in je hand mag). Ze staan in nissen op kniehoogte: twee in de muur
   waar je doorheen kwam (de dichtstbijzijnde ~5 blokken rechts van de deur, de tweede 10 verder) en twee in de muur
   ertegenover. Een lamp brandt 30 seconden en flakkert dan 3 seconden. Binnen 5 blokken van een brandende lamp zijn
   broeders vast en kun je ze raken. *(15, 22)*
7. **Twee lampen tegelijk aan = de kapitteldeur opent.** Die deur is een gladde donkere plaat aan het eind van een korte gang
   in de **rechtermuur** (gezien bij binnenkomst), achterin de hal. Hij zakt in de vloer en blijft voorgoed open. (De opening
   in de linkermuur ertegenover is het knekelhuis: een zijkamer met een kist; let op de gebarsten vloer in het midden, die
   stort na 2 seconden in.) *(17–20, 23)*
8. **Kapittelzaal: De Eerste Lantaarndrager.** Hij verschijnt als je binnenkomt (witte balk). Steek de twee lampen van de
   zaal aan (één in de linkermuur, één in de rechtermuur). Hij is alleen te raken binnen 5 blokken van een brandende lamp.
   Hij houdt afstand en heft zijn lantaarn: een stijgende toon, dan een flits die je verblindt als je hem ziet. Ga achter een
   zuil staan; dan loopt hij om de zuil heen naar je toe, het lamplicht in. Buiten het licht zie je alleen
   zijn zwevende lantaarn. *(24–26)*
9. **Na zijn dood** zweeft zijn licht naar de middenzuil van de onderkerk. Alle lampen daar branden nu blijvend en de
   **mistpoort lost op**. Die poort zit in dezelfde muur als waar je binnenkwam, maar helemaal aan de andere (rechter, ring
   1-)kant. *(21, 27, 28)*
10. **Mistbron.** Door de mistpoort een wenteltrap af en een korte gang door. Een ronde hal, zicht ~4 blokken; in het midden
    staat de torentrap. Elke ~20 seconden **ademt de bron**: mist trekt naar het midden, gerommel, één klokslag, en 3
    seconden later een witte golf (blind en traag, geen schade). Veilig: op de vier verhogingen of op de torentrap. De twee
    broeders hier kun je niet raken (er is geen lamp): doorlopen. In deze wereld staat er een stomp van 2 hoog links in de
    deuropening (fix onderweg): loop er rechts langs. *(29–32)*
11. **Torentrap.** De voet zit aan de **overkant** van waar je binnenkomt (de kant van de geul). Klim tegen de klok in, vier
    slagen omhoog. Onderweg ontwaakt een beeld in een nis. *(33–35)*
12. **Poorthuis.** Je komt boven in het poorthuis, achter het valhek. De **zegelhaard** gaat vanzelf aan: hier respawn je.
    Trek de **hendel** naast het valhek: het hek schuift omhoog en de korte weg naar de geul is voorgoed open. De smalle
    wenteltrap in de hoek gaat naar het torenvenster: een eerste blik op ring 2. *(36–38)*
13. **Het hof (de arena).** Door de binnenpoort. Het beeld ontwaakt pas als op alle vier de sokkels een **zielkristal** ligt
    (uit de Nether van ring 1). Zonder kristallen testen: `/ca warden wake the_veil_warden`. *(39, 40)*
14. **Na de zege** schuift de **Sluierpoort** open: midden in de linkermuur van het hof (gezien vanaf de binnenpoort). Daar
    achter klimt de oevertrap naar het land van ring 2, en dan over een lage rug door de uitzichtboog. *(41–46)*

**Testhulp.** `/ca dungeon tp the_veil_warden <geul|duiker|onderkerk|knekelhuis|kapittel|bron|torenvoet|poorthuis|arena|uitgang>`,
`/ca dungeon state`, `/ca dungeon flag the_veil_warden <kapittel.open|miniboss.lanternbearer.dead|lever.poorthuis> on true`,
`/ca dungeon reset the_veil_warden`, `/ca ring` (welke ring, afstand tot de grens).

## 4. Per stap: hoe weet de speler dit zonder uitleg?

Inschatting uit de code, waar een shotnummer staat bijgesteld op wat de wereld liet zien. De testclient staat op helderheid
50 %; met een hogere helderheid is de onderkerk minder zwart, de verhoudingen blijven.

| # | Wat de speler moet ontdekken | Aanwijzing die er nu is | Inschatting |
|---|---|---|---|
| 1 | Hier is iets; ga erheen | Toren (33 boven het hof, ~19 boven het land); witte pluim van 33 hoog, dag en nacht met zwakke gloed. De pluim bestaat alleen binnen 128 blokken van de dungeon (`syncRange`). | **goed** in open land, **zwak** vanaf de ring 1-oever hier: bamboejungle tot aan de rand, je ziet de toren pas op de oever zelf (shots 01, 02). Vinden van de tempel zelf is werk voor het bewakerskompas (fase 5). |
| 2 | Het valhek gaat van buiten niet open | Tralies, geen hendel of sleutelgat aan de buitenkant; mist stroomt eronderdoor; zicht op het beeld ("eerst zien, later bereiken"). | **matig** (shot 04): je ziet dát het dicht is en het beeld erachter, niet dat er een andere weg is. Niets wijst van het valhek naar de duiker. |
| 3 | De duiker is de ingang | De pluim staat precies boven de duikermond (3 × 3 kolom). De mond is een trapgat van 5 breed met een boogportaal dat 2–3 blokken boven de bedding uitsteekt. Wie door de kloof van voren komt, loopt er recht op af. | **zwak** (bevestigd). Vanaf het valhek (shot 05) zie je een getrapte steenhoop met de pluim erboven, geen opening. Van voren (06, 07) in deze wereld een dichte muur van 3 hoog: de mond hangt boven de bedding (bug, fix onderweg). Het trapgat zie je pas van opzij of van bovenaf (08). De pluim zegt "hier komt mist uit", niet "hier ga je in". |
| 4a | De broeder in de duiker is niet te raken zonder licht | Je slag geeft een wolkje en een vleugelslag-geluid; de broeder is een mistwolk. | **zwak**: het concept (A6) zet hier **één sluierlamp in de bocht** om de regel te leren ("licht maakt vast"). Die lamp is niet gebouwd: de eerste lamp staat pas in de onderkerk. De eerste ontmoeting is dus een onzichtbare, onraakbare vijand die wél slaat (5 schade, wel aangekondigd met gloed). Bevestigd in survival (shot 11): je ziet alleen twee zielvlammetjes in een lege gang. |
| 4b | Verder omlaag via het bordes links | Het bordes is een doodlopende gang van 12 lang met één trapgat; plafondlicht in het midden. | **goed** (één weg). |
| 4c | Het kijkgat | Nis van 3 diep rechts van de trap, rooster in de vloer. | **zwak** (shot 13): een donkere nis, het rooster valt niet op en eronder zie je niets. Optioneel, niet nodig voor de route. |
| 5 | De onderkerk is een hub met drie uitgangen | Zuilenrijen; zicht 10 blokken in een hal van 31 × 23. Bij binnenkomst zie je geen van de drie uitgangen (kapitteldeur 30 blokken schuin weg, mistpoort 23 blokken rechts in dezelfde muur, knekelhuis 20 blokken). | **zwak** (shot 14): bijna zwart, alleen de bogen tekenen zich af tegen de mist. Je moet de hal aflopen om te weten wat er is. |
| 6a | Er zijn lampen en je kunt ze aansteken | Lamp in een nis met boogje, zwakke gloed (licht 2) als hij uit is. De dichtstbijzijnde staat ~5 blokken rechts van de deur in de muur **achter** je. | **geen tot zwak** (shot 15): een lamp die uit is, is op 5 blokken niet van de muur te onderscheiden. Geen eerdere les (zie 4a), buiten je kijkrichting, geen tekst, geen prompt. |
| 6b | Licht maakt broeders raakbaar | Broeder wordt zichtbaar (witte as) binnen 5 blokken van een brandende lamp; mist wordt dunner als er lampen branden. | **matig** zodra je een lamp hebt gevonden; daarvóór geen aanwijzing. |
| 7a | Twee lampen tegelijk openen een deur | Geen. Er is geen symbool, geen verband tussen lampen en deur, geen teller. | **geen**. |
| 7b | De kapitteldeur is een deur | Een gladde plaat van gepolijst diepsteen (3 × 4) aan het eind van een gang van ~8; geen kozijn-symbool, geen kier, geen licht. | **zwak** (shots 19, 20): een donker vlak aan het eind van een donkere gang; leest als doodlopend. |
| 7c | De deur is opengegaan | De deur zakt in 1,5 s met geluid, maar op 17 blokken (achterste lampen) tot 27 blokken (voorste lampen) van waar je staat, bij zicht 10–13: buiten zicht (shot 22: met twee lampen aan zie je de gang naar de deur niet). Gehoor niet gemeten. | **zwak**. |
| 8a | De Lantaarndrager is alleen in lamplicht te raken | Zelfde regel als de broeders; twee lampnissen in de zaal. Hij verschijnt midden in de zaal, **buiten** beide lichtcirkels, en blijft op 8–10 blokken staan zodra hij je ziet. | **matig tot zwak**: je moet zelf bedenken dat je hem het licht in lokt door uit zicht te gaan. |
| 8b | Flits ontwijken achter een zuil | Lantaarn omhoog, gloed, stijgende toon (1 s); zes zuilen. | **goed** (geleerd na één flits). |
| 9a | Zijn dood opent iets | Zijn licht zweeft (3 s, zielvlammen) door de deur naar de middenzuil; de lege nis daar krijgt een brandende lamp; alle lampen blijvend aan; mist dunner (zicht ~17). | **matig**: het licht wijst naar de **middenzuil**, niet naar de mistpoort. |
| 9b | De mistpoort is nu open en dáár moet je heen | De poort lost op met wolkjes, 17 blokken van de middenzuil, ~20 van de kapitteldeur. Wie hem eerder dicht zag, weet waar hij zit; wie hem nog niet zag, moet zoeken. | **matig**. |
| 9c | De mistpoort was eerder een slot (en geen muur of decor) | Doorschijnend blok met mistdeeltjes; je botst ertegen. | **matig**: leest als "hier kan ik (nog) niet door", maar niets zegt waarmee. |
| 10a | De adem ontwijk je op een verhoging | 3 s waarschuwing (mist naar het midden, gerommel, klokslag). Vier verhogingen van 3 × 3. | **matig**: bij zicht 4 zie je de verhogingen niet vanaf de deur; dat ze veilig zijn leer je door erop te staan als de golf komt. Geen schade, dus de straf is mild. |
| 10b | De weg verder is de trap in het midden, voet aan de overkant | De trap staat vrij in het midden, maar de voet zit aan de zuidkant; je komt in het noordoosten binnen en moet een halve ronde om de trap heen, met zicht 4. | **zwak** (shots 30–33): in de bron zie je de eigen voeten en verder grijs. De deuropening is in deze wereld bovendien half versperd door een stomp van de noordoostelijke verhoging (bug, fix onderweg). |
| 11 | Omhoog blijven klimmen | Eén trap, mist stijgt mee omhoog, zicht 8. | **goed**. |
| 12a | De hendel opent het valhek | Vanilla hendel op de muur naast het valhek; het poorthuis is klein (9 × 4). | **goed**. |
| 12b | De haard is je checkpoint | Gaat vanzelf aan met geluid, zielvlammen en een melding op de actiebalk. | **goed**. |
| 12c | De torenklim (glimp van ring 2) | Smal trapgat in de westhoek, naast haard en hendel. | **matig** (shots 36, 38): optioneel en onopvallend; boven zie je door de tralies een strook oranje land. |
| 13 | Vier zielkristallen wekken het beeld | Vier sokkels rond het beeld; geen aanwijzing in de dungeon wat erin moet. | **geen** in de dungeon zelf; hoort bij fase 5 (quests/lore). Wie zonder kristallen komt, loopt hier vast en kan alleen terug door het valhek. |
| 14 | Na de zege is er een nieuwe poort | De Sluierpoort (tralies) zit in de westgalerij en schuift in 2,5 s omhoog zodra de arena tot rust is; daarachter de oevertrap. | **goed** (shots 41, 42): door de tralies zie je het oranje van ring 2 en na het openen de oevertrap; de enige poort met kleur erachter. Het openen zelf is niet bekeken. |

## 5. Bevindingen vindbaarheid

Per knelpunt: wat de speler mist, voorstellen met hun consequentie, en mijn aanbeveling. **Niets hiervan is gebouwd of
besloten**: dit is de lijst voor de sparring (CLAUDE.md §3). Alle voorstellen zijn server-side worldgen of blokken, tenzij
"client" erbij staat; geen van de voorstellen vraagt een nieuwe payload.

### B1. De ingang (valhek → duiker) — shots 04–08
**Mist:** het valhek is de vanzelfsprekende deur en heeft geen antwoord; de duiker ligt 16 blokken achter je en leest vanaf
het valhek als een steenhoop, van voren (nu) als een muur. Alleen de pluim wijst ernaar.

| Voorstel | Complexiteit | Multiplayer | Speelgevoel |
|---|---|---|---|
| a. **Mond als poort:** boog 6 hoog (zoals het concept: 5 × 6), met aan weerszijden een brandend zielkristal, zodat het van voren en van opzij een donkere opening is | S (module `Culvert`) | geen | duidelijke "tweede deur"; iets minder verborgen |
| b. **Pad naar de mond:** de bleke grindstroom in de bedding en een paar plaveistenen lopen naar de duikermond, niet naar het valhek | S (`VeilGully.floor`) | geen | subtiel, past bij "oude rivier verdwijnt de grond in" |
| c. **Mist wordt naar binnen gezogen:** deeltjes die bij de mond de trap af stromen | S–M, client (D6) | geen (client-effect) | sfeervol, maar alleen van dichtbij te lezen |

**Aanbeveling:** a + b. De fix voor de hoogte van de mond (`f4/stair-headroom`) moet er sowieso eerst in; daarna opnieuw kijken.

### B2. De les "licht maakt vast" ontbreekt — shots 10, 11
**Mist:** concept A6 leert de regel met één lamp in de duiker. Die is niet gebouwd; de eerste vijand is onzichtbaar en
onraakbaar zonder dat je kunt ontdekken waarom. Hetzelfde geldt voor de mistbron (2 broeders) en de torenvoet (1): geen lamp,
dus nooit te raken.

| Voorstel | Complexiteit | Multiplayer | Speelgevoel |
|---|---|---|---|
| a. **Eén sluierlamp op het bordes** van de duiker (uit), zoals het concept | S (één plek + mark) | geen | je moet hem nog steeds zelf vinden en aanklikken |
| b. **Die lamp brandt al** als je aankomt en dooft na 30 s: je ziet de broeder vast worden in het licht en weer vervagen, en leert dan zelf aansteken | S–M (lamp start in `lit`; na reset opnieuw) | staat is al gedeeld | sterkste les zonder tekst |
| c. **Geen broeder in de duiker**; de eerste komt pas in de onderkerk bij een lamp | S | geen | korter, maar de leerkamer vervalt |
| d. Mistbron en torenvoet: een lamp op elke verhoging (dan klopt "vechten op de verhogingen") **of** bewust laten als vluchtkamers | M / geen | geen | keuze: vechten of rennen |

**Aanbeveling:** b, en voor d een besluit van de gebruiker (ik neig naar één lamp per verhoging: nu is de bron alleen rennen).

### B3. Lampen vallen niet op, de onderkerk is bijna zwart — shots 14, 15, 16
**Mist:** een lamp die uit is (licht 2) verdwijnt in de donkere mist; de dichtstbijzijnde staat achter je. Wie niet weet dat
er lampen zijn, vindt ze niet.

| Voorstel | Complexiteit | Multiplayer | Speelgevoel |
|---|---|---|---|
| a. **Uit = zwak pulserend kristal** (lichtgevende textuur, af en toe een vonk) | S (`textures`/`blocks`) | geen | lampen worden bakens; iets minder duister |
| b. **Eén lamp in de zichtlijn van de ingang:** nis in de zuil recht voor de duikerdeur | S | geen | de eerste lamp vind je vanzelf |
| c. **Tekst of prompt** bij de eerste lamp | S | geen | breekt "lore strikt visueel" (besluit 37) |

**Aanbeveling:** a + b; c niet.

### B4. Twee lampen → kapitteldeur: geen verband — shots 19, 20, 22, 23
**Mist:** niets zegt dat lampen samen iets openen, de deur lijkt een blinde muur, en hij opent buiten zicht.

| Voorstel | Complexiteit | Multiplayer | Speelgevoel |
|---|---|---|---|
| a. **Twee doffe kristallen in het kozijn** van de deur; elke brandende lamp laat er één oplichten | M (indicatorblokken als mechanisme-uitvoer) | staat via blokken, al gesynct | klassiek en leesbaar: "er moeten er twee aan" |
| b. **Het licht reist:** bij de tweede lamp zweven zielvlammen van beide lampen naar de deur (zoals het licht van de miniboss), plus een zware steenklank die de hele hal vult | S (hergebruik van `VeilDungeonSystem.along`) | server-deeltjes, iedereen ziet het | wijst je de weg op het moment zelf |
| c. **Lichtgoot in de vloer** van elke lamp naar de deur | M–L (veel blokken, palet) | geen | mooi, duur |
| d. **Deur als deur:** kozijn met boog en een gebeeldhouwd vlak in plaats van glad diepsteen | S | geen | leest vóór het openen al als slot |

**Aanbeveling:** a + b + d.

### B5. De hal leest niet als hub; na de miniboss wijst niets naar de mistpoort — shots 14, 21, 27, 28
**Mist:** vanaf de ingang zie je geen uitgang; het licht van de Lantaarndrager stopt bij de middenzuil.

| Voorstel | Complexiteit | Multiplayer | Speelgevoel |
|---|---|---|---|
| a. **Het licht zweeft door** van de middenzuil naar de mistpoort en lost die zichtbaar op | S (pad verlengen) | server-deeltjes | de beloning wijst de weg |
| b. **Accentband in de vloer** van deur naar deur (ingang → middenzuil → drie uitgangen) | S (`PillaredVault`) | geen | subtiele wegwijzer |
| c. **Zicht 10 → 14** in de onderkerk | S (regio-dichtheid) | geen | minder beklemmend; raakt besluit D6 |

**Aanbeveling:** a + b; c aan de gebruiker.

### B6. Mistbron: de trapvoet zit aan de overkant — shots 30–33
**Mist:** je komt in het noordoosten binnen, de trap begint in het zuiden, zicht 4.

| Voorstel | Complexiteit | Multiplayer | Speelgevoel |
|---|---|---|---|
| a. **Licht bij de trapvoet:** één vast zielkristal dat door de mist gloeit | S | geen | baken zonder de mist dunner te maken |
| b. **Trapvoet naar de deurzijde draaien** | M (wenteltrap en bordes hangen samen; stairs-werk) | geen | kortste weg, maar je mist de ronde door de bron |
| c. **Zicht 4 → 6** | S | geen | minder "blind", raakt besluit D6 |

**Aanbeveling:** a.

### B7. Buiten de dungeon: zielkristallen
Niets in de dungeon vertelt dat de sokkels vier zielkristallen uit de Nether vragen. Dat is werk voor fase 5 (quests, lore);
staat in de backlog onder `progression`. Voor de teststop: `/ca warden wake the_veil_warden`.

## 6. Bugs en route-fouten (ook in `docs/backlog.md`)

| # | Wat | Waar (wereld) | Shot | Status |
|---|---|---|---|---|
| 1 | **De dungeon is over te slaan.** De aardverschuiving aan de ring 2-kant is een helling van het land (lokaal y +3…+7) tot op de bovengalerij (y +6) en hoger; van de galerij is het 6 blokken omlaag het hof in (3 schade). In het hof staat de binnenpoort open naar het poorthuis met hendel en haard. Hoogteprofiel gemeten langs lokaal z −18: 3, 6, 6, 7, 9, 10, 11, 13, 13, 13, 13, 12, 9, 6, hof 0 (x −46 → −18, per 2 blokken). Niet fysiek gelopen (de client kan niet lopen via de tooling), wel uit profiel en beeld; `31-concepten` §0 noemt het als feit. | 334 99 −1491 → 334 99 −1465 → hof | 47–49 | **open**, ontwerpkeuze: (a, aanbevolen) de aardverschuiving binnen de muur weg en de muurkroon daar ≥ 4 boven de helling; (b) laten als sluiproute; (c) binnenpoort dicht tot de haard brandt (risico: opgesloten in het hof) |
| 2 | Duikermond hangt 3 blokken boven de geulbodem: van voren een muur, alleen via het dak van de duiker te bereiken | 272 96 −1447 | 06–08 | fix onderweg (`f4/stair-headroom`, nog niet op main) |
| 3 | De brondeur loopt door de noordoostelijke verhoging van de mistbron: een stomp van 2 hoog in de deuropening | ~297 58 −1440 | 30 | open ontwerppunt, niet gebouwd: opties a–c in `D5.md` ("Open punt"); `f4/stair-headroom` maakt alleen de brondeur 4 hoog |
| 4 | Geen sluierlamp in de duiker (afwijking van concept A6); zie B2 | 283 87 −1454 | 10, 11 | open, sparring |

## 7. Niet gedaan of anders gedaan
- **Niet zelf door de dungeon gelopen.** De tooling kan de client teleporteren, klikken en fotograferen, niet laten lopen.
  Elke stap is dus een teleport naar de plek waar de speler staat. Trappen zijn gefotografeerd, niet belopen.
- **Geen gevechten gespeeld.** In survival gecontroleerd dat de broeder in de duiker en de Lantaarndrager (met twee opgeroepen
  broeders) verschijnen; de mistpoort, kapitteldeur en Sluierpoort zijn voor de foto's met `/ca dungeon flag` en door twee
  lampen te zetten geopend. De adem van de bron, de knekelvloer en de hendel zijn niet uitgeprobeerd.
- **Trappen:** gefotografeerd zijn duikertrap (09, 12), mist-trap (29, alleen de kop), torenvoet-bordes met de drie treden (35),
  oevertrap (43) en boogramp (44). Niet apart: de platformtreden, de torenklim zelf (alleen het venster, 38) en de put in het
  knekelhuis.
- **Geluid** is niet beoordeeld (of je de kapitteldeur hoort openen, de wind, de druppels).
- **Pluim en kniemist van ver:** de luchtfoto's (00, 47) zijn in spectator genomen en tonen dus geen mist.
- Tijdens de wandeling bleven twee F2-screenshots bij het valhek 3 minuten uit, daarna werkte het weer; oorzaak niet gevonden
  (de client rendert door; backlog `infra`).
- De wandeling heeft vlaggen blijvend gezet. De wereld `teststop-d2-prep` is daarna **opnieuw gemaakt** (zelfde seed, zelfde
  plek 316 93 −1445) en staat schoon klaar; de omgeving van de tempel is daarin nog niet gegenereerd.
