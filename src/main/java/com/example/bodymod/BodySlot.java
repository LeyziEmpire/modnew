package com.example.bodymod;

import java.util.Locale;

import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

/** Конкретные «слоты» тела игрока. */
public enum BodySlot {
	HEAD(PartKind.HEAD),
	TORSO(PartKind.TORSO),
	LEFT_ARM(PartKind.ARM),
	RIGHT_ARM(PartKind.ARM),
	LEFT_LEG(PartKind.LEG),
	RIGHT_LEG(PartKind.LEG),
	SPINE(PartKind.SPINE);

	public final PartKind kind;

	BodySlot(PartKind kind) {
		this.kind = kind;
	}

	public MutableText displayName() {
		return Text.translatable("bodymod.slot." + name().toLowerCase(Locale.ROOT));
	}
}
