package arcane.data;

import arcane.ArcaneMod;
import arcane.entity.Telegraph;
import arcane.item.ModItems;
import arcane.particle.ModParticles;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Элитные мобы: светятся, имеют имя и особенность. 0 Быстрый, 1 Бронированный, 2 Взрывной (взрыв при смерти),
 * 3 Грозовой (бьёт молнией по цели). С элитных падают кристаллы и даётся втрое больше опыта.
 */
public final class Elite {
	private Elite() {
	}

	public static final int FAST = 0;
	public static final int TANK = 1;
	public static final int EXPLOSIVE = 2;
	public static final int STORM = 3;

	private static final List<MobEntity> ELITES = new ArrayList<>();

	public static boolean isElite(Entity e) {
		return e.getCommandTags().contains("arcane_elite");
	}

	public static int affixOf(Entity e) {
		for (int i = 0; i < 4; i++) {
			if (e.getCommandTags().contains("arcane_affix_" + i)) {
				return i;
			}
		}
		return -1;
	}

	private static void mod(LivingEntity e, RegistryEntry<EntityAttribute> attr, String name, double value,
							EntityAttributeModifier.Operation op) {
		EntityAttributeInstance inst = e.getAttributeInstance(attr);
		if (inst == null) {
			return;
		}
		Identifier id = ArcaneMod.id(name);
		inst.removeModifier(id);
		inst.addTemporaryModifier(new EntityAttributeModifier(id, value, op));
	}

	public static void make(MobEntity mob, int affix) {
		mob.addCommandTag("arcane_elite");
		mob.addCommandTag("arcane_affix_" + affix);
		mob.setCustomName(Text.translatable("elite.arcane.affix." + affix, mob.getType().getName()));
		mob.setCustomNameVisible(true);
		mob.setGlowing(true);
		switch (affix) {
			case FAST -> mod(mob, EntityAttributes.MOVEMENT_SPEED, "elite_speed", 0.4, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
			case TANK -> {
				mod(mob, EntityAttributes.MAX_HEALTH, "elite_hp", 1.0, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
				mod(mob, EntityAttributes.ARMOR, "elite_armor", 6.0, EntityAttributeModifier.Operation.ADD_VALUE);
				mob.setHealth(mob.getMaxHealth());
			}
			default -> {
			}
		}
		ELITES.add(mob);
	}

	public static void tick(MinecraftServer server) {
		ELITES.removeIf(m -> {
			if (m.isRemoved() || !m.isAlive() || !(m.getWorld() instanceof ServerWorld w)) {
				return true;
			}
			int affix = affixOf(m);
			if (m.age % 6 == 0) {
				w.spawnParticles(affix == STORM ? ModParticles.STORM_SPARK
								: affix == EXPLOSIVE ? ModParticles.METEOR_FLAME
								: affix == TANK ? ModParticles.GOLD_DUST : ModParticles.ARCANE_SPARK,
						m.getX(), m.getY() + m.getHeight() * 0.5, m.getZ(), 2, 0.3, 0.5, 0.3, 0.01);
			}
			if (affix == STORM && m.age % 110 == 55 && m.getTarget() != null) {
				strike(w, m);
			}
			return false;
		});
	}

	/** Грозовой элитный: на земле у цели вспыхивает круг, затем бьёт молния. */
	private static void strike(ServerWorld w, MobEntity m) {
		Vec3d spot = m.getTarget().getPos();
		Telegraph t = Telegraph.disc(w, spot, 2.0, 14);
		ClassAbilities.later(14, () -> {
			t.remove();
			LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(w, SpawnReason.TRIGGERED);
			if (bolt != null) {
				bolt.setPosition(spot);
				bolt.setCosmetic(true);
				w.spawnEntity(bolt);
			}
			for (PlayerEntity p : w.getEntitiesByClass(PlayerEntity.class, new Box(spot, spot).expand(2.2, 3.0, 2.2),
					pl -> pl.isAlive() && !pl.isSpectator())) {
				p.damage(w, w.getDamageSources().mobAttack(m), 7.0f);
			}
		});
	}

	/** Вызывается при смерти любого элитного: взрыв (у «Взрывного») и дроп кристаллов. */
	public static void onDeath(LivingEntity e, ServerWorld w) {
		Vec3d c = e.getPos();
		if (affixOf(e) == EXPLOSIVE) {
			for (PlayerEntity p : w.getEntitiesByClass(PlayerEntity.class, new Box(c, c).expand(3.5, 3.0, 3.5),
					pl -> pl.isAlive() && !pl.isSpectator())) {
				p.damage(w, w.getDamageSources().mobAttack(e), 8.0f);
				p.takeKnockback(1.0, c.x - p.getX(), c.z - p.getZ());
			}
			w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.8, c.z, 1, 0.0, 0.0, 0.0, 0.0);
			w.spawnParticles(ModParticles.METEOR_FLAME, c.x, c.y + 0.8, c.z, 40, 1.2, 0.8, 1.2, 0.12);
			w.playSound(null, e.getBlockPos(), SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, SoundCategory.HOSTILE, 1.2f, 1.0f);
		}
		Block.dropStack(w, e.getBlockPos(), new ItemStack(ModItems.ARCANE_CRYSTAL, 2 + e.getRandom().nextInt(3)));
	}
}
