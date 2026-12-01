package arcane.data;

import arcane.ArcaneMod;
import arcane.item.ModItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Бестиарий: сколько кого убито и награды за пороги.
 * 0 голем, 1 скелет, 2 элитные, 3 Страж, 4 Архимаг, 5 Повелитель Бури.
 * Постоянные бонусы описаны в lang (bestiary.arcane.perk.N) и применяются в ClassAbilities / ArcaneGear.
 */
public record Bestiary(List<Integer> kills) {
	public static final int GOLEM = 0;
	public static final int SKELETON = 1;
	public static final int ELITE = 2;
	public static final int WARDEN = 3;
	public static final int ARCHMAGE = 4;
	public static final int STORM = 5;
	public static final int COUNT = 6;

	private static final int[][] TIERS = {{10, 25, 50}, {10, 25, 50}, {5, 15, 30}, {1}, {1}, {1}};

	public static final Bestiary EMPTY = new Bestiary(List.of());

	public static final Codec<Bestiary> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.listOf().optionalFieldOf("kills", List.of()).forGetter(Bestiary::kills)
	).apply(i, Bestiary::new));

	public static final AttachmentType<Bestiary> TYPE = AttachmentRegistry.create(
			ArcaneMod.id("bestiary_v1"),
			builder -> builder.initializer(() -> EMPTY).persistent(CODEC).copyOnDeath());

	public static Bestiary get(PlayerEntity player) {
		return player.getAttachedOrElse(TYPE, EMPTY);
	}

	public static void set(PlayerEntity player, Bestiary b) {
		player.setAttached(TYPE, b);
	}

	public int kills(int idx) {
		return idx >= 0 && idx < kills.size() ? kills.get(idx) : 0;
	}

	public Bestiary plus(int idx) {
		List<Integer> n = new ArrayList<>(Collections.nCopies(COUNT, 0));
		for (int i = 0; i < Math.min(kills.size(), COUNT); i++) {
			n.set(i, kills.get(i));
		}
		n.set(idx, n.get(idx) + 1);
		return new Bestiary(List.copyOf(n));
	}

	/** Сколько порогов пройдено. */
	public static int tier(int idx, int kills) {
		int t = 0;
		for (int need : TIERS[idx]) {
			if (kills >= need) {
				t++;
			}
		}
		return t;
	}

	public static int tiers(int idx) {
		return TIERS[idx].length;
	}

	/** Следующий порог или -1, если все пройдены. */
	public static int nextThreshold(int idx, int kills) {
		for (int need : TIERS[idx]) {
			if (kills < need) {
				return need;
			}
		}
		return -1;
	}

	/** Учитывает убийство и выдаёт награду при достижении нового порога. */
	public static void onKill(ServerPlayerEntity player, int idx) {
		Bestiary old = get(player);
		int before = tier(idx, old.kills(idx));
		Bestiary now = old.plus(idx);
		set(player, now);
		int after = tier(idx, now.kills(idx));
		if (after > before) {
			player.getInventory().offerOrDrop(new ItemStack(ModItems.ARCANE_CRYSTAL, 2 + after));
			player.sendMessage(Text.translatable("message.arcane.bestiary_tier",
					Text.translatable("bestiary.arcane." + idx), after), false);
			((ServerWorld) player.getWorld()).playSound(null, player.getBlockPos(),
					SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.8f, 1.4f);
		}
	}
}
