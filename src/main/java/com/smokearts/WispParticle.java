package com.smokearts;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

/** A soft strand of smoke that drifts, turns, spreads and fades. */
public class WispParticle extends TextureSheetParticle {
    private final float startSize;
    private final float spin;

    WispParticle(ClientLevel level, double x, double y, double z, double xs, double ys, double zs, SpriteSet sprites) {
        super(level, x, y, z);
        xd = xs;
        yd = ys + 0.008;
        zd = zs;
        friction = 0.94F;
        hasPhysics = false;
        lifetime = 30 + random.nextInt(30);
        startSize = 0.18F + random.nextFloat() * 0.15F;
        quadSize = startSize;
        roll = oRoll = random.nextFloat() * 6.28F;
        spin = (random.nextFloat() - 0.5F) * 0.06F;
        float shade = 0.85F + random.nextFloat() * 0.15F;
        setColor(shade * 0.93F, shade * 0.95F, shade);
        alpha = 0.0F;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float t = (float) age / lifetime;
        oRoll = roll;
        roll += spin;
        quadSize = startSize * (1.0F + t * 2.5F);
        alpha = 0.7F * Math.min(1.0F, t * 6.0F) * Math.max(0.0F, 1.0F - t);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
