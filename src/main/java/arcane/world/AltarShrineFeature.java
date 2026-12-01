package arcane.world;

import arcane.block.ModBlocks;
import com.mojang.serialization.Codec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * Святилище с алтарём, которое генерируется в обычном мире: площадка 7×7, четыре колонны и алтарь в центре.
 * Вид алтаря случайный: Арканный (50%), Архимага (30%), Бури (20%) — у каждого своя отделка.
 * Ставится только на сухой и почти ровной земле.
 */
public class AltarShrineFeature extends Feature<DefaultFeatureConfig> {

	private static final int R = 3;

	public AltarShrineFeature(Codec<DefaultFeatureConfig> codec) {
		super(codec);
	}

	private record Palette(Block altar, Block[] floor, Block inner, Block pillar, Block cap, BlockState top,
						   BlockState candle, Block foundation) {
	}

	private static Palette palette(int kind) {
		return switch (kind) {
			case 1 -> new Palette(ModBlocks.ARCHMAGE_ALTAR,
					new Block[]{Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.DEEPSLATE_BRICKS},
					Blocks.CHISELED_DEEPSLATE, Blocks.QUARTZ_PILLAR, Blocks.CHISELED_QUARTZ_BLOCK,
					Blocks.SOUL_LANTERN.getDefaultState(), candle(Blocks.LIGHT_BLUE_CANDLE), Blocks.COBBLED_DEEPSLATE);
			case 2 -> new Palette(ModBlocks.STORM_ALTAR,
					new Block[]{Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS,
							Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE},
					Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.POLISHED_BASALT, Blocks.WAXED_OXIDIZED_CUT_COPPER,
					Blocks.LIGHTNING_ROD.getDefaultState(), candle(Blocks.YELLOW_CANDLE), Blocks.BLACKSTONE);
			default -> new Palette(ModBlocks.ARCANE_ALTAR,
					new Block[]{Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS},
					Blocks.CHISELED_STONE_BRICKS, Blocks.OBSIDIAN, Blocks.AMETHYST_BLOCK,
					Blocks.AMETHYST_CLUSTER.getDefaultState(), candle(Blocks.PURPLE_CANDLE), Blocks.COBBLESTONE);
		};
	}

	private static BlockState candle(Block block) {
		return block.getDefaultState().with(Properties.CANDLES, 3).with(Properties.LIT, true);
	}

	/** Высота поверхности (первый свободный блок над землёй) или Integer.MIN_VALUE, если там вода/лава. */
	private static int surface(StructureWorldAccess world, int x, int z) {
		int y = world.getTopY(Heightmap.Type.WORLD_SURFACE_WG, x, z);
		BlockPos.Mutable p = new BlockPos.Mutable(x, y - 1, z);
		for (int i = 0; i < 6; i++) {
			BlockState s = world.getBlockState(p);
			if (!s.getFluidState().isEmpty()) {
				return Integer.MIN_VALUE;
			}
			if (!s.isReplaceable() && s.isSolidBlock(world, p)) {
				return p.getY() + 1;
			}
			p.move(0, -1, 0);
		}
		return Integer.MIN_VALUE;
	}

	@Override
	public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
		StructureWorldAccess world = context.getWorld();
		Random random = context.getRandom();
		BlockPos origin = context.getOrigin();

		// Проверяем, что место сухое и почти ровное.
		int min = Integer.MAX_VALUE;
		int max = Integer.MIN_VALUE;
		for (int dx = -R; dx <= R; dx += R) {
			for (int dz = -R; dz <= R; dz += R) {
				int h = surface(world, origin.getX() + dx, origin.getZ() + dz);
				if (h == Integer.MIN_VALUE) {
					return false;
				}
				min = Math.min(min, h);
				max = Math.max(max, h);
			}
		}
		if (max - min > 2) {
			return false;
		}
		int baseY = surface(world, origin.getX(), origin.getZ());
		if (baseY == Integer.MIN_VALUE) {
			return false;
		}

		int roll = random.nextInt(100);
		int kind = roll < 50 ? 0 : roll < 80 ? 1 : 2;
		Palette pal = palette(kind);

		for (int dx = -R; dx <= R; dx++) {
			for (int dz = -R; dz <= R; dz++) {
				int dist = Math.max(Math.abs(dx), Math.abs(dz));
				int x = origin.getX() + dx;
				int z = origin.getZ() + dz;
				// Пол и фундамент до земли.
				for (int y = baseY - 1; y >= baseY - 6; y--) {
					BlockPos p = new BlockPos(x, y, z);
					BlockState s = world.getBlockState(p);
					if (y == baseY - 1) {
						Block floor = dist <= 1 ? pal.inner() : pal.floor()[random.nextInt(pal.floor().length)];
						set(world, p, floor.getDefaultState());
					} else if (s.isReplaceable() || !s.getFluidState().isEmpty() || !s.isSolidBlock(world, p)) {
						set(world, p, pal.foundation().getDefaultState());
					} else {
						break;
					}
				}
				// Расчищаем место над площадкой.
				for (int y = baseY; y <= baseY + 5; y++) {
					BlockPos p = new BlockPos(x, y, z);
					if (!world.getBlockState(p).isAir()) {
						set(world, p, Blocks.AIR.getDefaultState());
					}
				}
			}
		}

		// Колонны по углам.
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				int x = origin.getX() + sx * 2;
				int z = origin.getZ() + sz * 2;
				int height = 2 + random.nextInt(2);
				for (int y = 0; y < height; y++) {
					set(world, new BlockPos(x, baseY + y, z), pal.pillar().getDefaultState());
				}
				set(world, new BlockPos(x, baseY + height, z), pal.cap().getDefaultState());
				set(world, new BlockPos(x, baseY + height + 1, z), pal.top());
			}
		}
		// Свечи по сторонам.
		int[][] sides = {{0, 3}, {0, -3}, {3, 0}, {-3, 0}};
		for (int[] s : sides) {
			if (random.nextInt(4) != 0) {
				set(world, new BlockPos(origin.getX() + s[0], baseY, origin.getZ() + s[1]), pal.candle());
			}
		}
		// Алтарь в центре.
		set(world, new BlockPos(origin.getX(), baseY, origin.getZ()), pal.altar().getDefaultState());
		return true;
	}

	private static void set(StructureWorldAccess world, BlockPos pos, BlockState state) {
		world.setBlockState(pos, state, Block.NOTIFY_LISTENERS);
	}
}
