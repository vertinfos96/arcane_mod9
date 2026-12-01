package arcane.entity;

/** Данные для анимаций атак на клиенте (замах и удар). Реализует ArcaneBossEntity. */
public interface BossAnimated {
	/** Текущая атака в замахе или -1. */
	int getAnimAttack();

	/** Прогресс замаха 0..1. */
	float getCastProgress(float tickDelta);

	/** Атака, удар которой проигрывается после замаха, или -1. */
	int getReleaseAttack();

	/** Прогресс удара 0..1. */
	float getReleaseProgress(float tickDelta);
}
