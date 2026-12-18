package com.example.bodymod;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Сервер -> клиент: какие импланты стоят сейчас.
 * data: 6 имён через запятую в порядке BodySlot.values() (пусто = ничего).
 * open: открыть меню верстака, если оно ещё не открыто.
 */
public record BodyStatePayload(boolean open, String data) implements CustomPayload {
	public static final CustomPayload.Id<BodyStatePayload> ID =
			new CustomPayload.Id<>(Identifier.of(BodyMod.MOD_ID, "body_state"));

	public static final PacketCodec<RegistryByteBuf, BodyStatePayload> CODEC = PacketCodec.tuple(
			PacketCodecs.BOOL, BodyStatePayload::open,
			PacketCodecs.STRING, BodyStatePayload::data,
			BodyStatePayload::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
