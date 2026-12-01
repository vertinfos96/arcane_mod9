package arcane.client;

import arcane.ArcaneMod;
import arcane.entity.ArchmageEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;

/** Архимаг: посох, позы заклинаний. Модель человека с анимациями (без зомби-рук). */
public class ArchmageRenderer extends BossBipedRenderer<ArchmageEntity> {
	public ArchmageRenderer(EntityRendererFactory.Context context) {
		super(context, ArcaneMod.id("textures/entity/archmage.png"), BossPoses.ARCHMAGE);
	}
}
