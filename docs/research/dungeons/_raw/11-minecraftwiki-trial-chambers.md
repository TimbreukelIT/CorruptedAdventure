# Bron-uittreksel: Minecraft Wiki, Trial Chambers / Trial Spawner / Vault / Trial Omen

- **Opgehaald:** 2026-12-09 via `https://minecraft.wiki/w/<Pagina>?action=raw` (wikitext). Met een browser-User-Agent gaf de site
  een bot-challenge ("Please wait"); met een script-UA kwam de wikitext wel door.
- Pagina's: https://minecraft.wiki/w/Trial_Chambers , https://minecraft.wiki/w/Trial_Spawner , https://minecraft.wiki/w/Vault ,
  https://minecraft.wiki/w/Trial_Omen , https://minecraft.wiki/w/Ominous_Trial_Spawner
- Parafrase tenzij tussen aanhalingstekens. Wiki-inhoud is community-tekst; getallen gelden voor Java Edition 1.21.x.

## Opbouw (Trial Chambers)
- Ondergronds; startkamer tussen Y −40 en −20, meeste kamers Y −20 tot 0. Eén structuur per regio van 34×34 chunks (grid rond 0,0);
  niet in deep dark.
- Jigsaw-opbouw: startstuk `corridor/end` → **twee corridors in een L-vorm** (entree → 4 slices → atrium → intersection; intersection →
  4 slices → end). Intersection en end leiden altijd naar een **chamber**; slices kunnen naar hallways leiden.
- **Chambers** = grote gevechtsruimtes met meerdere trial spawners, vaults en één ominous vault. Elke chamber-variant heeft meerdere
  mogelijke ingangen; alleen één is verbonden, de rest wordt afgedekt. Bij elke ingang staat een hopper+barrel om inventaris op te ruimen
  vóór het gevecht.
- **Encounters** (hallways, Java): "short challenges leading to a larger chamber", met één trial spawner en één vault.
- Bouwmateriaal: vooral koper en tuff bricks (gewone, breekbare blokken). Trial spawner en vault: elk gereedschap, geen drop.
- Geen natuurlijke mob-spawning in de structuur; mobs komen alleen uit trial spawners.

## Trial spawner (schaling per speler)
- Activering: speler (Survival/Adventure) binnen **14 blokken** met zichtlijn. Daarna blijft hij actief zonder speler in bereik.
- Basis: 1 mob per 40 ticks, max 2 tegelijk, 6 totaal; natuurlijke spawners in de chambers: elke 20 ticks (slow-varianten 160).
- **Per extra speler in bereik:** standaard *simultaneous* +1 en *total* +2 (bv. 2 spelers → 8 totaal, 3 tegelijk). Chamber-spawners:
  6 totaal +2 per speler, 3 tegelijk +2 per speler; breeze 2 totaal (+1), 1 tegelijk (+0,5). Waarden schalen **niet terug** als een
  speler weggaat.
- Voltooid als alle mobs verslagen zijn (ook: mob > 47 blokken weg, dimensie gewisseld). Daarna 40 ticks wachten en **per gedetecteerde
  speler** loot uitwerpen (50% kans op een trial key, die dan voor alle spelers valt). Cooldown **30 minuten**, telt ook door als de
  chunk niet geladen is.

## Ominous trial
- Speler met Bad Omen wordt door een trial spawner gezien → Bad Omen wordt **Trial Omen** (15 min × omen-level).
- Spawners binnen 15 blokken met zichtlijn worden **ominous**: bestaande mobs verdwijnen, cooldown wordt overgeslagen; mobs krijgen
  betoverde uitrusting (of dubbel aantal als ze geen uitrusting kunnen dragen) en +1 tegelijk. Elke 8 s spawnen
  "ominous item spawners" boven spelers/mobs die na 3-6 s een projectiel (o.a. lingering potion) naar beneden schieten.
- Alleen ominous spawners geven ominous keys; ominous vault vereist Trial Omen.

## Vault (loot per speler)
- Opent met een trial key; **"each player can unlock a specific vault only once"**. NBT houdt `rewarded_players` (UUID-set) en
  `connected_players` bij. Doel volgens de wiki: elke speler krijgt eigen loot zonder naar een nieuwe structuur te hoeven.
- Actief als een speler binnen 3,0 blokken is die hem nog niet opende; 2-5 stacks loot uit drie loot tables.

## Aanvulling: Mojang-artikel "The Chamber of Secrets" (Per Landin, 2024-06-18)
https://www.minecraft.net/en-us/article/chamber-secrets — opgehaald 2026-12-09 met curl (eerder twee keer time-out via WebFetch).
Uitspraken van structure designer Matthew "Moesh" Dryden (parafrase, korte citaten):
- Start: metrics van elke vijandige mob gemeten (aanvalsbereik, snelheid, HP) en bestaande structuren/grotten bestudeerd
  (bastion, ancient city, stronghold, mansion, monument).
- Ontwerpdoel: niet voor één speelstijl, maar "opportunities for mobs to succeed": **kolommen en oneffen terrein** laten mobs
  splitsen en omsingelen; **U-bochten en hoeken** laten mobs ontsnappen uit zicht.
- Encounters moeten werken voor **meerdere groepsgroottes**, solo en samen.
- Schaal: vooral horizontale afstanden afgestemd op wat speler en mobs kunnen; plafondhoogte van drie verdiepingen om meer
  encounters in een kleine ruimte te stoppen (speler komt vaak terug door dezelfde ruimte).
- **Moeilijkheid = "stress plus time"**: een sprong van twee blokken is zwaar onder druk, triviaal met voorbereidingstijd. Ze maten
  ook de tijd om muren op te "block-climben" en **door blokken te minen**, gekoppeld aan mob-snelheid ("smallest game loops").
- Het **Atrium** is later toegevoegd als ademruimte tussen krappe gangen en als blikvanger.
- Kamers met eigen gimmick: 'Eruption' (breeze, met één emmer water onder te lopen), powder-snow-val, 'Chamber_8' (skeletons
  veroorzaken onderlinge gevechten). "Knowledge traps are a useful tool for open world/sandbox games."
- Bouwers kregen strikte bouwrichtlijnen plus de opdracht elk een **geheim** toe te voegen.
