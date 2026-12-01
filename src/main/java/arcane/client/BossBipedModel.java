package arcane.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.util.math.MathHelper;

/**
 * Человекоподобная модель босса вместо «зомби с руками вперёд».
 * <ul>
 *     <li>Ходьба — обычные шаги и взмахи руками, оружие держится в руке.</li>
 *     <li>Покой — «дыхание», свободная рука чуть отведена.</li>
 *     <li>Замах каждой атаки — своя поза (см. {@link BossPoses}), к концу замаха руки дрожат.</li>
 *     <li>После замаха — быстрый удар и плавный возврат в покой.</li>
 * </ul>
 */
public class BossBipedModel extends BipedEntityModel<BossRenderState> {

	private static final int R_P = 0, R_Y = 1, R_R = 2, L_P = 3, L_Y = 4, L_R = 5, RL_P = 6, RL_R = 7, LL_P = 8, LL_R = 9;
	private static final int N = 10;

	private final BossPoses poses;

	public BossBipedModel(ModelPart root, BossPoses poses) {
		super(root);
		this.poses = poses;
	}

	@Override
	public void setAngles(BossRenderState state) {
		super.setAngles(state);
		float t = state.age;
		float k = poses.idle;

		// ---- Покой: дыхание и отведённая левая рука ----
		float breathe = MathHelper.sin(t * 0.09f);
		this.rightArm.pitch += breathe * 0.03f * k;
		this.rightArm.roll = 0.05f + breathe * 0.02f * k;
		this.leftArm.pitch += MathHelper.sin(t * 0.09f + 1.3f) * 0.04f * k;
		this.leftArm.roll = -0.12f * k - breathe * 0.04f * k;
		this.leftArm.yaw = 0.0f;
		this.rightLeg.roll = 0.0f;
		this.leftLeg.roll = 0.0f;

		int cast = valid(state.castAttack);
		int release = valid(state.releaseAttack);
		if (cast < 0 && release < 0) {
			return;
		}

		float[] rest = read();
		if (cast >= 0) {
			float p = smooth(state.castProgress);
			float[] pose = poses.cast[cast].clone();
			int mode = poses.mode[cast];
			if (mode == BossPoses.MODE_EVOKER) {
				float wobble = MathHelper.cos(t * 0.6662f) * 0.25f;
				pose[R_P] += wobble;
				pose[L_P] -= wobble;
			} else if (mode == BossPoses.MODE_CONJURE) {
				pose[L_P] += MathHelper.sin(t * 0.5f) * 0.08f;
				pose[L_Y] += MathHelper.cos(t * 0.4f) * 0.06f;
			}
			float[] out = lerp(p, rest, pose);
			if (state.castProgress > 0.7f) {
				float shake = MathHelper.sin(t * 2.6f) * 0.06f * (state.castProgress - 0.7f) / 0.3f;
				out[R_P] += shake;
				out[L_P] -= shake;
			}
			write(out);
		} else {
			float r = state.releaseProgress;
			float[] out = r < 0.2f
					? lerp(smooth(r / 0.2f), poses.cast[release], poses.strike[release])
					: lerp(smooth((r - 0.2f) / 0.8f), poses.strike[release], rest);
			write(out);
		}
	}

	private int valid(int id) {
		return id >= 0 && id < poses.count() ? id : -1;
	}

	private static float smooth(float x) {
		float c = MathHelper.clamp(x, 0.0f, 1.0f);
		return c * c * (3.0f - 2.0f * c);
	}

	private static float[] lerp(float delta, float[] from, float[] to) {
		float[] out = new float[N];
		for (int i = 0; i < N; i++) {
			out[i] = MathHelper.lerp(delta, from[i], to[i]);
		}
		return out;
	}

	private float[] read() {
		return new float[]{
				this.rightArm.pitch, this.rightArm.yaw, this.rightArm.roll,
				this.leftArm.pitch, this.leftArm.yaw, this.leftArm.roll,
				this.rightLeg.pitch, this.rightLeg.roll, this.leftLeg.pitch, this.leftLeg.roll};
	}

	private void write(float[] a) {
		this.rightArm.pitch = a[R_P];
		this.rightArm.yaw = a[R_Y];
		this.rightArm.roll = a[R_R];
		this.leftArm.pitch = a[L_P];
		this.leftArm.yaw = a[L_Y];
		this.leftArm.roll = a[L_R];
		this.rightLeg.pitch = a[RL_P];
		this.rightLeg.roll = a[RL_R];
		this.leftLeg.pitch = a[LL_P];
		this.leftLeg.roll = a[LL_R];
	}
}
