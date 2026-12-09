package nl.timtoys.corruptedadventure.client.entity.warden.motion;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationProcessor;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Our additive writes on a bone no clip keys, run through GeckoLib's own processor frame after frame (review MB-C):
 * without {@link WardenGeoModel#settle} GeckoLib keeps the written value and the next offset lands on top of it.
 */
class BoneSettleTest {
    private static final float OFFSET = 0.1F;

    @Test
    void geckoLibKeepsABoneWeWroteUnlessSettled() {
        Scene scene = new Scene();
        scene.frame(scene.first, 10);
        scene.head.setRotY(scene.head.getRotY() + OFFSET);
        scene.frame(scene.first, 11);
        // The premise of the fix: the marked bone was not set back to rest.
        assertEquals(OFFSET, scene.head.getRotY(), 1.0E-6F);
    }

    @Test
    void aSettledOffsetDoesNotPileUpOver200Frames() {
        Scene scene = new Scene();
        for (int frame = 0; frame < 200; frame++) {
            scene.frame(scene.first, 10 + frame);
            assertEquals(0.0F, scene.head.getRotY(), 1.0E-6F, "at rest again in frame " + frame);
            assertEquals(0.0F, scene.head.getPosY(), 1.0E-6F, "at rest again in frame " + frame);
            scene.head.setRotY(scene.head.getRotY() + OFFSET);
            scene.head.setPosY(scene.head.getPosY() + 1.0F);
            WardenGeoModel.settle(scene.processor.getRegisteredBones());
        }
    }

    @Test
    void twoWardensOfAKindShareNoOffset() {
        Scene scene = new Scene();
        scene.frame(scene.first, 10);
        scene.head.setRotY(scene.head.getRotY() + 0.3F);
        WardenGeoModel.settle(scene.processor.getRegisteredBones());
        scene.frame(scene.second, 10);
        assertEquals(0.0F, scene.head.getRotY(), 1.0E-6F);
    }

    /** One baked bone, shared by two animatables of a kind, as the wardens share theirs. */
    private static final class Scene {
        final Fake animatable = new Fake();
        final Model model = new Model();
        final AnimationProcessor<Fake> processor = model.getAnimationProcessor();
        final GeoBone head = new GeoBone(null, "head", false, null, false, false);
        final AnimatableManager<Fake> first = new AnimatableManager<>(animatable);
        final AnimatableManager<Fake> second = new AnimatableManager<>(animatable);

        Scene() {
            head.saveInitialSnapshot();
            processor.setActiveModel(new BakedGeoModel(List.of(head), null));
        }

        /** What GeckoLib does to the bones before {@code setCustomAnimations}: no clip keys the head. */
        void frame(AnimatableManager<Fake> manager, double animTime) {
            processor.tickAnimation(animatable, model, manager, animTime,
                    new AnimationState<>(animatable, 0.0F, 0.0F, 0.0F, false), false);
        }
    }

    private static final class Fake implements GeoAnimatable {
        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            throw new UnsupportedOperationException();
        }

        @Override
        public double getTick(Object object) {
            return 0.0;
        }
    }

    private static final class Model extends GeoModel<Fake> {
        private static final ResourceLocation NONE = ResourceLocation.fromNamespaceAndPath("test", "none");

        @Override
        public ResourceLocation getModelResource(Fake animatable) {
            return NONE;
        }

        @Override
        public ResourceLocation getTextureResource(Fake animatable) {
            return NONE;
        }

        @Override
        public ResourceLocation getAnimationResource(Fake animatable) {
            return NONE;
        }
    }
}
