# Bron-uittreksel: Boris the Brave (lock-and-key, Unexplored, graph rewriting) + Game Developer (Unexplored)

- **Opgehaald:** 2026-12-09 met `curl` (script-User-Agent), HTML → tekst. Alle vier volledig leesbaar.
- Parafrase tenzij tussen aanhalingstekens (≤15 woorden).

## A. "Lock and Key Dungeons", Boris the Brave, 2021-02-27
https://www.boristhebrave.com/2021/02/27/lock-and-key-dungeons/
- Lock = alles wat voortgang tegenhoudt; key = alles wat die voortgang mogelijk maakt. Soorten sleutels: **items** (Zelda: bom breekt
  rots, hookshot over kloof), **upgrades** (metroidvania, werken op het personage), **wachtwoorden/kennis** (Myst; ook "heeft de speler
  de tutorial geleerd"), **event flags** (onzichtbare variabele, Chrono Trigger-brug).
- **Hard vs soft:** hard = moet op de bedoelde manier; soft = moedigt aan maar is bewust te omzeilen (bv. een zware vijand die een
  vaardige speler kan ontwijken; geliefd bij speedrunners).
- **Mission graph:** van plattegrond (fysiek verbonden) naar logische afhankelijkheden (pijl = "is vereist voor"); posities zijn
  irrelevant. Laat direct zien waar de speler keuze heeft (bv. sleutels A en B beide vanaf de start bereikbaar) en waar niet.
  Toont ook optionele paden en onmogelijke encounters.
- Sleutels en sloten hoeven niet in paren: één double-jump = veel richels (één sleutel, veel sloten); een portaal dat vijf artefacten
  eist (veel sleutels, één slot). Generaliseerbaar naar **encounters** met afhankelijkheden.
- Voorbeeld: mission graph van de Forest Temple (Twilight Princess) uit Dormans & Bakkes. Veel Zelda-dungeons voelen complex maar zijn
  in vaste volgorde; een doolhof met alleen doodlopende gangen is logisch lineair.
- Mission graphs laten fysieke verbindingen weg; voor backtracking raadt hij **Mark Brown's Boss Keys-diagrammen** aan (fysieke
  verbindingen + sloten/sleutels; ruiten = sleutels, vierkanten = sloten).
- Ontwerp: eerst de graaf schetsen, dan details. Bij PCG: hoog-niveau plan loskoppelen van lage details; mission graphs scheiden de
  fysieke layout helemaal af. Voorbeeld: puzzeldocument van Grim Fandango.
- Lock-and-key is alomtegenwoordig "precisely because of their non-linear nature".

## B. "Dungeon Generation in Unexplored", Boris the Brave, 2021-04-10
https://www.boristhebrave.com/2021/04/10/dungeon-generation-in-unexplored/
- Unexplored (2017, Joris Dormans/Ludomotion): twee generatoren (hele dungeon; plattegrond per level), samen veel modules en
  **~5000 find-replace-regels** in PhantomGrammar/Ludoscope. "A lot of the 'secret'" = veel handgeschreven gevallen.
- Dungeon-generator maakt 20 level-aanvragen (in-/uitgangen, items, bosses); plattegrond-generator (~50 modules) per level.
- Stappen: 5×5-grid van graafknopen → start, einde en een grote ruwe **cirkel** → **major cycle type** kiezen → **minor cycles** als
  korte omwegen (vaak met extra sleutels/obstakels) → doodlopende takken → knopen schudden → abstracties invullen (puzzels, sloten,
  deuren, vijanden, kamertypes) → schat → grid ×2 (gangen) → ×5 (tiles) → kamers, set pieces, terrein (ruis/cellulaire automaten),
  items, vegetatie.
- Het grid voorkomt dat graafherschrijving (vormloos) een onmogelijk 2D-plan maakt; gridknopen worden nooit verwijderd, alleen
  geannoteerd.
- **Cyclic generation:** ingang en doel verdelen de lus in **twee onafhankelijke bogen**, beide tussen ingang en doel. Het cycle type
  bepaalt hoe die bogen gebruikt worden ("the narrative ebb and flow"); simpelste: twee alternatieve routes met elk andere obstakels.
  Voordelen volgens Boris: cirkels zijn makkelijk; twee parallelle bogen geven meer mogelijkheden dan een boom; **eenrichtings-
  "valves"** beperken backtracking; cycle types zijn generiek (sleutelplek en obstakelsoort worden pas later gekozen).
- **24 cycle types**. Voorbeelden in de tekst: **ThreeLeverHub** (doel achter drie willekeurig geplaatste sleutels, met een guardian
  bij de deur), **hubs** (lus vrij te belopen, uitgang achter een uitdaging; voor levels met meerdere uitgangen), **lake** (lus als
  oever van een centraal meer, vrijer gevoel).
- **Resolution of abstraction:** eerst abstracte termen, later concreet. Thema's (fire, wood, caves, waterfalls...) sturen latere keuzes
  (bv. fire: lava, vuurvijanden, geen water). Ook rollen per deelgebied, vijandpools, terreintypen, mysterie-draden.
- **Non-terminals:** `Obstacle` (vijand, puzzel of val; pas laat gekozen op thema en rol), `Lock`/`Key` (item, schakelaar of kennis;
  zelfde structuur voor hard en soft locks). Een key heeft een speciale **edge naar zijn lock**, zodat ze bij schuiven consistent blijven.
  Zulke relaties blijven in de output: debug én de in-game **"Pray For Help"** bepaalt wat de speler blokkeert en lost het op.
- Conclusie Boris: abstract eerst, details later, met een middenfase waarin de abstracte dungeon vervormd wordt; variatie komt uit de
  hoeveelheid geschreven regels. Dormans: "it is so much more interesting to generate small levels".

## C. "Graph Rewriting for Procedural Level Generation", Boris the Brave, 2021-04-02
https://www.boristhebrave.com/2021/04/02/graph-rewriting/
- Graph rewriting = find-pattern (deel van de graaf) → replace-pattern; knoop-ID's onderscheiden wijzigen van toevoegen/verwijderen.
- Dormans & Bakkes-regels: lineaire taken → vertakking; **lock-and-key invoegen**; **slot naar voren schuiven**; **sleutel naar achteren
  schuiven**. Enter the Gungeon: vervanging meestal op één kamer; Dungeon Architect: complexe patronen maar geen lussen.

## D. "Unexplored's Secret: 'Cyclic Dungeon Generation'", Tommy Thompson (AI and Games), Game Developer, 2021-01-28
https://www.gamedeveloper.com/design/unexplored-s-secret-cyclic-dungeon-generation-
- Gewone generatoren zoeken één pad start → doel en vertakken; cyclic: "another path that goes back to the start". De bogen zijn
  **"not necessarily physical paths"**: ze staan voor de gameplay tussen twee punten.
- Patronen op de lus: kort vs lang pad, éénrichting, risico/beloning per pad. **Locked-door pattern:** pad A → dichte deur; pad B →
  sleutel; terug via A. Nuances: B onbereikbaar vanaf start (hoge richel), vallen op A die pas na de sleutel actief worden, B's ingang
  sluit achter je.
- **Cycles within cycles:** nieuwe knopen worden *in* de bestaande cyclus gezet (shortcut, kamer vol vallen); een tweede lock-and-key-
  cyclus kan in een pad worden geïnjecteerd. Gemiddeld level: "only contains a couple of embedded cycles".
- Elk level moet in **beide richtingen** oplosbaar zijn (terug naar boven met de Amulet).
- Lock/key-eigenschappen: sleutel specifiek of universeel; **herbruikbaar of verbruikt**; slot **conditional** (sleutel vereist) of
  **non-conditional** (sleutel helpt; bv. lavaput + immuniteitsdrank); permanent of tijdelijk (timer-schakelaar); opnieuw te sluiten;
  **unidirectioneel** (instortende brug); **safe vs unsafe**: de hoofdcycli zijn altijd safe, unsafe vooral bij geheime deuren buiten
  het hoofdpad.
- Bron in het artikel: J. Dormans, "Cyclic Generation", in *Procedural Content Generation in Game Design*, hoofdstuk 9, CRC Press 2017.
