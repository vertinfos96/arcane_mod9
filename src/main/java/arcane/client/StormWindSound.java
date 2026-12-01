package arcane.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

/** Непрерывный вой ветра во время бури: громкость и высота следуют за порывами. */
public class StormWindSound extends MovingSoundInstance {
	private final MinecraftClient client;

	public StormWindSound(MinecraftClient client) {
		super(SoundEvents.ITEM_ELYTRA_FLYING, SoundCategory.WEATHER, SoundInstance.createRandom());
		this.client = client;
		this.repeat = true;
		this.repeatDelay = 0;
		this.volume = 0.01f;
		this.pitch = 0.5f;
	}

	@Override
	public boolean shouldAlwaysPlay() {
		return true;
	}

	@Override
	public void tick() {
		ClientPlayerEntity player = client.player;
		if (player == null || player.isRemoved() || StormFx.strength() < 0.02f) {
			this.setDone();
			return;
		}
		this.x = player.getX();
		this.y = player.getY();
		this.z = player.getZ();
		float target = StormFx.windVolume();
		this.volume += (target - this.volume) * 0.08f;
		this.pitch = 0.45f + StormFx.gust() * 0.18f;
	}
}
