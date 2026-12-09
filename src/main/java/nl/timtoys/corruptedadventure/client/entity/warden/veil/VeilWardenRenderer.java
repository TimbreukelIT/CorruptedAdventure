package nl.timtoys.corruptedadventure.client.entity.warden.veil;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.client.entity.warden.motion.Springs;
import nl.timtoys.corruptedadventure.client.entity.warden.motion.WardenGeoModel;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.veil.TheVeilWarden;
import nl.timtoys.corruptedadventure.entity.warden.motion.SpringChain;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenRig;
import nl.timtoys.corruptedadventure.entity.warden.veil.VeilAction;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.texture.AnimatableTexture;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.Color;

import java.util.ArrayList;
import java.util.List;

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
    private static final float MIST_ALPHA = 0.45F;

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
        if (warden.state() != WardenState.ACTIVE || warden.isDeadOrDying()) {
            return 1.0F;
        }
        float ticks = warden.actionTicks() + partialTick;
        float solid = warden.phase() == 2 && !inPedestalLight(warden) ? MIST_ALPHA : 1.0F;
        if (warden.action() == VeilAction.DISSOLVE) {
            return solid * Mth.clamp(1.0F - ticks / VeilAction.DISSOLVE.length(), 0.0F, 1.0F);
        }
        if (warden.action() == VeilAction.STRIKE) {
            return solid * Mth.clamp(ticks / 8.0F, 0.0F, 1.0F);
        }
        return solid;
    }

    private static boolean inPedestalLight(TheVeilWarden warden) {
        Vec3 centre = Vec3.atBottomCenterOf(warden.courtCentre());
        double dx = Math.abs(warden.getX() - centre.x) - VeilCloisterLayout.PEDESTAL;
        double dz = Math.abs(warden.getZ() - centre.z) - VeilCloisterLayout.PEDESTAL;
        double reach = ServerConfig.VEIL_WARDEN.sightCircleRadius.get() + warden.getBbWidth() / 2.0;
        return dx * dx + dz * dz <= reach * reach;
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
        super.preRender(poseStack, warden, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        // The baked model is shared: set on every draw.
        boolean broken = warden.phase() >= 3;
        model.getBone("seal_plate").ifPresent(bone -> bone.setHidden(broken));
        model.getBone("staff").ifPresent(bone -> bone.setHidden(broken));
    }

    @Override
    public void render(TheVeilWarden warden, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        if (alpha(warden, partialTick) > 0.02F) {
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
            int body = Color.ofRGBA(1.0F, 1.0F, 1.0F, alpha).argbInt();
            AnimatableTexture.setAndUpdate(VEIL);
            again(poseStack, warden, bakedModel, bufferSource, RenderType.entityTranslucent(VEIL), partialTick, packedLight,
                    packedOverlay, body);
            // The light does not fade with the body as fast: the eye and lantern show first and go last.
            int light = Color.ofRGBA(1.0F, 1.0F, 1.0F, Mth.clamp(alpha * 2.0F, 0.0F, 1.0F)).argbInt();
            if (warden.phase() >= 2) {
                ResourceLocation cracks = warden.phase() >= 3 ? CRACKS_3 : CRACKS_2;
                again(poseStack, warden, bakedModel, bufferSource, RenderType.entityTranslucentEmissive(cracks), partialTick,
                        FULL_BRIGHT, packedOverlay, light);
            }
            again(poseStack, warden, bakedModel, bufferSource, RenderType.entityTranslucentEmissive(GLOW), partialTick,
                    FULL_BRIGHT, packedOverlay, light);
        }

        private void again(PoseStack poseStack, TheVeilWarden warden, BakedGeoModel model, MultiBufferSource bufferSource,
                           RenderType type, float partialTick, int packedLight, int packedOverlay, int colour) {
            getRenderer().reRender(model, poseStack, bufferSource, warden, type, bufferSource.getBuffer(type), partialTick,
                    packedLight, packedOverlay, colour);
        }
    }
}
