package arcane.entity;

import arcane.item.ModItems;
import arcane.particle.ModParticles;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtCustomerGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.StopFollowingCustomerGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.world.World;

/**
 * Хранитель — маг-торговец, который приходит после Арканной бури.
 * Использует обычное окно торговли (как у жителей): слева список обменов, справа слоты.
 * Валюта — Арканные кристаллы. Стоит на месте, смотрит на игрока, вокруг него кружат руны.
 */
public class ArcaneKeeperEntity extends WanderingTraderEntity {

	private TradeOfferList keeperOffers;

	public ArcaneKeeperEntity(EntityType<? extends WanderingTraderEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder createAttributes() {
		return MobEntity.createMobAttributes()
				.add(EntityAttributes.MAX_HEALTH, 40.0)
				.add(EntityAttributes.MOVEMENT_SPEED, 0.4);
	}

	/** Без бродяжничества и зелий невидимости странствующего торговца: стоит и смотрит на игроков. */
	@Override
	protected void initGoals() {
		this.goalSelector.add(0, new SwimGoal(this));
		this.goalSelector.add(1, new StopFollowingCustomerGoal(this));
		this.goalSelector.add(2, new LookAtCustomerGoal(this));
		this.goalSelector.add(3, new LookAtEntityGoal(this, PlayerEntity.class, 10.0f));
		this.goalSelector.add(4, new LookAroundGoal(this));
	}

	/** Свой постоянный набор обменов (бесконечный запас). */
	@Override
	public TradeOfferList getOffers() {
		if (keeperOffers == null) {
			keeperOffers = createOffers();
		}
		return keeperOffers;
	}

	private static TradeOffer offer(int crystals, ItemStack result) {
		return new TradeOffer(new TradedItem(ModItems.ARCANE_CRYSTAL, crystals), result, 9999, 0, 0.0f);
	}

	private static TradeOffer offer(int crystals, ItemConvertible item, int count) {
		return offer(crystals, new ItemStack(item, count));
	}

	private static TradeOfferList createOffers() {
		TradeOfferList list = new TradeOfferList();
		list.add(offer(4, ModItems.BESTIARY, 1));
		list.add(offer(6, ModItems.RESET_SCROLL, 1));
		list.add(offer(5, Items.DIAMOND, 3));
		list.add(offer(3, Items.EMERALD, 8));
		list.add(offer(4, Items.SPECTRAL_ARROW, 16));
		list.add(offer(3, Items.ENDER_PEARL, 4));
		list.add(offer(4, Items.EXPERIENCE_BOTTLE, 8));
		list.add(offer(6, Items.GOLDEN_APPLE, 2));
		list.add(offer(10, Items.ENCHANTED_GOLDEN_APPLE, 1));
		list.add(offer(24, Items.TOTEM_OF_UNDYING, 1));
		return list;
	}

	@Override
	public void tick() {
		super.tick();
		if (this.getWorld() instanceof ServerWorld world) {
			if (this.age % 3 == 0) {
				double a = this.age * 0.15;
				for (int i = 0; i < 3; i++) {
					double b = a + i * Math.PI * 2.0 / 3.0;
					world.spawnParticles(ModParticles.RUNE, this.getX() + Math.cos(b) * 0.9, this.getY() + 0.1,
							this.getZ() + Math.sin(b) * 0.9, 1, 0.0, 0.0, 0.0, 0.0);
				}
			}
			if (this.age % 10 == 0) {
				world.spawnParticles(ParticleTypes.ENCHANT, this.getX(), this.getY() + 2.2, this.getZ(), 6, 0.4, 0.3, 0.4, 0.4);
			}
		}
	}
}
