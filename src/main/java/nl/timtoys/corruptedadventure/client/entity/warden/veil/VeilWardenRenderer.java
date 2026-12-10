package nl.timtoys.corruptedadventure.client.entity.warden.veil;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.client.entity.warden.motion.Springs;
import nl.timtoys.corruptedadventure.client.entity.warden.motion.WardenGeoModel;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.veil.TheVeilWarden;
import nl.timtoys.corruptedadventure.entity.warden.motion.SpringChain;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenRig;
import nl.timtoys.corruptedadventure.entity.warden.veil.VeilAction;
import nl.timtoys.corruptedadventure.entity.warden.veil.VeilWardenMotion;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.texture.AnimatableTexture;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.Color;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Draws The Veil Warden: asleep as weathered stone ({@code _statue}), awake as steel and mask with the see-through veil
 * mantle, its glow (eye, cracks, runes, lantern, core) and the corruption grown per phase. In phase 3 the breast seal,
 * staff and lantern are gone. It fades as it dissolves, and in phase 2 stands half there until it is in a pedestal's
 * light, where it can be hit.
 */
public final class VeilWardenRenderer extends GeoEntityRenderer<TheVeilWarden> {
    /** The head follows the look; the eight veil strips and the lantern on the staff swing (MOTION MB-9, MB-11). */
    public static final WardenRig RIG = new WardenRig("head", 30.0F, 35.0F, 1.0F, chains(), List.of("torso", "head"));
    private static final ResourceLocation STATUE = texture("_statue");
    private static final ResourceLocation VEIL = texture("_veil");
    private static final ResourceLocation GLOW = texture("_glowmask");
    private static final ResourceLocation CRACKS_2 = texture("_cracks2");
    private static final ResourceLocation CRACKS_3 = texture("_cracks3");
    private static final int FULL_BRIGHT = 0xF000F0;
    /** The dying fade (MOTION M1 #7): from this tick of its death over the rest of it. */
    private static final float DEATH_FADE_FROM = TheVeilWarden.DEATH_FADE_FROM;
    private static final float DEATH_FADE = 30.0F;
    /** Coming out of the mist it is solid over these ticks; the lantern glows up to this while it is still gone. */
    private static final float APPEAR_FADE = 10.0F;
    private static final float APPEAR_GLOW = 0.6F;
    /** Ticks the crack textures cross-fade after the break; the staff falls this long before it is gone. */
    private static final float CRACK_FADE = 20.0F;
    private static final int STAFF_FALLS = 12;
    /** The halo's own turn: 0.6 degrees a tick. */
    private static final float HALO_SPIN = 0.6F * Mth.DEG_TO_RAD;
    private static final Set<String> HALO_BONES = Set.of("halo", "halo_shards");

    public VeilWardenRenderer(EntityRendererProvider.Context context) {
        super(context, new WardenGeoModel<>(CorruptedAdventure.id("the_veil_warden"), RIG));
        addRenderLayer(new Layers(this));
        shadowRadius = 2.2F;
    }

    private static ResourceLocation texture(String suffix) {
        return CorruptedAdventure.id("textures/entity/the_veil_warden" + suffix + ".png");
    }

    private static List<SpringChain> chains() {
        List<SpringChain> chains = new ArrayList<>();
        for (String strip : List.of("front_right", "front_left", "side_right", "side_left", "back_right", "back_left",
                "back_mid_right", "back_mid_left")) {
            String bone = "slip_" + strip + "_";
            chains.add(Springs.cloth(List.of(bone + "a", bone + "b", bone + "c")));
        }
        chains.add(Springs.pendulum(List.of("lantern")));
        return List.copyOf(chains);
    }

    static boolean isStone(TheVeilWarden warden) {
        return warden.state() == WardenState.SLEEPING
                || warden.state() == WardenState.WAKING && warden.ticksInState() < TheVeilWarden.STONE_BURSTS;
    }

    /** 0 = not there at all, 1 = solid. */
    static float alpha(TheVeilWarden warden, float partialTick) {
        if (warden.isVeiled()) {
            return 0.0F;
        }
        if (warden.isDeadOrDying()) {
            // It sinks down as a statue, then dissolves into the mist.
            float t = Mth.clamp((warden.deathTime + partialTick - DEATH_FADE_FROM) / DEATH_FADE, 0.0F, 1.0F);
            return 1.0F - t * t;
        }
        if (warden.state() != WardenState.ACTIVE) {
            return 1.0F;
        }
        float ticks = warden.actionTicks() + partialTick;
        float solid = warden.solidity(partialTick);
        if (warden.action() == VeilAction.DISSOLVE) {
            return solid * Mth.clamp(1.0F - ticks / VeilWardenMotion.DISSOLVE_TICKS, 0.0F, 1.0F);
        }
        if (warden.action() == VeilAction.STRIKE) {
            float t = Mth.clamp(ticks / APPEAR_FADE, 0.0F, 1.0F);
            return solid * (1.0F - (1.0F - t) * (1.0F - t));
        }
        return solid;
    }

    /**
     * Its lantern's glow while it is still gone, the last ticks before it comes out of the mist: its light gives it
     * away (MOTION M1 #4).
     */
    static float appearGlow(TheVeilWarden warden, float partialTick) {
        if (!warden.isVeiled() || warden.action() != VeilAction.HIDDEN) {
            return 0.0F;
        }
        float lead = VeilWardenMotion.APPEAR_LEAD;
        float into = warden.actionTicks() + partialTick - (ServerConfig.VEIL_WARDEN.hiddenTicks.get() - lead);
        return APPEAR_GLOW * Mth.clamp(into / lead, 0.0F, 1.0F);
    }

    /** 0 to 1 over the ticks after the phase clip's break frame: the new cracks come in, the old ones go. */
    private static float crackFade(TheVeilWarden warden, float partialTick) {
        return Mth.clamp((warden.phaseAge() + partialTick - TheVeilWarden.phaseBreakTick()) / CRACK_FADE, 0.0F, 1.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(TheVeilWarden warden) {
        return isStone(warden) ? STATUE : super.getTextureLocation(warden);
    }

    @Override
    public RenderType getRenderType(TheVeilWarden warden, ResourceLocation texture, MultiBufferSource bufferSource,
                                    float partialTick) {
        return alpha(warden, partialTick) < 1.0F ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public Color getRenderColor(TheVeilWarden warden, float partialTick, int packedLight) {
        return Color.ofRGBA(1.0F, 1.0F, 1.0F, alpha(warden, partialTick));
    }

    @Override
    public void preRender(PoseStack poseStack, TheVeilWarden warden, BakedGeoModel model, MultiBufferSource bufferSource,
                          VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay,
                          int colour) {
        if (!isReRender) {
            // Down a step (off the plinth) it sinks over a few ticks instead of in one (MOTION M1 #6; up is the shared
            // StepSmoother's); the layers inherit it.
            poseStack.translate(0.0, warden.stepLag(partialTick), 0.0);
        }
        super.preRender(poseStack, warden, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        // The baked model is shared: set on every draw. The seal bursts on the break frame, the staff is gone once it fell.
        boolean broken = warden.shownPhase() >= 3;
        boolean fallen = broken && warden.phaseAge() >= TheVeilWarden.phaseBreakTick() + STAFF_FALLS;
        model.getBone("seal_plate").ifPresent(bone -> bone.setHidden(broken));
        model.getBone("staff").ifPresent(bone -> bone.setHidden(fallen));
    }

    /** The seal halo turns slowly on its own (MOTION M1 #8), on top of what the clips do with it. */
    @Override
    public void renderRecursively(PoseStack poseStack, TheVeilWarden warden, GeoBone bone, RenderType renderType,
                                  MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick,
                                  int packedLight, int packedOverlay, int colour) {
        boolean halo = HALO_BONES.contains(bone.getName()) && !isStone(warden);
        float rotZ = bone.getRotZ();
        if (halo) {
            bone.setRotZ(rotZ + (warden.tickCount + partialTick) * HALO_SPIN);
        }
        super.renderRecursively(poseStack, warden, bone, renderType, bufferSource, buffer, isReRender, partialTick,
                packedLight, packedOverlay, colour);
        if (halo) {
            bone.setRotZ(rotZ);
        }
    }

    @Override
    public void render(TheVeilWarden warden, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        if (alpha(warden, partialTick) > 0.02F || appearGlow(warden, partialTick) > 0.02F) {
            super.render(warden, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        }
    }

    @Override
    protected float getDeathMaxRotation(TheVeilWarden warden) {
        return 0.0F;
    }

    @Override
    public int getPackedOverlay(TheVeilWarden warden, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(warden.hurtTime > 0 && !warden.isDeadOrDying()));
    }

    /** The mantle, the corruption of the phase and the glow, in that order. */
    private static final class Layers extends GeoRenderLayer<TheVeilWarden> {
        private Layers(VeilWardenRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, TheVeilWarden warden, BakedGeoModel bakedModel, RenderType renderType,
                           MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick, int packedLight,
                           int packedOverlay) {
            if (isStone(warden)) {
                return;
            }
            float alpha = alpha(warden, partialTick);
            if (alpha > 0.02F) {
                int body = Color.ofRGBA(1.0F, 1.0F, 1.0F, alpha).argbInt();
                AnimatableTexture.setAndUpdate(VEIL);
                again(poseStack, warden, bakedModel, bufferSource, RenderType.entityTranslucent(VEIL), partialTick,
                        packedLight, packedOverlay, body);
            }
            // The light does not fade with the body as fast: the eye and lantern show first and go last.
            float glow = Math.max(Mth.clamp(alpha * 2.0F, 0.0F, 1.0F), appearGlow(warden, partialTick));
            if (alpha > 0.02F && warden.shownPhase() >= 2) {
                float fade = warden.phase() == warden.shownPhase() ? crackFade(warden, partialTick) : 1.0F;
                cracks(poseStack, warden, bakedModel, bufferSource, partialTick, packedOverlay,
                        warden.shownPhase() >= 3 ? CRACKS_3 : CRACKS_2, glow * fade);
                if (warden.shownPhase() >= 3 && fade < 1.0F) {
                    cracks(poseStack, warden, bakedModel, bufferSource, partialTick, packedOverlay, CRACKS_2,
                            glow * (1.0F - fade));
                }
            }
            int light = Color.ofRGBA(1.0F, 1.0F, 1.0F, glow).argbInt();
            again(poseStack, warden, bakedModel, bufferSource, RenderType.entityTranslucentEmissive(GLOW), partialTick,
                    FULL_BRIGHT, packedOverlay, light);
        }

        private void cracks(PoseStack poseStack, TheVeilWarden warden, BakedGeoModel model, MultiBufferSource bufferSource,
                            float partialTick, int packedOverlay, ResourceLocation texture, float alpha) {
            if (alpha > 0.01F) {
                again(poseStack, warden, model, bufferSource, RenderType.entityTranslucentEmissive(texture), partialTick,
                        FULL_BRIGHT, packedOverlay, Color.ofRGBA(1.0F, 1.0F, 1.0F, alpha).argbInt());
            }
        }

        private void again(PoseStack poseStack, TheVeilWarden warden, BakedGeoModel model, MultiBufferSource bufferSource,
                           RenderType type, float partialTick, int packedLight, int packedOverlay, int colour) {
            getRenderer().reRender(model, poseStack, bufferSource, warden, type, bufferSource.getBuffer(type), partialTick,
                    packedLight, packedOverlay, colour);
        }
    }
}
