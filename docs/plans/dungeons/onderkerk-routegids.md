# De Onderkerk — routegids (teststop D, ronde 2)

Scope: `structures`. Opgesteld 2026-12-16 naar aanleiding van de teststop-feedback van 2026-12-10: *"hoe kom ik door de veil
mist en wat is onder de dungeon arena, ik snap niet hoe ik door de dungeon moet."*

**Status: fase 1.** Alles hieronder is gereconstrueerd uit de code (`dungeon/veil/*`, `temple/veil/*`, `entity/dungeon/*`) en de
plannen (`D5.md`, `D7.md`, `31-concepten-grens-1-2.md` concept A). Het is nog **niet in een wereld nagelopen**: screenshots,
wereldcoördinaten en de sectie "Bevindingen vindbaarheid" (met voorstellen) komen in fase 2, in een nieuwe wereld na de
looprichting-fix. Waar de code iets niet met zekerheid zegt, staat *(nalopen)*.

Coördinaten zijn **lokaal** (`VeilDungeonLayout`): +z = voorkant (klokkentoren), −x = ring 2-oever, +x = ring 1-oever, y 0 = de
hofvloer. Links/rechts in de gids zijn gezien in de looprichting.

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
   mistpluim op. Loop de geul in en naar de toren toe.
2. **Het valhek is dicht.** Door de tralies zie je het poorthuis, het hof en het slapende beeld. Hier kun je niets openen: de
   hendel zit aan de binnenkant.
3. **De ingang is de duiker, onder de pluim.** Loop van het valhek ~16 blokken terug de geul in, iets links van het midden als
   je naar de toren kijkt. Een open trap met een laag boogportaal leidt de grond in, richting de toren.
4. **Duiker.** Tien treden omlaag naar een bordes. Daar verschijnt één gesluierde broeder als mistwolk: je slagen gaan er
   doorheen. Niet blijven vechten; ga links en dan de lange trap af (16 treden). Halverwege rechts een nis met een rooster in
   de vloer: je kijkt in de mistbron, waar je later komt.
5. **Onderkerk (de hub).** Je komt binnen door de muur aan de voorkant, links van het midden. Een lage zuilenhal in mist.
   Er komen twee golven van twee broeders.
6. **Steek de sluierlampen aan** (rechtsklik; een item in je hand mag). Ze staan in nissen op kniehoogte: twee in de muur
   waar je doorheen kwam (de dichtstbijzijnde ~5 blokken rechts van de deur, de tweede 10 verder) en twee in de muur
   ertegenover. Een lamp brandt 30 seconden en flakkert dan 3 seconden. Binnen 5 blokken van een brandende lamp zijn
   broeders vast en kun je ze raken.
7. **Twee lampen tegelijk aan = de kapitteldeur opent.** Die deur is een gladde donkere plaat aan het eind van een korte gang
   in de **rechtermuur** (gezien bij binnenkomst), achterin de hal. Hij zakt in de vloer en blijft voorgoed open. (De opening
   in de linkermuur ertegenover is het knekelhuis: een zijkamer met een kist; let op de gebarsten vloer in het midden, die
   stort na 2 seconden in.)
8. **Kapittelzaal: De Eerste Lantaarndrager.** Hij verschijnt als je binnenkomt (witte balk). Steek de twee lampen van de
   zaal aan (één in de linkermuur, één in de rechtermuur). Hij is alleen te raken binnen 5 blokken van een brandende lamp.
   Hij houdt afstand en heft zijn lantaarn: een stijgende toon, dan een flits die je verblindt als je hem ziet. Ga achter een
   zuil staan; dan loopt hij om de zuil heen naar je toe, het lamplicht in.
9. **Na zijn dood** zweeft zijn licht naar de middenzuil van de onderkerk. Alle lampen daar branden nu blijvend en de
   **mistpoort lost op**. Die poort zit in dezelfde muur als waar je binnenkwam, maar helemaal aan de andere (rechter, ring
   1-)kant.
10. **Mistbron.** Door de mistpoort een wenteltrap af en een korte gang door. Een ronde hal, zicht ~4 blokken; in het midden
    staat de torentrap. Elke ~20 seconden **ademt de bron**: mist trekt naar het midden, gerommel, één klokslag, en 3
    seconden later een witte golf (blind en traag, geen schade). Veilig: op de vier verhogingen of op de torentrap. De twee
    broeders hier kun je niet raken (er is geen lamp): doorlopen.
11. **Torentrap.** De voet zit aan de **overkant** van waar je binnenkomt (de kant van de geul). Klim tegen de klok in, vier
    slagen omhoog. Onderweg ontwaakt een beeld in een nis.
12. **Poorthuis.** Je komt boven in het poorthuis, achter het valhek. De **zegelhaard** gaat vanzelf aan: hier respawn je.
    Trek de **hendel** naast het valhek: het hek schuift omhoog en de korte weg naar de geul is voorgoed open. De smalle
    wenteltrap in de hoek gaat naar het torenvenster: een eerste blik op ring 2.
13. **Het hof (de arena).** Door de binnenpoort. Het beeld ontwaakt pas als op alle vier de sokkels een **zielkristal** ligt
    (uit de Nether van ring 1). Zonder kristallen testen: `/ca warden wake the_veil_warden`.
14. **Na de zege** schuift de **Sluierpoort** open: midden in de linkermuur van het hof (gezien vanaf de binnenpoort). Daar
    achter klimt de oevertrap naar het land van ring 2, en dan over een lage rug door de uitzichtboog.

**Testhulp.** `/ca dungeon tp the_veil_warden <geul|duiker|onderkerk|knekelhuis|kapittel|bron|torenvoet|poorthuis|arena|uitgang>`,
`/ca dungeon state`, `/ca dungeon flag the_veil_warden <kapittel.open|miniboss.lanternbearer.dead|lever.poorthuis> on true`,
`/ca dungeon reset the_veil_warden`, `/ca ring` (welke ring, afstand tot de grens).

## 4. Per stap: hoe weet de speler dit zonder uitleg?

Eerlijke inschatting uit de code; "zwak" en "geen" worden in fase 2 met een screenshot op ooghoogte bevestigd of weerlegd.

| # | Wat de speler moet ontdekken | Aanwijzing die er nu is | Inschatting |
|---|---|---|---|
| 1 | Hier is iets; ga erheen | Toren (33 boven het hof, ~19 boven het land); witte pluim van 33 hoog, dag en nacht met zwakke gloed. De pluim bestaat alleen binnen 128 blokken van de dungeon (`syncRange`). | **goed** dichtbij; van verder dan ~130 alleen de toren. Vinden van de tempel zelf is werk voor het bewakerskompas (fase 5). |
| 2 | Het valhek gaat van buiten niet open | Tralies, geen hendel of sleutelgat aan de buitenkant; mist stroomt eronderdoor; zicht op het beeld ("eerst zien, later bereiken"). | **matig**: je ziet dát het dicht is, niet dat er een andere weg is. Niets wijst van het valhek naar de duiker. |
| 3 | De duiker is de ingang | De pluim staat precies boven de duikermond (3 × 3 kolom). De mond is een trapgat van 5 breed met een boogportaal dat 2–3 blokken boven de bedding uitsteekt. Wie door de kloof van voren komt, loopt er recht op af. | **matig**: wie over de oever bij de toren afdaalt, staat mét zijn rug naar de mond en ziet van die kant alleen een laag muurtje onder een mistkolom *(nalopen: wat zie je vanaf het valhek?)*. De pluim zegt "hier komt mist uit", niet "hier ga je in". |
| 4a | De broeder in de duiker is niet te raken zonder licht | Je slag geeft een wolkje en een vleugelslag-geluid; de broeder is een mistwolk. | **zwak**: het concept (A6) zet hier **één sluierlamp in de bocht** om de regel te leren ("licht maakt vast"). Die lamp is niet gebouwd: de eerste lamp staat pas in de onderkerk. De eerste ontmoeting is dus een onzichtbare, onraakbare vijand die wél slaat (5 schade, wel aangekondigd met gloed). |
| 4b | Verder omlaag via het bordes links | Het bordes is een doodlopende gang van 12 lang met één trapgat; plafondlicht in het midden. | **goed** (één weg). |
| 4c | Het kijkgat | Nis van 3 diep rechts van de trap, rooster in de vloer. | **matig**: makkelijk voorbij te lopen, en onder het rooster is het donker en mistig *(nalopen)*. Optioneel, niet nodig voor de route. |
| 5 | De onderkerk is een hub met drie uitgangen | Zuilenrijen; zicht 10 blokken in een hal van 31 × 23. Bij binnenkomst zie je geen van de drie uitgangen (kapitteldeur 30 blokken schuin weg, mistpoort 23 blokken rechts in dezelfde muur, knekelhuis 20 blokken). | **zwak**: je moet de hal aflopen om te weten wat er is. |
| 6a | Er zijn lampen en je kunt ze aansteken | Lamp in een nis met boogje, zwakke gloed (licht 2) als hij uit is. De dichtstbijzijnde staat ~5 blokken rechts van de deur in de muur **achter** je. | **zwak**: geen eerdere les (zie 4a), de lamp trekt de blik niet (licht 2 in mist), en hij staat buiten je kijkrichting. Geen tekst, geen prompt. |
| 6b | Licht maakt broeders raakbaar | Broeder wordt zichtbaar (witte as) binnen 5 blokken van een brandende lamp; mist wordt dunner als er lampen branden. | **matig** zodra je een lamp hebt gevonden; daarvóór geen aanwijzing. |
| 7a | Twee lampen tegelijk openen een deur | Geen. Er is geen symbool, geen verband tussen lampen en deur, geen teller. | **geen**. |
| 7b | De kapitteldeur is een deur | Een gladde plaat van gepolijst diepsteen (3 × 4) aan het eind van een gang van ~8; geen kozijn-symbool, geen kier, geen licht. | **zwak**: leest als doodlopende gang. |
| 7c | De deur is opengegaan | De deur zakt in 1,5 s met geluid, maar op 17 blokken (achterste lampen) tot 27 blokken (voorste lampen) van waar je staat, bij zicht 10–13: buiten zicht en waarschijnlijk buiten gehoor *(nalopen)*. | **zwak**. |
| 8a | De Lantaarndrager is alleen in lamplicht te raken | Zelfde regel als de broeders; twee lampnissen in de zaal. Hij verschijnt midden in de zaal, **buiten** beide lichtcirkels, en blijft op 8–10 blokken staan zodra hij je ziet. | **matig tot zwak**: je moet zelf bedenken dat je hem het licht in lokt door uit zicht te gaan. |
| 8b | Flits ontwijken achter een zuil | Lantaarn omhoog, gloed, stijgende toon (1 s); zes zuilen. | **goed** (geleerd na één flits). |
| 9a | Zijn dood opent iets | Zijn licht zweeft (3 s, zielvlammen) door de deur naar de middenzuil; de lege nis daar krijgt een brandende lamp; alle lampen blijvend aan; mist dunner (zicht ~17). | **matig**: het licht wijst naar de **middenzuil**, niet naar de mistpoort. |
| 9b | De mistpoort is nu open en dáár moet je heen | De poort lost op met wolkjes, 17 blokken van de middenzuil, ~20 van de kapitteldeur. Wie hem eerder dicht zag, weet waar hij zit; wie hem nog niet zag, moet zoeken. | **matig**. |
| 9c | De mistpoort was eerder een slot (en geen muur of decor) | Doorschijnend blok met mistdeeltjes; je botst ertegen. | **matig**: leest als "hier kan ik (nog) niet door", maar niets zegt waarmee. |
| 10a | De adem ontwijk je op een verhoging | 3 s waarschuwing (mist naar het midden, gerommel, klokslag). Vier verhogingen van 3 × 3. | **matig**: bij zicht 4 zie je de verhogingen niet vanaf de deur; dat ze veilig zijn leer je door erop te staan als de golf komt. Geen schade, dus de straf is mild. |
| 10b | De weg verder is de trap in het midden, voet aan de overkant | De trap staat vrij in het midden, maar de voet zit aan de zuidkant; je komt in het noordoosten binnen en moet een halve ronde om de trap heen, met zicht 4. | **zwak** *(nalopen)*. |
| 11 | Omhoog blijven klimmen | Eén trap, mist stijgt mee omhoog, zicht 8. | **goed**. |
| 12a | De hendel opent het valhek | Vanilla hendel op de muur naast het valhek; het poorthuis is klein (9 × 4). | **goed**. |
| 12b | De haard is je checkpoint | Gaat vanzelf aan met geluid, zielvlammen en een melding op de actiebalk. | **goed**. |
| 12c | De torenklim (glimp van ring 2) | Smal trapgat in de westhoek, naast haard en hendel. | **matig**: optioneel en onopvallend *(nalopen)*. |
| 13 | Vier zielkristallen wekken het beeld | Vier sokkels rond het beeld; geen aanwijzing in de dungeon wat erin moet. | **geen** in de dungeon zelf; hoort bij fase 5 (quests/lore). Wie zonder kristallen komt, loopt hier vast en kan alleen terug door het valhek. |
| 14 | Na de zege is er een nieuwe poort | De Sluierpoort (tralies) zit in de westgalerij en schuift in 2,5 s omhoog zodra de arena tot rust is; daarachter de oevertrap. | **matig**: vóór het gevecht is het een van drie getraliede poorten; niets markeert hem als "de weg naar ring 2" *(nalopen: valt het openen op vanaf het midden van het hof?)*. |

## 5. Vermoedelijke knelpunten (voorlopig, uit de code)

Volgorde naar verwachte impact. Fase 2 loopt ze na in de wereld en werkt ze uit tot "Bevindingen vindbaarheid" met voorstellen.

1. **De les ontbreekt (4a, 6a).** Concept A6 leert "licht maakt vast" met één lamp in de duiker. Die lamp is er niet; er
   staan alleen lampen in de onderkerk (4), het kapittel (2) en na de miniboss in de middenzuil. De broeders in de duiker, de
   mistbron en de torenvoet zijn op hun eigen plek dus nooit te raken.
2. **Lampen → deur heeft geen zichtbaar verband (7a–7c).** Niets vertelt dat twee lampen samen iets openen, de deur lijkt
   geen deur, en hij opent buiten zicht.
3. **De onderkerk leest niet als hub (5, 9b).** Zicht 10 in een hal van 31 × 23: geen van de uitgangen is vanaf de ingang te
   zien, en het zwevende licht van de miniboss wijst naar de middenzuil in plaats van naar de mistpoort.
4. **Valhek → duiker (2, 3).** Het valhek is de vanzelfsprekende deur; de duiker ligt 16 blokken achter je.
5. **Mistbron: de trapvoet zit aan de overkant (10b)**, met zicht 4 en twee onraakbare broeders.

Nog na te lopen in fase 2 (geen vindbaarheid, wel route):
- **Kun je de dungeon overslaan?** `31-concepten` §0 noemt als feit dat je over de aardverschuiving (ring 2-kant) het hof in
  kunt springen. Vanuit het hof staat de binnenpoort open naar het poorthuis met de hendel. Testen in survival.
- Of de platforms in de mistbron de ring om de torentrap versperren, en hoe de font-deur op de noordoostelijke verhoging
  aansluit (uit de maten niet zeker).
