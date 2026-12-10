package nl.timtoys.corruptedadventure.client.entity.warden.sun;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.client.entity.warden.motion.Springs;
import nl.timtoys.corruptedadventure.client.entity.warden.motion.WardenGeoModel;
import nl.timtoys.corruptedadventure.entity.warden.motion.SpringChain;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenRig;
import nl.timtoys.corruptedadventure.entity.warden.sun.SunWarden;
import nl.timtoys.corruptedadventure.entity.warden.sun.SunWardenContent;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the Sun Warden: the statue under its sand crust while it sleeps, then one texture per phase (the white cracks
 * run further), each with its glowmask, switched on the break frame of the phase clip. The seal runes light per filled
 * pedestal, and in phase 3 half the sun disc is gone (its shards fly off in the clip first).
 */
public final class SunWardenRenderer extends GeoEntityRenderer<SunWarden> {
    /** The head follows the look; the five mantle strips swing (MOTION MB-9, MB-11). */
    public static final WardenRig RIG = new WardenRig("head", 30.0F, 35.0F, 1.0F, chains(), List.of("torso", "head"));
    private static final ResourceLocation STATUE = texture("sun_warden_statue");
    private static final ResourceLocation PHASE_1 = texture("sun_warden");
    private static final ResourceLocation PHASE_2 = texture("sun_warden_p2");
    private static final ResourceLocation PHASE_3 = texture("sun_warden_p3");

    private SunWardenRenderer(EntityRendererProvider.Context context) {
        super(context, new WardenGeoModel<>(CorruptedAdventure.id("sun_warden"), RIG));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        shadowRadius = 2.5F;
    }

    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SunWardenContent.SUN_WARDEN.get(), SunWardenRenderer::new);
    }

    private static ResourceLocation texture(String name) {
        return CorruptedAdventure.id("textures/entity/" + name + ".png");
    }

    private static List<SpringChain> chains() {
        List<SpringChain> chains = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            chains.add(Springs.cloth(List.of("mantle_" + i, "mantle_" + i + "_low")));
        }
        return List.copyOf(chains);
    }

    @Override
    public ResourceLocation getTextureLocation(SunWarden warden) {
        if (warden.looksAsleep()) {
            return STATUE;
        }
        return switch (warden.shownPhase()) {
            case 1 -> PHASE_1;
            case 2 -> PHASE_2;
            default -> PHASE_3;
        };
    }

    @Override
    public void preRender(PoseStack poseStack, SunWarden warden, BakedGeoModel model, MultiBufferSource bufferSource,
                          VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay,
                          int colour) {
        // The baked model is shared: set every bone's visibility on every render.
        for (int i = 0; i < 4; i++) {
            hide(model, "rune_lit_" + (i + 1), (warden.runes() & 1 << i) == 0);
        }
        hide(model, "disc_break", warden.shownPhase() >= 3 && !warden.looksAsleep());
        super.preRender(poseStack, warden, model, bufferSource, buffer, isReRender, partialTick, packedLight,
                packedOverlay, colour);
    }

    private static void hide(BakedGeoModel model, String bone, boolean hidden) {
        model.getBone(bone).ifPresent(found -> found.setHidden(hidden));
    }

    @Override
    protected float getDeathMaxRotation(SunWarden warden) {
        return 0.0F;
    }

    @Override
    public int getPackedOverlay(SunWarden warden, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(warden.hurtTime > 0 && !warden.isDeadOrDying()));
    }
}
