package com.example.bodymod;

import java.util.List;
import java.util.stream.Collectors;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.recipe.RecipeEntry;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class BodyMod implements ModInitializer {
	public static final String MOD_ID = "bodymod";

	@Override
	public void onInitialize() {
		BodyData.init();
		ModBlocks.register();
		ModItems.register();

		Registry.register(Registries.ITEM_GROUP, Identifier.of(MOD_ID, "main"), FabricItemGroup.builder()
				.icon(() -> new ItemStack(ModItems.get(Implant.PISTOL_ARM)))
				.displayName(Text.translatable("itemGroup.bodymod"))
				.entries((context, entries) -> {
					entries.add(ModBlocks.AUGMENT_BENCH_ITEM);
					for (Item item : ModItems.IMPLANTS.values()) {
						entries.add(item);
					}
				})
				.build());

		// Сеть
		PayloadTypeRegistry.playC2S().register(UseAbilityPayload.ID, UseAbilityPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(BenchActionPayload.ID, BenchActionPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(BodyStatePayload.ID, BodyStatePayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(UseAbilityPayload.ID, (payload, context) ->
				AbilityHandler.handle(context.player(), payload.group(), payload.first()));
		ServerPlayNetworking.registerGlobalReceiver(BenchActionPayload.ID, (payload, context) ->
				BenchService.handle(context.player(), payload.slot(), payload.implant()));

		// Пассивные баффы раз в секунду + порталы каждый тик
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			PortalManager.tick(server);
			SandevistanManager.tick(server);
			if (server.getTicks() % 20 == 0) {
				for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
					BodyData.applyPassives(player);
				}
			}
		});

		// Импланты ног гасят урон от падения
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (entity instanceof ServerPlayerEntity player
					&& source.isOf(DamageTypes.FALL)
					&& BodyData.negatesFall(player)) {
				return false;
			}
			return true;
		});

		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			PortalManager.clear();
			AbilityHandler.clear();
			BenchService.clear();
			SandevistanManager.clear();
		});

		// Все рецепты мода открываются игроку при входе (видны в книге рецептов и JEI)
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			List<RecipeEntry<?>> recipes = server.getRecipeManager().values().stream()
					.filter(entry -> entry.id().getNamespace().equals(MOD_ID))
					.collect(Collectors.toList());
			handler.player.unlockRecipes(recipes);
		});
	}
}
