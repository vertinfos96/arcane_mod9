package arcane.client;

import arcane.ArcaneMod;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.WanderingTraderEntityRenderer;
import net.minecraft.client.render.entity.feature.EyesFeatureRenderer;
import net.minecraft.client.render.entity.state.VillagerEntityRenderState;
import net.minecraft.util.Identifier;

/**
 * Хранитель: модель жителя (длинная мантия, широкополая шляпа), текстура мага
 * и светящийся слой — глаза, руны на мантии и звёзды на шляпе светятся в темноте.
 */
public class ArcaneKeeperRenderer extends WanderingTraderEntityRenderer {
	private static final Identifier TEXTURE = ArcaneMod.id("textures/entity/arcane_keeper.png");
	private static final RenderLayer GLOW = RenderLayer.getEyes(ArcaneMod.id("textures/entity/arcane_keeper_glow.png"));

	public ArcaneKeeperRenderer(EntityRendererFactory.Context context) {
		super(context);
		this.addFeature(new EyesFeatureRenderer<>(this) {
			@Override
			public RenderLayer getEyesTexture() {
				return GLOW;
			}
		});
	}

	@Override
	public Identifier getTexture(VillagerEntityRenderState state) {
		return TEXTURE;
	}
}
