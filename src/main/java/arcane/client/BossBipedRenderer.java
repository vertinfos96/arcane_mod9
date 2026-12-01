package arcane.client;

import arcane.entity.BossAnimated;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;

/**
 * Общий рендерер человекоподобных боссов и мобов: обычная модель человека (руки не торчат вперёд, как у зомби),
 * своя текстура и анимации атак. Размер задаётся атрибутом SCALE у сущности.
 */
public class BossBipedRenderer<T extends MobEntity> extends BipedEntityRenderer<T, BossRenderState, BossBipedModel> {
	private final Identifier texture;

	public BossBipedRenderer(EntityRendererFactory.Context context, Identifier texture, BossPoses poses) {
		super(context, new BossBipedModel(context.getPart(EntityModelLayers.ZOMBIE), poses), 0.5f);
		this.texture = texture;
	}

	@Override
	public BossRenderState createRenderState() {
		return new BossRenderState();
	}

	@Override
	public void updateRenderState(T entity, BossRenderState state, float tickDelta) {
		super.updateRenderState(entity, state, tickDelta);
		if (entity instanceof BossAnimated anim) {
			state.castAttack = anim.getAnimAttack();
			state.castProgress = anim.getCastProgress(tickDelta);
			state.releaseAttack = anim.getReleaseAttack();
			state.releaseProgress = anim.getReleaseProgress(tickDelta);
		} else {
			state.castAttack = -1;
			state.releaseAttack = -1;
		}
	}

	@Override
	public Identifier getTexture(BossRenderState state) {
		return texture;
	}
}
