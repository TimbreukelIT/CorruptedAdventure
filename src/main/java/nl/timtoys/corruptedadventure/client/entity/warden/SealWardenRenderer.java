package nl.timtoys.corruptedadventure.client.entity.warden;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import nl.timtoys.corruptedadventure.client.entity.warden.motion.WardenGeoModel;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenRig;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * What every warden's renderer shares: the GeckoLib model by name ({@code geo/entity/<name>.geo.json},
 * {@code animations/entity/<name>.animation.json}, {@code textures/entity/<name>.png}) with the client motion of its
 * {@link WardenRig} on top ({@link WardenGeoModel}), the emissive layer ({@code <name>_glowmask.png}) that is out while
 * it sleeps, no vanilla death roll, and the statue standing still (no red flash). A warden's renderer adds its own
 * layers (stone crust, corruption per phase) after this constructor.
 */
public class SealWardenRenderer<T extends SealWarden> extends GeoEntityRenderer<T> {
    protected SealWardenRenderer(EntityRendererProvider.Context context, ResourceLocation name, WardenRig rig, float shadow) {
        super(context, new WardenGeoModel<>(name, rig));
        addRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, T warden, BakedGeoModel model, RenderType renderType,
                               MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick, int packedLight,
                               int packedOverlay) {
                if (warden.state() != WardenState.SLEEPING) {
                    super.render(poseStack, warden, model, renderType, bufferSource, buffer, partialTick, packedLight,
                            packedOverlay);
                }
            }
        });
        shadowRadius = shadow;
    }

    @Override
    protected float getDeathMaxRotation(T warden) {
        return 0.0F;
    }

    @Override
    public int getPackedOverlay(T warden, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(warden.hurtTime > 0 && !warden.isDeadOrDying()));
    }
}
