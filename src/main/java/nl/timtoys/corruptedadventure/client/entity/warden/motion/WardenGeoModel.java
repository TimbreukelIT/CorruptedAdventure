package nl.timtoys.corruptedadventure.client.entity.warden.motion;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenRig;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationProcessor;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The GeckoLib model of a seal warden ({@code geo/entity/<name>.geo.json} and so on) with the client's motion on top of
 * the clips (MOTION MB-9, MB-11): the head follows the look, cloth and chains swing on springs, a hit makes it flinch,
 * a step is climbed. What moves is the warden's {@link WardenRig}; the state per warden lives in
 * {@link WardenPoseCache}. GeckoLib's own head turning stays off: it would overwrite the head's keys.
 */
public class WardenGeoModel<T extends SealWarden> extends DefaultedEntityGeoModel<T> {
    private final WardenRig rig;

    public WardenGeoModel(ResourceLocation name, WardenRig rig) {
        super(name, false);
        this.rig = rig;
    }

    public WardenRig rig() {
        return rig;
    }

    @Override
    public void setCustomAnimations(T warden, long instanceId, AnimationState<T> state) {
        super.setCustomAnimations(warden, instanceId, state);
        EntityModelData data = state.getData(DataTickets.ENTITY_MODEL_DATA);
        Map<String, BoneSnapshot> snapshots =
                warden.getAnimatableInstanceCache().getManagerForId(instanceId).getBoneSnapshotCollection();
        WardenPoseCache.pose(warden, rig).frame(warden, state.getPartialTick(),
                data == null ? 0.0F : data.netHeadYaw(), data == null ? 0.0F : data.headPitch(),
                new Bones(getAnimationProcessor(), snapshots));
    }

    /** The processor's bones; a controller bone counts only while a clip keys its position this frame. */
    private record Bones(AnimationProcessor<?> processor, Map<String, BoneSnapshot> snapshots) implements PoseBones {
        @Nullable
        @Override
        public GeoBone bone(String name) {
            return processor.getBone(name);
        }

        @Override
        public float control(String name) {
            GeoBone bone = processor.getBone(name);
            BoneSnapshot snapshot = snapshots.get(name);
            if (bone == null || snapshot == null || !snapshot.isPosAnimInProgress()) {
                return 1.0F;
            }
            return Mth.clamp(bone.getPosX() - bone.getInitialSnapshot().getOffsetX(), 0.0F, 1.0F);
        }

        @Override
        public Iterable<GeoBone> roots() {
            List<GeoBone> roots = new ArrayList<>(1);
            for (GeoBone bone : processor.getRegisteredBones()) {
                if (bone.getParent() == null) {
                    roots.add(bone);
                }
            }
            return roots;
        }
    }
}
