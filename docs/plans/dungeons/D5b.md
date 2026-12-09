# D5b — dungeonblokken: zegelhaard, sluierlamp, mistbarrière

Scope: `blocks`. Worktree `P:/Projecten/Java/wt/f4-d5b`, branch `f4/dungeon-blocks`, vanaf `main` met D1·0.
Bron: besluiten 33 (zegelhaard), 35 (alleen lichtbronnen plaatsen), 26 + `31-concepten-grens-1-2.md` A6 (sluierlamp: rechtsklik,
gratis, 30 s, 3 s flakkeren, licht 12; mistpoort = barrière ↔ lucht + deeltjes), besluit 32 (zijloot).

## 1. Doel en scope
De eigen blokken die de proef nodig heeft, met gedrag, blockstates, loot, tags en taal. Uiterlijk met **vanilla-textures als
placeholder** (de eigen textures en modellen doet D5c). Het valhek, de deuren en de hendel zijn vanilla blokken (tralies, steen,
`lever`): geen eigen blok nodig.

## 2. Bestanden en classes
```java
// block/dungeon/SealHearthBlock.java — zegelhaard: lage komfoor met zielkristalvlam
public final class SealHearthBlock extends Block {
    // licht 12, onbreekbaar in survival (destroyTime −1, explosieweerstand 3.600.000), geen drop
    // use → DungeonSignals.fire(level, pos, "hearth", player) (rechtsklik geeft de melding; activeren: zie VRAAG D4)
    // animateTick: blauwwitte vlam-deeltjes (common Block-methode, draait alleen client-side; geen client-class)
}
// block/dungeon/VeilLampBlock.java — sluierlamp in een nis
public final class VeilLampBlock extends Block {
    public static final BooleanProperty LIT; public static final BooleanProperty FIXED;     // FIXED: blijvend aan (na de miniboss)
    public static final EnumProperty<Phase> PHASE;  // OFF, LIT, FLICKER
    // use (leeg of met item) → LIT, scheduleTick(litTicks); tick → FLICKER (flickerTicks, licht wisselt 12/6) → OFF
    // elke wissel → DungeonSignals.fire(level, pos, "veil_lamp", by) zodat VeilDungeonSystem lamp.<id> bijhoudt
    // FIXED=true negeert timers; lichtniveau via state (12 aan, 6 flakkerend, 2 uit = gloed van de lege kooi)
}
// block/dungeon/MistBarrierBlock.java — mistpoort (veil_mist_barrier)
public final class MistBarrierBlock extends Block {
    // volle botsing, half doorschijnend (renderlaag translucent, noOcclusion), onbreekbaar, geen drop, licht 0
    // animateTick: witte mistdeeltjes die naar buiten "stromen"; geen zuurstof-/schade-effect
}
```
- `registry/ModBlocks`: eigen blok "dungeon blocks (D5b)" met `seal_hearth`, `veil_lamp`, `veil_mist_barrier` (+ block items voor
  creative en de studio; niet in de creative tab van spelers? zie §6).
- Config (getallen): `[dungeons.blocks] veilLampLitSeconds = 30`, `veilLampFlickerSeconds = 3`.
- Datagen (eigen blok per provider): blockstates + modellen met vanilla-textures (`soul_lantern`, `stone_bricks`,
  `white_stained_glass`), loot: geen drops voor de drie blokken, plus `data/corruptedadventure/loot_table/chests/veil_ossuary.json`
  (placeholder, inhoud volgens VRAAG D5 zijloot), tag `corruptedadventure:dungeon_light_sources` (`torch`, `wall_torch`,
  `soul_torch`, `soul_wall_torch`, `lantern`, `soul_lantern`; kaarsen niet: die stapelen), taal `en_us` + `nl_nl`
  ("Seal Hearth"/"Zegelhaard", "Veil Lamp"/"Sluierlamp", "Veil Mist"/"Sluiermist").
- Hergebruik: `SealPedestalBlock` (onbreekbaar blok met eigen gebruik binnen de tempelbescherming), bestaande datagen-providers.

## 3. Client/server-impact
Gedrag server-side (use, scheduled ticks); `animateTick` is de vanilla common-methode die alleen de client aanroept. Geen
payloads. `TempleProtection.onUseOnBlock` laat het eigen gebruik van blokken al toe (`:75-82`), dus lampen werken in de tempel.

## 4. Tests
- GameTests `DungeonBlockGameTests` (batch `dungeon_d5b`): lamp aan bij gebruik, na `litTicks` FLICKER, daarna OFF (config in de
  test kort); FIXED blijft aan; signaal komt aan (test-`DungeonSystem` telt `onSignal`, of no-op-stub vóór D4); barrière houdt een
  speler tegen; geen drops bij breken in creative; loot table `chests/veil_ossuary` geeft ≥ 1 item.
- `runData` (geen diff na de tweede run) en de output committen.
- Screenshots (≤ 4, `build/test/shots/d5b-report/`): de drie blokken in de studio, dag en nacht (lamp aan/uit).

## 5. Definition of done
- [x] Drie blokken geregistreerd, werkend, onbreekbaar in survival; tag en loot table aanwezig; `runData` schoon.
- [x] GameTests groen; `ClientIsolationTest` groen.
- [x] `CODEBASE.md`: blokken, tag, loot table onder "Dungeonblokken (D5b)"; `/code-review` (low); commits `blocks: …`.

## 6. Open ontwerpvragen
- **VRAAG:** Komen de drie blokken in de creative tab?
  - a. *(aanbevolen)* Ja, in een dev/creative-tab voor bouwen en de studio; in survival zijn ze niet te verkrijgen.
  - b. Nee, alleen via `/give`.
- (Lamp-kosten "gratis" en 30 s komen uit concept A; de getallen staan in de config en worden bij de teststop afgesteld.)

## 7. Afhankelijkheden en omvang
Start na D1·0 (gebruikt `DungeonSignals`). Levert aan D4 (tag voor `dungeon_d4_tag`), D5 (blokken in het plan), D5c (modellen
en texturepaden), D7 (`VeilLampBlock.LIT` voor de mistgeboren-regel). Omvang **S–M**, ~400 regels.

## Uitvoering (D5b, 2026-12-09)
- Registers: `registry/ModDungeonBlocks` in plaats van een blok in `ModBlocks`: de ringtab-indeling (`RingSections`) zou de blokken
  anders in tab ring 5 zetten, en de blok-loot van `ModBlocks` hoeft ze niet te kennen (geen drops). Zelfde patroon als `ModWardens`.
- `VeilLampBlock`: één `PHASE` (off, lit, flicker_1..6, fixed) in plaats van `LIT` + `FIXED` + `PHASE`, zodat er geen ongeldige
  combinaties zijn; gebruik `VeilLampBlock.isLit(state)` (brandt, flakkert of fixed). Timer via scheduled ticks; opnieuw aansteken
  wist de lopende tick (`LevelTicks.clearArea`). Off/fixed mag code met een gewone `setBlock` zetten.
- `MistBarrierBlock` erft van `TransparentBlock` (glas-gedrag: geen binnenvlakken, geen schaduw).
- Het signaal-tellen uit §4 kan pas met D4 (`DungeonSignals.fire` is nog een no-op); de GameTests lopen het pad wel door.
- Textures: vanilla-placeholders in `datagen/model/DungeonBlockModels` (zie `CODEBASE.md`); D5c vervangt daar alleen de modellen.

## Voorlopig (bevestigen bij de teststop)
Zie `voorlopig-dungeons.md` §D5b: creative tab, zijloot-inhoud, herstart bij opnieuw klikken, flakkerpatroon, hangende lamp,
geluiden, mistdeeltjes, wither/dragon-immuun.

## Testresultaat (2026-12-09)
- `compileJava` + `ModCreativeTabsTest` (5) + `ClientIsolationTest` (2) groen; `runData` twee keer, tweede run zonder diff.
- Volledige GameTest-suite één keer: 148/149 groen, alle 7 van `dungeon_d5b`; rood alleen de bekende flaky
  `nexttobigwateritrisesoutofit` (De Verloren Hoeder, `docs/backlog.md`).
- Screenshots overgeslagen (licht testen; met vanilla-placeholders weinig zeggend): D5c maakt de studio-shots met de echte modellen.
