package arcane.client;

import net.minecraft.client.render.entity.state.LivingEntityRenderState;

/** Состояние для отрисовки Ледяного Дракона. */
public class FrostDragonRenderState extends LivingEntityRenderState {
	public int castAttack = -1;
	public float castProgress;
	public int releaseAttack = -1;
	public float releaseProgress = 1.0f;
	/** Вертикальная скорость (&gt; 0 — набирает высоту). */
	public float climb;
	public boolean breathing;
	public boolean diving;
}
