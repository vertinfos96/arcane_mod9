package arcane.data;

import arcane.particle.ModParticles;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Комбо заклинаний:
 *  - Заморозка (Ледяная волна) + Молния = «Раскол»: цель раскалывается, большой урон;
 *  - Огонь (Огненный луч) + Молния = «Перегрузка»: молния перескакивает на соседних врагов.
 */
public final class Combos {
	private Combos() {
	}

	private static final Map<UUID, Long> FROZEN = new HashMap<>();

	public static void markFrozen(LivingEntity e, long now) {
		if (FROZEN.size() > 300) {
			FROZEN.entrySet().removeIf(en -> en.getValue() < now);
		}
		FROZEN.put(e.getUuid(), now + 100);
	}

	private static boolean frozen(LivingEntity e, long now) {
		Long until = FROZEN.get(e.getUuid());
		return until != null && now < until;
	}

	public static void lightningCombos(ServerPlayerEntity player, ServerWorld world, Vec3d pos, double mult) {
		long now = world.getTime();
		List<LivingEntity> near = world.getEntitiesByClass(LivingEntity.class, new Box(pos, pos).expand(2.5, 2.5, 2.5),
				x -> x != player && x.isAlive() && x instanceof Monster);
		for (LivingEntity e : new ArrayList<>(near)) {
			if (frozen(e, now)) {
				FROZEN.remove(e.getUuid());
				e.removeStatusEffect(StatusEffects.SLOWNESS);
				e.damage(world, world.getDamageSources().indirectMagic(player, player), (float) (14.0 * mult));
				world.spawnParticles(ModParticles.CRYSTAL_GLINT, e.getX(), e.getY() + 1.0, e.getZ(), 40, 0.6, 0.8, 0.6, 0.35);
				world.spawnParticles(ParticleTypes.SNOWFLAKE, e.getX(), e.getY() + 1.0, e.getZ(), 40, 0.6, 0.8, 0.6, 0.15);
				world.spawnParticles(ModParticles.STORM_SPARK, e.getX(), e.getY() + 1.0, e.getZ(), 12, 0.5, 0.7, 0.5, 0.2);
				world.playSound(null, e.getBlockPos(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1.4f, 0.6f);
				player.sendMessage(Text.translatable("message.arcane.combo_shatter"), true);
				Achievements.grant(player, "shatter");
			} else if (e.isOnFire()) {
				chain(player, world, e, mult);
			}
		}
	}

	private static void chain(ServerPlayerEntity player, ServerWorld world, LivingEntity from, double mult) {
		int jumps = 0;
		for (LivingEntity other : world.getEntitiesByClass(LivingEntity.class, from.getBoundingBox().expand(6.0),
				x -> x != player && x != from && x.isAlive() && x instanceof Monster)) {
			if (jumps++ >= 3) {
				break;
			}
			other.damage(world, world.getDamageSources().indirectMagic(player, player), (float) (8.0 * mult));
			Fx.line(world, from.getPos().add(0.0, 1.0, 0.0), other.getPos().add(0.0, 1.0, 0.0), ModParticles.STORM_SPARK, 0.6);
			world.spawnParticles(ModParticles.STORM_SPARK, other.getX(), other.getY() + 1.0, other.getZ(), 10, 0.4, 0.6, 0.4, 0.15);
		}
		if (jumps > 0) {
			player.sendMessage(Text.translatable("message.arcane.combo_overload"), true);
		}
	}
}
