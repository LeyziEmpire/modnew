package com.example.bodymod;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Верстак аугментаций.
 *  - ПКМ имплантом в основной руке: правая рука/нога (голова и торс — без разницы).
 *  - ПКМ имплантом во второй руке: левая рука/нога.
 *  - ПКМ пустой рукой: показать установленные импланты.
 *  - Shift + ПКМ пустой рукой: снять все импланты (вернутся в инвентарь).
 */
public class AugmentBenchBlock extends Block {
	public AugmentBenchBlock(Settings settings) {
		super(settings);
	}

	@Override
	protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
			PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (stack.getItem() instanceof ImplantItem item) {
			if (!world.isClient && player instanceof ServerPlayerEntity sp) {
				install(sp, world, pos, stack, item.getImplant(), hand);
			}
			return ItemActionResult.SUCCESS;
		}
		return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	@Override
	protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
		// Если имплант лежит во второй руке — даём обработать вторую руку.
		if (player.getOffHandStack().getItem() instanceof ImplantItem) {
			return ActionResult.PASS;
		}
		if (world.isClient) {
			return ActionResult.SUCCESS;
		}
		if (player instanceof ServerPlayerEntity sp) {
			if (sp.isSneaking()) {
				removeAll(sp, world, pos);
			} else {
				showStatus(sp);
			}
		}
		return ActionResult.SUCCESS;
	}

	private static BodySlot pickSlot(Implant implant, Hand hand) {
		boolean right = hand == Hand.MAIN_HAND;
		return switch (implant.kind) {
			case HEAD -> BodySlot.HEAD;
			case TORSO -> BodySlot.TORSO;
			case ARM -> right ? BodySlot.RIGHT_ARM : BodySlot.LEFT_ARM;
			case LEG -> right ? BodySlot.RIGHT_LEG : BodySlot.LEFT_LEG;
		};
	}

	private static void install(ServerPlayerEntity player, World world, BlockPos pos, ItemStack stack,
			Implant implant, Hand hand) {
		BodySlot slot = pickSlot(implant, hand);
		Implant old = BodyData.get(player, slot);

		if (old != null) {
			BodyData.clearPassives(player, old);
			player.getInventory().offerOrDrop(new ItemStack(ModItems.get(old)));
		}
		BodyData.set(player, slot, implant);
		if (!player.isCreative()) {
			stack.decrement(1);
		}
		BodyData.applyPassives(player);

		world.playSound(null, pos, SoundEvents.BLOCK_SMITHING_TABLE_USE, SoundCategory.BLOCKS, 1.0f, 0.8f);
		player.sendMessage(Text.translatable("bodymod.installed", implant.displayName(), slot.displayName()), true);
	}

	private static void removeAll(ServerPlayerEntity player, World world, BlockPos pos) {
		boolean any = false;
		for (BodySlot slot : BodySlot.values()) {
			Implant implant = BodyData.get(player, slot);
			if (implant == null) {
				continue;
			}
			any = true;
			BodyData.set(player, slot, null);
			BodyData.clearPassives(player, implant);
			player.getInventory().offerOrDrop(new ItemStack(ModItems.get(implant)));
		}
		if (any) {
			world.playSound(null, pos, SoundEvents.BLOCK_SMITHING_TABLE_USE, SoundCategory.BLOCKS, 1.0f, 1.2f);
			player.sendMessage(Text.translatable("bodymod.removed_all"), true);
		} else {
			showStatus(player);
		}
	}

	private static void showStatus(ServerPlayerEntity player) {
		player.sendMessage(Text.translatable("bodymod.status.header").formatted(Formatting.AQUA), false);
		for (BodySlot slot : BodySlot.values()) {
			Implant implant = BodyData.get(player, slot);
			MutableText name = implant == null
					? Text.translatable("bodymod.status.empty").formatted(Formatting.DARK_GRAY)
					: implant.displayName().formatted(Formatting.GREEN);
			player.sendMessage(Text.translatable("bodymod.status.line", slot.displayName(), name), false);
		}
	}
}
