package arcane.mixin;

import arcane.data.ArcaneWeather;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Во время бури клиент рисует метель вместо дождя в любом биоме. */
@Mixin(Biome.class)
public abstract class BiomeMixin {

	@Inject(method = "getPrecipitation", at = @At("HEAD"), cancellable = true)
	private void arcane$blizzardPrecipitation(CallbackInfoReturnable<Biome.Precipitation> cir) {
		if (ArcaneWeather.forceSnow()) {
			cir.setReturnValue(Biome.Precipitation.SNOW);
		}
	}

	@Inject(method = "hasPrecipitation", at = @At("HEAD"), cancellable = true)
	private void arcane$blizzardHasPrecipitation(CallbackInfoReturnable<Boolean> cir) {
		if (ArcaneWeather.forceSnow()) {
			cir.setReturnValue(true);
		}
	}
}
