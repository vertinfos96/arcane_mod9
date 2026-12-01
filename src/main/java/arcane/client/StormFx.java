package arcane.client;

import arcane.data.ArcaneWeather;
import arcane.particle.ModParticles;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Эффекты Арканной бури на клиенте:
 * <ul>
 *     <li>метель — снег в любом биоме (BiomeMixin) и тысячи хлопьев, которые несёт ветер с порывами;</li>
 *     <li>позёмка — клубы снежного тумана у земли;</li>
 *     <li>снежные вихри, которые проносятся мимо;</li>
 *     <li>густой туман (FogMixin) — дальность видимости падает, всё тонет в белой мгле;</li>
 *     <li>вспышки молний с раскатами грома, затемнение неба и иней по краям экрана;</li>
 *     <li>непрерывный вой ветра.</li>
 * </ul>
 * Под крышей эффекты ослабевают.
 */
public final class StormFx {
	private StormFx() {
	}

	private static final Identifier FROST = Identifier.ofVanilla("textures/misc/powder_snow_outline.png");

	private static float strength;
	private static float exposure;
	private static float gust = 1.0f;
	private static float gustTarget = 1.0f;
	private static int gustTimer;
	private static float flash;
	private static float prevFlash;
	private static int nextFlash = 200;
	private static int flicker = -1;
	private static int thunderIn = -1;
	private static int nextVortex = 100;
	private static StormWindSound windSound;
	private static final List<Vortex> VORTICES = new ArrayList<>();

	private static final class Vortex {
		double x;
		double y;
		double z;
		int age;
		final int maxAge;
		double angle;

		Vortex(double x, double y, double z, int maxAge) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.maxAge = maxAge;
		}
	}

	public static float strength() {
		return strength;
	}

	public static float gust() {
		return gust;
	}

	public static float windVolume() {
		return Math.min(0.45f, strength * (0.15f + 0.85f * exposure) * (0.22f + 0.18f * gust));
	}

	private static double windAngle(ClientWorld world) {
		long t = world.getTime();
		return t * 0.0007 + 0.6 * Math.sin(t * 0.0031);
	}

	public static void tick(MinecraftClient client) {
		ClientWorld world = client.world;
		ClientPlayerEntity player = client.player;
		boolean storm = world != null && world.getRegistryKey() == World.OVERWORLD && world.getThunderGradient(1.0f) > 0.4f;
		ArcaneWeather.clientBlizzard = storm;
		float targetStrength = storm ? world.getThunderGradient(1.0f) : 0.0f;
		strength += (targetStrength - strength) * 0.03f;
		if (strength < 0.005f) {
			strength = 0.0f;
		}
		prevFlash = flash;
		flash *= 0.72f;
		if (world == null || player == null) {
			ArcaneWeather.fogStrength = 0.0f;
			VORTICES.clear();
			return;
		}
		boolean sky = world.isSkyVisible(BlockPos.ofFloored(player.getEyePos()));
		exposure += ((sky ? 1.0f : 0.0f) - exposure) * 0.05f;
		ArcaneWeather.fogStrength = strength * (0.35f + 0.65f * exposure);
		if (strength <= 0.0f || client.isPaused()) {
			return;
		}
		Random random = world.getRandom();

		// Порывы ветра.
		if (--gustTimer <= 0) {
			gustTimer = 40 + random.nextInt(80);
			gustTarget = 0.5f + random.nextFloat() * 1.2f;
		}
		gust += (gustTarget - gust) * 0.04f;

		// Вой ветра.
		if (windSound == null || windSound.isDone()) {
			windSound = new StormWindSound(client);
			client.getSoundManager().play(windSound);
		}

		ParticlesMode mode = client.options.getParticles().getValue();
		float density = mode == ParticlesMode.MINIMAL ? 0.2f : mode == ParticlesMode.DECREASED ? 0.5f : 1.0f;
		double wa = windAngle(world);
		double wx = Math.cos(wa);
		double wz = Math.sin(wa);
		BlockPos.Mutable pos = new BlockPos.Mutable();

		// Метель: хлопья и штрихи летят по ветру, появляются с наветренной стороны.
		int flakes = Math.round(48 * strength * density * (0.6f + 0.4f * gust));
		double cx = player.getX() - wx * 10.0;
		double cz = player.getZ() - wz * 10.0;
		for (int i = 0; i < flakes; i++) {
			double x = cx + (random.nextDouble() - 0.5) * 36.0;
			double y = player.getY() - 3.0 + random.nextDouble() * 14.0;
			double z = cz + (random.nextDouble() - 0.5) * 36.0;
			pos.set(x, y, z);
			if (!world.isSkyVisible(pos)) {
				continue;
			}
			double speed = (0.65 + random.nextDouble() * 0.45) * gust;
			world.addParticle(ModParticles.BLIZZARD, x, y, z,
					wx * speed + (random.nextDouble() - 0.5) * 0.12,
					-0.06 - random.nextDouble() * 0.12,
					wz * speed + (random.nextDouble() - 0.5) * 0.12);
		}

		// Позёмка: клубы снежного тумана у земли.
		if (random.nextFloat() < 2.2f * strength * density) {
			for (int i = 0; i < 2; i++) {
				double x = player.getX() + (random.nextDouble() - 0.5) * 30.0 - wx * 6.0;
				double z = player.getZ() + (random.nextDouble() - 0.5) * 30.0 - wz * 6.0;
				int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
				if (Math.abs(top - player.getY()) > 12.0) {
					continue;
				}
				double y = top + 0.3 + random.nextDouble() * 2.5;
				double s = 0.10 + 0.12 * gust;
				world.addParticle(ModParticles.STORM_MIST, x, y, z, wx * s, 0.0, wz * s);
			}
		}

		// Снежные вихри.
		if (--nextVortex <= 0) {
			nextVortex = 90 + random.nextInt(160);
			if (strength > 0.5f) {
				double a = random.nextDouble() * Math.PI * 2.0;
				double d = 10.0 + random.nextDouble() * 14.0;
				double x = player.getX() + Math.cos(a) * d;
				double z = player.getZ() + Math.sin(a) * d;
				int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
				if (Math.abs(top - player.getY()) < 10.0) {
					VORTICES.add(new Vortex(x, top, z, 70 + random.nextInt(60)));
				}
			}
		}
		Iterator<Vortex> it = VORTICES.iterator();
		while (it.hasNext()) {
			Vortex v = it.next();
			v.age++;
			v.angle += 0.45;
			v.x += wx * 0.12 * gust;
			v.z += wz * 0.12 * gust;
			if (v.age > v.maxAge) {
				it.remove();
				continue;
			}
			float life = (float) v.age / v.maxAge;
			float power = MathHelper.sin(life * (float) Math.PI);
			int n = Math.round(10 * density * power) + 1;
			for (int i = 0; i < n; i++) {
				double h = random.nextDouble() * 8.0 * power;
				double r = 0.5 + h * 0.4;
				double a = v.angle + h * 1.2 + i * 0.7;
				double px = v.x + Math.cos(a) * r;
				double pz = v.z + Math.sin(a) * r;
				world.addParticle(ModParticles.BLIZZARD, px, v.y + h, pz,
						-Math.sin(a) * 0.45 + wx * 0.1, 0.06 + random.nextDouble() * 0.06, Math.cos(a) * 0.45 + wz * 0.1);
			}
			if (random.nextInt(3) == 0) {
				world.addParticle(ModParticles.STORM_MIST, v.x, v.y + 0.5, v.z, wx * 0.1, 0.02, wz * 0.1);
			}
		}

		// Вспышки молний и гром.
		if (--nextFlash <= 0) {
			nextFlash = 110 + random.nextInt(220);
			flash = Math.max(flash, 0.55f * strength);
			flicker = 3 + random.nextInt(3);
			thunderIn = 10 + random.nextInt(40);
			world.setLightningTicksLeft(2);
		}
		if (flicker > 0 && --flicker == 0) {
			flash = Math.max(flash, 0.35f * strength);
			world.setLightningTicksLeft(2);
		}
		if (thunderIn > 0 && --thunderIn == 0) {
			player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.5f + random.nextFloat() * 0.5f, 0.5f + random.nextFloat() * 0.3f);
		}
	}

	private static int argb(float alpha, int r, int g, int b) {
		int a = MathHelper.clamp(Math.round(alpha * 255.0f), 0, 255);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	/** Затемнение неба, иней по краям экрана и вспышки молний поверх мира. */
	public static void renderOverlay(DrawContext ctx, RenderTickCounter tickCounter) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || strength <= 0.0f) {
			return;
		}
		int w = ctx.getScaledWindowWidth();
		int h = ctx.getScaledWindowHeight();
		float e = strength * (0.3f + 0.7f * exposure);
		ctx.fillGradient(0, 0, w, h, argb(0.34f * e, 16, 22, 36), argb(0.20f * e, 150, 165, 190));
		float frost = 0.55f * e;
		if (frost > 0.01f) {
			ctx.drawTexture(RenderLayer::getGuiTexturedOverlay, FROST, 0, 0, 0.0f, 0.0f, w, h, w, h, argb(frost, 255, 255, 255));
		}
		float f = MathHelper.lerp(tickCounter.getTickDelta(false), prevFlash, flash) * (0.4f + 0.6f * exposure);
		if (f > 0.01f) {
			ctx.fill(0, 0, w, h, argb(Math.min(0.7f, f), 225, 235, 255));
		}
	}
}
