# Research brief — van arena naar dungeon (2026-12-09)

Gedeelde context voor alle onderzoeksagents. Lees dit eerst; daarna je eigen opdracht.

## Het project
"The Corrupted Adventure": NeoForge-mod voor Minecraft 1.21.1 (Java 21, GeckoLib 4.9.3 voor bossmodellen). Avontuur/horror/survival
rond Herobrine. De overworld bestaat uit 5 concentrische ringen: 1 vanilla → 2 droog/canyons → 3 vulkanisch → 4 mythische
waterring (moeras/watervallen, `verdant_falls`) → 5 corrupted (de wereld valt uit elkaar, glitch). Ook een Nether met tegenpool-ringen.
Art direction: Elden Ring-niveau, oud en edel, half aangetast door corruptie; nooit schattig of speelgoedachtig.
Multiplayer en dedicated server zijn een harde eis: alle gameplay server-side, worldgen deterministisch per seed.

## Wat er nu staat (fase 4)
Per ringgrens precies één tempel met een **zegelwachter** (boss). Verslaan = de grensmuur valt weg voor jou = toegang tot de volgende ring.
Ontwerp: `docs/design/fase-4-zegelwachters-concept.md` (lees het, 58 regels).

| Grens | Wachter | Muur-element | Tempel nu | Arena Ø |
|---|---|---|---|---|
| 1→2 | De Sluierwachter (mistridder, lantaarn) | witte mist | Sluierklooster, half verzonken in een droge geul | 39 |
| 2→3 | De Zonnewachter (4-armige zandstenen schildwacht) | zandstorm | verzonken amfitheater in een kloofwand, kolossen | 47 |
| 3→4 | De Asgezworene (bronzen askoning, lege bronkruik) | aswolk | Tempel van de Gebroken Bron op de rand van een waterval-kloof | 55 |
| 4→5 | De Ontbonden Wachter (ketting-ridder, void) | gifdamp → glitch | De Geketende Put: platforms aan kettingen in een put tot de void | 63 |

Gemeenschappelijk: wekken via een ritueel met 4 zegelsokkels (sleutelmaterialen uit de Nether), arena sluit bij ontwaken,
2–3 fases, arena doet mee (echte blokken, na het gevecht teruggezet), hele tempel beschermd (niet breken/plaatsen),
tempel moet opgaan in het landschap (hellingen, puin, lagen van de omliggende grond). De tempels zijn **procedureel in Java**
gebouwd (geen NBT, geen handbouw; besluit structure-engine 2026-10-23), met een `temple/`-package (canvas, layout, blend-helper).

## Het probleem (feedback gebruiker 2026-12-09)
"Het zijn nu vooral arena's. Het moet ook aanvoelen als een **dungeon** en een **echte poort richting de volgende ring**.
Je mag spelen met de omgeving en kijken wat de mogelijkheden zijn." Daarnaast: de **motion van de bossgevechten is stroef**.
Het huidige voorlopige punt "kort voorhof met de poort, geen vallen of mobs (de tocht is de uitdaging)" staat dus ter discussie.

Doel van het onderzoek: een stevige fundatie voor een **dungeon-engine** (procedureel, seed-deterministisch, multiplayer-veilig) die
per grens een unieke dungeon + poort + bossarena kan bouwen, en voor vloeiendere bossanimatie. Ontwerpkeuzes worden daarna met de
gebruiker gespard; jij levert onderbouwde opties, geen besluiten.

## Regels voor elke onderzoeksagent
- Schrijf je resultaat naar het bestand dat in je opdracht staat, in het **Nederlands**, Markdown, ~250–600 regels max.
- Structuur: samenvatting (10 regels) → bevindingen met bronnen (URL's) → **toepassing op dit project** (concreet, per grens waar
  zinvol) → risico's/haalbaarheid in MC 1.21.1 → open vragen voor de sparring.
- Bronnen: noem ze, onderscheid feit (bron) van eigen afleiding. Geen verzonnen citaten.
- Wijzig geen code, geen andere docs, geen git-commits. Start geen Minecraft/Gradle.
- Geef je eindrapport als korte samenvatting (≤15 regels) + pad naar je bestand.
