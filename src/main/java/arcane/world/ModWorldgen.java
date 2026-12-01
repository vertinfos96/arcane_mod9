package arcane.world;

import arcane.ArcaneMod;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.PlacedFeature;

/**
 * Генерация мира: святилища с алтарями в обычном мире.
 * Частота задаётся в data/arcane/worldgen/placed_feature/altar_shrine.json (rarity_filter: 1 на N чанков).
 */
public final class ModWorldgen {
	private ModWorldgen() {
	}

	public static final Feature<DefaultFeatureConfig> ALTAR_SHRINE = Registry.register(Registries.FEATURE,
			ArcaneMod.id("altar_shrine"), new AltarShrineFeature(DefaultFeatureConfig.CODEC));

	public static final RegistryKey<PlacedFeature> ALTAR_SHRINE_PLACED =
			RegistryKey.of(RegistryKeys.PLACED_FEATURE, ArcaneMod.id("altar_shrine"));

	public static void register() {
		BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(),
				GenerationStep.Feature.SURFACE_STRUCTURES, ALTAR_SHRINE_PLACED);
	}
}
