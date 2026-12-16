package com.example.bodymod;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Клиент -> сервер: игрок нажал/держит клавишу способности.
 * group: 0 = правая рука, 1 = левая рука, 2 = ноги.
 * first: true — клавишу только что нажали, false — удерживают.
 */
public record UseAbilityPayload(int group, boolean first) implements CustomPayload {
	public static final CustomPayload.Id<UseAbilityPayload> ID =
			new CustomPayload.Id<>(Identifier.of(BodyMod.MOD_ID, "use_ability"));

	public static final PacketCodec<RegistryByteBuf, UseAbilityPayload> CODEC = PacketCodec.tuple(
			PacketCodecs.INTEGER, UseAbilityPayload::group,
			PacketCodecs.BOOL, UseAbilityPayload::first,
			UseAbilityPayload::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
