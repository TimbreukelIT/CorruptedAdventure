# Bron-uittreksel: Twilight Forest progressiesysteem (1.21.1-branch)

- **Opgehaald:** 2026-12-09, via `gh api` (git tree) + `raw.githubusercontent.com` + sparse clone van branch `1.21.1`
- **Repo:** https://github.com/TeamTwilight/twilightforest/tree/1.21.1
- **Methode:** broncode gelezen (geen wiki; wiki.gg gaf 401, fandom 402). Alles hieronder is feit uit de code tenzij "afleiding" erbij staat.
- GitHub code search gaf 0 treffers (repo niet geïndexeerd); daarom tree + raw-bestanden.

## 1. De schakelaar: een gamerule, geen config
- `TFGameRules.ENFORCED_PROGRESSION_RULE` = gamerule **`tfEnforcedProgression`**, boolean, standaard `true`; bij wijziging gaat een
  `EnforceProgressionStatusPacket` naar alle spelers.
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/init/TFGameRules.java
- `LandmarkUtil.isProgressionEnforced(level)` leest die gamerule; alle checks lopen hierlangs.
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/util/landmarks/LandmarkUtil.java
- Wel in de common-config: `portalUnlockedByAdvancement` (string, standaard leeg) = advancement die nodig is om het TF-portaal te maken.
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/config/TFCommonConfig.java

## 2. Laag 1: biome-"Restrictions" met "Enforcements" (zone-straf)
- Data-driven registry `Restriction(hintStructureKey, enforcement, multiplier, lockedBiomeToast, advancements)`. Een biome is
  "restricted" voor een speler zolang die de genoemde advancements niet heeft.
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/util/Restriction.java
- Bootstrap per biome (`Restrictions.java`):
  | Biome | Straf | Multiplier | Vereiste advancement |
  |---|---|---|---|
  | dark_forest | darkness | 0 | progress_lich |
  | dark_forest_center | darkness | 0 | progress_knights |
  | swamp | hunger | 1 | progress_lich |
  | fire_swamp | fire | 8 (s) | progress_labyrinth |
  | snowy_forest | frost | 0 | progress_lich |
  | glacier | frost | 1 | progress_yeti |
  | highlands | acid_rain | 0.5 | progress_merge |
  | thornlands, final_plateau | acid_rain | 1.0 / 1.5 | progress_troll |
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/init/custom/Restrictions.java
- Vijf `Enforcements` (`Enforcements.java`): darkness (Darkness-effect elke 60 ticks), hunger (oplopende Hunger), fire
  (`igniteForSeconds(multiplier)`), frost (eigen `FROSTY`-effect), acid_rain (elke 5 ticks schade = multiplier, met geluid).
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/init/custom/Enforcements.java
- Server-side check elke 20 ticks in `PlayerTickEvent.Post` (niet voor creative/spectator); daarnaast wordt een **hint-mob** gespawnd
  die een hintboek droppt (cooldown 1200 ticks).
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/events/ProgressionEvents.java
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/util/Enforcement.java
- Client: `TFWeatherRenderer` tekent bij een restricted biome eigen "weer" (o.a. render-type `BLIZZARD` voor frost); een
  `LockedBiomeToastHandler` toont een toast met het icoon uit de Restriction.
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/client/renderer/TFWeatherRenderer.java
- Het TF-portaal (`TFTeleporter.moveToSafeCoords`) stuurt aankomst om naar een veilige (niet-restricted) biome.
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/world/TFTeleporter.java

## 3. Laag 2: structuurbescherming per speler ("progression lock")
`ProgressionEvents` registreert vijf listeners: block breken, block plaatsen (RightClickBlock), interactie, multiblock-plaatsen en
schade aan monsters. `isAreaProtected(level, player, pos)`:
- false voor creative, spectator, `FakePlayer`, of als de gamerule uit staat;
- zoekt de dichtstbijzijnde **landmark-StructureStart** in de chunk en test of `pos` in de bounding box van een **beschermd stuk**
  (`ProgressionPiece.isComponentProtected()`, standaard true) ligt;
- beschermd zolang de speler de advancements uit de structuur-config (`advancements_required`) mist.
- Gevolg: breken geannuleerd (behalve tag `progression_allow_breaking` = skull_chest, keepsake_casket, gravestone), plaatsen
  geannuleerd, interactie met tag `structure_banned_interactions` (lever, antibuilder, buttons, `#c:chests`) uit, en **spelers doen geen
  schade aan monsters in een beschermd gebied** (behalve Kobold).
- Bij een poging: `AreaProtectionPacket` naar spelers binnen 64 blokken; de client spawnt een visuele `ProtectionBox`-entity rond de
  bounding box. Elke 100 ticks een `StructureProtectionPacket` met de boxes van nabije vergrendelde structuren (beschermde boxes +4 opgeblazen).
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/events/ProgressionEvents.java
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/network/AreaProtectionPacket.java
- Klassen: `ProgressionStructure extends ConquerableStructure implements AdvancementLockedStructure, StructureHints`
  (commentaar: "Lich Tower/Labyrinth/Hydra Lair/Final Castle/etc"); `ProgressionPiece` (TODO in de code: VoxelShape-cache omdat
  ze nu elke keer alle pieces itereren).
  https://github.com/TeamTwilight/twilightforest/tree/1.21.1/src/main/java/twilightforest/world/components/structures/util

## 4. Wat "boss verslagen" betekent
- Progressie = **vanilla advancements** `twilightforest:progress_<boss>`. Voorbeeld `progress_lich`: OR van kill_lich, trophy,
  vier scepters, **was_in_fight**; AND kill_naga (vorige stap). Dus ook een item oppakken telt.
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/generated/resources/data/twilightforest/advancement/progress_lich.json
- Multiplayer-credit: attachment `MultiplayerInclusivityAttachment` op de boss onthoudt elke speler die schade deed
  (`LivingDamageEvent.Post`); bij de dood krijgt iedereen trigger `hurt_boss` = criterium `was_in_fight`. Loot-functies
  (`MultiplayerBasedAdditionLootFunction`, `MultiplayerBasedNumberProvider`) schalen met het aantal gekwalificeerde spelers.
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/components/entity/MultiplayerInclusivityAttachment.java
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/events/EntityEvents.java
- `BaseTFBoss.postmortem`: loot in een buffer, daarna in een kist; `LandmarkUtil.markStructureConquered(...)` markeert de structuur
  als veroverd (`TFStructureStart.isConquered`). Op Peaceful verdwijnt de boss en plaatst hij een spawner terug.
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/entity/boss/BaseTFBoss.java

## 5. Fysieke barrières
- `StrongholdShieldBlock`: van één kant (de "voorkant") breken gaat zeer traag (`digSpeed(stone)/1.5/100`), van de andere kant normaal.
- `TrophyPedestalBlock`: trophy erop → als een speler binnen 16 blokken `progress_lich` heeft (of de gamerule uit staat), worden alle
  shield-blokken binnen 5 blokken vernietigd; anders melding "pedestal_ineligible".
  https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/main/java/twilightforest/block/TrophyPedestalBlock.java
- Thornlands/Final Castle: Lamp of Cinders is het toast-icoon van de restriction (doornen verbranden); niet verder gelezen.

## Kort citaat
- ProgressionEvents-javadoc: "considered unbreakable for progression reasons" (≤15 woorden).
