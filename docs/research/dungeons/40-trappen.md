# 40 — Trappen in de dungeons: wat er mis is en hoe bouwers het doen (2026-12-10)

Aanleiding: teststop De Onderkerk (gebruiker, 2026-12-10): *"Je mag ook nog beter leren trappen maken: ze worden nu veel
afgesneden, en in een ronde toren komt het niet echt goed."* Scope `structures`, stroom "stairs" (`f4/dungeon-stairs`).
Labels: **[feit]** = gemeten in code/plan of uit een bron (link onderaan), **[afleiding]** = eigen conclusie.

## 1. Spelregels van vanilla (de maat voor elke trede)
- **[feit]** Een trapblok is een onderslab plus een hoge helft aan de kant van zijn `facing`; je klimt dus in de richting
  van `facing`. De vorm (`straight`, `inner_*`, `outer_*`) volgt uit de buren: staat er vóór of achter een trap haaks
  erop, dan wordt het een buiten- of binnenhoek (minecraft.wiki, Stairs). Onze `ConnectPass.stairShape` doet hetzelfde
  op de rollen.
- **[feit]** Een speler stapt zonder springen 0,6 blok op (staphoogte); een vol blok hoger vraagt een sprong. Hij is 1,8
  hoog: boven het loopvlak van een trede moeten **2 blokken vrij** zijn, 3 voelt pas ruim (naar beneden lopen stoot je
  anders je hoofd, Minecraft Feedback).
- **[afleiding] De stootbordregel.** Een trapblok op laag *y* overbrugt loopniveau *y + ½* → *y + 1*. Een trap van
  loopniveau *O* (onder) naar *B* (boven) heeft dus trapblokken op de lagen *O … B − 1*: de **bovenste trede ligt in de
  vloerlaag van het bovenste niveau**, vlak met die vloer. Ligt ze een laag te laag, dan eindigt de trap met een vol
  blok omhoog: de speler moet springen en ziet een "afgesneden" trap. Per kolom: een kolom is een trede als zijn
  loopniveau hoger is dan dat van de kolom waar je vandaan komt (niet: als de volgende hoger is).
- **[afleiding]** Een slab-trede stijgt ½ blok, heeft geen richting en geen hoeken: hij past in elke vorm (ook schuin en
  rond) en loopt altijd zonder springen, mits elke buur hooguit ½ verschilt.

## 2. Rechte en gebroken trappen in gangen
- **[afleiding, gangbaar bij bouwers]** Breedte 3 in een dungeongang (twee spelers naast elkaar, één bij een bordes);
  plafond trapsgewijs mee met de trap, **3–4 vrij** boven de treden; elke 8–12 stootborden een bordes zo diep als de trap
  breed is; aan beide uiteinden een bordes op het loopniveau, de laatste trede vlak met dat bordes (§1).
- **[feit]** Builders gebruiken slabs en trappen samen op het eerste bordes om "zonder hoppen" door te lopen
  (progameguides, staircase designs); slabs worden aangeraden om gaten tussen treden te dichten (pocketgamer).
- Gebroken trap (`SwitchbackStair`): twee lopen met een bordes over de volle breedte, een spil of muur ertussen.

## 3. Wenteltrappen in ronde torens
- **[feit, echte torens]** Middeleeuwse spiltrappen (*newel stairs*) zijn gemaakt van wigvormige treden met de spil in
  één stuk; ze zijn smal en steil (Goodrich: 0,7 m doorsnede). Het verhaal dat ze "altijd met de klok mee" lopen klopt
  niet: in Engeland en Wales zijn meer dan 85 tegen-de-klok-in-trappen bekend uit 1070–1500 (Neil Guy, Castle Studies
  Group; medievalists.net, newcastlecastle.co.uk). Richting is dus vrij.
- **[feit, Minecraft-bouwers]** Gangbare methode: een ring van treden rond een (bij voorkeur ronde) middenzuil in een
  toren van minstens 5 × 5; trappen stijgen een vol blok per trede, slabs een half; afwisselen van trappen en slabs, of
  **alles in slabs voor een gladdere klim**; elke trede rust op een blok eronder; een licht op de spil per omwenteling
  (games.gg, diamondlobby, namehero; de "5 best designs" van sportskeeda tonen volgens de zoekresultaten slabspiralen en
  spiralen met een open put en leuning, maar die pagina gaf 403 en is niet gelezen).
- **[feit, games.gg, gelezen]** Twee maten: een toren van 5 × 5 met een spil van 1 × 1 en een ring van 8 cellen, of 7 × 7
  met een spil van 3 × 3 en 16 cellen per omwenteling. *Steil:* één trapblok per cel, telkens +1, dus +8 per omwenteling,
  de richting per kwart gelijk (cel 1–2 west, 3–4 noord, 5–6 oost, 7–8 zuid; onderste helft rechtop). *Flauw:* slabs om
  en om onder/boven per cel, +4 per omwenteling. Hoofdruimte: 2 lucht boven elke trede; haal de vloer boven de laatste
  2–3 treden weg. Omgekeerde trappen kunnen onder de treden.
- **[feit, namehero, gelezen]** Vul de ruimte onder en tussen de treden met omgekeerde trappen of slabs. Drie soorten:
  basic (met spil), floating (zwevend) en grand (bredere treden).
- **[feit, newcastlecastle, gelezen]** De draairichting van echte wenteltrappen wisselt (alleen met de klok mee is een
  mythe); wenteltrappen besparen vooral ruimte; rechte trappen staan vaak buiten, naar een ingang op de eerste
  verdieping; onder trappen staan steunbogen.
- Niet op te halen: breezewiki (botbeveiliging) en sportskeeda (403).
- **[afleiding] Waarom trapblokken in een ronde toren slecht uitpakken.** Een trapblok heeft maar vier richtingen. Op
  een rond pad wijst de raaklijn vaak schuin; elke kolom kiest dan de dichtstbijzijnde richting, dus binnen één trede
  wisselen de richtingen, ontstaan er hoeken (`ConnectPass`) en kom je van opzij op de hoge helft (een halve sprong).
  Slabs hebben dat probleem niet. Trapblokken passen wel waar het pad recht is: op de zijden van een vierkante
  spiraal (3 × 3 rond een spil), met bordesjes in de hoeken.
- **[afleiding] Maten.** Hoofdruimte onder de vorige omwenteling = stijging per omwenteling − dikte van de trede. Met
  slabs (½ per trede) en 16 treden per omwenteling stijg je 8 per toer: 7 vrij onder een trede van 1 dik. De leuning
  van een open put staat op een **eigen ring tussen trede en put**, niet op de binnenste trede (dan is die trede geen
  trede meer en staat er een muurtje op een half blok). De buitenste ring van treden is het breedst: daar loop je.
  Een dikke onderkant (één blok, mee-wentelend) maakt de spiraal van onderen en vanuit de put mooi.

## 4. Wat er in onze trappen mis is (gemeten)
`StairAudit` (nieuw, `dungeon/gen`) bouwt elk element los, neemt zijn treden en vergelijkt ze met de rollen na alle
passes: weg (`CUT`), gedraaid, hoek, te weinig hoofdruimte (`LOW`), of een vol blok hoger vóór de trede (`JUMP`).
Gemeten op main `d48c24fc` (Onderkerk op vlak land): 94 bevindingen, op een klif 109; showcase 60; sample 29.

| Trap | Wat | Oorzaak |
|---|---|---|
| Oevertrap (`BankStair`) | 21 sprongen (vlak), 36 (klif): bij elke stijging | trede gezet als de **volgende** kolom hoger ligt i.p.v. de vorige (§1) |
| Uitzichtboog (`ViewArch`) | sprong bovenaan beide hellingen | idem; de onderste kolom is een trede in de grond |
| Duiker (`Culvert`) | sprong bij de mond | bovenste trede is een vloerblok een laag te hoog |
| Torenvoet (`TowerFoot`) | sprong het poorthuis in; hoeken; muurtjes op de binnenste treden | `cut` −2 laat de treden op −1 en 0 weg; richting per kolom; leuning op de trede |
| Torentrap (`TowerClimb`) | sprong op het bordes | bordes een laag te hoog |
| Mistbronplatform | sprong (2 hoog, 1 trede) | maar één trede |
| Knekelkuil (`BonePit`) | sprong uit de kuil | bovenste trede ontbreekt (in de vloerlaag) |
| Sample-wenteltrap | 7 treden weg | poortdrempel (`GateOpening`, prioriteit 31) over de treden |

In de Onderkerk werd geen trede door een ander element weggehaald; "afgesneden" is hier vooral de ontbrekende bovenste
trede (§1). In de sample wel: een drempel van een hogere prioriteit vervangt treden. Dat lost de engine voortaan zelf op
(§5).

## 5. Regels voor de engine (uitgewerkt in `D5.md` "Trappen")
1. Elke trede volgt de stootbordregel; modules rekenen in loopniveaus (`Treads`).
2. Een trede wijkt niet voor lucht of vloer van een ander element, ongeacht prioriteit (`RoleBuffer`); wel voor muren.
3. Wenteltrappen in ronde torens met slabs (½ per trede); trapblokken alleen waar het pad recht is.
4. Leuning op een eigen ring; ≥ 3 vrij boven elke trede (2 is het minimum dat `StairAudit` eist).
5. Wie een halve trede opstapt, heeft boven de kolom ervóór een derde blok vrij nodig (1,8 hoog lijf + 0,5): een bordes of gang
   met 2 vrij vlak vóór een trap houdt je tegen. `StairAudit` meldt dat als `LOW` ("no head room to step up").
6. Een deuropening in een ronde trapkamer eindigt in de muurring: het binnenkozijn van `GateOpening` steekt één blok uit en
   staat anders op een trede (het engine-voorbeeld had er twee).
7. `StairAudit` draait in de unit-tests op het voorbeeld, de showcase (`/ca studio dungeon stairs`) en De Onderkerk op vier
   soorten land.

## 6. Besluit (gebruiker, 2026-12-10)
- **V1 a:** wenteltrappen in ronde torens van **slabs**, 16 per omwenteling (+8 per toer, 7 vrij onder elke trede), met
  een stenen onderkant die meedraait (een top-slab onder elke halve trede). Trapblokken alleen waar het pad recht is.
- **V2 a:** om een open put **muurtjes op een eigen stoeprand**, binnen de looprand van 2 breed; nooit op een trede.
- Gebouwd: de torenvoet (r 6, 16 per omwenteling); de mist-trap om een spil (r 5) heeft 17 per omwenteling, zodat zijn
  bordes naar de mistpoort en zijn uitgang naar de brondeur wijst (met 16 komt de uitgang noordwest uit en staat de
  laatste trede een vol blok naast de deur).

## Bronnen
- minecraft.wiki, Stairs (vormen en hoeken): https://minecraft.wiki/w/Sandstone_stairs, mirror
  https://breezewiki.discard.no/minecraft/wiki/Stairs
- games.gg, spiral staircase step by step: https://games.gg/minecraft/guides/minecraft-spiral-staircase-how-to-build-step-by-step/
- diamondlobby, spiral staircase: https://diamondlobby.com/minecraft/how-to-build-spiral-staircase-minecraft/
- namehero, spiral staircase guide: https://www.namehero.com/gaming-blog/minecraft-spiral-staircase-a-beginner-friendly-guide/
- sportskeeda, 5 best spiral staircase designs: https://sportskeeda.com/minecraft/best-minecraft-spiral-staircase-designs
- progameguides, best staircase designs: https://progameguides.com/minecraft/best-minecraft-staircase-designs/
- pocketgamer, staircase designs: https://www.pocketgamer.com/minecraft/staircase-designs
- Minecraft Feedback, stoten bij naar beneden lopen: https://feedback.minecraft.net/hc/en-us/community/posts/360048878671-When-walking-on-stairs-make-the-player-stick-to-them
- medievalists.net, the rise of the anti-clockwise newel stair (Neil Guy): https://www.medievalists.net/2012/08/the-rise-of-the-anti-clockwise-newel-stair/
- Newcastle Castle, castle stairs / spiral stairs myth: https://www.newcastlecastle.co.uk/castle-blog/castle-stairs
- Tales of Times Forgotten, clockwise myth: https://talesoftimesforgotten.com/2019/12/18/no-medieval-staircases-werent-designed-to-give-right-handed-defenders-an-advantage/
