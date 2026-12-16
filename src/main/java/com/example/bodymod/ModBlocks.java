package com.example.bodymod;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public final class ModBlocks {
	public static final Block AUGMENT_BENCH = Registry.register(Registries.BLOCK,
			Identifier.of(BodyMod.MOD_ID, "augment_bench"),
			new AugmentBenchBlock(AbstractBlock.Settings.create()
					.mapColor(MapColor.IRON_GRAY)
					.instrument(NoteBlockInstrument.IRON_XYLOPHONE)
					.strength(3.5f)
					.requiresTool()
					.sounds(BlockSoundGroup.METAL)));

	public static final Item AUGMENT_BENCH_ITEM = Registry.register(Registries.ITEM,
			Identifier.of(BodyMod.MOD_ID, "augment_bench"),
			new BlockItem(AUGMENT_BENCH, new Item.Settings()));

	private ModBlocks() {
	}

	public static void register() {
		// форсирует загрузку класса
	}
}
