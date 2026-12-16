package com.example.bodymod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.EntityDimensions;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/**
 * Упрощённая портальная пушка: каждый выстрел по очереди ставит синий/оранжевый портал
 * (размером в один блок воздуха перед стеной). Шаг в один портал — выход из другого.
 * Приседание + способность = убрать порталы.
 */
public final class PortalManager {
	public record Portal(RegistryKey<World> dim, BlockPos pos, Direction normal) {
	}

	private static final class Pair {
		Portal blue;
		Portal orange;
		boolean nextOrange;
	}

	private static final Map<UUID, Pair> PAIRS = new HashMap<>();
	private static final Map<UUID, Long> TELEPORT_COOLDOWN = new HashMap<>();

	private PortalManager() {
	}

	public static void clear() {
		PAIRS.clear();
		TELEPORT_COOLDOWN.clear();
	}

	public static void shoot(ServerPlayerEntity player, ServerWorld world) {
		Pair pair = PAIRS.computeIfAbsent(player.getUuid(), id -> new Pair());

		if (player.isSneaking()) {
			pair.blue = null;
			pair.orange = null;
			pair.nextOrange = false;
			player.sendMessage(Text.translatable("bodymod.portal.cleared"), true);
			return;
		}

		Vec3d start = player.getEyePos();
		Vec3d end = start.add(player.getRotationVec(1.0f).multiply(64));
		BlockHitResult hit = world.raycast(new RaycastContext(start, end,
				RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
		if (hit.getType() != HitResult.Type.BLOCK) {
			player.sendMessage(Text.translatable("bodymod.portal.no_surface"), true);
			return;
		}
		BlockPos target = hit.getBlockPos().offset(hit.getSide());
		if (!world.getBlockState(target).isAir()) {
			player.sendMessage(Text.translatable("bodymod.portal.no_surface"), true);
			return;
		}

		Portal portal = new Portal(world.getRegistryKey(), target, hit.getSide());
		boolean orange = pair.nextOrange;
		if (orange) {
			pair.orange = portal;
		} else {
			pair.blue = portal;
		}
		pair.nextOrange = !orange;

		// порталы работают только в пределах одного измерения
		Portal other = orange ? pair.blue : pair.orange;
		if (other != null && !other.dim().equals(portal.dim())) {
			if (orange) {
				pair.blue = null;
			} else {
				pair.orange = null;
			}
		}

		world.playSound(null, target, SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, SoundCategory.PLAYERS, 1.0f, orange ? 1.3f : 0.8f);
		player.sendMessage(Text.translatable(orange ? "bodymod.portal.orange" : "bodymod.portal.blue"), true);
	}

	public static void tick(MinecraftServer server) {
		if (PAIRS.isEmpty()) {
			return;
		}
		long time = server.getTicks();

		if (time % 5 == 0) {
			for (Pair p : PAIRS.values()) {
				particles(server, p.blue, ParticleTypes.SOUL_FIRE_FLAME);
				particles(server, p.orange, ParticleTypes.FLAME);
			}
		}

		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			if (player.isSpectator()) {
				continue;
			}
			if (TELEPORT_COOLDOWN.getOrDefault(player.getUuid(), 0L) > time) {
				continue;
			}
			for (Pair pair : PAIRS.values()) {
				if (pair.blue == null || pair.orange == null) {
					continue;
				}
				Portal from = null;
				Portal to = null;
				if (inside(player, pair.blue)) {
					from = pair.blue;
					to = pair.orange;
				} else if (inside(player, pair.orange)) {
					from = pair.orange;
					to = pair.blue;
				}
				if (from == null) {
					continue;
				}
				if (travel(player, to)) {
					TELEPORT_COOLDOWN.put(player.getUuid(), time + 30);
					break;
				}
			}
		}
	}

	private static boolean inside(ServerPlayerEntity player, Portal portal) {
		return player.getWorld().getRegistryKey().equals(portal.dim())
				&& player.getBoundingBox().intersects(new Box(portal.pos()));
	}

	private static boolean travel(ServerPlayerEntity player, Portal to) {
		ServerWorld world = (ServerWorld) player.getWorld();
		Direction n = to.normal();
		Vec3d center = Vec3d.ofCenter(to.pos());
		double baseY = to.pos().getY();
		double y = n == Direction.DOWN ? baseY - 0.8 : baseY + (n == Direction.UP ? 0.05 : 0.0);
		EntityDimensions dims = player.getDimensions(player.getPose());

		for (double off : new double[] { 0.45, 0.0 }) {
			double x = center.x + n.getOffsetX() * off;
			double z = center.z + n.getOffsetZ() * off;
			Box box = dims.getBoxAt(x, y, z);
			if (!world.isSpaceEmpty(player, box)) {
				continue;
			}
			float yaw = n.getAxis().isHorizontal() ? n.asRotation() : player.getYaw();
			world.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.0f);
			player.networkHandler.requestTeleport(x, y, z, yaw, player.getPitch());
			world.playSound(null, x, y, z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.2f);
			AbilityHandler.push(player, new Vec3d(n.getOffsetX(), n.getOffsetY(), n.getOffsetZ()).multiply(0.5));
			return true;
		}
		return false;
	}

	private static void particles(MinecraftServer server, Portal portal, ParticleEffect type) {
		if (portal == null) {
			return;
		}
		ServerWorld world = server.getWorld(portal.dim());
		if (world == null) {
			return;
		}
		Direction n = portal.normal();
		Vec3d c = Vec3d.ofCenter(portal.pos())
				.subtract(n.getOffsetX() * 0.45, n.getOffsetY() * 0.45, n.getOffsetZ() * 0.45);
		Vec3d u;
		Vec3d v;
		switch (n.getAxis()) {
			case X -> {
				u = new Vec3d(0, 1, 0);
				v = new Vec3d(0, 0, 1);
			}
			case Y -> {
				u = new Vec3d(1, 0, 0);
				v = new Vec3d(0, 0, 1);
			}
			default -> {
				u = new Vec3d(1, 0, 0);
				v = new Vec3d(0, 1, 0);
			}
		}
		int points = 12;
		for (int i = 0; i < points; i++) {
			double a = 2 * Math.PI * i / points;
			Vec3d p = c.add(u.multiply(Math.cos(a) * 0.42)).add(v.multiply(Math.sin(a) * 0.42));
			world.spawnParticles(type, p.x, p.y, p.z, 1, 0, 0, 0, 0);
		}
	}
}
