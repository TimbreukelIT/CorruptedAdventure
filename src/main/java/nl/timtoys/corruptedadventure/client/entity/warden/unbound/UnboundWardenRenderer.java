package nl.timtoys.corruptedadventure.client.entity.warden.unbound;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.client.entity.warden.SealWardenRenderer;
import nl.timtoys.corruptedadventure.client.entity.warden.motion.Springs;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenRig;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundWarden;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.Color;

import java.util.List;

/**
 * The Unbound Warden: asleep a statue of seal stone ({@code unbound_warden_stone.png}, no glow, no mist); awake old steel
 * with its glow mask and the see-through mantle of poison mist as a second pass. The chains are drawn until they have
 * snapped away in the unbinding (phase 2); the six loose plates circle him in world space (his turning does not drag
 * them), wider and faster once he is unbound, with a burst when the chains snap. Drifting in phase 2 he leans into his
 * way. The circle and the lean are counted on the entity ({@link UnboundWarden#orbitAngle}, {@link UnboundWarden#leanForward}).
 */
public final class UnboundWardenRenderer extends SealWardenRenderer<UnboundWarden> {
    /**
     * The head follows the look; the long back mantle and its two side flaps swing (MOTION MB-9, MB-11). The chains
     * that bind him run to the floor and stay still.
     */
    public static final WardenRig RIG = new WardenRig("head", 30.0F, 35.0F, 1.0F, List.of(
            Springs.heavyCloth(List.of("mantle_1", "mantle_2", "mantle_3")),
            Springs.cloth(List.of("mantle_flap_left", "mantle_skirt_left")),
            Springs.cloth(List.of("mantle_flap_right", "mantle_skirt_right"))), List.of("chest", "head"));
    /** Height he leans about (his middle), blocks. */
    private static final float LEAN_PIVOT = 5.5F;
    private static final ResourceLocation STONE = CorruptedAdventure.id("textures/entity/unbound_warden_stone.png");
    private static final ResourceLocation MANTLE = CorruptedAdventure.id("textures/entity/unbound_warden_mantle.png");

    UnboundWardenRenderer(EntityRendererProvider.Context context) {
        super(context, CorruptedAdventure.id("unbound_warden"), RIG, 2.5F);
        addRenderLayer(new GeoRenderLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, UnboundWarden warden, BakedGeoModel model, RenderType renderType,
                               MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick, int packedLight,
                               int packedOverlay) {
                if (warden.state() == WardenState.SLEEPING || warden.isInvisible()) {
                    return;
                }
                RenderType mist = RenderType.entityTranslucent(MANTLE);
                getRenderer().reRender(model, poseStack, bufferSource, warden, mist, bufferSource.getBuffer(mist), partialTick,
                        packedLight, packedOverlay, Color.WHITE.argbInt());
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(UnboundWarden warden) {
        return warden.state() == WardenState.SLEEPING ? STONE : super.getTextureLocation(warden);
    }

    @Override
    public void renderRecursively(PoseStack poseStack, UnboundWarden warden, GeoBone bone, RenderType renderType,
                                  MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick,
                                  int packedLight, int packedOverlay, int colour) {
        pose(warden, bone, partialTick);
        super.renderRecursively(poseStack, warden, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight,
                packedOverlay, colour);
    }

    /** Leans the whole model about his middle into the drift (a pose-stack turn: no bone is touched). */
    @Override
    protected void applyRotations(UnboundWarden warden, PoseStack poseStack, float ageInTicks, float rotationYaw,
                                  float partialTick, float nativeScale) {
        super.applyRotations(warden, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
        float forward = warden.leanForward(partialTick);
        float left = warden.leanLeft(partialTick);
        if (Math.abs(forward) > 0.01F || Math.abs(left) > 0.01F) {
            poseStack.translate(0.0F, LEAN_PIVOT, 0.0F);
            // After the yaw turn the model faces -z and its left is -x (GeckoLib mirrors x).
            poseStack.mulPose(Axis.XP.rotationDegrees(-forward));
            poseStack.mulPose(Axis.ZP.rotationDegrees(left));
            poseStack.translate(0.0F, -LEAN_PIVOT, 0.0F);
        }
    }

    private static void pose(UnboundWarden warden, GeoBone bone, float partialTick) {
        WardenState state = warden.state();
        String name = bone.getName();
        if (name.startsWith("chain_")) {
            bone.setHidden(state == WardenState.ACTIVE && !warden.chained());
        } else if (name.equals("orbit")) {
            bone.setHidden(state == WardenState.SLEEPING);
            // Set, not added: the circle is the same every frame whatever the clip did, in world space.
            float body = Mth.rotLerp(partialTick, warden.yBodyRotO, warden.yBodyRot) * Mth.DEG_TO_RAD;
            bone.setRotY(warden.orbitAngle(partialTick) + body);
            if (!warden.isDeadOrDying()) {
                float spread = warden.orbitSpread();
                bone.setScaleX(spread);
                bone.setScaleZ(spread);
            }
        }
    }
}
