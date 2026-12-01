package arcane.data;

import arcane.entity.ArcaneKeeperEntity;
import arcane.entity.ModEntities;
import arcane.item.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Событие «Арканная буря»: начинается вместе с грозой в обычном мире. 5 волн мобов (с элитными), полоса прогресса.
 * За убийства даётся награда в конце; если выстоять всю бурю, приходит торговец-хранитель.
 */
public final class StormEvent {
	private StormEvent() {
	}

	private static final int WAVES = 5;
	private static final int WAVE_TICKS = 600;
	private static final int TOTAL = WAVES * WAVE_TICKS + 300;

	private static boolean active = false;
	private static int wave = 0;
	private static int timer = 0;
	private static ServerBossBar bar;
	private static final Map<UUID, Integer> KILLS = new HashMap<>();

	public static boolean isActive() {
		return active;
	}

	public static void addKill(ServerPlayerEntity player) {
		KILLS.merge(player.getUuid(), 1, Integer::sum);
	}

	public static void tick(MinecraftServer server) {
		ServerWorld world = server.getOverworld();
		boolean thunder = world.isThundering();
		if (thunder && !active) {
			start(world);
		} else if (!thunder && active) {
			finish(world, false);
		}
		if (!active) {
			return;
		}
		timer++;
		if (timer % 40 == 0) {
			bar.clearPlayers();
			for (ServerPlayerEntity p : world.getPlayers()) {
				bar.addPlayer(p);
			}
		}
		bar.setPercent(Math.min(1.0f, timer / (float) TOTAL));
		ambientLightning(world);
		if (wave < WAVES && timer >= 200 + wave * WAVE_TICKS) {
			wave++;
			spawnWave(world);
		}
		if (timer >= TOTAL) {
			finish(world, true);
		}
	}

	private static void start(ServerWorld world) {
		active = true;
		wave = 0;
		timer = 0;
		KILLS.clear();
		bar = new ServerBossBar(Text.translatable("event.arcane.storm"), BossBar.Color.PURPLE, BossBar.Style.NOTCHED_6);
		for (ServerPlayerEntity p : world.getPlayers()) {
			bar.addPlayer(p);
			p.sendMessage(Text.translatable("event.arcane.start"), false);
			Achievements.grant(p, "storm_first");
		}
		world.playSound(null, BlockPos.ORIGIN, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.AMBIENT, 0.0f, 1.0f);
	}

	/** Настоящие (но безопасные) молнии в отдалении от игроков — вспышка неба и раскат грома. */
	private static void ambientLightning(ServerWorld world) {
		for (ServerPlayerEntity p : world.getPlayers()) {
			if (world.getRandom().nextInt(90) != 0) {
				continue;
			}
			double a = world.getRandom().nextDouble() * Math.PI * 2.0;
			double d = 24.0 + world.getRandom().nextDouble() * 40.0;
			int x = (int) Math.floor(p.getX() + Math.cos(a) * d);
			int z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
			BlockPos column = new BlockPos(x, 0, z);
			if (!world.isChunkLoaded(column)) {
				continue;
			}
			int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
			LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.EVENT);
			if (bolt != null) {
				bolt.setPosition(x + 0.5, y, z + 0.5);
				bolt.setCosmetic(true);
				world.spawnEntity(bolt);
			}
		}
	}

	private static double floor(ServerWorld world, double x, double y, double z) {
		for (int dy = 4; dy >= -8; dy--) {
			BlockPos p = BlockPos.ofFloored(x, y + dy, z);
			boolean free = world.getBlockState(p).getCollisionShape(world, p).isEmpty()
					&& world.getBlockState(p.up()).getCollisionShape(world, p.up()).isEmpty();
			boolean solid = !world.getBlockState(p.down()).getCollisionShape(world, p.down()).isEmpty();
			if (free && solid) {
				return p.getY();
			}
		}
		return -999.0;
	}

	private static void spawnWave(ServerWorld world) {
		for (ServerPlayerEntity p : world.getPlayers()) {
			if (!p.isAlive() || p.isSpectator()) {
				continue;
			}
			p.sendMessage(Text.translatable("event.arcane.wave", wave, WAVES), true);
			int count = Math.min(8, 3 + wave);
			for (int i = 0; i < count; i++) {
				double a = world.getRandom().nextDouble() * Math.PI * 2.0;
				double r = 14.0 + world.getRandom().nextDouble() * 8.0;
				double x = p.getX() + Math.cos(a) * r;
				double z = p.getZ() + Math.sin(a) * r;
				double y = floor(world, x, p.getY(), z);
				if (y < -900.0) {
					continue;
				}
				MobEntity mob;
				if (world.getRandom().nextInt(100) < 40) {
					mob = ModEntities.CRYSTAL_GOLEM.create(world, SpawnReason.EVENT);
				} else {
					mob = ModEntities.ARCANE_SKELETON.create(world, SpawnReason.EVENT);
				}
				if (mob == null) {
					continue;
				}
				mob.setPosition(x, y, z);
				mob.addCommandTag("arcane_event");
				if (wave >= 2 && world.getRandom().nextInt(100) < 25) {
					Elite.make(mob, world.getRandom().nextInt(4));
				}
				world.spawnEntity(mob);
				mob.setTarget(p);
				world.spawnParticles(ParticleTypes.PORTAL, x, y + 1.0, z, 20, 0.4, 0.8, 0.4, 0.5);
			}
		}
	}

	private static void finish(ServerWorld world, boolean completed) {
		active = false;
		bar.clearPlayers();
		int total = 0;
		ServerPlayerEntity best = null;
		int bestKills = -1;
		for (ServerPlayerEntity p : world.getPlayers()) {
			int k = KILLS.getOrDefault(p.getUuid(), 0);
			total += k;
			if (k > bestKills) {
				bestKills = k;
				best = p;
			}
			if (k < 3) {
				continue;
			}
			int crystals = Math.min(14, 2 + k / 2);
			p.getInventory().offerOrDrop(new ItemStack(ModItems.ARCANE_CRYSTAL, crystals));
			for (int cls = 0; cls < Skills.CLASS_COUNT; cls++) {
				ArcaneLogic.addXp(p, cls, 60 + k * 5);
			}
			p.sendMessage(Text.translatable("event.arcane.reward", crystals, k), false);
			if (completed) {
				Achievements.grant(p, "storm_survivor");
			}
		}
		if (best != null && (completed || total >= 10)) {
			spawnTrader(world, best);
		}
		KILLS.clear();
		wave = 0;
		timer = 0;
	}

	/** Торговец-хранитель: маг, появляется рядом с игроком на 10 минут. ПКМ по нему открывает обычное окно торговли. */
	public static void spawnTrader(ServerWorld world, ServerPlayerEntity near) {
		ArcaneKeeperEntity keeper = ModEntities.ARCANE_KEEPER.create(world, SpawnReason.EVENT);
		if (keeper == null) {
			return;
		}
		double a = world.getRandom().nextDouble() * Math.PI * 2.0;
		double x = near.getX() + Math.cos(a) * 5.0;
		double z = near.getZ() + Math.sin(a) * 5.0;
		double y = floor(world, x, near.getY(), z);
		if (y < -900.0) {
			x = near.getX();
			y = near.getY();
			z = near.getZ();
		}
		keeper.refreshPositionAndAngles(x, y, z, world.getRandom().nextFloat() * 360.0f, 0.0f);
		keeper.setCustomName(Text.translatable("npc.arcane.keeper"));
		keeper.setCustomNameVisible(true);
		keeper.addCommandTag("arcane_trader");
		keeper.setInvulnerable(true);
		keeper.setPersistent();
		keeper.setDespawnDelay(12000);
		world.spawnEntity(keeper);
		world.spawnParticles(ParticleTypes.END_ROD, x, y + 1.0, z, 30, 0.4, 1.0, 0.4, 0.05);
		world.spawnParticles(ParticleTypes.PORTAL, x, y + 1.0, z, 60, 0.5, 1.0, 0.5, 0.6);
		world.playSound(null, keeper.getBlockPos(), SoundEvents.ENTITY_ILLUSIONER_MIRROR_MOVE, SoundCategory.NEUTRAL, 1.0f, 1.0f);
		for (ServerPlayerEntity p : world.getPlayers()) {
			p.sendMessage(Text.translatable("npc.arcane.arrived"), false);
		}
	}
}
