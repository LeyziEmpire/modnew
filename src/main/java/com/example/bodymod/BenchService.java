package com.example.bodymod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Серверная часть меню верстака: открытие, проверки и установка/снятие имплантов. */
public final class BenchService {
	private static final Map<UUID, BlockPos> OPEN = new HashMap<>();

	private BenchService() {
	}

	public static void clear() {
		OPEN.clear();
	}

	public static void open(ServerPlayerEntity player, BlockPos pos) {
		OPEN.put(player.getUuid(), pos);
		sendState(player, true);
	}

	public static void sendState(ServerPlayerEntity player, boolean open) {
		StringBuilder sb = new StringBuilder();
		BodySlot[] slots = BodySlot.values();
		for (int i = 0; i < slots.length; i++) {
			Implant implant = BodyData.get(player, slots[i]);
			if (i > 0) {
				sb.append(',');
			}
			if (implant != null) {
				sb.append(implant.name());
			}
		}
		ServerPlayNetworking.send(player, new BodyStatePayload(open, sb.toString()));
	}

	public static void handle(ServerPlayerEntity player, int slotIndex, String implantName) {
		BlockPos bench = OPEN.get(player.getUuid());
		if (bench == null
				|| player.getWorld().getBlockState(bench).getBlock() != ModBlocks.AUGMENT_BENCH
				|| player.squaredDistanceTo(Vec3d.ofCenter(bench)) > 64) {
			return;
		}

		if (slotIndex == -1) {
			for (BodySlot slot : BodySlot.values()) {
				remove(player, slot);
			}
		} else {
			BodySlot[] slots = BodySlot.values();
			if (slotIndex < 0 || slotIndex >= slots.length) {
				return;
			}
			BodySlot slot = slots[slotIndex];
			if (implantName == null || implantName.isEmpty()) {
				remove(player, slot);
			} else {
				Implant implant = Implant.byName(implantName);
				if (implant == null || implant.kind != slot.kind) {
					return;
				}
				install(player, slot, implant);
			}
		}

		player.getWorld().playSound(null, bench, SoundEvents.BLOCK_SMITHING_TABLE_USE, SoundCategory.BLOCKS, 1.0f, 1.0f);
		BodyData.applyPassives(player);
		sendState(player, false);
	}

	private static void install(ServerPlayerEntity player, BodySlot slot, Implant implant) {
		Implant old = BodyData.get(player, slot);
		if (old == implant) {
			return;
		}
		if (!player.isCreative() && !consume(player, ModItems.get(implant))) {
			return;
		}
		if (old != null) {
			BodyData.clearPassives(player, old);
			if (!player.isCreative()) {
				player.getInventory().offerOrDrop(new ItemStack(ModItems.get(old)));
			}
		}
		BodyData.set(player, slot, implant);
	}

	private static void remove(ServerPlayerEntity player, BodySlot slot) {
		Implant old = BodyData.get(player, slot);
		if (old == null) {
			return;
		}
		BodyData.set(player, slot, null);
		BodyData.clearPassives(player, old);
		if (!player.isCreative()) {
			player.getInventory().offerOrDrop(new ItemStack(ModItems.get(old)));
		}
	}

	private static boolean consume(ServerPlayerEntity player, Item item) {
		PlayerInventory inv = player.getInventory();
		for (int i = 0; i < inv.size(); i++) {
			ItemStack stack = inv.getStack(i);
			if (stack.isOf(item)) {
				stack.decrement(1);
				return true;
			}
		}
		return false;
	}
}
