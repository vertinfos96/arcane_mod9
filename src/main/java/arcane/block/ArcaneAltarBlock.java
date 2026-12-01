package arcane.block;

import arcane.data.Achievements;
import arcane.entity.ArcaneBossEntity;
import arcane.entity.FrostDragonEntity;
import arcane.entity.ModEntities;
import arcane.item.ModItems;
import arcane.particle.ModParticles;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/**
 * Алтарь призыва. kind 0 — Страж (5 кристаллов), 1 — Архимаг (8 кристаллов),
 * 2 — Алтарь Бури: Повелитель Бури (16 кристаллов + Сердце Стража + Сердце Архимага, только во время грозы).
 */
public class ArcaneAltarBlock extends Block {
	private final int kind;

	public ArcaneAltarBlock(int kind, Settings settings) {
		super(settings);
		this.kind = kind;
	}

	private static int count(Inventory inv, Item item) {
		int n = 0;
		for (int i = 0; i < inv.size(); i++) {
			ItemStack s = inv.getStack(i);
			if (s.isOf(item)) {
				n += s.getCount();
			}
		}
		return n;
	}

	private static void take(Inventory inv, Item item, int amount) {
		int left = amount;
		for (int i = 0; i < inv.size() && left > 0; i++) {
			ItemStack s = inv.getStack(i);
			if (s.isOf(item)) {
				int t = Math.min(left, s.getCount());
				s.decrement(t);
				left -= t;
			}
		}
	}

	@Override
	protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
		if (world.isClient) {
			return ActionResult.SUCCESS;
		}
		if (!(world instanceof ServerWorld sw) || !(player instanceof ServerPlayerEntity sp)) {
			return ActionResult.PASS;
		}
		int cost = kind == 0 ? 5 : kind == 1 ? 8 : 16;
		ItemStack stack = player.getMainHandStack();
		// Ядро Бури на Алтаре Бури во время бури — призыв Ледяного Дракона.
		if (stack.isOf(ModItems.STORM_CORE)) {
			summonDragon(sw, pos, sp, stack);
			return ActionResult.SUCCESS;
		}
		// ПКМ без кристаллов в руке — призыв Арканной бури (если сейчас нет грозы).
		if (!stack.isOf(ModItems.ARCANE_CRYSTAL)) {
			if (!sw.isThundering()) {
				callStorm(sw, pos, sp);
			} else {
				sp.sendMessage(Text.translatable(kind == 2 ? "message.arcane.altar_storm_need" : "message.arcane.altar_storm_active", cost), true);
			}
			return ActionResult.SUCCESS;
		}
		if (stack.getCount() < cost) {
			sp.sendMessage(Text.translatable(kind == 2 ? "message.arcane.altar_storm_need" : "message.arcane.altar_need", cost), true);
			return ActionResult.SUCCESS;
		}
		if (kind == 2) {
			if (!sw.isThundering()) {
				sp.sendMessage(Text.translatable("message.arcane.altar_storm_weather"), true);
				return ActionResult.SUCCESS;
			}
			if (!player.isCreative() && (count(player.getInventory(), ModItems.WARDEN_HEART) < 1
					|| count(player.getInventory(), ModItems.ARCHMAGE_HEART) < 1)) {
				sp.sendMessage(Text.translatable("message.arcane.altar_storm_need", cost), true);
				return ActionResult.SUCCESS;
			}
		}
		boolean exists = !sw.getEntitiesByClass(ArcaneBossEntity.class, new Box(pos).expand(64.0), e -> e.isAlive()).isEmpty();
		if (exists) {
			sp.sendMessage(Text.translatable("message.arcane.altar_busy"), true);
			return ActionResult.SUCCESS;
		}
		ArcaneBossEntity boss = switch (kind) {
			case 0 -> ModEntities.ARCANE_WARDEN.create(sw, SpawnReason.TRIGGERED);
			case 1 -> ModEntities.ARCHMAGE.create(sw, SpawnReason.TRIGGERED);
			default -> ModEntities.STORM_LORD.create(sw, SpawnReason.TRIGGERED);
		};
		if (boss == null) {
			return ActionResult.PASS;
		}
		if (!player.isCreative()) {
			stack.decrement(cost);
			if (kind == 2) {
				take(player.getInventory(), ModItems.WARDEN_HEART, 1);
				take(player.getInventory(), ModItems.ARCHMAGE_HEART, 1);
			}
		}

		Vec3d c = Vec3d.ofCenter(pos.up());
		boss.setPosition(c.x, c.y, c.z);
		boss.setTarget(sp);
		sw.spawnEntity(boss);

		for (int i = 0; i < 3; i++) {
			LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(sw, SpawnReason.TRIGGERED);
			if (bolt != null) {
				double a = i * Math.PI * 2.0 / 3.0;
				bolt.setPosition(c.x + Math.cos(a) * 4.0, c.y, c.z + Math.sin(a) * 4.0);
				bolt.setCosmetic(true);
				sw.spawnEntity(bolt);
			}
		}
		sw.spawnParticles(ParticleTypes.PORTAL, c.x, c.y + 1.0, c.z, 150, 1.2, 1.8, 1.2, 0.7);
		sw.spawnParticles(ModParticles.ARCANE_SPARK, c.x, c.y + 1.0, c.z, 60, 1.0, 2.0, 1.0, 0.2);
		sw.playSound(null, pos, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.0f, 1.0f);
		Achievements.grant(sp, "altar_ritual");
		if (kind == 2) {
			Achievements.grant(sp, "storm_altar");
		}
		return ActionResult.SUCCESS;
	}

	/** Ледяной Дракон: Ядро Бури на Алтаре Бури, только во время бури. */
	private void summonDragon(ServerWorld sw, BlockPos pos, ServerPlayerEntity sp, ItemStack stack) {
		if (kind != 2) {
			sp.sendMessage(Text.translatable("message.arcane.altar_dragon_only_storm"), true);
			return;
		}
		if (!sw.isThundering()) {
			sp.sendMessage(Text.translatable("message.arcane.altar_dragon_weather"), true);
			return;
		}
		boolean exists = !sw.getEntitiesByClass(ArcaneBossEntity.class, new Box(pos).expand(64.0), e -> e.isAlive()).isEmpty();
		if (exists) {
			sp.sendMessage(Text.translatable("message.arcane.altar_busy"), true);
			return;
		}
		FrostDragonEntity dragon = ModEntities.FROST_DRAGON.create(sw, SpawnReason.TRIGGERED);
		if (dragon == null) {
			return;
		}
		if (!sp.isCreative()) {
			stack.decrement(1);
		}
		Vec3d c = Vec3d.ofCenter(pos.up());
		dragon.refreshPositionAndAngles(c.x, c.y + 6.0, c.z, sp.getYaw() + 180.0f, 0.0f);
		dragon.setTarget(sp);
		sw.spawnEntity(dragon);
		for (int i = 0; i < 5; i++) {
			LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(sw, SpawnReason.TRIGGERED);
			if (bolt != null) {
				double a = i * Math.PI * 2.0 / 5.0;
				bolt.setPosition(c.x + Math.cos(a) * 6.0, c.y - 1.0, c.z + Math.sin(a) * 6.0);
				bolt.setCosmetic(true);
				sw.spawnEntity(bolt);
			}
		}
		sw.spawnParticles(ParticleTypes.SNOWFLAKE, c.x, c.y + 4.0, c.z, 300, 4.0, 4.0, 4.0, 0.15);
		sw.spawnParticles(ParticleTypes.CLOUD, c.x, c.y + 1.0, c.z, 80, 3.0, 1.0, 3.0, 0.1);
		sw.playSound(null, pos, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.HOSTILE, 4.0f, 0.8f);
		Achievements.grant(sp, "altar_ritual");
	}

	/** Призыв Арканной бури: гроза (на экране — метель) и волны мобов. Работает только в обычном мире. */
	private void callStorm(ServerWorld sw, BlockPos pos, ServerPlayerEntity sp) {
		if (sw.getRegistryKey() != World.OVERWORLD) {
			sp.sendMessage(Text.translatable("message.arcane.altar_storm_nosky"), true);
			return;
		}
		sw.setWeather(0, 6000, true, true);
		Vec3d c = Vec3d.ofCenter(pos.up());
		for (int i = 0; i < 4; i++) {
			LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(sw, SpawnReason.TRIGGERED);
			if (bolt != null) {
				double a = i * Math.PI / 2.0 + Math.PI / 4.0;
				bolt.setPosition(c.x + Math.cos(a) * 5.0, c.y - 1.0, c.z + Math.sin(a) * 5.0);
				bolt.setCosmetic(true);
				sw.spawnEntity(bolt);
			}
		}
		sw.spawnParticles(ParticleTypes.SNOWFLAKE, c.x, c.y + 1.0, c.z, 120, 2.5, 2.0, 2.5, 0.08);
		sw.spawnParticles(ModParticles.STORM_SPARK, c.x, c.y + 1.0, c.z, 60, 1.0, 2.5, 1.0, 0.25);
		sw.playSound(null, pos, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER, 2.0f, 0.8f);
		sw.playSound(null, pos, SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, SoundCategory.BLOCKS, 1.5f, 0.7f);
		for (ServerPlayerEntity p : sw.getPlayers()) {
			p.sendMessage(Text.translatable("message.arcane.altar_storm_called", sp.getDisplayName()), false);
		}
	}

	/** Магические частицы над алтарём (только на клиенте). */
	@Override
	public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
		for (int i = 0; i < 2; i++) {
			world.addParticle(ModParticles.RUNE,
					pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.6,
					pos.getY() + 1.1,
					pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.6,
					(random.nextDouble() - 0.5) * 0.4, 0.4 + random.nextDouble() * 0.3, (random.nextDouble() - 0.5) * 0.4);
		}
		if (random.nextInt(4) == 0) {
			world.addParticle(ParticleTypes.PORTAL,
					pos.getX() + 0.5, pos.getY() + 1.4, pos.getZ() + 0.5,
					(random.nextDouble() - 0.5) * 1.2, random.nextDouble() * 0.5, (random.nextDouble() - 0.5) * 1.2);
		}
	}
}
