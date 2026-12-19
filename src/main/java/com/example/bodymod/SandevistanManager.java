package com.example.bodymod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;

/**
 * Сандевистан: на время замедляет всё вокруг игрока (существа и снаряды)
 * и делает самого игрока сверхбыстрым. После окончания — короткая слабость («перегрев»).
 */
public final class SandevistanManager {
	private record Active(int end, double radius) {
	}

	private static final Map<UUID, Active> ACTIVE = new HashMap<>();

	private SandevistanManager() {
	}

	public static void clear() {
		ACTIVE.clear();
	}

	public static void activate(ServerPlayerEntity player, int durationTicks, double radius) {
		MinecraftServer server = player.getServer();
		if (server == null || ACTIVE.containsKey(player.getUuid())) {
			return;
		}
		ACTIVE.put(player.getUuid(), new Active(server.getTicks() + durationTicks, radius));
		ServerWorld world = (ServerWorld) player.getWorld();
		world.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 1.0f, 0.5f);
		world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0, player.getZ(),
				40, 0.5, 1.0, 0.5, 0.3);
	}

	public static void tick(MinecraftServer server) {
		if (ACTIVE.isEmpty()) {
			return;
		}
		int time = server.getTicks();
		Iterator<Map.Entry<UUID, Active>> it = ACTIVE.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Active> entry = it.next();
			ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
			Active active = entry.getValue();
			if (player == null || !player.isAlive()) {
				it.remove();
				continue;
			}
			ServerWorld world = (ServerWorld) player.getWorld();
			if (time >= active.end()) {
				it.remove();
				finish(player, world);
				continue;
			}

			// сам игрок: очень быстрый
			player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 6, 4, true, false, false));
			player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 6, 2, true, false, false));
			player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 6, 1, true, false, false));
			player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 6, 1, true, false, false));

			// мир вокруг: замедлен
			double r = active.radius();
			Box box = player.getBoundingBox().expand(r);
			if (time % 2 == 0) {
				for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, box,
						x -> x != player && x.isAlive() && !x.isSpectator() && x.squaredDistanceTo(player) <= r * r)) {
					e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 8, 5, true, false, false));
					e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 8, 3, true, false, false));
				}
			}
			for (ProjectileEntity p : world.getEntitiesByClass(ProjectileEntity.class, box, x -> x.getOwner() != player)) {
				p.setVelocity(p.getVelocity().multiply(0.5));
				p.velocityModified = true;
			}

			// эффекты
			world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0, player.getZ(),
					4, 0.3, 0.6, 0.3, 0.15);
			if (time % 2 == 0) {
				world.spawnParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(),
						1, 0.2, 0.5, 0.2, 0.0);
			}
			if (time % 20 == 0) {
				player.sendMessage(Text.translatable("bodymod.sandevistan.active", (active.end() - time) / 20), true);
			}
		}
	}

	private static void finish(ServerPlayerEntity player, ServerWorld world) {
		// «перегрев» позвоночника
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 0));
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 0));
		world.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 1.0f, 0.8f);
		player.sendMessage(Text.translatable("bodymod.sandevistan.end"), true);
	}
}
