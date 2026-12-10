package nl.timtoys.corruptedadventure.entity.dungeon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import nl.timtoys.corruptedadventure.block.dungeon.VeilLampBlock;
import nl.timtoys.corruptedadventure.config.ServerConfig;

import java.util.EnumSet;

/**
 * The mistborn rule of the Undercroft ("light makes fast", {@code 31-concepten-grens-1-2.md} A6): outside the circle of
 * a burning veil lamp a mistborn mob is invisible and no blow or arrow touches it (it shows where the blow went through);
 * within the circle it is solid and can be hit. The circle has the radius of the Veil Warden's own circles of clear light
 * ({@code [wardens.veil] sightCircleRadius}, one number for the dungeon and the fight): horizontally round the lamp, and
 * as far up and down. A lamp counts while it burns, flickers or is fixed ({@link VeilLampBlock#isLit}).
 * <p>
 * Server-side: the look is a vanilla invisibility effect, refreshed by {@link Goal} every {@link #REFRESH_TICKS}
 * while the mob's AI runs (a dormant statue without AI stays visible).
 */
public final class Mistborn {
    public static final String TAG = "corruptedadventure.mistborn";
    static final int REFRESH_TICKS = 10;
    private static final int EFFECT_TICKS = REFRESH_TICKS + 6;

    private Mistborn() {
    }

    public static boolean is(LivingEntity entity) {
        return entity.getTags().contains(TAG);
    }

    /** Whether a burning veil lamp holds {@code pos} in its circle. Never loads a chunk. */
    public static boolean inLight(ServerLevel level, Vec3 pos) {
        double radius = ServerConfig.VEIL_WARDEN.sightCircleRadius.get();
        int x0 = Mth.floor(pos.x - radius);
        int x1 = Mth.floor(pos.x + radius);
        int y0 = Math.max(level.getMinBuildHeight(), Mth.floor(pos.y - radius));
        int y1 = Math.min(level.getMaxBuildHeight() - 1, Mth.floor(pos.y + radius));
        int z0 = Mth.floor(pos.z - radius);
        int z1 = Mth.floor(pos.z + radius);
        double reach = radius * radius;
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (int sy = y0 >> 4; sy <= y1 >> 4; sy++) {
                    int index = chunk.getSectionIndexFromSectionY(sy);
                    if (index < 0 || index >= chunk.getSectionsCount()) {
                        continue;
                    }
                    LevelChunkSection section = chunk.getSection(index);
                    // The palette tells at once whether a burning lamp can be in this section at all.
                    if (section.hasOnlyAir() || !section.maybeHas(VeilLampBlock::isLit)) {
                        continue;
                    }
                    for (int x = Math.max(x0, cx << 4); x <= Math.min(x1, (cx << 4) + 15); x++) {
                        double dx = x + 0.5 - pos.x;
                        for (int z = Math.max(z0, cz << 4); z <= Math.min(z1, (cz << 4) + 15); z++) {
                            double dz = z + 0.5 - pos.z;
                            if (dx * dx + dz * dz > reach) {
                                continue;
                            }
                            for (int y = Math.max(y0, sy << 4); y <= Math.min(y1, (sy << 4) + 15); y++) {
                                if (VeilLampBlock.isLit(section.getBlockState(x & 15, y & 15, z & 15))) {
                                    return true;
                                }
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    /** Solid in the light, mist outside it; true when it is solid. */
    public static boolean refresh(LivingEntity mob) {
        if (!(mob.level() instanceof ServerLevel level)) {
            return true;
        }
        boolean lit = inLight(level, mob.position());
        show(level, mob, lit);
        return lit;
    }

    private static void show(ServerLevel level, LivingEntity mob, boolean solid) {
        boolean wasHidden = mob.hasEffect(MobEffects.INVISIBILITY);
        if (solid) {
            if (wasHidden) {
                mob.removeEffect(MobEffects.INVISIBILITY);
                // The mist gathers into a body.
                level.sendParticles(ParticleTypes.WHITE_ASH, mob.getX(), mob.getY(0.5), mob.getZ(), 24,
                        mob.getBbWidth() * 0.6, mob.getBbHeight() * 0.4, mob.getBbWidth() * 0.6, 0.0);
            }
            return;
        }
        mob.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, EFFECT_TICKS, 0, false, false, false));
        if (!wasHidden) {
            level.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getY(0.5), mob.getZ(), 10,
                    mob.getBbWidth() * 0.5, mob.getBbHeight() * 0.35, mob.getBbWidth() * 0.5, 0.01);
        }
    }

    /** A blow or arrow of someone at a mistborn mob outside the light goes through the mist. */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity mob = event.getEntity();
        if (!(mob.level() instanceof ServerLevel level) || !is(mob)) {
            return;
        }
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.getEntity() == null && source.getDirectEntity() == null) {
            return;
        }
        if (refresh(mob)) {
            return;
        }
        event.setCanceled(true);
        Vec3 at = source.getSourcePosition() != null
                ? mob.position().add(0.0, mob.getBbHeight() * 0.5, 0.0).lerp(source.getSourcePosition(), 0.25)
                : mob.position().add(0.0, mob.getBbHeight() * 0.5, 0.0);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 8, 0.25, 0.3, 0.25, 0.02);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PHANTOM_FLAP, SoundSource.HOSTILE, 0.5F, 1.6F);
    }

    /** Keeps the look of a mistborn mob in step with the light while its AI runs. Never blocks another goal. */
    public static final class RefreshGoal extends Goal {
        private final Mob mob;
        private int ticks;

        public RefreshGoal(Mob mob) {
            this.mob = mob;
            setFlags(EnumSet.noneOf(Flag.class));
        }

        @Override
        public boolean canUse() {
            return mob.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            refresh(mob);
        }

        @Override
        public void tick() {
            if (++ticks % REFRESH_TICKS == 0) {
                refresh(mob);
            }
        }
    }
}
