package com.example.bodymod;

import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class ImplantItem extends Item {
	private final Implant implant;

	public ImplantItem(Settings settings, Implant implant) {
		super(settings);
		this.implant = implant;
	}

	public Implant getImplant() {
		return implant;
	}

	@Override
	public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType type) {
		tooltip.add(Text.translatable("bodymod.tooltip.fits", implant.kind.displayName()).formatted(Formatting.GRAY));
		tooltip.add(Text.translatable("item.bodymod." + implant.id() + ".desc").formatted(Formatting.DARK_AQUA));
		if (implant.ability != Ability.NONE) {
			tooltip.add(Text.translatable("bodymod.tooltip.active").formatted(Formatting.GOLD));
		}
		if (implant.kind == PartKind.ARM || implant.kind == PartKind.LEG) {
			tooltip.add(Text.translatable("bodymod.tooltip.hand_hint").formatted(Formatting.DARK_GRAY));
		}
	}
}
