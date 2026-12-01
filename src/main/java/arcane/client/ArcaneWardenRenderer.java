package arcane.client;

import arcane.ArcaneMod;
import arcane.entity.ArcaneWardenEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;

/** Арканный Страж: рыцарь с клинком, замахи мечом. Модель человека с анимациями (без зомби-рук). */
public class ArcaneWardenRenderer extends BossBipedRenderer<ArcaneWardenEntity> {
	public ArcaneWardenRenderer(EntityRendererFactory.Context context) {
		super(context, ArcaneMod.id("textures/entity/arcane_warden.png"), BossPoses.WARDEN);
	}
}
