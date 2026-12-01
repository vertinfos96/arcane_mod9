package arcane.item;

import arcane.data.ArcaneData;
import arcane.data.ArcaneLogic;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.List;

/** Свиток сброса навыков: возвращает все потраченные очки (уровни и опыт остаются). */
public class ResetScrollItem extends Item {
	public ResetScrollItem(Settings settings) {
		super(settings);
	}

	@Override
	public ActionResult use(World world, PlayerEntity user, Hand hand) {
		if (world.isClient || !(user instanceof ServerPlayerEntity p)) {
			return ActionResult.SUCCESS;
		}
		ArcaneData old = ArcaneData.get(p);
		ArcaneData.set(p, new ArcaneData(old.xps(), List.of(), old.selected()));
		ArcaneLogic.sync(p);
		ItemStack stack = p.getStackInHand(hand);
		if (!p.isCreative()) {
			stack.decrement(1);
		}
		p.sendMessage(Text.translatable("message.arcane.reset_scroll"), false);
		((ServerWorld) p.getWorld()).playSound(null, p.getBlockPos(), SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE,
				SoundCategory.PLAYERS, 1.0f, 1.0f);
		return ActionResult.SUCCESS;
	}
}
