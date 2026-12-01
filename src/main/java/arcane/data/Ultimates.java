package arcane.data;

import arcane.entity.Telegraph;
import arcane.item.Spells;
import arcane.item.StaffItem;
import arcane.particle.ModParticles;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Ультимейты (клавиша C, когда шкала заполнена; зависят от предмета в руке):
 *  - Посох: «Сингулярность» — чёрная дыра затягивает врагов и коллапсирует;
 *  - Меч: «Буря клинков» — серия рывков по врагам с неуязвимостью;
 *  - Лук: «Звёздный залп» — большой круг и 80 стрел с неба.
 */
public final class Ultimates {
	private Ultimates() {
	}

	public static void cast(ServerPlayerEntity player, ServerWorld world) {
		ItemStack held = player.getMainHandStack();
		int kind = held.getItem() instanceof StaffItem ? 0 : held.isIn(ItemTags.SWORDS) ? 1 : held.isOf(Items.BOW) ? 2 : -1;
		if (kind < 0) {
			player.sendMessage(Text.translatable("message.arcane.ult_weapon"), true);
			return;
		}
		List<LivingEntity> targets = new ArrayList<>();
		if (kind == 1) {
			targets = monstersNear(world, player, player.getPos(), 14.0);
			if (targets.isEmpty()) {
				player.sendMessage(Text.translatable("message.arcane.ult_targets"), true);
				return;
			}
		}
		if (!Resources.consumeUlt(player)) {
			return;
		}
		Achievements.grant(player, "ultimate");
		player.sendMessage(Text.translatable("ultimate.arcane." + kind), true);
		switch (kind) {
			case 0 -> singularity(player, world);
			case 1 -> bladeStorm(player, world, targets);
			default -> starVolley(player, world);
		}
	}

	private static List<LivingEntity> monstersNear(ServerWorld world, ServerPlayerEntity player, Vec3d c, double r) {
		List<LivingEntity> list = new ArrayList<>(world.getEntitiesByClass(LivingEntity.class, new Box(c, c).expand(r, r, r),
				x -> x != player && x.isAlive() && x instanceof Monster));
		list.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(c)));
		return list;
	}

	private static void singularity(ServerPlayerEntity player, ServerWorld world) {
		Vec3d c = Spells.aimPoint(player, world, 28.0).add(0.0, 0.2, 0.0);
		double power = ArcaneData.get(player).powerMultiplier() * ArcaneGear.spellBonus(player);
		Telegraph area = Telegraph.disc(world, c, 9.0, 70);
		world.playSound(null, BlockPos.ofFloored(c), SoundEvents.ENTITY_EVOKER_PREPARE_ATTACK, SoundCategory.PLAYERS, 2.0f, 0.5f);
		for (int t = 1; t <= 70; t++) {
			final int tt = t;
			ClassAbilities.later(t, () -> {
				for (LivingEntity e : monstersNear(world, player, c, 10.0)) {
					Vec3d pull = c.subtract(e.getPos()).normalize().multiply(0.2);
					e.setVelocity(e.getVelocity().add(pull.x, 0.02, pull.z));
					e.velocityModified = true;
					if (tt % 10 == 0) {
						e.damage(world, world.getDamageSources().indirectMagic(player, player), (float) (3.0 * power));
					}
				}
				double r = 8.0 * (1.0 - tt / 70.0) + 1.0;
				for (int i = 0; i < 4; i++) {
					double a = tt * 0.55 + i * Math.PI / 2.0;
					world.spawnParticles(ModParticles.ARCANE_SPARK, c.x + Math.cos(a) * r, c.y + 0.6 + Math.sin(tt * 0.3 + i) * 0.4,
							c.z + Math.sin(a) * r, 1, 0.0, 0.0, 0.0, 0.0);
					world.spawnParticles(ModParticles.STORM_SPARK, c.x + Math.cos(-a) * (r * 0.6), c.y + 1.2,
							c.z + Math.sin(-a) * (r * 0.6), 1, 0.0, 0.0, 0.0, 0.0);
				}
				world.spawnParticles(ParticleTypes.PORTAL, c.x, c.y + 1.2, c.z, 10, 0.3, 0.3, 0.3, 0.6);
				if (tt == 70) {
					area.remove();
					for (LivingEntity e : monstersNear(world, player, c, 9.0)) {
						e.damage(world, world.getDamageSources().indirectMagic(player, player), (float) (28.0 * power));
					}
					world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1.0, c.z, 1, 0.0, 0.0, 0.0, 0.0);
					for (int k = 0; k < 6; k++) {
						final int step = k;
						ClassAbilities.later(k, () -> Fx.circle(world, c, 1.0 + step * 1.6, ModParticles.ARCANE_SPARK, 18 + step * 6));
					}
					world.playSound(null, BlockPos.ofFloored(c), SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, SoundCategory.PLAYERS, 2.5f, 0.6f);
				}
			});
		}
	}

	private static void bladeStorm(ServerPlayerEntity player, ServerWorld world, List<LivingEntity> targets) {
		Vec3d origin = player.getPos();
		int count = Math.min(8, targets.size() + 3);
		long total = 6L + count * 4L;
		ClassAbilities.invulnerable(player, world.getTime() + total);
		float damage = 12.0f + 2.0f * ArcaneData.get(player).rank(Skills.BLADE);
		for (int i = 0; i < count; i++) {
			final int idx = i;
			ClassAbilities.later(2 + i * 4, () -> {
				LivingEntity t = targets.get(idx % targets.size());
				if (!t.isAlive()) {
					return;
				}
				Vec3d tp = t.getPos();
				Vec3d off = origin.subtract(tp).multiply(1.0, 0.0, 1.0);
				off = off.lengthSquared() < 0.01 ? new Vec3d(1.0, 0.0, 0.0) : off.normalize().multiply(1.3);
				Fx.line(world, player.getPos().add(0.0, 1.0, 0.0), tp.add(off).add(0.0, 1.0, 0.0), ParticleTypes.SWEEP_ATTACK, 1.2);
				player.requestTeleport(tp.x + off.x, tp.y, tp.z + off.z);
				t.damage(world, world.getDamageSources().playerAttack(player), damage);
				t.takeKnockback(0.6, player.getX() - t.getX(), player.getZ() - t.getZ());
				world.spawnParticles(ParticleTypes.SWEEP_ATTACK, tp.x, tp.y + 1.0, tp.z, 3, 0.4, 0.4, 0.4, 0.0);
				world.spawnParticles(ModParticles.GOLD_DUST, tp.x, tp.y + 1.0, tp.z, 12, 0.5, 0.6, 0.5, 0.1);
				world.playSound(null, BlockPos.ofFloored(tp), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.2f, 1.0f + idx * 0.05f);
			});
		}
		ClassAbilities.later(2 + count * 4 + 2, () -> {
			player.requestTeleport(origin.x, origin.y, origin.z);
			Fx.spiral(world, origin, 0.8, 2.2, 2.0, 24, ModParticles.GOLD_DUST);
		});
	}

	private static void starVolley(ServerPlayerEntity player, ServerWorld world) {
		Vec3d c = Spells.aimPoint(player, world, 40.0);
		Telegraph area = Telegraph.disc(world, c, 8.0, 30);
		world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_ARROW_SHOOT, SoundCategory.PLAYERS, 2.0f, 0.4f);
		for (int wave = 0; wave < 20; wave++) {
			final int w = wave;
			ClassAbilities.later(30 + wave * 2, () -> {
				if (w == 0) {
					area.remove();
				}
				for (int i = 0; i < 4; i++) {
					double ox = (world.getRandom().nextDouble() - 0.5) * 16.0;
					double oz = (world.getRandom().nextDouble() - 0.5) * 16.0;
					if (ox * ox + oz * oz > 64.0) {
						continue;
					}
					ArrowEntity arrow = ClassAbilities.newArrow(player, world);
					arrow.setPosition(c.x + ox, c.y + 22.0 + world.getRandom().nextDouble() * 4.0, c.z + oz);
					arrow.setVelocity(0.0, -3.0, 0.0);
					world.spawnEntity(arrow);
					ClassAbilities.trail(arrow, ModParticles.GOLD_DUST);
					world.spawnParticles(ModParticles.GOLD_DUST, c.x + ox, c.y + 0.2, c.z + oz, 2, 0.1, 0.1, 0.1, 0.1);
				}
			});
		}
	}
}
