package arcane.item;

import arcane.data.Achievements;
import arcane.data.Bestiary;
import arcane.net.OpenBestiaryPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Бестиарий: ПКМ открывает список убитых мобов и наград. */
public class BestiaryItem extends Item {
	public BestiaryItem(Settings settings) {
		super(settings);
	}

	@Override
	public ActionResult use(World world, PlayerEntity user, Hand hand) {
		if (world.isClient || !(user instanceof ServerPlayerEntity p)) {
			return ActionResult.SUCCESS;
		}
		ServerPlayNetworking.send(p, new OpenBestiaryPayload(Bestiary.get(p).kills()));
		Achievements.grant(p, "bestiary_open");
		return ActionResult.SUCCESS;
	}
}
