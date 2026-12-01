package arcane.client;

import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.util.math.MathHelper;

/**
 * Модель Ледяного Дракона: тело, шея из двух частей, голова с рогами и открывающейся пастью,
 * хвост из четырёх частей, четыре лапы и крылья из двух частей с перепонками.
 * <p>Анимации: взмахи крыльев с «волной» к кончикам (чаще при наборе высоты, планирование при снижении),
 * покачивание хвоста и шеи, голова следит за целью, лапы поджаты в полёте.
 * Атаки: дыхание (шея назад, затем выпад и раскрытая пасть), пике (крылья вверх, затем сложены, лапы вперёд),
 * порыв (крылья высоко, затем мощный взмах вниз), осколки и гнев бури (рёв с поднятой головой).
 * <p>Части сгенерированы скриптом вместе с текстурой (tools/dragon.py), поэтому развёртка совпадает с картинкой.
 */
public class FrostDragonModel extends EntityModel<FrostDragonRenderState> {
	private final ModelPart body;
	private final ModelPart neck1;
	private final ModelPart neck2;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart tail1;
	private final ModelPart tail2;
	private final ModelPart tail3;
	private final ModelPart tailTip;
	private final ModelPart legFr;
	private final ModelPart legFl;
	private final ModelPart legBr;
	private final ModelPart legBl;
	private final ModelPart wingR;
	private final ModelPart wingL;
	private final ModelPart wingTipR;
	private final ModelPart wingTipL;

	public FrostDragonModel(ModelPart root) {
		super(root, RenderLayer::getEntityCutout);
		this.body = root.getChild("body");
		this.neck1 = body.getChild("neck1");
		this.neck2 = neck1.getChild("neck2");
		this.head = neck2.getChild("head");
		this.jaw = head.getChild("jaw");
		this.tail1 = body.getChild("tail1");
		this.tail2 = tail1.getChild("tail2");
		this.tail3 = tail2.getChild("tail3");
		this.tailTip = tail3.getChild("tail_tip");
		this.legFr = body.getChild("leg_fr");
		this.legFl = body.getChild("leg_fl");
		this.legBr = body.getChild("leg_br");
		this.legBl = body.getChild("leg_bl");
		this.wingR = body.getChild("wing_r");
		this.wingL = body.getChild("wing_l");
		this.wingTipR = wingR.getChild("wingtip_r");
		this.wingTipL = wingL.getChild("wingtip_l");
	}

	public static TexturedModelData getTexturedModelData() {
		ModelData modelData = new ModelData();
		ModelPartData root = modelData.getRoot();
		ModelPartData bodyData = root.addChild("body", ModelPartBuilder.create().uv(0, 31).cuboid(-6.0f, -5.0f, -11.0f, 12.0f, 10.0f, 22.0f).uv(0, 63).cuboid(-5.0f, 5.0f, -9.0f, 10.0f, 2.0f, 17.0f).uv(94, 110).cuboid(-1.0f, -8.0f, -9.0f, 2.0f, 3.0f, 3.0f).uv(94, 110).cuboid(-1.0f, -8.0f, -3.0f, 2.0f, 3.0f, 3.0f).uv(94, 110).cuboid(-1.0f, -8.0f, 3.0f, 2.0f, 3.0f, 3.0f),
				ModelTransform.pivot(0.0f, 13.0f, 0.0f));
		ModelPartData neck1Data = bodyData.addChild("neck1", ModelPartBuilder.create().uv(62, 82).cuboid(-3.0f, -3.0f, -8.0f, 6.0f, 6.0f, 8.0f).uv(94, 110).cuboid(-1.0f, -6.0f, -6.0f, 2.0f, 3.0f, 3.0f),
				ModelTransform.pivot(0.0f, -2.0f, -11.0f));
		ModelPartData neck2Data = neck1Data.addChild("neck2", ModelPartBuilder.create().uv(52, 98).cuboid(-2.5f, -2.5f, -7.0f, 5.0f, 5.0f, 7.0f).uv(94, 110).cuboid(-1.0f, -5.5f, -5.0f, 2.0f, 3.0f, 3.0f),
				ModelTransform.pivot(0.0f, 0.0f, -8.0f));
		ModelPartData headData = neck2Data.addChild("head", ModelPartBuilder.create().uv(32, 82).cuboid(-4.0f, -4.0f, -7.0f, 8.0f, 7.0f, 7.0f).uv(0, 98).cuboid(-3.0f, -2.0f, -14.0f, 6.0f, 4.0f, 7.0f).uv(54, 110).cuboid(-4.5f, -5.0f, -6.0f, 2.0f, 2.0f, 5.0f).mirrored(true).uv(54, 110).cuboid(2.5f, -5.0f, -6.0f, 2.0f, 2.0f, 5.0f),
				ModelTransform.pivot(0.0f, 0.0f, -7.0f));
		ModelPartData hornrData = headData.addChild("horn_r", ModelPartBuilder.create().uv(0, 110).cuboid(-1.0f, -1.0f, 0.0f, 2.0f, 2.0f, 8.0f),
				ModelTransform.of(-3.0f, -4.0f, -2.0f, 0.75f, -0.25f, 0.0f));
		ModelPartData hornlData = headData.addChild("horn_l", ModelPartBuilder.create().mirrored(true).uv(0, 110).cuboid(-1.0f, -1.0f, 0.0f, 2.0f, 2.0f, 8.0f),
				ModelTransform.of(3.0f, -4.0f, -2.0f, 0.75f, 0.25f, 0.0f));
		ModelPartData jawData = headData.addChild("jaw", ModelPartBuilder.create().uv(26, 98).cuboid(-2.5f, 0.0f, -8.0f, 5.0f, 2.0f, 8.0f),
				ModelTransform.pivot(0.0f, 2.0f, -6.0f));
		ModelPartData tail1Data = bodyData.addChild("tail1", ModelPartBuilder.create().uv(0, 82).cuboid(-3.0f, -3.0f, 0.0f, 6.0f, 6.0f, 10.0f).uv(94, 110).cuboid(-1.0f, -6.0f, 3.0f, 2.0f, 3.0f, 3.0f),
				ModelTransform.pivot(0.0f, -1.0f, 11.0f));
		ModelPartData tail2Data = tail1Data.addChild("tail2", ModelPartBuilder.create().uv(90, 82).cuboid(-2.0f, -2.0f, 0.0f, 4.0f, 4.0f, 10.0f).uv(94, 110).cuboid(-1.0f, -5.0f, 4.0f, 2.0f, 3.0f, 3.0f),
				ModelTransform.pivot(0.0f, 0.0f, 10.0f));
		ModelPartData tail3Data = tail2Data.addChild("tail3", ModelPartBuilder.create().uv(76, 98).cuboid(-1.5f, -1.5f, 0.0f, 3.0f, 3.0f, 9.0f),
				ModelTransform.pivot(0.0f, 0.0f, 10.0f));
		ModelPartData tailtipData = tail3Data.addChild("tail_tip", ModelPartBuilder.create().uv(100, 98).cuboid(-3.0f, -0.5f, 0.0f, 6.0f, 1.0f, 6.0f),
				ModelTransform.pivot(0.0f, 0.0f, 9.0f));
		ModelPartData legfrData = bodyData.addChild("leg_fr", ModelPartBuilder.create().uv(82, 110).cuboid(-1.5f, 0.0f, -1.5f, 3.0f, 7.0f, 3.0f).uv(68, 110).cuboid(-1.5f, 7.0f, -3.5f, 3.0f, 1.0f, 4.0f),
				ModelTransform.pivot(-5.0f, 3.0f, -7.0f));
		ModelPartData legflData = bodyData.addChild("leg_fl", ModelPartBuilder.create().mirrored(true).uv(82, 110).cuboid(-1.5f, 0.0f, -1.5f, 3.0f, 7.0f, 3.0f).uv(68, 110).cuboid(-1.5f, 7.0f, -3.5f, 3.0f, 1.0f, 4.0f),
				ModelTransform.pivot(5.0f, 3.0f, -7.0f));
		ModelPartData legbrData = bodyData.addChild("leg_br", ModelPartBuilder.create().uv(38, 110).cuboid(-2.0f, 0.0f, -2.0f, 4.0f, 8.0f, 4.0f).uv(20, 110).cuboid(-2.0f, 8.0f, -4.0f, 4.0f, 1.0f, 5.0f),
				ModelTransform.pivot(-5.0f, 2.0f, 7.0f));
		ModelPartData legblData = bodyData.addChild("leg_bl", ModelPartBuilder.create().mirrored(true).uv(38, 110).cuboid(-2.0f, 0.0f, -2.0f, 4.0f, 8.0f, 4.0f).uv(20, 110).cuboid(-2.0f, 8.0f, -4.0f, 4.0f, 1.0f, 5.0f),
				ModelTransform.pivot(5.0f, 2.0f, 7.0f));
		ModelPartData wingrData = bodyData.addChild("wing_r", ModelPartBuilder.create().uv(68, 31).cuboid(-26.0f, -1.0f, -1.0f, 26.0f, 2.0f, 2.0f).uv(0, 0).cuboid(-26.0f, 0.0f, 1.0f, 26.0f, 0.0f, 16.0f),
				ModelTransform.of(-6.0f, -4.0f, -6.0f, 0.0f, -0.12f, 0.0f));
		ModelPartData wingtiprData = wingrData.addChild("wingtip_r", ModelPartBuilder.create().uv(54, 63).cuboid(-22.0f, -0.5f, -0.5f, 22.0f, 1.0f, 1.0f).uv(0, 16).cuboid(-22.0f, 0.0f, 0.5f, 22.0f, 0.0f, 15.0f),
				ModelTransform.of(-26.0f, 0.0f, 0.0f, 0.0f, 0.4f, 0.0f));
		ModelPartData winglData = bodyData.addChild("wing_l", ModelPartBuilder.create().mirrored(true).uv(68, 31).cuboid(0.0f, -1.0f, -1.0f, 26.0f, 2.0f, 2.0f).uv(0, 0).cuboid(0.0f, 0.0f, 1.0f, 26.0f, 0.0f, 16.0f),
				ModelTransform.of(6.0f, -4.0f, -6.0f, 0.0f, 0.12f, 0.0f));
		ModelPartData wingtiplData = winglData.addChild("wingtip_l", ModelPartBuilder.create().mirrored(true).uv(54, 63).cuboid(0.0f, -0.5f, -0.5f, 22.0f, 1.0f, 1.0f).uv(0, 16).cuboid(0.0f, 0.0f, 0.5f, 22.0f, 0.0f, 15.0f),
				ModelTransform.of(26.0f, 0.0f, 0.0f, 0.0f, -0.4f, 0.0f));
		return TexturedModelData.of(modelData, 128, 128);
	}

	@Override
	public void setAngles(FrostDragonRenderState s) {
		super.setAngles(s);
		float t = s.age;
		float climb = MathHelper.clamp(s.climb, -1.0f, 1.0f);
		float up = Math.max(0.0f, climb);
		float down = Math.max(0.0f, -climb);

		// ---- Полёт: крылья ----
		float speed = 0.30f + up * 0.20f;
		float amp = MathHelper.clamp(0.55f + up * 0.35f - down * 0.40f, 0.12f, 0.95f);
		float phase = t * speed;
		float flap = MathHelper.sin(phase) * amp;
		float tipFlap = MathHelper.sin(phase - 0.9f) * amp * 0.8f;
		float wingRoll = 0.10f + flap;
		float tipRoll = -0.05f + tipFlap;
		float wingYaw = 0.12f;
		float tipYaw = 0.40f;

		// ---- Тело, шея, голова, хвост, лапы ----
		float bodyPitch = -climb * 0.22f + MathHelper.sin(phase + 1.6f) * 0.035f;
		float headYaw = MathHelper.clamp(s.yawDegrees, -70.0f, 70.0f) * ((float) Math.PI / 180.0f);
		float headPitch = MathHelper.clamp(s.pitch, -40.0f, 40.0f) * ((float) Math.PI / 180.0f);
		float n1Pitch = -0.30f + MathHelper.sin(t * 0.08f) * 0.05f;
		float n2Pitch = 0.10f + MathHelper.sin(t * 0.08f - 0.6f) * 0.04f;
		float hPitch = 0.25f + headPitch * 0.5f;
		float jawPitch = 0.05f + Math.max(0.0f, MathHelper.sin(t * 0.05f)) * 0.08f;
		float legFront = 0.80f + MathHelper.sin(phase) * 0.06f;
		float legBack = 0.95f + MathHelper.sin(phase + 0.5f) * 0.05f;

		// ---- Атаки ----
		int cast = s.castAttack;
		float p = smooth(s.castProgress);
		float r = s.releaseProgress;
		int rel = s.releaseAttack;
		// Сила «удара» после замаха: быстро до 1, затем плавно к 0.
		float hitW = rel < 0 ? 0.0f : (r < 0.2f ? smooth(r / 0.2f) : 1.0f - smooth((r - 0.2f) / 0.8f));

		if (cast == 0) { // дыхание: шея отводится назад, пасть приоткрывается, крылья замирают раскрытыми
			n1Pitch = MathHelper.lerp(p, n1Pitch, -0.80f);
			n2Pitch = MathHelper.lerp(p, n2Pitch, 0.05f);
			hPitch = MathHelper.lerp(p, hPitch, 0.55f);
			jawPitch = MathHelper.lerp(p, jawPitch, 0.30f);
			wingRoll = MathHelper.lerp(p, wingRoll, 0.30f + MathHelper.sin(phase) * 0.08f);
			tipRoll = MathHelper.lerp(p, tipRoll, 0.05f);
		} else if (cast == 1) { // пике: крылья высоко, нос вверх
			wingRoll = MathHelper.lerp(p, wingRoll, 1.10f);
			tipRoll = MathHelper.lerp(p, tipRoll, 0.30f);
			bodyPitch = MathHelper.lerp(p, bodyPitch, -0.35f);
			n1Pitch = MathHelper.lerp(p, n1Pitch, -0.60f);
		} else if (cast == 2) { // порыв: крылья вверх и назад
			wingRoll = MathHelper.lerp(p, wingRoll, 1.35f);
			tipRoll = MathHelper.lerp(p, tipRoll, 0.50f);
			wingYaw = MathHelper.lerp(p, wingYaw, -0.30f);
			bodyPitch = MathHelper.lerp(p, bodyPitch, -0.20f);
		} else if (cast == 3 || cast == 4) { // осколки / гнев бури: рёв с поднятой головой
			n1Pitch = MathHelper.lerp(p, n1Pitch, -0.90f);
			hPitch = MathHelper.lerp(p, hPitch, -0.35f);
			jawPitch = MathHelper.lerp(p, jawPitch, 0.65f);
			wingRoll = MathHelper.lerp(p, wingRoll, 0.55f + MathHelper.sin(phase * 2.0f) * 0.10f);
		}

		if (cast < 0 && rel >= 0) {
			if (rel == 2) { // мощный взмах вниз
				wingRoll = MathHelper.lerp(hitW, wingRoll, -0.85f);
				tipRoll = MathHelper.lerp(hitW, tipRoll, -0.40f);
			} else if (rel == 3 || rel == 4) { // кивок головой
				n1Pitch = MathHelper.lerp(hitW, n1Pitch, 0.10f);
				hPitch = MathHelper.lerp(hitW, hPitch, 0.60f);
				jawPitch = MathHelper.lerp(hitW, jawPitch, 0.40f);
			}
		}
		if (s.breathing) { // выдыхает лёд: шея вперёд, пасть раскрыта, голова дрожит
			n1Pitch = 0.25f;
			n2Pitch = 0.15f;
			hPitch = 0.45f + MathHelper.sin(t * 1.7f) * 0.05f;
			jawPitch = 0.80f;
			wingRoll = 0.25f + MathHelper.sin(phase) * 0.10f;
			tipRoll = 0.0f;
		}
		if (s.diving) { // пике: крылья сложены назад, нос вниз, лапы с когтями вперёд
			wingRoll = 0.30f;
			wingYaw = -0.95f;
			tipRoll = -0.20f;
			tipYaw = 0.90f;
			bodyPitch = 0.70f;
			n1Pitch = 0.10f;
			hPitch = -0.10f;
			jawPitch = 0.50f;
			legFront = -0.70f;
			legBack = -0.40f;
		}

		this.body.pitch = bodyPitch;
		this.wingR.roll = wingRoll;
		this.wingL.roll = -wingRoll;
		this.wingR.yaw = -wingYaw;
		this.wingL.yaw = wingYaw;
		this.wingTipR.roll = tipRoll;
		this.wingTipL.roll = -tipRoll;
		this.wingTipR.yaw = tipYaw;
		this.wingTipL.yaw = -tipYaw;

		this.neck1.pitch = n1Pitch;
		this.neck2.pitch = n2Pitch;
		this.head.pitch = hPitch;
		this.neck1.yaw = headYaw * 0.35f;
		this.neck2.yaw = headYaw * 0.35f;
		this.head.yaw = headYaw * 0.30f;
		this.jaw.pitch = jawPitch;

		float sway = t * 0.12f;
		this.tail1.yaw = MathHelper.sin(sway) * 0.16f;
		this.tail2.yaw = MathHelper.sin(sway - 0.7f) * 0.22f;
		this.tail3.yaw = MathHelper.sin(sway - 1.4f) * 0.28f;
		this.tailTip.yaw = MathHelper.sin(sway - 2.1f) * 0.30f;
		this.tail1.pitch = 0.06f + climb * 0.15f + MathHelper.sin(phase) * 0.04f;
		this.tail2.pitch = 0.05f + MathHelper.sin(phase - 0.6f) * 0.04f;
		this.tail3.pitch = 0.05f;

		this.legFr.pitch = legFront;
		this.legFl.pitch = legFront;
		this.legBr.pitch = legBack;
		this.legBl.pitch = legBack;
	}

	private static float smooth(float x) {
		float c = MathHelper.clamp(x, 0.0f, 1.0f);
		return c * c * (3.0f - 2.0f * c);
	}
}
