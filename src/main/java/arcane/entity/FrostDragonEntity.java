package arcane.entity;

import arcane.data.ClassAbilities;
import arcane.data.Fx;
import arcane.particle.ModParticles;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Ледяной Дракон — летающий босс бури со своей моделью. Кружит над игроком, атакует с замахом и фигурой на земле:
 * <ul>
 *     <li>Ледяное дыхание — конус перед собой: урон, замедление и обморожение;</li>
 *     <li>Пике — складывает крылья и падает на отмеченный круг;</li>
 *     <li>Порыв крыльев — отбрасывает всех под собой;</li>
 *     <li>Ледяные осколки — град осколков по кругам вокруг игрока;</li>
 *     <li>Гнев бури (вторая фаза) — молнии по кругам.</li>
 * </ul>
 * На 50% здоровья призывает слуг. Призывается на Алтаре Бури Ядром Бури во время бури.
 */
public class FrostDragonEntity extends ArcaneBossEntity {

	public static final int BREATH = 0;
	public static final int DIVE = 1;
	public static final int GUST = 2;
	public static final int SHARDS = 3;
	public static final int STORM = 4;

	private static final double BREATH_RANGE = 12.0;
	private static final double GUST_RADIUS = 9.0;
	private static final double DIVE_RADIUS = 4.5;

	private static final TrackedData<Boolean> BREATHING =
			DataTracker.registerData(FrostDragonEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private static final TrackedData<Boolean> DIVING =
			DataTracker.registerData(FrostDragonEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

	private final List<Vec3d> spots = new ArrayList<>();
	private double orbitAngle;
	private int orbitDir = 1;
	private int lastAttack = -1;
	private int breathTicks = 0;
	private int diveTicks = 0;
	private Vec3d diveSpot = Vec3d.ZERO;
	private Telegraph diveMark;
	private Vec3d breathOrigin = Vec3d.ZERO;

	// Только на клиенте: вертикальная скорость для анимации крыльев.
	private double clientLastY = Double.NaN;
	private float clientClimb;
	private float clientPrevClimb;

	public FrostDragonEntity(EntityType<? extends ZombieEntity> type, World world) {
		super(type, world, Text.translatable("entity.arcane.frost_dragon"),
				Text.translatable("boss.arcane.frost_dragon.subtitle"), BossBar.Color.WHITE);
		this.setNoGravity(true);
		this.setCanPickUpLoot(false);
		this.orbitAngle = this.random.nextDouble() * Math.PI * 2.0;
		this.cooldown = 60;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return ZombieEntity.createZombieAttributes()
				.add(EntityAttributes.MAX_HEALTH, 650.0)
				.add(EntityAttributes.ATTACK_DAMAGE, 14.0)
				.add(EntityAttributes.MOVEMENT_SPEED, 0.30)
				.add(EntityAttributes.ARMOR, 10.0)
				.add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0)
				.add(EntityAttributes.FOLLOW_RANGE, 64.0)
				.add(EntityAttributes.SCALE, 1.8);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(BREATHING, false);
		builder.add(DIVING, false);
	}

	/** Дракону не нужны цели зомби (ходить, ломать двери): только выбор цели. Летает сам — см. think(). */
	@Override
	protected void initGoals() {
		this.targetSelector.add(1, new RevengeGoal(this));
		this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, false));
	}

	// ---------- Для анимаций (клиент) ----------

	public boolean isBreathing() {
		return this.dataTracker.get(BREATHING);
	}

	public boolean isDiving() {
		return this.dataTracker.get(DIVING);
	}

	/** Сглаженная вертикальная скорость: &gt; 0 — набирает высоту (часто машет), &lt; 0 — планирует вниз. */
	public float getClimb(float tickDelta) {
		return MathHelper.lerp(tickDelta, clientPrevClimb, clientClimb);
	}

	@Override
	public void tick() {
		super.tick();
		this.fallDistance = 0;
		if (this.getWorld().isClient) {
			double y = this.getY();
			if (Double.isNaN(clientLastY)) {
				clientLastY = y;
			}
			clientPrevClimb = clientClimb;
			clientClimb += ((float) ((y - clientLastY) * 4.0) - clientClimb) * 0.25f;
			clientLastY = y;
		} else if (this.isAlive() && this.age % 18 == 0 && !isDiving()) {
			this.getWorld().playSound(null, this.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_FLAP, SoundCategory.HOSTILE,
					1.6f, 0.8f + this.random.nextFloat() * 0.2f);
		}
	}

	// ---------- Полёт и выбор атак ----------

	private Vec3d forward() {
		return Vec3d.fromPolar(0.0f, this.getYaw());
	}

	/** Примерное положение пасти (модель увеличена атрибутом SCALE). */
	private Vec3d mouth() {
		return this.getPos().add(forward().multiply(3.2)).add(0.0, 1.4, 0.0);
	}

	private void faceTowards(double dx, double dz, float maxStep) {
		if (dx * dx + dz * dz < 1.0E-4) {
			return;
		}
		float want = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
		float diff = MathHelper.clamp(MathHelper.wrapDegrees(want - this.getYaw()), -maxStep, maxStep);
		float yaw = this.getYaw() + diff;
		this.setYaw(yaw);
		this.setBodyYaw(yaw);
		this.setHeadYaw(yaw);
	}

	private void steer(Vec3d desired, double maxSpeed, double response) {
		Vec3d to = desired.subtract(this.getPos());
		double dist = to.length();
		Vec3d want = dist < 1.0E-3 ? Vec3d.ZERO : to.multiply(Math.min(maxSpeed, dist * 0.12) / dist);
		Vec3d vel = this.getVelocity();
		vel = vel.add(want.subtract(vel).multiply(response));
		if (this.horizontalCollision) {
			vel = vel.add(0.0, 0.2, 0.0);
		}
		this.setVelocity(vel);
	}

	@Override
	protected void think(ServerWorld world, LivingEntity target) {
		if (diveTicks > 0) {
			tickDive(world);
			return;
		}
		if (breathTicks > 0) {
			// Во время дыхания зависает на месте.
			breathTicks--;
			this.setVelocity(this.getVelocity().multiply(0.6));
			if (breathTicks == 0) {
				this.dataTracker.set(BREATHING, false);
			}
			return;
		}
		if (target == null || !target.isAlive()) {
			this.setVelocity(this.getVelocity().multiply(0.85).add(0.0, Math.sin(this.age * 0.05) * 0.01, 0.0));
			return;
		}

		float ratio = this.getHealth() / this.getMaxHealth();
		if (ratio < 0.5f && stage < 1) {
			stage = 1;
			summon(world, ModEntities.CRYSTAL_GOLEM, 2);
			summon(world, ModEntities.ARCANE_SKELETON, 3);
			world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE, 3.0f, 0.8f);
		}

		// Кружит вокруг игрока на высоте 6–9 блоков над землёй.
		orbitAngle += (stage >= 1 ? 0.03 : 0.022) * orbitDir;
		if (this.random.nextInt(320) == 0) {
			orbitDir = -orbitDir;
		}
		double radius = 11.0 + 2.0 * Math.sin(this.age * 0.02);
		double ground = floorY(world, target.getX(), target.getY(), target.getZ());
		double height = 7.0 + 1.5 * Math.sin(this.age * 0.035);
		Vec3d desired = new Vec3d(target.getX() + Math.cos(orbitAngle) * radius, ground + height,
				target.getZ() + Math.sin(orbitAngle) * radius);
		steer(desired, stage >= 1 ? 0.75 : 0.6, 0.12);
		Vec3d v = this.getVelocity();
		faceTowards(v.x, v.z, 9.0f);

		if (cooldown > 0) {
			cooldown--;
			return;
		}
		double dx = target.getX() - this.getX();
		double dz = target.getZ() - this.getZ();
		double flat = Math.sqrt(dx * dx + dz * dz);
		if (flat > 40.0) {
			return;
		}
		// Порядок: дыхание, пике, порыв, осколки, гнев бури.
		int[] weights = {30, 25, flat < 10.0 ? 25 : 0, 25, stage >= 1 ? 22 : 0};
		int total = 0;
		for (int w : weights) {
			total += w;
		}
		int roll = this.random.nextInt(total);
		int pick = BREATH;
		for (int i = 0; i < weights.length; i++) {
			roll -= weights[i];
			if (roll < 0) {
				pick = i;
				break;
			}
		}
		if (pick == lastAttack) {
			for (int i = 1; i < weights.length; i++) {
				int alt = (pick + i) % weights.length;
				if (weights[alt] > 0) {
					pick = alt;
					break;
				}
			}
		}
		lastAttack = pick;
		startAttack(world, target, pick);
	}

	private int baseCooldown() {
		return stage >= 1 ? 30 : 45;
	}

	private void startAttack(ServerWorld world, LivingEntity target, int pick) {
		Vec3d dir = lockAim(target);
		this.setPitch(0.0f);
		float yaw = (float) (MathHelper.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90.0f;
		this.setYaw(yaw);
		this.setBodyYaw(yaw);
		this.setHeadYaw(yaw);
		this.setVelocity(Vec3d.ZERO);
		String key = "boss.arcane.frost_dragon." + pick;
		switch (pick) {
			case BREATH -> {
				Vec3d below = this.getPos().add(dir.multiply(2.0));
				breathOrigin = new Vec3d(below.x, floorY(world, below.x, target.getY(), below.z), below.z);
				telegraphs.add(Telegraph.cone(world, breathOrigin, dir, BREATH_RANGE, 24));
				beginCast(world, BREATH, 24, key);
				world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE, 2.5f, 1.3f);
			}
			case DIVE -> {
				diveSpot = new Vec3d(target.getX(), floorY(world, target.getX(), target.getY(), target.getZ()), target.getZ());
				diveMark = Telegraph.disc(world, diveSpot, DIVE_RADIUS, 30);
				beginCast(world, DIVE, 22, key);
				world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_PHANTOM_SWOOP, SoundCategory.HOSTILE, 3.0f, 0.5f);
			}
			case GUST -> {
				Vec3d g = new Vec3d(this.getX(), floorY(world, this.getX(), target.getY(), this.getZ()), this.getZ());
				telegraphs.add(Telegraph.disc(world, g, GUST_RADIUS, 20));
				beginCast(world, GUST, 20, key);
				world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_FLAP, SoundCategory.HOSTILE, 3.0f, 0.5f);
			}
			case SHARDS -> {
				spots.clear();
				int n = stage >= 1 ? 8 : 6;
				for (int i = 0; i < n; i++) {
					double a = this.random.nextDouble() * Math.PI * 2.0;
					double r = i == 0 ? 0.0 : 2.5 + this.random.nextDouble() * 6.0;
					double x = target.getX() + Math.cos(a) * r;
					double z = target.getZ() + Math.sin(a) * r;
					spots.add(new Vec3d(x, floorY(world, x, target.getY(), z), z));
				}
				beginCast(world, SHARDS, 18, key);
				// Круги заполняются ровно к падению осколков (замах 18 + полёт 10 тиков).
				for (Vec3d s : spots) {
					Telegraph t = Telegraph.disc(world, s, 2.3, 28);
					ClassAbilities.later(28, t::remove);
				}
				world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE, 2.5f, 1.0f);
			}
			default -> {
				spots.clear();
				for (int i = 0; i < 4; i++) {
					double a = this.random.nextDouble() * Math.PI * 2.0;
					double r = i == 0 ? 0.0 : 3.0 + this.random.nextDouble() * 4.0;
					double x = target.getX() + Math.cos(a) * r;
					double z = target.getZ() + Math.sin(a) * r;
					Vec3d s = new Vec3d(x, floorY(world, x, target.getY(), z), z);
					spots.add(s);
					telegraphs.add(Telegraph.disc(world, s, 2.4, 16));
				}
				beginCast(world, STORM, 16, key);
				world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, SoundCategory.HOSTILE, 2.0f, 0.6f);
			}
		}
	}

	@Override
	protected void castTick(ServerWorld world, LivingEntity target, double progress) {
		switch (attack) {
			case BREATH -> {
				Vec3d m = mouth();
				world.spawnParticles(ParticleTypes.SNOWFLAKE, m.x, m.y, m.z, 4, 0.6, 0.4, 0.6, 0.02);
				world.spawnParticles(ModParticles.BLIZZARD, m.x, m.y, m.z, 2, 0.8, 0.5, 0.8, 0.01);
			}
			case GUST -> {
				Vec3d c = this.getPos();
				Fx.circle(world, c.add(0.0, 0.5, 0.0), 2.0 + progress * 3.0, ParticleTypes.CLOUD, 10);
			}
			case SHARDS, STORM -> {
				Vec3d m = mouth();
				world.spawnParticles(ModParticles.STORM_SPARK, m.x, m.y + 0.5, m.z, 2, 0.5, 0.5, 0.5, 0.05);
			}
			default -> {
			}
		}
	}

	@Override
	protected void execute(ServerWorld world, int id) {
		switch (id) {
			case BREATH -> {
				breathTicks = 26;
				this.dataTracker.set(BREATHING, true);
				for (int k = 0; k < 24; k++) {
					final int step = k;
					ClassAbilities.later(k, () -> breathTick(world, step));
				}
				world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_SHOOT, SoundCategory.HOSTILE, 2.5f, 0.6f);
				world.playSound(null, this.getBlockPos(), SoundEvents.BLOCK_POWDER_SNOW_BREAK, SoundCategory.HOSTILE, 2.0f, 0.5f);
				cooldown = baseCooldown() + 26;
			}
			case DIVE -> {
				diveTicks = 30;
				this.dataTracker.set(DIVING, true);
				Vec3d to = diveSpot.subtract(this.getPos());
				this.setVelocity(to.normalize().multiply(1.4));
				world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_PHANTOM_SWOOP, SoundCategory.HOSTILE, 3.0f, 0.7f);
				cooldown = baseCooldown() + 20;
			}
			case GUST -> {
				doGust(world);
				cooldown = baseCooldown();
			}
			case SHARDS -> {
				for (Vec3d s : spots) {
					shard(world, mouth(), s, 10);
				}
				world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_SHOOT, SoundCategory.HOSTILE, 2.5f, 1.4f);
				cooldown = baseCooldown() + 10;
			}
			default -> {
				for (int i = 0; i < spots.size(); i++) {
					final Vec3d s = spots.get(i);
					ClassAbilities.later(i * 2, () -> strike(world, s));
				}
				cooldown = baseCooldown() + 10;
			}
		}
	}

	// ---------- Атаки ----------

	private void breathTick(ServerWorld world, int step) {
		if (!this.isAlive()) {
			return;
		}
		Vec3d m = mouth();
		for (int i = 0; i < 8; i++) {
			double a = Math.atan2(aimDir.z, aimDir.x) + (this.random.nextDouble() - 0.5) * Math.toRadians(110.0);
			double d = 2.0 + this.random.nextDouble() * (BREATH_RANGE - 2.0);
			Vec3d end = breathOrigin.add(Math.cos(a) * d, 0.3, Math.sin(a) * d);
			Vec3d dir = end.subtract(m).normalize();
			double f = this.random.nextDouble() * 0.5;
			Vec3d p = m.add(end.subtract(m).multiply(f));
			world.spawnParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 0, dir.x, dir.y, dir.z, 0.9);
			world.spawnParticles(ModParticles.BLIZZARD, p.x, p.y, p.z, 0, dir.x, dir.y, dir.z, 0.7);
			if (i < 3) {
				world.spawnParticles(ParticleTypes.CLOUD, end.x, end.y, end.z, 1, 0.4, 0.1, 0.4, 0.02);
			}
		}
		if (step % 4 == 0) {
			for (PlayerEntity p : world.getEntitiesByClass(PlayerEntity.class,
					new net.minecraft.util.math.Box(breathOrigin, breathOrigin).expand(BREATH_RANGE, 8.0, BREATH_RANGE),
					pl -> pl.isAlive() && !pl.isSpectator())) {
				Vec3d v = new Vec3d(p.getX() - breathOrigin.x, 0.0, p.getZ() - breathOrigin.z);
				double len = v.length();
				if (len <= BREATH_RANGE && (len < 1.5 || v.multiply(1.0 / len).dotProduct(aimDir) >= 0.5)) {
					p.damage(world, world.getDamageSources().mobAttack(this), 4.0f);
					p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1));
					p.setFrozenTicks(Math.min(p.getFrozenTicks() + 50, 300));
				}
			}
		}
	}

	private void tickDive(ServerWorld world) {
		diveTicks--;
		Vec3d to = diveSpot.subtract(this.getPos());
		double dist = to.length();
		if (dist > 0.5) {
			this.setVelocity(to.multiply(Math.min(1.6, dist) / dist));
			faceTowards(to.x, to.z, 20.0f);
		}
		world.spawnParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 1.0, this.getZ(), 6, 1.5, 0.8, 1.5, 0.05);
		if (dist < 2.2 || this.isOnGround() || diveTicks <= 0) {
			diveImpact(world);
		}
	}

	private void diveImpact(ServerWorld world) {
		diveTicks = 0;
		this.dataTracker.set(DIVING, false);
		if (diveMark != null) {
			diveMark.remove();
			diveMark = null;
		}
		for (PlayerEntity p : playersNear(world, diveSpot, DIVE_RADIUS)) {
			hit(world, p, 18.0f, 1.6, diveSpot.x, diveSpot.z);
			p.addVelocity(0.0, 0.5, 0.0);
			p.velocityModified = true;
		}
		Vec3d c = diveSpot.add(0.0, 0.15, 0.0);
		for (int k = 0; k < 6; k++) {
			final int step = k;
			ClassAbilities.later(k, () -> {
				Fx.circle(world, c, 1.0 + step * 0.9, ParticleTypes.SNOWFLAKE, 16 + step * 5);
				Fx.circle(world, c, 1.0 + step * 0.9, ParticleTypes.CLOUD, 8 + step * 3);
			});
		}
		world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.3, c.z, 1, 0.0, 0.0, 0.0, 0.0);
		world.spawnParticles(ModParticles.BLIZZARD, c.x, c.y + 0.5, c.z, 40, 2.0, 0.6, 2.0, 0.3);
		world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, SoundCategory.HOSTILE, 2.0f, 0.6f);
		world.playSound(null, this.getBlockPos(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 2.0f, 0.5f);
		this.setVelocity(new Vec3d(0.0, 0.9, 0.0).add(forward().multiply(0.4)));
	}

	private void doGust(ServerWorld world) {
		Vec3d g = new Vec3d(this.getX(), floorY(world, this.getX(), this.getY() - 6.0, this.getZ()), this.getZ());
		for (PlayerEntity p : playersNear(world, g, GUST_RADIUS)) {
			hit(world, p, 8.0f, 2.6, g.x, g.z);
			p.addVelocity(0.0, 0.7, 0.0);
			p.velocityModified = true;
		}
		for (int k = 0; k < 8; k++) {
			final int step = k;
			ClassAbilities.later(k, () -> {
				Fx.circle(world, g.add(0.0, 0.3, 0.0), 1.0 + step * 1.2, ParticleTypes.CLOUD, 12 + step * 4);
				Fx.circle(world, g.add(0.0, 0.6, 0.0), 1.0 + step * 1.2, ParticleTypes.SNOWFLAKE, 10 + step * 4);
			});
		}
		world.spawnParticles(ModParticles.BLIZZARD, g.x, g.y + 1.0, g.z, 60, 3.0, 0.5, 3.0, 0.4);
		world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_ENDER_DRAGON_FLAP, SoundCategory.HOSTILE, 4.0f, 0.4f);
	}

	/** Ледяной осколок: летит от пасти к точке за flight тиков и разбивается. */
	private void shard(ServerWorld world, Vec3d from, Vec3d to, int flight) {
		for (int t = 0; t <= flight; t++) {
			final double f = t / (double) flight;
			ClassAbilities.later(t, () -> {
				Vec3d p = from.add(to.subtract(from).multiply(f)).add(0.0, Math.sin(f * Math.PI) * 2.0, 0.0);
				world.spawnParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
				world.spawnParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 3, 0.15, 0.15, 0.15, 0.01);
			});
		}
		ClassAbilities.later(flight, () -> {
			for (PlayerEntity p : playersNear(world, to, 2.4)) {
				hit(world, p, 9.0f, 0.5, to.x, to.z);
				p.setFrozenTicks(Math.min(p.getFrozenTicks() + 60, 300));
			}
			world.spawnParticles(ParticleTypes.SNOWFLAKE, to.x, to.y + 0.4, to.z, 25, 1.0, 0.4, 1.0, 0.15);
			world.spawnParticles(ModParticles.CRYSTAL_GLINT, to.x, to.y + 0.4, to.z, 12, 0.8, 0.4, 0.8, 0.1);
			world.playSound(null, net.minecraft.util.math.BlockPos.ofFloored(to), SoundEvents.BLOCK_GLASS_BREAK,
					SoundCategory.HOSTILE, 1.4f, 0.8f + this.random.nextFloat() * 0.4f);
		});
	}

	private void strike(ServerWorld world, Vec3d spot) {
		LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
		if (bolt != null) {
			bolt.setPosition(spot);
			bolt.setCosmetic(true);
			world.spawnEntity(bolt);
		}
		for (PlayerEntity p : playersNear(world, spot, 2.6)) {
			hit(world, p, 10.0f, 0.6, spot.x, spot.z);
		}
		world.spawnParticles(ModParticles.STORM_SPARK, spot.x, spot.y + 0.6, spot.z, 30, 1.0, 1.4, 1.0, 0.25);
	}

	// ---------- Остальное ----------

	@Override
	protected void ensureGear() {
		if (!this.getMainHandStack().isEmpty()) {
			this.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
		}
		this.setNoGravity(this.isAlive());
	}

	@Override
	protected void aura(ServerWorld world) {
		if (this.age % 2 != 0) {
			return;
		}
		Vec3d f = forward();
		Vec3d side = new Vec3d(-f.z, 0.0, f.x);
		Vec3d c = this.getPos().add(0.0, 1.0, 0.0);
		// Иней с кончиков крыльев.
		for (int s = -1; s <= 1; s += 2) {
			Vec3d tip = c.add(side.multiply(s * 5.5)).add(f.multiply(-1.0));
			world.spawnParticles(ParticleTypes.SNOWFLAKE, tip.x, tip.y, tip.z, 1, 0.3, 0.3, 0.3, 0.01);
		}
		if (this.age % 6 == 0) {
			world.spawnParticles(ModParticles.BLIZZARD, c.x, c.y, c.z, 2, 2.0, 0.6, 2.0, 0.02);
		}
	}

	@Override
	protected ParticleEffect deathParticle() {
		return ParticleTypes.SNOWFLAKE;
	}

	@Override
	public void onDeath(DamageSource damageSource) {
		super.onDeath(damageSource);
		this.setNoGravity(false);
		if (diveMark != null) {
			diveMark.remove();
			diveMark = null;
		}
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.ENTITY_ENDER_DRAGON_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ENTITY_ENDER_DRAGON_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ENTITY_ENDER_DRAGON_DEATH;
	}

	@Override
	public boolean isPushable() {
		return false;
	}
}
