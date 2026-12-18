package com.example.bodymod;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Клиент -> сервер: действие в меню верстака.
 * slot: индекс BodySlot, либо -1 = снять всё.
 * implant: имя Implant для установки, пустая строка = снять имплант из слота.
 */
public record BenchActionPayload(int slot, String implant) implements CustomPayload {
	public static final CustomPayload.Id<BenchActionPayload> ID =
			new CustomPayload.Id<>(Identifier.of(BodyMod.MOD_ID, "bench_action"));

	public static final PacketCodec<RegistryByteBuf, BenchActionPayload> CODEC = PacketCodec.tuple(
			PacketCodecs.INTEGER, BenchActionPayload::slot,
			PacketCodecs.STRING, BenchActionPayload::implant,
			BenchActionPayload::new);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
