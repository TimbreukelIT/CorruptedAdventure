package nl.timtoys.corruptedadventure.client.dungeon;

import net.minecraft.resources.ResourceLocation;
import nl.timtoys.corruptedadventure.CorruptedAdventure;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The fog profiles a dungeon region can name (D6). {@code veil_mist}: the white mist of the Onderkerk, thicker with
 * depth through the region's density, with a low wind and distant drips. {@code veil_low}: no full fog in the gully,
 * only a knee-high layer and a faint haze far off. {@code none}: no dungeon fog (a hole in a larger region). Emitters
 * without fog: {@code veil_seep} (mist flowing out under the closed portcullis) and {@code veil_plume} (the white
 * column above the gully).
 */
final class FogProfiles {
    /** Vanilla only (D6 question 2 = a): the soul sand valley's wind, low and soft. */
    private static final ResourceLocation LOW_WIND = ResourceLocation.withDefaultNamespace("ambient.soul_sand_valley.loop");

    static final FogProfile NONE = new FogProfile("none", true, false, 1.0F, 0.0F, 0.0F,
            null, 0.0F, 1.0F, false, FogProfile.Mist.NONE);
    static final FogProfile VEIL_MIST = new FogProfile("veil_mist", true, true, 1.0F, 0.1F, 0.9F,
            LOW_WIND, 0.35F, 0.7F, true, FogProfile.Mist.WISPS);
    /** Far plane three times the sight and the near plane at 45 % of it: a haze over the gully, never a wall. */
    static final FogProfile VEIL_LOW = new FogProfile("veil_low", true, true, 3.0F, 0.45F, 0.5F,
            null, 0.0F, 1.0F, false, FogProfile.Mist.KNEE);
    static final FogProfile VEIL_SEEP = new FogProfile("veil_seep", false, false, 1.0F, 0.0F, 0.0F,
            null, 0.0F, 1.0F, false, FogProfile.Mist.SEEP);
    static final FogProfile VEIL_PLUME = new FogProfile("veil_plume", false, false, 1.0F, 0.0F, 0.0F,
            null, 0.0F, 1.0F, false, FogProfile.Mist.PLUME);

    private static final Map<String, FogProfile> PROFILES = Map.of(NONE.id(), NONE, VEIL_MIST.id(), VEIL_MIST,
            VEIL_LOW.id(), VEIL_LOW, VEIL_SEEP.id(), VEIL_SEEP, VEIL_PLUME.id(), VEIL_PLUME);
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private FogProfiles() {
    }

    /** The profile of that id; an unknown one draws nothing (warned once). */
    static FogProfile of(String id) {
        FogProfile profile = PROFILES.get(id);
        if (profile == null) {
            if (WARNED.add(id)) {
                CorruptedAdventure.LOGGER.warn("Unknown dungeon fog profile '{}'; drawing no fog for it", id);
            }
            return NONE;
        }
        return profile;
    }
}
