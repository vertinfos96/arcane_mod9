package arcane.client;

import arcane.ArcaneMod;
import arcane.entity.StormLordEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;

/** Повелитель Бури: копьё, своя поза на каждую атаку. Модель человека с анимациями (без зомби-рук). */
public class StormLordRenderer extends BossBipedRenderer<StormLordEntity> {
	public StormLordRenderer(EntityRendererFactory.Context context) {
		super(context, ArcaneMod.id("textures/entity/storm_lord.png"), BossPoses.STORM_LORD);
	}
}
