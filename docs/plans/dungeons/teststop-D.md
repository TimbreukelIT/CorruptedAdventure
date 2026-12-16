# Teststop D — De Onderkerk (grens 1→2, De Sluierwachter)

Opgesteld door D8 (2026-12-10) uit `D8.md` §3, met de besluiten die daarna vielen (beslissingenlog 2026-12-10). Vul per regel
in: **ok** / **anders: …** / **niet gezien**. De uitkomst gaat naar `fase-4-zegelwachters-concept.md` (Zegeldungeons, vanaf besluit 39),
`02-beslissingenlog.md` en `D8-uitkomst.md`.

## Opzet
- **Server:** dedicated (`runServer`), nieuwe wereld met de preset `corruptedadventure:corrupted_world`. Liefst **twee spelers**
  (gedeelde staat en helpers zijn de grootste onbekende).
- **Erheen:** `/ca dungeon tp the_veil_warden geul` (aanloop), of een andere knoop: `duiker`, `onderkerk`, `knekelhuis`,
  `kapittel`, `bron`, `torenvoet`, `poorthuis`, `arena`, `uitgang`. Liefst één keer het hele stuk lopen vanaf de geul.
- **Hulp bij het testen:** `/ca dungeon state` (vlaggen, waarden, encounters), `/ca dungeon flag the_veil_warden <vlag> on true`
  (een slot overslaan; zonder `true` is de vlag tijdelijk en zet de reset van zijn sectie hem weer uit, dan komt bv. de
  Lantaarndrager terug), `/ca dungeon reset the_veil_warden` (alles terug), `/ca warden ...` voor de Sluierwachter zelf.
- **Moeilijkheid:** niet op Vredig testen: vanilla haalt de monsters dan meteen weg en gewone encounters tellen dat als
  gewonnen. De Lantaarndrager wacht op Vredig (geen vlag, mistpoort dicht) en staat er weer zodra de moeilijkheid hoger is.
- **Config:** `syncRange` in `[dungeons]` van `corruptedadventure-server.toml` moet 128 zijn (de default); een oude
  testwereld kan nog 32 hebben, dan komen mist, pluim en geluid pas vlak bij de dungeon.
- **Doel:** 8–12 min zonder de wachter. Noteer begin- en eindtijd.

| | Begin | Eind | Spelers | Seed |
|---|---|---|---|---|
| Ronde 1 | | | | |
| Ronde 2 | | | | |

## 1. Aanloop en geul
| # | Check | Uitkomst |
|---|---|---|
| 1.1 | De toren staat boven de vlakte, de **witte mistpluim** is van ver te zien, overdag én 's nachts (besluit: pluim dag en nacht met zwakke gloed; `syncRange` 128). | |
| 1.2 | Gesloten **valhek** met zicht op het slapende beeld; onder het valhek stroomt mist de geul in. | |
| 1.3 | Kniemist in de geul, waas in de verte. Geen muur van mist. | |
| 1.4 | De **duiker** (ingang) is te vinden zonder uitleg. | |
| 1.5 | De dungeon loopt van **ring 1 naar ring 2**: geul aan de ring 1-kant, arena bij de grens, boog in ring 2 (`/ca ring`). | **anders (2026-12-10):** liep van ring 2 naar ring 1. Seed 20260930, wereld van d48c24fc: geul (1256 77 −847) +22, arena (1254 74 −813) +5, boog (1316 96 −801) +39 t.o.v. de grens (~1490). Oorzaak: de voorkant volgt de grens maar op een kwartslag, hier 33° schuin, en helt dan naar buiten. Fix f4/veil-flip: de plekzoeker neemt alleen plekken die van ring 1 naar ring 2 lopen (`D5.md` "Teststop: looprichting"). Opnieuw checken in een **nieuwe** wereld. |

## 2. Duiker
| # | Check | Uitkomst |
|---|---|---|
| 2.1 | Eén **gesluierde broeder** (placeholder: zombie). Leer je "licht maakt vast" zonder tekst? (Buiten het licht van een lamp is hij een mistwolk en onraakbaar, binnen 5 blokken van een brandende lamp raakbaar.) | |
| 2.2 | Zijn slag is aangekondigd (kap gloeit, slag 0,6 s later). | |
| 2.3 | Mist zicht ~16; lage wind en verre druppels hoorbaar (besluit). | |

## 3. Onderkerk en knekelhuis
| # | Check | Uitkomst |
|---|---|---|
| 3.1 | **Twee golven van 2** broeders (D8: twee spawnhoeken, weg van de trapvoet; met 2 spelers 3 + 3). Te veel of te weinig? | |
| 3.2 | **Lampen 30 s:** solo haalbaar om er 2 tegelijk te laten branden voor de **kapitteldeur**? De deur zakt in de vloer (`sink`). | |
| 3.3 | Mist dunt zichtbaar als er lampen branden; mist is gedimd door het licht (donker asgrijs, bij een lamp bleek; besluit). | |
| 3.4 | **Knekelvloer**: barsten, stof en geluid vóór de val (2 s). Eerlijk getelegrafeerd? Valkuil 4 diep, eruit te komen? | |
| 3.5 | **Zijloot** in het knekelhuis: passend? (Nu placeholder: fakkels, brood, pijlen; eenmalig per wereld. Let op: fakkels mag je in de dungeon niet plaatsen, zie 9.3.) | |

## 4. Kapittelzaal (miniboss)
| # | Check | Uitkomst |
|---|---|---|
| 4.1 | **De Eerste Lantaarndrager** (placeholder: wither skeleton met zielslantaarn), witte balk. Zijn **flits** is leesbaar (lantaarn heffen, gloed, stijgende toon), de zes **zuilen** zijn dekking. | |
| 4.2 | Verblindt de flits iemand, dan **roept hij 2 broeders op** (besluit). Voelt dat eerlijk? Te vaak? | |
| 4.3 | Na zijn dood: zijn licht **zweeft naar de middenzuil** van de onderkerk, de lampen daar branden blijvend, de **mistpoort lost op** (`dissolve` met wolkjes). Hij komt niet terug (eenmalig per wereld). | |

## 5. Mistbron
| # | Check | Uitkomst |
|---|---|---|
| 5.1 | **Adem** elke ~20 s: 3 s waarschuwing (mist naar het midden, gerommel, één klokslag), dan witte golf: blindheid 3 s + traagheid 2 s, geen schade. Te vaak / te zelden? | |
| 5.2 | Veilig op de **verhogingen** (4 platforms) en op de torentrap: duidelijk? | |
| 5.3 | Twee broeders; zicht ~4. Te dicht? | |

## 6. Torenvoet en poorthuis
| # | Check | Uitkomst |
|---|---|---|
| 6.1 | Het **beeld in de nis** (torenvoet) ontwaakt als je eraan komt. Schrikmoment werkt? | |
| 6.2 | **Glimp van ring 2**: smalle trap vanuit het poorthuis naar het torenvenster (bordes y +20). Gevonden? Wat zie je? | |
| 6.3 | **Zegelhaard** activeert bij binnenkomst van het poorthuis (geluid, zielvlammen, melding). | |
| 6.4 | **Hendel** opent het valhek (schuift omhoog, `slide`): **shortcut** naar de geul. Lopen geul → haard in ~30 s? | |
| 6.5 | Glippen onder een sluitende poort: voelt dat goed? (`/ca dungeon anim the_veil_warden valhek close`; het gat blijft open tot de tralies er zijn) | |

## 7. Arena en dood
| # | Check | Uitkomst |
|---|---|---|
| 7.1 | De arena van de Sluierwachter is ongewijzigd. | |
| 7.2 | **Dood → respawn bij de haard**; je bed blijft daarna je respawnpunt (na de zege of na 30 s weg). | |
| 7.3 | **Uitworp** uit de arena landt in het poorthuis bij de haard: logisch? | |

## 8. Na de zege
| # | Check | Uitkomst |
|---|---|---|
| 8.1 | De **Sluierpoort** gaat open (D8: tralies schuiven in 2,5 s omhoog) zodra de arena tot rust is. | |
| 8.2 | **Oevertrap** naar het land van ring 2, kleur verloopt van ring 1 naar ring 2. | |
| 8.3 | De **uitzichtboog** op de lage rug: gaat hij op in het land (besluit 18)? Is de onthulling van ring 2 een moment? | |

## 9. Multiplayer
| # | Check | Uitkomst |
|---|---|---|
| 9.1 | Een **helper** komt via de shortcut snel bij de haard. | |
| 9.2 | **Reset na 5 min leeg**: encounters terug, lampen uit, knekelvloer terug; nooit met iemand binnen. Shortcut, kapitteldeur, mistpoort en miniboss blijven. | |
| 9.3 | **Licht plaatsen:** alleen een **hangende lantaarn** mag (besluit 2026-12-10); fakkels, staande lantaarns en blokken worden geweigerd. De lantaarn verdwijnt bij de reset. | |
| 9.4 | **Enderparel** (en chorus) geweigerd in tempel en dungeon, met de melding "Het zegel houdt de lucht stil". | |
| 9.5 | Poortanimaties (valhek, kapitteldeur, mistpoort, Sluierpoort) zien er voor beide spelers gelijk uit; geen haperende eindstand. | |
| 9.6 | Beide spelers zien dezelfde mist en horen dezelfde klok. | |

## 10. Gevoel
| # | Check | Uitkomst |
|---|---|---|
| 10.1 | Lengte zonder boss (doel 8–12 min). | |
| 10.2 | Donker maar leesbaar: zie je de vloer en de lampnissen? | |
| 10.3 | Voelt het als een dungeon **en** als poort naar ring 2? | |
| 10.4 | Oud en edel, half aangetast? Wat mist er nog het meest (verval, verhaalscènes, botten staan nog in de backlog)? | |

## 11. Voorlopige keuzes ter bevestiging
Volledig in `voorlopig-dungeons.md`; hier de punten die je tijdens het spelen merkt. Per punt **ok** of een andere keuze.

| Stroom | Keuze | Uitkomst |
|---|---|---|
| D4 | Haard activeert automatisch bij binnenkomst; checkpoint vervalt na 30 s weg of na je eigen zege | |
| D4 | Reset na 5 min leeg, alleen als iemand nadert (nooit in onbezochte chunks) | |
| D4 | Instortende vloer: 2 s waarschuwing; hendel één keer, niet terug | |
| D4 | Items bij dood: vanilla (liggen 5 min) | |
| D4b | Geen eigen eindgeluid bij poorten (alleen het startgeluid) | |
| D5 | Glimp via het torenvenster; lantaarn zweeft terug; achterpoort tralies + puin; uitworp bij de haard; zijloot eenmalig | |
| D5 | Adem elke 20 s (3 s waarschuwing, blindheid 3 s + traagheid 2 s); lampen dunnen de mist tot een kwart, nooit weg | |
| D5 | Uitgang: boog 7 × 10 op een rug van +6 | |
| D5b | Sluierlamp: opnieuw klikken herstart de 30 s; flakkeren 3 s vóór hij dooft | |
| D5c | Haard als lage komfoor; mist koud wit-blauw | |
| D6 | Zicht per regio 16 / 10 / 8 / 4; geulmist gelijk voor iedereen (tot fase 5) | |
| D7 | Golven: 3 s rust ertussen; +1 broeder per extra speler; caps 4 tegelijk solo, 40 per run | |
| D7 | Een dungeonmob die de dungeon uit loopt, verdwijnt in mist (geen achtervolging buiten) | |
| D7 | Geen items van dungeonvijanden, wel vanilla-XP | |
| D8 | Onderkerk 2 + 2 uit twee vaste hoeken; Sluierpoort schuift omhoog | |

## Algemene opmerkingen
- **Trappen (2026-12-10, gebruiker):** "Je mag ook nog beter leren trappen maken: ze worden nu veel afgesneden, en in een
  ronde toren komt het niet echt goed." Oorzaken en fix in `D5.md` "Teststop: trappen" (branch `f4/dungeon-stairs`).
  Opnieuw bekijken bij de volgende ronde: torenvoet (slabs, bordes + 3 treden het poorthuis in), mist-trap, oevertrap,
  boogramp, duikertrap, platformtreden (5.2), torenklim (6.2), put in het knekelhuis.
  **Vraag (brondeur × NO-verhoging, `f4/stair-headroom`):** de brondeur loopt dwars door de noordoostelijke verhoging van de
  mistbron; er blijft een stomp met twee loze treden in de deurbaan (foto: `build/test/shots/headroom/after-20260930/`
  `font_door_from_font.png`, `ne_platform.png`). Opties: (a, aanbevolen) de vier verhogingen een achtste slag draaien of de
  NO-verhoging laten vervallen (kleine wijziging, de kamer wordt iets anders); (b) de brondeur verplaatsen (raakt de open
  keuze 16/17 van de mist-trap); (c) alleen de twee loze treden weghalen (de stomp blijft). Details in `D5.md` "Open punt".
  **Vraag 2 (uitzichtboog):** op seed 20260941 zweeft de westvoet van de boog boven wegvallend land; opties in `D5.md`
  "Open punt 2".

- **Looprichting (2026-12-10, gebruiker):** "de dungeon moet andersom, hij loopt nu van ring 2 naar ring 1." Opgelost op main
  (`2b7cd0ff`, zie `D5.md` "Teststop: looprichting"); de wereld `teststop-d` houdt de oude plek (`warden_sites.json`),
  dus de volgende ronde in een **nieuwe wereld**.
- **Miniboss (2026-12-10, gebruiker):** de Lantaarndrager verscheen niet. Oorzaak: de gebruiker speelde in creative en
  encounters starten alleen voor survival/adventure (zo bedoeld). Volgende ronde in survival spelen bij de kapitteldeur.
- **Vindbaarheid (open vraag aan de gebruiker):** "hoe kom ik door de veil mist en wat is onder de dungeon arena". Uitgelegd:
  ingang is de duiker in de geul, lampen aansteken met lege hand, 2 lampen openen de kapitteldeur. Nog vragen: waren duiker
  en lampen zonder uitleg te vinden? Zo niet: hints/zichtlijnen als teststop-punt.
- **Mist-trap 17 per slag (voorlopig, stairs-agent):** 16 per slag laat het bordes niet naar de mistpoort en de uitgang niet
  naar de brondeur wijzen; bevestigen of liever een deur verplaatsen.
- **De les in de duiker (2026-12-16, `f4/culvert-lamp`):** de leerlamp uit concept A6 ontbrak en is gebouwd: een sluierlamp
  in de achterwand van het bordes, recht voor je als je de duikertrap afkomt. Aansteken (rechtsklik) maakt de broeder daar
  raakbaar. Bekijken in een **nieuwe wereld**: zie je de lamp op tijd, en snap je de regel daarna in de onderkerk?
  Voorlopig: de lamp dooft na 30 s zoals de andere (A6: "zonder tijdsdruk"); moet hij blijven branden?
- **Vraag (sparring): mistbron en torenvoet zonder lamp.** De twee broeders in de bron en het beeld op de torentrap zijn
  niet te raken: er hangt geen lamp binnen 5. Opties: a. *(aanbevolen)* lampen op de verhogingen van de bron en één bij de
  nis op de torentrap (klein, volgt "je vecht op verhogingen"); b. zo laten en doorlopen (geen werk, maar vijanden zonder
  antwoord); c. het licht van de Lantaarndrager gaat mee (nieuwe mechaniek). Uitwerking: `D5.md` "Teststop: de les in de
  duiker".

## Ronde 2 (voorbereid 2026-12-16)

Routegids met screenshots per stap: **`onderkerk-routegids.md`** (leg §3 naast je; `shots/teststop-d2/contactvel.jpg`).
**Let op bij de shots:** 06–08 en 30 tonen de stand vóór de trap- en duikerfixes (`f4/stair-headroom`), en de leerlamp in de
duiker (`f4/culvert-lamp`) is pas ná de shots gebouwd; shots 10 en 11 tonen het bordes dus nog zonder lamp.

### Wat er sinds ronde 1 veranderd is
- **Looprichting:** de plekzoeker neemt alleen plekken die van ring 1 naar ring 2 lopen (96 hoeken). Nieuwe wereld, seed
  20260930: klooster op **316 93 −1445**, voorkant west. Gemeten met `/ca ring`: geul −38 (ring 1), arena −18 (ring 1),
  boog +24 (ring 2).
- **Trappen** opnieuw gebouwd (`D5.md` "Teststop: trappen"): wenteltrappen van slabs, borstwering op een eigen rand,
  torenvoet komt uit op een bordes + 3 rechte treden, twee treden bij de verhogingen.
- **Vredig:** de Lantaarndrager telt op Vredig niet als verslagen; hij wacht en de mistpoort blijft dicht.
- **Plannen buiten de serverthread:** de dungeons worden bij het laden van de wereld vooraf gepland; de eerste aankomst bij
  de tempel hoort niet meer te haperen.
- **De mantel van de Sluierwachter animeert** sinds `f6d506d3` (mcmeta-fix): hij ziet er anders uit dan in ronde 1.
- **Nog niet op main** (`f4/stair-headroom`): de duikermond hangt in deze wereld 3 blokken boven de geulbodem. Komt die fix
  op main, dan wordt de testwereld opnieuw gemaakt. De stomp van een verhoging in de deuropening van de mistbron blijft: dat
  is een open ontwerppunt (`D5.md`, "Open punt", opties a–c), niet gebouwd.

### Start
- Wereld **`teststop-d2-prep`** (seed 20260930, moeilijkheid Makkelijk), nu in `P:/Projecten/Java/wt/f4-d5/run/`; een nieuwe
  wereld met dezelfde seed op dezelfde main geeft dezelfde plek. `syncRange` staat op 128.
- Hele route: `/ca dungeon tp the_veil_warden geul`, dan **`/gamemode survival`**. Tot de fix van de duikermond: vanaf het
  valhek over het dak van de duiker omhoog en van bovenaf de trap in, of `/ca dungeon tp the_veil_warden duiker`.
- Alleen de miniboss: `/tp @s 324 73 -1427` (vóór de kapitteldeur), `/ca dungeon flag the_veil_warden kapittel.open on true`,
  `/gamemode survival`, en naar binnen lopen. In creative verschijnt hij niet.
- De wachter zonder kristallen: `/ca warden wake the_veil_warden`.

### Opnieuw bekijken
| # | Check | Uitkomst |
|---|---|---|
| R2.1 | Looprichting (1.5): geul in ring 1, boog in ring 2. | |
| R2.2 | Trappen: torenvoet (slabs, bordes + 3 treden), mist-trap, oevertrap, boogramp, duikertrap, platformtreden, torenklim, put in het knekelhuis. | |
| R2.3 | De Lantaarndrager in survival (4.1–4.3): flits, zuilen als dekking, het licht naar de middenzuil, de mistpoort lost op. | |
| R2.4 | De mantel van de Sluierwachter (animatie). | |
| R2.5 | Eerste aankomst bij de tempel zonder hapering. | |

### Open vragen
| # | Vraag | Antwoord |
|---|---|---|
| V1 | Waren **duiker** en **lampen** zonder uitleg te vinden? (Mijn inschatting na de fotowandeling: nee, zie de gids §4 en §5 B1–B3.) | |
| V2 | **Mist-trap 17 in plaats van 16 slabs per slag** (zodat het bordes naar de mistpoort en de uitgang naar de brondeur wijst): akkoord, of liever een deur verplaatsen? | |
| V3 | **De dungeon is over te slaan** via de aardverschuiving aan de ring 2-kant (gids §6, shots 47–49): dichtmaken, of laten als sluiproute? | |
| V4 | **Lamp in de duiker:** de leerlamp uit het concept is inmiddels gebouwd (zie "Algemene opmerkingen"); moet hij blijven branden in plaats van na 30 s doven? En lampen in de mistbron en bij de torennis (opties a/b/c hierboven), of blijft dat een vluchtkamer? | |
| V5 | De voorstellen B1–B6 in de gids: welke nemen we mee in een sparring? | |
