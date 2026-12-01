package arcane.data;

import arcane.ArcaneMod;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * Особая одежда и комплекты. Предметы — ванильные вещи с особой моделью (компонент item_model):
 *  Маг: Мантия Архимага (нагрудник) + Капюшон Архимага (шлем);
 *  Мечник: Доспех Стража (нагрудник) + Шлем Стража;
 *  Лучник: Плащ охотника (нагрудник) + Капюшон охотника.
 */
public final class ArcaneGear {
	private ArcaneGear() {
	}

	private static boolean piece(PlayerEntity p, EquipmentSlot slot, String id) {
		ItemStack s = p.getEquippedStack(slot);
		Identifier model = s.get(DataComponentTypes.ITEM_MODEL);
		return model != null && model.equals(ArcaneMod.id(id));
	}

	public static boolean wearsRobe(PlayerEntity p) {
		return piece(p, EquipmentSlot.CHEST, "archmage_robe");
	}

	public static boolean mageSet(PlayerEntity p) {
		return wearsRobe(p) && piece(p, EquipmentSlot.HEAD, "archmage_hood");
	}

	public static boolean swordSet(PlayerEntity p) {
		return piece(p, EquipmentSlot.CHEST, "guardian_chest") && piece(p, EquipmentSlot.HEAD, "guardian_helm");
	}

	public static boolean archerSet(PlayerEntity p) {
		return piece(p, EquipmentSlot.CHEST, "hunter_cloak") && piece(p, EquipmentSlot.HEAD, "hunter_hood");
	}

	/** Множитель перезарядки заклинаний (меньше — быстрее): мантия даёт -25%. */
	public static double cooldownFactor(PlayerEntity p) {
		return wearsRobe(p) ? 0.75 : 1.0;
	}

	/** Множитель восстановления маны: мантия +50%, полный комплект мага ещё +25%. */
	public static float manaRegenFactor(PlayerEntity p) {
		float f = wearsRobe(p) ? 1.5f : 1.0f;
		return mageSet(p) ? f * 1.25f : f;
	}

	/** Множитель урона заклинаний: комплект мага +15%, запись о победе над Архимагом в бестиарии +10%. */
	public static double spellBonus(PlayerEntity p) {
		double b = mageSet(p) ? 1.15 : 1.0;
		if (p instanceof ServerPlayerEntity sp) {
			int kills = Bestiary.get(sp).kills(Bestiary.ARCHMAGE);
			if (Bestiary.tier(Bestiary.ARCHMAGE, kills) > 0) {
				b *= 1.10;
			}
		}
		return b;
	}
}
