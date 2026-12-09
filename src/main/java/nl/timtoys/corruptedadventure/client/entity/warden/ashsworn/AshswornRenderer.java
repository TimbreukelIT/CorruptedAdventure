package nl.timtoys.corruptedadventure.client.entity.warden.ashsworn;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.client.entity.warden.SealWardenRenderer;
import nl.timtoys.corruptedadventure.client.entity.warden.motion.Springs;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.AshswornWarden;
import nl.timtoys.corruptedadventure.entity.warden.motion.SpringChain;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenRig;
import nl.timtoys.corruptedadventure.registry.ModAshsworn;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the Ashsworn: asleep the grey statue under its crust of ash; awake the charred bronze with its embers glowing
 * (the shared emissive layer) and the white cracks of the corruption on top, which spread with every phase.
 */
public final class AshswornRenderer extends SealWardenRenderer<AshswornWarden> {
    /**
     * The head follows the look at half weight (stately, MOTION 5b); the six cloak strips and the jug on its chain swing
     * (MOTION MB-9, MB-11).
     */
    public static final WardenRig RIG = new WardenRig("head", 30.0F, 35.0F, 0.5F, chains(), List.of("torso", "head"));
    private static final ResourceLocation CRUST = texture("_crust");
    private static final ResourceLocation[] CRACKS = {texture("_cracks_1"), texture("_cracks_2"), texture("_cracks_3")};

    private AshswornRenderer(EntityRendererProvider.Context context) {
        super(context, CorruptedAdventure.id("ashsworn"), RIG, 3.0F);
        addRenderLayer(new Corruption(this));
    }

    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModAshsworn.ASHSWORN.get(), AshswornRenderer::new);
    }

    private static ResourceLocation texture(String suffix) {
        return CorruptedAdventure.id("textures/entity/ashsworn" + suffix + ".png");
    }

    private static List<SpringChain> chains() {
        List<SpringChain> chains = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            chains.add(Springs.cloth(List.of("cloak_" + i, "cloak_" + i + "_tail")));
        }
        chains.add(Springs.pendulum(List.of("chain", "jug")));
        return List.copyOf(chains);
    }

    @Override
    public ResourceLocation getTextureLocation(AshswornWarden warden) {
        return warden.state() == WardenState.SLEEPING ? CRUST : super.getTextureLocation(warden);
    }

    @Override
    public RenderType getRenderType(AshswornWarden warden, ResourceLocation texture, MultiBufferSource buffers,
                                    float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }

    private static final class Corruption extends GeoRenderLayer<AshswornWarden> {
        private Corruption(AshswornRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, AshswornWarden warden, BakedGeoModel model, RenderType renderType,
                           MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int packedLight,
                           int packedOverlay) {
            if (warden.state() == WardenState.SLEEPING) {
                return;
            }
            RenderType cracks = RenderType.entityTranslucentEmissive(CRACKS[Math.clamp(warden.phase(), 1, 3) - 1]);
            getRenderer().reRender(model, poseStack, buffers, warden, cracks, buffers.getBuffer(cracks), partialTick,
                    packedLight, OverlayTexture.NO_OVERLAY, -1);
        }
    }
}
