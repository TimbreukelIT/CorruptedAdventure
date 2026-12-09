# D5c — textures en modellen van de dungeonblokken

Scope: `textures`. Worktree `P:/Projecten/Java/wt/f4-d5c`, branch `f4/dungeon-textures`, vanaf `f4/dungeon-int` met D5b.
Bron: besluit 3 (art direction: oud en edel, half aangetast, nooit speelgoedachtig), `31-concepten-grens-1-2.md` §0 "Beeld"
(licht alleen van zielkristal, koel wit-blauw, en kaarsen), plaat `docs/design/img/zegelwachter-grens1-2-de-sluierwachter.png`.

## 1. Doel en scope
De vanilla-placeholders van D5b vervangen door eigen modellen en textures, in de stijl van het Sluierklooster en de lantaarn van
de Sluierwachter:
- **`seal_hearth`**: lage stenen komfoor (12 × 8 × 12 px-model) met zegelrunen rond de rand en een zielkristalvlam (geanimeerde
  texture, 4–8 frames); een fijne witte corruptiescheur in de voet.
- **`veil_lamp`**: smeedijzeren kooi met zielkristal; drie toestanden: uit (doffe kooi, lege kristal), aan (wit-blauwe gloed),
  flakkeren (animatie met 2–3 helderheden). Hangend en staand model (nis en sokkel).
- **`veil_mist_barrier`**: doorschijnende, langzaam bewegende witte mist (geanimeerde texture, 16–32 frames, lage alpha),
  leesbaar als "dicht" maar niet als glas.

## 2. Bestanden en classes
- `tools/textures/dungeon_blocks.py`: genereert de PNG's (en `.mcmeta` voor animaties) reproduceerbaar uit code, zoals de
  bestaande generatoren in `tools/textures/`; paletten afgeleid van `soul_crystal_block` en de kloostersteen.
- `src/main/resources/assets/corruptedadventure/textures/block/{seal_hearth,seal_hearth_flame,veil_lamp_off,veil_lamp_on,
  veil_lamp_flicker,veil_mist_barrier}.png` (+ `.mcmeta`).
- Modellen: eigen elementen-modellen (komfoor, kooi) als handgeschreven of gegenereerde JSON onder `assets/.../models/block/`;
  de datagen-blockstates van D5b wijzen ernaar (alleen de modelverwijzing in de provider wijzigt; eigen blok in de provider).
- Blockbench MCP alleen als hij bereikbaar is (memory: localhost:3000); anders scripts.

## 3. Client/server-impact
Alleen assets. Geen code-pad op de server, geen payloads.

## 4. Tests
- `runData` schoon (texturepaden bestaan, ExistingFileHelper tevreden), output gecommit.
- Studio (`studio.sh template`-achtig of een kleine testopstelling): de drie blokken dag en nacht, lamp in drie toestanden, mist
  tegen een donkere gang; ≤ 6 shots in `build/test/shots/d5c-report/`, reviewer-agent kijkt naar "nooit speelgoed".

## 5. Definition of done
- [ ] Zes textures + animaties + modellen; generator reproduceerbaar (twee runs → zelfde bytes).
- [ ] Shots door main bekeken; `CODEBASE.md`-regel (generator, paden); `/code-review` (low); commits `textures: …`.

## 6. Open ontwerpvragen
- **VRAAG:** Vorm van de zegelhaard?
  - a. *(aanbevolen)* Lage komfoor (± ¾ blok hoog) met zielkristalvlam: leest als "site of grace" maar in kloostersteen.
  - b. Een zegelsteen in de vloer met een opstijgende lichtzuil (display), plat en subtiel.
  - c. Een kandelaar met kaarsen (huiselijker, minder herkenbaar als checkpoint).

## 7. Afhankelijkheden en omvang
Na D5b (blocknamen en states vast). Parallel met D5/D6/D7. Omvang **S**.
