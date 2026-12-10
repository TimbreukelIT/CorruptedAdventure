package nl.timtoys.corruptedadventure.client.dungeon;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * One soft blob of dungeon mist ({@link DungeonParticles}): fades in, swells by {@link Look#growth} over its life and
 * thins out again, never more opaque than {@link Look#alpha}. Added straight to the particle engine with the soft
 * {@code dungeon_mist} sprites from the particle atlas, so it needs no particle type of its own. Lit by the world, but
 * never darker than {@link Look#minLight} block light (the plume stays a beacon at night).
 */
final class MistWisp extends TextureSheetParticle {
    /**
     * @param halfSize half the width at the start, blocks
     * @param physics  stops at walls and floors (the low mist), or passes through (the plume)
     */
    record Look(float halfSize, int lifetime, float alpha, float growth, int minLight, float friction, boolean physics) {
    }

    private final Look look;
    private final float startSize;

    MistWisp(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, Look look, float sizeFactor,
             int lifetime, float shade, TextureAtlasSprite sprite) {
        // The four-argument constructor: the seven-argument one adds vanilla's random spread to the speed.
        super(level, x, y, z);
        this.look = look;
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.gravity = 0.0F;
        this.friction = look.friction();
        this.hasPhysics = look.physics();
        this.lifetime = lifetime;
        this.quadSize = look.halfSize() * sizeFactor;
        this.startSize = quadSize;
        this.alpha = 0.0F;
        setColor(0.92F * shade, 0.94F * shade, 0.97F * shade);
        setSprite(sprite);
    }

    @Override
    public void tick() {
        super.tick();
        float life = age / (float) lifetime;
        quadSize = startSize * (1.0F + life * look.growth());
        alpha = look.alpha() * Mth.clamp(Math.min(life * 4.0F, (1.0F - life) * 2.0F), 0.0F, 1.0F);
    }

    @Override
    protected int getLightColor(float partialTick) {
        int light = super.getLightColor(partialTick);
        return LightTexture.pack(Math.max(LightTexture.block(light), look.minLight()), LightTexture.sky(light));
    }

    /** The whole quad, not only the small collision box: a large wisp at the screen's edge stays drawn. */
    @Override
    public AABB getRenderBoundingBox(float partialTicks) {
        return getBoundingBox().inflate(quadSize);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
