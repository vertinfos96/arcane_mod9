package arcane.entity;

import arcane.ArcaneMod;
import arcane.data.ClassAbilities;
import arcane.data.Fx;
import arcane.data.Meteors;
import arcane.particle.ModParticles;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Повелитель Бури — финальный босс. Призывается на Алтаре Бури (только в грозу) двумя Сердцами.
 * Все атаки с замахом и заполняемой фигурой на земле: Цепь молний, Метеоритный дождь, Сокрушающий круг, Рывок, Рой сфер.
 * На 66% и 33% здоровья призывает слуг; во второй фазе с неба бьют случайные молнии. Гроза во время боя не стихает.
 */
public class StormLordEntity extends ArcaneBossEntity {

	public static final int CHAIN = 0;
	public static final int METEORS = 1;
	public static final int SLAM = 2;
	public static final int CHARGE = 3;
	public static final int ORBS = 4;

	private static final double SLAM_RADIUS = 8.5;
	private static final double CHARGE_LENGTH = 16.0;

	/** Внешний вид оружия: настоящий трезубец, но с 3D-моделью «Копья Бури». */
	private static final Identifier SPEAR_MODEL = ArcaneMod.id("storm_spear");

	private final List<Vec3d> spots = new ArrayList<>();
	private int lastAttack = -1;
	private int strikeTimer = 80;

	public StormLordEntity(EntityType<? extends ZombieEntity> type, World world) {
		super(type, world, Text.translatable("entity.arcane.storm_lord"),
				Text.translatable("boss.arcane.storm_lord.subtitle"), BossBar.Color.YELLOW);
		this.equipStack(EquipmentSlot.MAINHAND, createSpear());
	}

	/** Копьё Бури: трезубец с собственной моделью и названием (если выпадет — это рабочий трезубец). */
	public static ItemStack createSpear() {
		ItemStack stack = new ItemStack(Items.TRIDENT);
		stack.set(DataComponentTypes.ITEM_MODEL, SPEAR_MODEL);
		stack.set(DataComponentTypes.CUSTOM_NAME, Text.translatable("item.arcane.storm_spear").formatted(Formatting.AQUA));
		return stack;
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return ZombieEntity.createZombieAttributes()
				.add(EntityAttributes.MAX_HEALTH, 500.0)
				.add(EntityAttributes.ATTACK_DAMAGE, 16.0)
				.add(EntityAttributes.MOVEMENT_SPEED, 0.30)
				.add(EntityAttributes.ARMOR, 8.0)
				.add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0)
				.add(EntityAttributes.FOLLOW_RANGE, 45.0)
				.add(EntityAttributes.SCALE, 2.4);
	}

	@Override
	protected void ensureGear() {
		ItemStack hand = this.getMainHandStack();
		if (!hand.isOf(Items.TRIDENT) || !SPEAR_MODEL.equals(hand.get(DataComponentTypes.ITEM_MODEL))) {
			this.equipStack(EquipmentSlot.MAINHAND, createSpear());
		}
	}

	// Звуки бури вместо зомби.
	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.ENTITY_BREEZE_IDLE_AIR;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ENTITY_BREEZE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ENTITY_BREEZE_DEATH;
	}

	@Override
	protected ParticleEffect deathParticle() {
		return ModParticles.STORM_SPARK;
	}

	@Override
	protected void think(ServerWorld world, LivingEntity target) {
		// Гроза не стихает, пока жив Повелитель Бури.
		if (this.age % 1200 == 0 && !world.isThundering()) {
			world.setWeather(0, 12000, true, true);
		}
		if (target == null) {
			return;
		}
		float ratio = this.getHealth() / this.getMaxHealth();
		if (ratio < 0.66f && stage < 1) {
			stage = 1;
			summon(world, ModEntities.CRYSTAL_GOLEM, 2);
			summon(world, ModEntities.ARCANE_SKELETON, 2);
		}
		if (ratio < 0.33f && stage < 2) {
			stage = 2;
			summon(world, ModEntities.CRYSTAL_GOLEM, 3);
			summon(world, ModEntities.ARCANE_SKELETON, 3);
		}
		// Вторая фаза и дальше: молнии с неба на месте игрока (с кругом-предупреждением).
		if (stage >= 1) {
			strikeTimer--;
			if (strikeTimer <= 0) {
				strikeTimer = stage >= 2 ? 70 : 110;
				randomStrike(world, target);
			}
		}
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		double dist = Math.sqrt(this.squaredDistanceTo(target));
		if (dist > 50.0) {
			return;
		}
		// Порядок: цепь молний, метеоры, круг, рывок, сферы.
		int[] weights = dist < 7.0 ? new int[]{15, 10, 40, 15, 20}
				: dist < 16.0 ? new int[]{25, 25, 10, 30, 10}
				: new int[]{30, 30, 0, 25, 15};
		int total = 0;
		for (int w : weights) {
			total += w;
		}
		int roll = this.random.nextInt(total);
		int pick = ORBS;
		for (int i = 0; i < weights.length; i++) {
			roll -= weights[i];
			if (roll < 0) {
				pick = i;
				break;
			}
		}
		if (pick == lastAttack && weights[(pick + 1) % 5] > 0) {
			pick = (pick + 1) % 5;
		}
		lastAttack = pick;
		startAttack(world, target, pick);
	}

	private void randomStrike(ServerWorld world, LivingEntity target) {
		double a = this.random.nextDouble() * Math.PI * 2.0;
		double r = this.random.nextDouble() * 3.5;
		double x = target.getX() + Math.cos(a) * r;
		double z = target.getZ() + Math.sin(a) * r;
		Vec3d spot = new Vec3d(x, floorY(world, x, target.getY(), z), z);
		Telegraph t = Telegraph.disc(world, spot, 2.2, 14);
		ClassAbilities.later(14, () -> {
			t.remove();
			strikeAt(world, spot, 10.0f);
		});
	}

	private void strikeAt(ServerWorld world, Vec3d spot, float damage) {
		LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
		if (bolt != null) {
			bolt.setPosition(spot);
			bolt.setCosmetic(true);
			world.spawnEntity(bolt);
		}
		for (PlayerEntity p : playersNear(world, spot, 2.6)) {
			hit(world, p, damage, 0.6, spot.x, spot.z);
		}
		world.spawnParticles(ModParticles.STORM_SPARK, spot.x, spot.y + 0.6, spot.z, 30, 1.0, 1.4, 1.0, 0.25);
		Fx.circle(world, spot.add(0.0, 0.2, 0.0), 2.0, ModParticles.GOLD_DUST, 16);
	}

	private void startAttack(ServerWorld world, LivingEntity target, int pick) {
		Vec3d dir = lockAim(target);
		Vec3d here = this.getPos();
		String key = "boss.arcane.storm_lord." + pick;
		switch (pick) {
			case CHAIN -> {
				spots.clear();
				Vec3d side = new Vec3d(-dir.z, 0.0, dir.x);
				for (int i = 0; i < 6; i++) {
					double wobble = (i % 2 == 0 ? 1.0 : -1.0) * 1.2;
					Vec3d p = here.add(dir.multiply(4.0 + i * 3.4)).add(side.multiply(wobble));
					Vec3d spot = new Vec3d(p.x, floorY(world, p.x, here.y, p.z), p.z);
					spots.add(spot);
					telegraphs.add(Telegraph.disc(world, spot, 2.4, 16));
				}
				beginCast(world, CHAIN, 16, key);
				world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, SoundCategory.HOSTILE, 1.8f, 0.9f);
			}
			case METEORS -> {
				beginCast(world, METEORS, 22, key);
				world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, SoundCategory.HOSTILE, 2.0f, 0.5f);
			}
			case SLAM -> {
				telegraphs.add(Telegraph.disc(world, here, SLAM_RADIUS, 20));
				beginCast(world, SLAM, 20, key);
				world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_IRON_GOLEM_ATTACK, SoundCategory.HOSTILE, 1.8f, 0.4f);
			}
			case CHARGE -> {
				telegraphs.add(Telegraph.line(world, here, dir, CHARGE_LENGTH, 3.0, 16));
				beginCast(world, CHARGE, 16, key);
				world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.HOSTILE, 1.8f, 0.5f);
			}
			default -> {
				beginCast(world, ORBS, 14, key);
				world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, SoundCategory.HOSTILE, 1.5f, 1.3f);
			}
		}
	}

	private int baseCooldown() {
		return stage >= 2 ? 25 : 40;
	}

	@Override
	protected void castTick(ServerWorld world, LivingEntity target, double progress) {
		world.spawnParticles(ModParticles.STORM_SPARK, this.getX(), this.getY() + 5.0, this.getZ(), 4, 1.0, 0.8, 1.0, 0.04);
	}

	@Override
	protected void execute(ServerWorld world, int id) {
		switch (id) {
			case CHAIN -> {
				for (int i = 0; i < spots.size(); i++) {
					final Vec3d spot = spots.get(i);
					ClassAbilities.later(i * 3, () -> strikeAt(world, spot, 12.0f));
				}
				cooldown = baseCooldown() + 15;
			}
			case METEORS -> {
				int count = stage >= 2 ? 13 : 9;
				Vec3d center = this.getPos();
				LivingEntity target = this.getTarget();
				for (int i = 0; i < count; i++) {
					double a = this.random.nextDouble() * Math.PI * 2.0;
					Vec3d base = (i < 2 && target != null) ? target.getPos() : center;
					double r = (i < 2 && target != null) ? 2.8 + this.random.nextDouble() * 1.2 : 4.0 + this.random.nextDouble() * 10.0;
					double x = base.x + Math.cos(a) * r;
					double z = base.z + Math.sin(a) * r;
					Vec3d spot = new Vec3d(x, floorY(world, x, center.y, z), z);
					Vec3d from = spot.add(8.0, 28.0, 5.0);
					ClassAbilities.later(i * 3, () -> Meteors.launch(world, this, spot, from, 18, 13.0f, 3.0, true, List.of()));
				}
				cooldown = baseCooldown() + count * 3;
			}
			case SLAM -> {
				doSlam(world);
				cooldown = baseCooldown();
			}
			case CHARGE -> {
				doCharge(world);
				cooldown = baseCooldown();
			}
			default -> {
				fireOrbs(world);
				cooldown = baseCooldown();
			}
		}
	}

	private void doSlam(ServerWorld world) {
		for (PlayerEntity p : playersNear(world, this.getPos(), SLAM_RADIUS)) {
			hit(world, p, 18.0f, 1.8, this.getX(), this.getZ());
		}
		Vec3d c = this.getPos().add(0.0, 0.15, 0.0);
		for (int k = 0; k < 7; k++) {
			final int step = k;
			ClassAbilities.later(k, () -> {
				Fx.circle(world, c, 1.0 + step * 1.3, ModParticles.STORM_SPARK, 14 + step * 6);
				Fx.circle(world, c, 1.0 + step * 1.3, ParticleTypes.CLOUD, 8 + step * 3);
			});
		}
		world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.3, c.z, 1, 0.0, 0.0, 0.0, 0.0);
		world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, SoundCategory.HOSTILE, 2.0f, 0.6f);
	}

	private void doCharge(ServerWorld world) {
		Vec3d start = this.getPos();
		Vec3d end = start;
		for (double t = 1.0; t <= CHARGE_LENGTH; t += 1.0) {
			Vec3d p = start.add(aimDir.multiply(t));
			BlockPos bp = BlockPos.ofFloored(p);
			if (!passable(world, bp) || !passable(world, bp.up())) {
				break;
			}
			end = p;
		}
		for (PlayerEntity p : world.getEntitiesByClass(PlayerEntity.class, new net.minecraft.util.math.Box(start, end).expand(3.0, 3.0, 3.0),
				pl -> pl.isAlive() && !pl.isSpectator())) {
			if (segmentDistance(p.getPos(), start, end) <= 1.9) {
				hit(world, p, 22.0f, 1.6, start.x, start.z);
			}
		}
		Fx.line(world, start.add(0.0, 1.2, 0.0), end.add(0.0, 1.2, 0.0), ModParticles.STORM_SPARK, 0.9);
		this.refreshPositionAfterTeleport(end.x, end.y, end.z);
		world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.HOSTILE, 1.8f, 0.5f);
	}

	private void fireOrbs(ServerWorld world) {
		LivingEntity target = this.getTarget();
		if (target == null) {
			return;
		}
		int n = stage >= 2 ? 7 : 5;
		for (int i = 0; i < n; i++) {
			double spread = Math.toRadians((i - (n - 1) / 2.0) * 13.0);
			ArrowEntity orb = new ArrowEntity(world, this, new ItemStack(Items.ARROW), null);
			orb.pickupType = PersistentProjectileEntity.PickupPermission.DISALLOWED;
			Vec3d dir = target.getEyePos().subtract(orb.getPos()).rotateY((float) spread);
			orb.setVelocity(dir.x, dir.y + 0.4, dir.z, 0.9f, 0.0f);
			orb.setDamage(9.0);
			world.spawnEntity(orb);
			ClassAbilities.homing(orb, target);
			ClassAbilities.trail(orb, ModParticles.STORM_SPARK);
		}
		world.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.HOSTILE, 1.6f, 1.2f);
	}

	@Override
	protected void aura(ServerWorld world) {
		double t = this.age * 0.05;
		Vec3d c = this.getPos();
		if (this.age % 4 == 0) {
			for (int i = 0; i < 14; i++) {
				double a = t * 1.1 + i * Math.PI * 2.0 / 14.0;
				world.spawnParticles(ModParticles.RUNE, c.x + Math.cos(a) * 3.6, c.y + 0.1, c.z + Math.sin(a) * 3.6, 1, 0.0, 0.0, 0.0, 0.0);
			}
		}
		if (this.age % 2 == 0) {
			for (int k = 0; k < 5; k++) {
				double a = t * 2.0 + k * Math.PI * 2.0 / 5.0;
				double r = 2.8 + 0.4 * Math.sin(t * 3.0 + k);
				double y = 2.0 + 1.6 * Math.sin(t * 2.0 + k * 1.3);
				world.spawnParticles(ModParticles.STORM_SPARK, c.x + Math.cos(a) * r, c.y + y, c.z + Math.sin(a) * r, 1, 0.0, 0.0, 0.0, 0.0);
			}
		}
		if (this.age % 7 == 0) {
			world.spawnParticles(ModParticles.GOLD_DUST, c.x, c.y + 5.6, c.z, 2, 0.8, 0.2, 0.8, 0.02);
		}
	}
}
