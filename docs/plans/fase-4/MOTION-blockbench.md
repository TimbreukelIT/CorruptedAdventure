# MOTION-blockbench — werkwijze: wachter-animaties maken in Blockbench (MB-T)

Status 2026-12-09 (MB-T, branch `f4/motion-tools`). Gebruikersbesluit MOTION §5.0 Q8: **alle animatie in Blockbench**. De `.bbmodel` is
de bron. De geëxporteerde GeckoLib-JSON wordt gecommit. De lint leest die JSON en bewaakt de koppeling met de server-ticks. Dit document
is bindend voor M1–M4 en voor iedereen die een wachterclip aanraakt. De Python-generator v2 (`geckoanim.py`, oude MB-T) vervalt.

## 0. Vereiste opzet van Blockbench

| Onderdeel | Versie | Bron |
|---|---|---|
| Blockbench (desktop) | 5.2.4 | op de machine van de gebruiker |
| MCP-plugin (`mcp`) | 1.10.1 | localhost:3000 |
| **GeckoLib-plugin**: id **`geckolib`**, "GeckoLib Models & Animations" | **4.2.5** | officiële Blockbench-pluginstore. Akkoord van de gebruiker op 2026-12-09, alleen deze plugin |

- **Vereist.** Zonder de GeckoLib-plugin bestaat het projectformat `geckolib_model` ("GeckoLib Animated Model") niet. Dan zijn er geen
  easings en staan alle `geckolib_*`-tools van de MCP uit.
- **Niet het oude storeitem.** Gebruik niet `animation_utils` ("GeckoLib Animation Utils" 4.1.3, *Deprecated*). De MCP controleert op
  id `geckolib` en major 4. Alleen zijn foutmelding noemt nog de oude naam.
- **Bij een andere pluginversie.** Bewijs §7 opnieuw: importeer één wachter, exporteer, en draai `roundtrip_check.py` en de lint. Doe dat
  vóór er clipwerk op gebeurt.

## 1. Wat staat waar

| Pad | Wat | Wie schrijft het |
|---|---|---|
| `art/blockbench/<model>.bbmodel` | **Bron van de clips** (format `geckolib_model`): geometrie (kopie), texture (via relatief pad + ingebedde kopie) en alle animaties | Blockbench via `WardenBB.save` |
| `src/main/resources/assets/corruptedadventure/animations/entity/<model>.animation.json` | Wat GeckoLib laadt. Altijd een export van de `.bbmodel`, **nooit met de hand** | `WardenBB.exportAnimations` |
| `…/geo/entity/<model>.geo.json`, `…/textures/entity/<model>*.png` | Model en texture. Blijven uit `tools/textures/<x>_model.py` komen | Python-generator (`textures`) |
| `tools/blockbench/warden_bb.js` | Helper in Blockbench: openen, opslaan, exporteren, importeren, screenshot | — |
| `tools/blockbench/roundtrip_check.py` | Functionele diff van twee exports (zoals GeckoLib ze bakt); ook voor review | — |
| `tools/textures/anim_lint.py` | Lint op de geëxporteerde JSON (§6) | — |

`<model>` is de bestandsnaam van geo en animatie: `the_veil_warden`, `sun_warden`, `ashsworn` en `unbound_warden`.

**Waarom `art/blockbench/` en niet `docs/design/models/`?** Die map bevat mockups ter beoordeling, geen mod-assets (CODEBASE). Een
`.bbmodel` die bron is van een asset hoort apart, en buiten `src/` (hij gaat niet mee in de jar).

**Stand bij de start.**
- Alle vier zijn geïmporteerd uit de JSON van `7eed1763`, als GeckoLib Animated Model (modid `corruptedadventure`, type Entity). Daarna
  zijn ze opnieuw geëxporteerd, en die export is de baseline-commit.
- Daarmee is "JSON = export(.bbmodel)" byte voor byte waar (§7). Een diff in M1–M4 toont dus alleen echte wijzigingen.
- Exportvorm van de GeckoLib-plugin:
  - een lineaire key wordt `{"vector": […]}`, plus `easing`/`easingArgs` als die gezet zijn;
  - een catmullrom-key wordt `{"post": …, "lerp_mode": "catmullrom"}`;
  - bovenaan komt `"geckolib_format_version": 2`. GeckoLib 4.9.3 leest dat veld niet; het kan geen kwaad.
- Functioneel verschil met de oude generator-JSON: alleen Zon `throw` en `spikes`, waar keys van 0,88 s naar 0,90 s gingen (tickraster, §8.2).

## 2. Eén Blockbench tegelijk

- Er is **één** Blockbench op de machine van de gebruiker. Alleen de stroom die main aanwijst gebruikt de MCP (`mcp__blockbench__*`,
  laden via ToolSearch "blockbench"). Nooit twee stromen tegelijk.
- Het animatiewerk van M1–M4 gaat dus **na elkaar**. Codewerk kan wel parallel.
- **Begin** met `capture_app_screenshot`. Staat er een project van de gebruiker open, laat het dan staan. Sluit het niet, overschrijf het
  niet en klik er niet in. Werk alleen in je eigen tabs (`WardenBB.open` opent altijd een eigen tab).
- **Klaar of stoppen:** `WardenBB.save`, exporteren en linten, dan je eigen tabs sluiten. Meld main dat Blockbench vrij is.
- Zonder Blockbench (MCP offline): geen clipwerk. Meld het aan main. Bewerk de JSON niet met de hand, want die wordt bij de volgende
  export overschreven.

## 3. De helper laden en aanroepen

`risky_eval` voert JavaScript uit in Blockbench. `require` bestaat alleen in de scope van die aanroep. Laad de helper daarom met een
**directe** `eval` (niet met `(0, eval)`). `repo` is je eigen checkout; alle paden worden daaruit afgeleid. `risky_eval` wacht een
teruggegeven Promise af.

```js
(async () => { const repo = 'P:/Projecten/Java/wt/f4-m1';
  eval(require('fs').readFileSync(repo + '/tools/blockbench/warden_bb.js', 'utf8'));
  return await WardenBB.open(repo, 'the_veil_warden'); })()
```

Daarna blijft `WardenBB` bestaan tot Blockbench herstart. Laad het opnieuw na een wijziging in `warden_bb.js`.

| Functie | Doet |
|---|---|
| `open(repo, model)` | **Promise.** Opent `art/blockbench/<model>.bbmodel` in een eigen tab, of selecteert die als hij al openstaat. Zet het animatiepad op deze checkout en de snapping op 20, en wacht tot Blockbench op die tab blijft (§8.10) |
| `save(repo, model)` | Schrijft de actieve tab naar de `.bbmodel`. De JSON is leesbaar geformatteerd, los van de minify-instelling. Het animatiepad gaat niet mee (dat is absoluut en per checkout); het texturepad wordt relatief opgeslagen. Gebruik niet Ctrl+S |
| `exportAnimations(repo, model, {path?})` | Schrijft alle clips naar `animations/entity/<model>.animation.json`, of naar `path` (een kopie; die markeert de clips niet als opgeslagen) |
| `exportRoundtrip(repo, model, dir)` | Geo (Bedrock-geometrie 1.12, zoals GeckoLib die leest) + animaties naar `dir`, voor `roundtrip_check.py` |
| `importModel(repo, model, {overwrite?, format?})` | **Promise.** Nieuwe tab uit geo + texture + animatie-JSON. Wordt omgezet naar `geckolib_model` *vóór* de clips laden (anders leest de plugin hun easing niet), en opgeslagen als `.bbmodel`. Weigert als de tab van dat model openstaat. Eenmalig, of na een geometriewijziging (§5) |
| `screenshot(path, {width, height, yaw, pitch, margin, clip, time})` | **Promise.** Offscreen render naar PNG. De camera van de gebruiker beweegt niet. Met `clip` + `time` (s) de pose op dat moment |
| `summary()` | Project, format, pluginversie, bones, cubes, textures en clips (naam, lengte, loop, snapping) |

Elke schrijvende functie controleert dat de **actieve tab** het model is dat je noemt (`Project.name`). Zo exporteer je nooit de clips van de
ene wachter over het bestand van een andere.

## 4. Een clip maken of aanpassen

1. **Open:** `await WardenBB.open(repo, model)`, dan `set_mode` → `animate`.
2. **Bewerk.** Gebruik de MCP-tools als je sessie ze heeft: `manage_keyframes`, `animation_timeline`, `animation_graph_editor`,
   `geckolib_set_keyframe_easing`, `geckolib_get_keyframe_easing` en `geckolib_validate_model`. Ze staan aan zolang een `geckolib_model`-tab
   actief is; stand 2026-12-09: alle tien `geckolib_*` op enabled. Laad ze met ToolSearch "geckolib". Een sessie die vóór de
   plugininstallatie begon, ziet ze niet. Gebruik dan `risky_eval`. Beproefde snippets:
   ```js
   const a = Animation.all.find(x => x.name.endsWith('.sweep')); a.select();
   const body = Object.values(a.animators).find(an => an.name === 'body');
   Undo.initEdit({animations: [a]});
   body.addKeyframe({channel: 'rotation', time: 1.0, interpolation: 'linear', data_points: [{x: -6, y: 0, z: 0}]});
   Undo.finishEdit('M1: sweep wind-up');
   const keys = body.rotation.slice().sort((x, y) => x.time - y.time);
   Undo.initEdit({keyframes: keys});
   keys[1].easing = 'easeInExpo';                              // een easing alleen op een linear-key
   keys[2].easing = 'easeOutBack'; keys[2].easingArgs = [0.5];
   Undo.finishEdit('M1: sweep easing');
   const fx = a.animators.effects || (a.animators.effects = new EffectAnimator(a));
   fx.addKeyframe({channel: 'timeline', time: 1.2, data_points: [{script: 'contact;shake:1.5:16;'}]});
   ```
   Een nieuwe clip: `new Animation({name: 'animation.the_veil_warden.sweep_rage', length: 2.0, loop: 'once', snapping: 20}).add(true)`.
   Velden van een clip: `a.length` (s), `a.loop` (`once` | `loop` | `hold`), `a.snapping` (altijd 20).
3. **Kijk:** `await WardenBB.screenshot(repo + '/build/test/shots/<stroom>-report/<clip>_t<tick>.png', {clip: 'sweep', time: 1.2})`. Een
   framestrip rond het contact maak je met meerdere `time`-waarden. Zet daarna `Modes.options.edit.select()` als je verder wilt modelleren.
4. **Sla op:** `WardenBB.save(repo, model)`.
5. **Exporteer:** `WardenBB.exportAnimations(repo, model)`.
6. **Lint:** `python tools/textures/anim_lint.py` vanuit de repo-root. Fouten eerst oplossen in Blockbench, dan opnieuw stap 4–6.
7. **Review van de diff:**
   ```bash
   git show HEAD:src/main/resources/assets/corruptedadventure/animations/entity/<model>.animation.json > build/tmp/old.json
   python tools/blockbench/roundtrip_check.py build/tmp/old.json src/main/resources/assets/corruptedadventure/animations/entity/<model>.animation.json
   ```
   Alleen de clips die je bedoelde mogen verschillen.
8. **Commit** de `.bbmodel` en de JSON samen in één `textures:`-commit. Nooit alleen een van de twee.

## 5. Geometrie gewijzigd (nieuwe bone, hulpbones `look_neck`/`look_head`/`ctrl_*`)

Geo en texture blijven van de Python-generator (`tools/textures/<x>_model.py`; de texture is op de UV-indeling van die generator
geschilderd). Een bone komt er dus bij in de generator, niet in Blockbench. Daarna:

1. `await WardenBB.open` + `exportAnimations` (de laatste stand van de clips in de JSON).
2. De generator draaien (nieuwe `geo.json`).
3. Tab sluiten, dan `await WardenBB.importModel(repo, model, {overwrite: true})`. Dat bouwt de `.bbmodel` opnieuw uit de nieuwe geo en de
   JSON van stap 1. De plugin leest daarbij ook `easing`/`easingArgs` terug.
4. `exportAnimations` en `roundtrip_check.py` oud ↔ nieuw: geen clipverschil. Lint: bones die verdwenen zijn, worden gemeld.

Deze route is verliesvrij voor alles wat GeckoLib leest (§7). Wat alleen Blockbench kent (keyframekleuren, selectie) gaat verloren.

## 6. Conventies en de lint

**Namen.** Elke wachter houdt de naamstijl van zijn bestand: Sluier, Asgezworene en Ontbonden `animation.<model>.<clip>`, Zon kaal `<clip>`.
De triggernaam in de code is het laatste segment. Clip- en bonenamen in snake_case. Varianten krijgen een achtervoegsel: `_rage`, `_sunk`,
`_back`.

**Tijd.** Snapping 20 (ticks) in elke clip; `open` en `importModel` zetten dat. Clip-lengte in hele ticks. Elke aanval begint en eindigt in
`stance` (MB-8).

**Interpolatie en easing** (MB-8-tabel voor welke easing waar):
- Een easing (`easeInExpo`, `easeOutCubic`, …) staat **alleen op een `linear`-key met één datapunt**. Hij vormt het segment dat **op die
  key aankomt**. Op de eerste key van een kanaal doet hij niets.
- Een key met twee datapunten (pre/post, de bedoelde impact-sprong uit MB-8) krijgt **geen** easing. De plugin schrijft die wel in de
  JSON, maar GeckoLib negeert hem daar (§8.6; de lint geeft een fout).
- `catmullrom` alleen voor loops (idle, walk, mantel), met de eerste key gelijk aan de laatste. Meng geen `catmullrom` en `linear` in één
  kanaal (§8.3; de lint waarschuwt).
- Geen `bezier`; geen `step`-interpolatie (gebruik de easing `step`); geen `bounce`/`elastic`; `*Back` alleen met `easingArgs` ≤ 0,6
  (zonder argument is het 1, te sterk).

**Markers** (`WardenInstruction`, MOTION §4b): een keyframe in het kanaal **Effects → timeline** (instructie). Tokens in kleine letters, **op
één regel**, gescheiden door `;`. Elke aanvalsclip heeft precies één `contact`, op het tick van `WardenAttackSpec.activeStart`.

| Token | Betekenis |
|---|---|
| `contact` | het blad raakt: eerste schadetick (precies één per aanval) |
| `shake:<graden>:<radius>` | camera-shake, 0 < graden ≤ 2,5, radius in blokken > 0 |
| `dust:<n>` | stof bij de voeten, n ≥ 1 |

Voorbeeld: `contact;shake:1.5:16;` op 1,20 s = tick 24.

**`anim_lint.py`.** Zonder argumenten neemt hij de vier wachters; anders noem je de bestanden. Exitcode 1 bij een fout.
- *Fouten:*
  - een easing- of `lerp_mode`-naam buiten `EasingType` (gelezen uit de gepinde 4.9.3-jar; fallback de 34 namen in het script);
  - `bezier`;
  - een easing die GeckoLib negeert (in een `pre`/`post`-key, of naast een niet-lineaire `lerp_mode`);
  - bounce/elastic, of Back > 0,6;
  - een aanvalsclip zonder precies één `contact`;
  - een `contact` naast `activeStart`, of een lengte naast `length` van de `WardenAttackSpec`;
  - een timeline-waarde die een lijst is;
  - een misvormde `shake`/`dust`;
  - een bone die niet in de geo staat;
  - een key die geen tijd is;
  - een marker na het einde van de clip.
- *Waarschuwingen:*
  - onbekende tokens (de client negeert ze);
  - keys of markers buiten het tickraster;
  - Euler-stappen > 90° tussen twee keys;
  - catmullrom en linear gemengd in één kanaal;
  - een `contact` in een clip die geen aanval is.
- **Welke clips aanvallen zijn.** De specs worden uit `entity/warden/<veil|sun|ashsworn|unbound>/*.java` gelezen, en uit de
  `new WardenClips(file, prefix, specs, controllers)`-entries in `AnimationContactTest.WARDENS` (daar zetten M1–M4 hun specs; de wachter
  volgt uit `file`, bijvoorbeeld `"the_veil_warden.animation.json"`). Vorm:
  `WardenAttackSpec.of(clip, length, activeStart, recoveryEnd)` en `new WardenAttackSpec(clip, length, lock, activeStart, …)`. Argumenten
  mogen literals zijn, `static final int/String`-constanten (ook `Klasse.NAAM`) en eenvoudige rekenkunde. Een spec die de lint niet kan
  oplossen, telt wel als aanval, maar zonder tick-check (er komt een `note:`). Staat een clip twee keer met andere getallen (code en
  test), dan komt er een `note:` en telt de eerste (de code). Heeft een wachter nog geen enkele spec, dan geldt de
  vaste lijst in `WARDENS`. `--no-specs` forceert die lijst.
- `--easings` toont de namen uit de jar naast de MCP-lijst. Stand 2026-12-09: de jar heeft er 34. Dat zijn de 32 van de MCP plus `none`
  (alias van linear) en `catmullrom`.
- De JUnit-tests van MB-S (`AnimationContactTest`, `EasingNamesTest`) controleren hetzelfde in Gradle. De lint is de snelle lus direct na
  een export, zonder JVM.
- **Stand op de baseline: 17 fouten.** Alle 17 zijn "aanvalsclip zonder `contact`" (5 Sluier, 4 Zon, 3 Asgezworene, 5 Ontbonden). Die
  markers komen in M1–M4.

## 7. Bewezen bij de opzet (2026-12-09, GeckoLib-plugin 4.2.5)

- **Import → `.bbmodel` → heropenen → export**, getoetst met `roundtrip_check.py` tegen de JSON en geo van `7eed1763`:
  - alle 51 clips en alle 187 bones (cubes, pivots, UV) zijn functioneel gelijk;
  - de enige uitzondering is de Zon-verschuiving 0,88 → 0,90 s (§8.2);
  - een `pre` die Blockbench toevoegt op de eerste catmullrom-key van een kanaal dat na 0 begint, is inert (§8.3).
  - Dezelfde toets eerst in Bedrock Entity, daarna in `geckolib_model`: beide gelijk.
- **Herbouw uit de geëxporteerde JSON (§5) → heropenen → export** geeft byte voor byte dezelfde JSON. De export is deterministisch. Dat
  geldt ook vanuit een Blockbench zonder open tabs.
- **Easing** via de API op een linear-key: de export geeft `{"vector": […], "easing": "easeInExpo"}` en
  `{"vector": […], "easing": "easeOutBack", "easingArgs": [0.5]}`, zoals GeckoLib 4.9.3 het leest.
- **Screenshots** van de vier wachters en een pose-shot (Sluier `sweep` op tick 24): `build/test/shots/mbt-report/`.

## 8. Valkuilen (nagemeten, tenzij er "pluginbron" staat)

1. **Zonder de GeckoLib-plugin** (§0) valt Blockbench terug op Bedrock Entity, zonder easing en zonder `geckolib_*`-tools. `importModel`
   weigert dan met een melding. Open een `.bbmodel` in format `geckolib_model` nooit zonder de plugin.
2. **De export rondt key-tijden af op de snapping van de clip.** In Blockbench staat een key op 0,88 s, maar de JSON krijgt 0,90 s bij
   snapping 20. Wat je ziet is dus niet altijd wat het spel krijgt: zet keys op hele ticks.
3. **Blockbench schrijft soms een `pre`** die je niet zelf zette:
   - op de eerste catmullrom-key van een kanaal dat na 0 begint;
   - op een catmullrom-key na een linear-key;
   - op de key ná een step-key (zo bakt het step).

   GeckoLib maakt van `pre` een extra lineaire key 0,001 s eerder. Gemengd gaat het mis, zoals gemeten bij linear 0,9 → catmullrom 1,35
   → linear 2,2. Blockbench toont 1,35→2,2 als catmullrom (de interpolatie van de beginkey), maar GeckoLib speelt dat segment lineair
   (de easing van de eindkey). Daarom niet mengen (§6). De plugin past de preview van lineaire segmenten aan GeckoLib aan (de easing van
   de eindkey; pluginbron `keyframeGetLerp`), maar catmullrom niet.
4. **Bezier.** De Bedrock-export bakt bezier tot losse keys per tick, en dat geeft ruis in de JSON. De GeckoLib-export schrijft
   `"easing": "bezier"` (pluginbron), en dat speelt GeckoLib 4.9.3 als linear. Daarom: geen bezier.
5. **Een timeline-script van meerdere regels wordt een JSON-lijst.** GeckoLib maakt daar `"[contact;, shake:1.5:16;]"` van. Vóór MB-S
   `3360f2ba` werd `[contact` dan niet als contact herkend; nu leest `WardenInstruction.parseAll` die vorm wel (haken eraf, `,` telt als
   scheiding). Dat is een vangnet: zet alles op één regel. De lint weigert een lijst.
6. **Easing in een `pre`/`post`-key.**
   - GeckoLib leest `easing`/`easingArgs` alleen uit de vorm `{"vector": …}` (GeckoLib 4.9.3 `BakedAnimationsAdapter`, javap). Bij
     `pre`/`post` is `lerp_mode` de easing.
   - De plugin schrijft bij een key met twee datapunten toch `{"pre", "post", "easing"}` (pluginbron `geckolibGetArray`).
   - Gevolg: die easing valt in het spel weg. De lint weigert het.
7. **Teken van X en Y.** In de UI en de API van Blockbench is het teken omgekeerd ten opzichte van de JSON, voor rotatie X en Y en voor
   positie X. Gemeten: rotatie UI −6 is JSON 6, positie UI 0,8 is JSON −0,8. Vergelijk nooit getallen uit de UI met de JSON.
   `roundtrip_check.py` vergelijkt JSON met JSON.
8. **Undo en het Effects-kanaal.** `Undo.initEdit({animations: [a]})` draait een nieuw aangemaakte effects-animator niet terug. Een
   timeline-key verwijder je zelf (`kf.remove()`), of je sluit de tab zonder opslaan en opent opnieuw.
9. **Absolute paden.**
   - Een `.bbmodel` die je via het menu "Open" opent, heeft geen animatiepad. "Save animation" vraagt dan om een pad, en dat kan in een
     andere checkout liggen.
   - Open en exporteer daarom altijd met `WardenBB` en je eigen `repo`.
   - Textures laden via het relatieve pad uit de eigen checkout. De ingebedde kopie geldt alleen als dat pad ontbreekt.
10. **Blockbench wisselt na het laden soms van tab.**
    - Na `loadModelFile` kan Blockbench een paar frames later naar een andere tab springen. Uit een lege start kan zelfs het startscherm
      actief worden, met `Project` = 0.
    - Een render in dezelfde aanroep toont dan alleen het raster.
    - `open`, `importModel` en `screenshot` wachten daarom frames af en selecteren hun tab opnieuw (`settle`). Gebruik ze met `await`.
11. **`Animator.buildFile` zonder argumenten crasht** zodra de GeckoLib-plugin actief is (hij leest `arguments[1][0]`). `WardenBB` roept
    `buildFile(undefined, [])` aan, en dat betekent alle clips.
12. **`require` bestaat niet globaal** in Blockbench 5. Laad de helper met een directe `eval` (§3).

## 9. Niet gebouwd (backlog)

- De voet-op-de-grond-check in stance-vensters uit de oude MB-T-lijst. Die vraagt de geometrie en een pose-evaluatie. Je ziet het nu via
  `screenshot` met `clip`/`time`.
- Een framestrip-preview als vast script: `screenshot` met meerdere `time`-waarden dekt het voorlopig.
