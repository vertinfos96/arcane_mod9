package arcane.mixin;

import arcane.data.ArcaneWeather;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Fog;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Метель: туман сгущается (видно ~30 блоков) и становится бело-серым. Только на клиенте. */
@Mixin(BackgroundRenderer.class)
public abstract class FogMixin {

	@Inject(method = "applyFog", at = @At("RETURN"), cancellable = true, require = 0)
	private static void arcane$blizzardFog(CallbackInfoReturnable<Fog> cir) {
		float k = ArcaneWeather.fogStrength;
		Fog fog = cir.getReturnValue();
		if (k <= 0.01f || fog == null) {
			return;
		}
		float end = MathHelper.lerp(k, fog.end(), Math.min(fog.end(), 30.0f));
		float start = MathHelper.lerp(k, fog.start(), Math.min(fog.start(), end * 0.05f));
		float c = 0.7f * k;
		cir.setReturnValue(new Fog(start, end, fog.shape(),
				MathHelper.lerp(c, fog.red(), 0.70f),
				MathHelper.lerp(c, fog.green(), 0.75f),
				MathHelper.lerp(c, fog.blue(), 0.82f),
				fog.alpha()));
	}
}
