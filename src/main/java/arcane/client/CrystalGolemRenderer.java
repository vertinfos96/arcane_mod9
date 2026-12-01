package arcane.client;

import arcane.ArcaneMod;
import arcane.entity.CrystalGolemEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;

/** Кристальный голем: обычная ходьба и удар булавой. Модель человека с анимациями (без зомби-рук). */
public class CrystalGolemRenderer extends BossBipedRenderer<CrystalGolemEntity> {
	public CrystalGolemRenderer(EntityRendererFactory.Context context) {
		super(context, ArcaneMod.id("textures/entity/crystal_golem.png"), BossPoses.NONE);
	}
}
