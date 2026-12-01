package arcane.client;

/**
 * Позы атак для человекоподобных боссов. Для каждой атаки — поза к концу замаха (cast) и поза удара (strike).
 * Углы в радианах: правая рука (P,Y,R), левая рука (P,Y,R), правая нога (P,R), левая нога (P,R).
 * Подсказка по знакам: pitch &lt; 0 — рука вперёд/вверх; roll &gt; 0 у правой руки (и &lt; 0 у левой) — рука в сторону/вверх.
 */
public final class BossPoses {
	/** Без особых движений. */
	public static final int MODE_NONE = 0;
	/** Руки к небу покачиваются, как у заклинателя. */
	public static final int MODE_EVOKER = 1;
	/** Левая рука «колдует» (подрагивает). */
	public static final int MODE_CONJURE = 2;

	final float[][] cast;
	final float[][] strike;
	final int[] mode;
	/** Насколько сильно «дышит» в покое и отводит свободную руку (у мага больше). */
	final float idle;

	private BossPoses(float idle, float[][] cast, float[][] strike, int[] mode) {
		this.idle = idle;
		this.cast = cast;
		this.strike = strike;
		this.mode = mode;
	}

	int count() {
		return cast.length;
	}

	private static float[] p(float... a) {
		return a;
	}

	//                rP     rY     rR     lP     lY     lR    rlP    rlR    llP    llR

	/** Повелитель Бури: 0 цепь молний, 1 метеоры, 2 круг, 3 рывок, 4 сферы. */
	public static final BossPoses STORM_LORD = new BossPoses(1.0f,
			new float[][]{
					p(-2.95f, 0.0f, 0.15f, -1.45f, 0.25f, 0.0f, -0.15f, 0.0f, 0.20f, 0.0f),
					p(-0.30f, 0.0f, 2.50f, -0.30f, 0.0f, -2.50f, 0.0f, 0.10f, 0.0f, -0.10f),
					p(-2.80f, 0.0f, -0.25f, -2.80f, 0.0f, 0.25f, -0.10f, 0.05f, 0.10f, -0.05f),
					p(0.70f, 0.0f, 0.20f, -1.50f, 0.30f, 0.0f, 0.35f, 0.0f, -0.35f, 0.0f),
					p(-1.10f, 0.0f, 0.35f, -1.35f, 0.15f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f)},
			new float[][]{
					p(-1.20f, 0.0f, 0.10f, -0.60f, 0.0f, -0.30f, -0.30f, 0.0f, 0.30f, 0.0f),
					p(-1.70f, 0.0f, 0.30f, -1.70f, 0.0f, -0.30f, -0.20f, 0.0f, 0.20f, 0.0f),
					p(-0.50f, 0.0f, -0.20f, -0.50f, 0.0f, 0.20f, -0.45f, 0.25f, 0.45f, -0.25f),
					p(-1.65f, -0.20f, 0.0f, 0.40f, 0.0f, -0.20f, 0.50f, 0.0f, -0.50f, 0.0f),
					p(-0.90f, 0.0f, 0.30f, -1.75f, 0.0f, 0.0f, -0.10f, 0.0f, 0.10f, 0.0f)},
			new int[]{MODE_NONE, MODE_EVOKER, MODE_NONE, MODE_NONE, MODE_CONJURE});

	/** Арканный Страж (рыцарь с клинком): 0 круг, 1 рывок, 2 веер, 3 комбо, 4 прыжок. */
	public static final BossPoses WARDEN = new BossPoses(0.6f,
			new float[][]{
					p(-2.80f, 0.0f, -0.30f, -2.80f, 0.0f, 0.30f, -0.15f, 0.10f, 0.15f, -0.10f),
					p(0.60f, 0.20f, 0.35f, -1.25f, -0.20f, 0.0f, 0.40f, 0.0f, -0.40f, 0.0f),
					p(-1.20f, 0.95f, 0.0f, -0.30f, 0.0f, -0.45f, -0.20f, 0.0f, 0.20f, 0.0f),
					p(-2.20f, 0.50f, 0.10f, -0.80f, 0.0f, -0.30f, -0.25f, 0.0f, 0.25f, 0.0f),
					p(0.85f, 0.0f, 0.35f, 0.85f, 0.0f, -0.35f, -0.55f, 0.15f, -0.55f, -0.15f)},
			new float[][]{
					p(-0.40f, 0.0f, -0.25f, -0.40f, 0.0f, 0.25f, -0.50f, 0.25f, 0.50f, -0.25f),
					p(-1.55f, -0.10f, 0.0f, 0.50f, 0.0f, -0.20f, 0.55f, 0.0f, -0.55f, 0.0f),
					p(-1.30f, -1.05f, 0.0f, -0.40f, 0.0f, -0.70f, 0.20f, 0.0f, -0.20f, 0.0f),
					p(-0.60f, -0.60f, 0.10f, -0.50f, 0.0f, -0.40f, 0.30f, 0.0f, -0.30f, 0.0f),
					p(-0.30f, 0.0f, -0.30f, -0.30f, 0.0f, 0.30f, -0.45f, 0.30f, 0.45f, -0.30f)},
			new int[]{MODE_NONE, MODE_NONE, MODE_NONE, MODE_NONE, MODE_NONE});

	/** Архимаг (посох): 0 метеоры, 1 сферы, 2 звездопад, 3 взрыв, 4 телепорт. */
	public static final BossPoses ARCHMAGE = new BossPoses(1.4f,
			new float[][]{
					p(-0.30f, 0.0f, 2.50f, -0.30f, 0.0f, -2.50f, 0.0f, 0.10f, 0.0f, -0.10f),
					p(-1.10f, 0.0f, 0.35f, -1.35f, 0.15f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f),
					p(-3.00f, 0.0f, 0.10f, -2.60f, 0.0f, -0.40f, -0.10f, 0.0f, 0.10f, 0.0f),
					p(-1.20f, 0.60f, 0.0f, -1.20f, -0.60f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f),
					p(-0.60f, 0.80f, 0.0f, -0.60f, -0.80f, 0.0f, 0.0f, 0.05f, 0.0f, -0.05f)},
			new float[][]{
					p(-1.70f, 0.0f, 0.30f, -1.70f, 0.0f, -0.30f, -0.20f, 0.0f, 0.20f, 0.0f),
					p(-0.90f, 0.0f, 0.30f, -1.75f, 0.0f, 0.0f, -0.10f, 0.0f, 0.10f, 0.0f),
					p(-1.40f, 0.0f, 0.20f, -0.40f, 0.0f, -1.20f, -0.20f, 0.0f, 0.20f, 0.0f),
					p(-0.40f, 0.0f, 1.60f, -0.40f, 0.0f, -1.60f, 0.0f, 0.20f, 0.0f, -0.20f),
					p(-0.30f, 0.0f, 0.80f, -0.30f, 0.0f, -0.80f, 0.0f, 0.0f, 0.0f, 0.0f)},
			new int[]{MODE_EVOKER, MODE_CONJURE, MODE_NONE, MODE_NONE, MODE_NONE});

	/** Без атак-поз (обычный моб): только ходьба, дыхание и взмах при ударе. */
	public static final BossPoses NONE = new BossPoses(0.5f, new float[0][], new float[0][], new int[0]);
}
