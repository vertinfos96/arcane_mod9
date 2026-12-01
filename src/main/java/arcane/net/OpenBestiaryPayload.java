package arcane.net;

import arcane.ArcaneMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

import java.util.List;

/** Сервер -> клиент: открыть Бестиарий с числом убийств по записям. */
public record OpenBestiaryPayload(List<Integer> kills) implements CustomPayload {
	public static final CustomPayload.Id<OpenBestiaryPayload> ID = new CustomPayload.Id<>(ArcaneMod.id("open_bestiary"));
	public static final PacketCodec<RegistryByteBuf, OpenBestiaryPayload> CODEC = PacketCodec.tuple(
			PacketCodecs.INTEGER.collect(PacketCodecs.toList()), OpenBestiaryPayload::kills,
			OpenBestiaryPayload::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
