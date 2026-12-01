package arcane.client;

import net.minecraft.client.render.entity.state.BipedEntityRenderState;

/** Состояние для отрисовки человекоподобного босса: какая атака сейчас анимируется и на каком этапе. */
public class BossRenderState extends BipedEntityRenderState {
	/** Атака в замахе (-1 — нет замаха). */
	public int castAttack = -1;
	/** Прогресс замаха 0..1. */
	public float castProgress;
	/** Атака, удар которой проигрывается после замаха (-1 — нет). */
	public int releaseAttack = -1;
	/** Прогресс удара 0..1. */
	public float releaseProgress = 1.0f;
}
