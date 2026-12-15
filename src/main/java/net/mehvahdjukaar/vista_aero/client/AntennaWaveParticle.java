package net.mehvahdjukaar.vista_aero.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

public class AntennaWaveParticle extends TextureSheetParticle {

    private final Direction facing;

    private AntennaWaveParticle(ClientLevel level, double x, double y, double z, double distance, double speed, Direction facing, SpriteSet sprites) {
        super(level, x, y, z);
        this.facing = facing;
        this.xd = facing.getStepX() * speed;
        this.yd = facing.getStepY() * speed;
        this.zd = facing.getStepZ() * speed;
        this.gravity = 0;
        this.friction = 1;
        this.hasPhysics = false;
        this.lifetime = Math.max(12, (int) (distance / speed));
        this.pickSprite(sprites);
        updateLook(0);
    }

    private void updateLook(float grown) {
        this.quadSize = 0.2f + grown * 0.45f;
        this.alpha = Mth.clamp((1 - grown) * 1.2f, 0, 0.9f);
    }

    @Override
    public void tick() {
        super.tick();
        updateLook(this.age / (float) this.lifetime);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        this.renderRotatedQuad(buffer, camera, facing.getRotation().rotateX(-Mth.HALF_PI), partialTicks);
        this.renderRotatedQuad(buffer, camera, facing.getRotation().rotateX(Mth.HALF_PI), partialTicks);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprite;

        public Factory(SpriteSet spriteSet) {
            this.sprite = spriteSet;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double distance, double speed, double facing) {
            return new AntennaWaveParticle(level, x, y, z, distance, speed, Direction.from3DDataValue((int) facing), sprite);
        }
    }
}
