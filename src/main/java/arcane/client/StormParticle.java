package arcane.client;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.util.math.MathHelper;

/**
 * Частицы бури: «метель» (снежные хлопья и штрихи, которые летят по ветру без торможения и тают у земли)
 * и «позёмка» (огромные полупрозрачные клубы снежного тумана, медленно ползущие по ветру).
 */
public class StormParticle extends SpriteBillboardParticle {
	private final float maxAlpha;
	private final boolean mist;

	protected StormParticle(ClientWorld world, double x, double y, double z, double vx, double vy, double vz,
							SpriteProvider sprites, boolean mist) {
		super(world, x, y, z);
		this.mist = mist;
		this.velocityX = vx;
		this.velocityY = vy;
		this.velocityZ = vz;
		this.gravityStrength = 0.0f;
		this.setSprite(sprites);
		if (mist) {
			this.velocityMultiplier = 0.995f;
			this.maxAge = 70 + this.random.nextInt(60);
			this.scale = 2.5f + this.random.nextFloat() * 3.5f;
			this.maxAlpha = 0.14f + this.random.nextFloat() * 0.14f;
			this.collidesWithWorld = false;
			float c = 0.80f + this.random.nextFloat() * 0.12f;
			this.setColor(c, Math.min(1.0f, c + 0.05f), Math.min(1.0f, c + 0.12f));
		} else {
			this.velocityMultiplier = 1.0f;
			this.maxAge = 18 + this.random.nextInt(20);
			this.scale = 0.10f + this.random.nextFloat() * 0.20f;
			this.maxAlpha = 0.6f + this.random.nextFloat() * 0.4f;
			this.collidesWithWorld = true;
		}
		this.alpha = 0.0f;
	}

	@Override
	public ParticleTextureSheet getType() {
		return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
	}

	@Override
	public void tick() {
		super.tick();
		float life = (float) this.age / this.maxAge;
		float fade = life < 0.15f ? life / 0.15f : life > 0.7f ? (1.0f - life) / 0.3f : 1.0f;
		this.alpha = this.maxAlpha * MathHelper.clamp(fade, 0.0f, 1.0f);
		if (!mist && this.onGround) {
			this.markDead();
		}
	}

	public static class BlizzardFactory implements ParticleFactory<SimpleParticleType> {
		private final SpriteProvider sprites;

		public BlizzardFactory(SpriteProvider sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(SimpleParticleType type, ClientWorld world, double x, double y, double z,
									   double vx, double vy, double vz) {
			return new StormParticle(world, x, y, z, vx, vy, vz, sprites, false);
		}
	}

	public static class MistFactory implements ParticleFactory<SimpleParticleType> {
		private final SpriteProvider sprites;

		public MistFactory(SpriteProvider sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(SimpleParticleType type, ClientWorld world, double x, double y, double z,
									   double vx, double vy, double vz) {
			return new StormParticle(world, x, y, z, vx, vy, vz, sprites, true);
		}
	}
}
