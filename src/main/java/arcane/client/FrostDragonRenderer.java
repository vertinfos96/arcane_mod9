package arcane.client;

import arcane.ArcaneMod;
import arcane.entity.FrostDragonEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.EyesFeatureRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;

/** Ледяной Дракон: своя модель, текстура и светящийся слой (глаза, шипы, жилки на крыльях). */
public class FrostDragonRenderer extends MobEntityRenderer<FrostDragonEntity, FrostDragonRenderState, FrostDragonModel> {
	public static final EntityModelLayer LAYER = new EntityModelLayer(ArcaneMod.id("frost_dragon"), "main");
	private static final Identifier TEXTURE = ArcaneMod.id("textures/entity/frost_dragon.png");
	private static final RenderLayer GLOW = RenderLayer.getEyes(ArcaneMod.id("textures/entity/frost_dragon_glow.png"));

	public FrostDragonRenderer(EntityRendererFactory.Context context) {
		super(context, new FrostDragonModel(context.getPart(LAYER)), 1.6f);
		this.addFeature(new EyesFeatureRenderer<>(this) {
			@Override
			public RenderLayer getEyesTexture() {
				return GLOW;
			}
		});
	}

	@Override
	public FrostDragonRenderState createRenderState() {
		return new FrostDragonRenderState();
	}

	@Override
	public void updateRenderState(FrostDragonEntity entity, FrostDragonRenderState state, float tickDelta) {
		super.updateRenderState(entity, state, tickDelta);
		state.castAttack = entity.getAnimAttack();
		state.castProgress = entity.getCastProgress(tickDelta);
		state.releaseAttack = entity.getReleaseAttack();
		state.releaseProgress = entity.getReleaseProgress(tickDelta);
		state.climb = entity.getClimb(tickDelta);
		state.breathing = entity.isBreathing();
		state.diving = entity.isDiving();
	}

	@Override
	public Identifier getTexture(FrostDragonRenderState state) {
		return TEXTURE;
	}
}
