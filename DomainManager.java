package com.example.domainmod.domain;

import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class DomainManager {

    private static final List<DomainInstance> ACTIVE_DOMAINS = new ArrayList<>();

    private DomainManager() {}

    public static boolean castDomain(ServerPlayerEntity caster, DomainType type) {
        ServerWorld world = (ServerWorld) caster.getEntityWorld();

        // Tolak jika caster masih memiliki domain aktif
        for (DomainInstance active : ACTIVE_DOMAINS) {
            if (active.getCasterUuid().equals(caster.getUuid()) && !active.isExpired()) {
                caster.sendMessage(Text.literal("§cDomain Expansion kamu masih aktif!"), true);
                return false;
            }
        }

        DomainInstance newDomain = new DomainInstance(
                caster.getUuid(),
                caster.getName().getString(),
                world.getRegistryKey(),
                caster.getBlockPos(),
                type
        );

        // Cek Domain Clash dengan domain lain yang tumpang tindih
        List<DomainInstance> colliding = new ArrayList<>();
        for (DomainInstance active : ACTIVE_DOMAINS) {
            if (!active.isExpired() && newDomain.intersects(active)) {
                colliding.add(active);
            }
        }

        if (!colliding.isEmpty()) {
            boolean newDomainSurvived = resolveClash(world, caster, newDomain, colliding);
            if (!newDomainSurvived) {
                return true; // Cooldown tetap berjalan karena benturan terjadi
            }
        }

        newDomain.buildStructure(world);
        ACTIVE_DOMAINS.add(newDomain);

        world.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 2.5F, 0.7F);
        world.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 2.2F, 0.85F);

        broadcastNearby(world, caster.getBlockPos(), 64.0D,
                Text.literal(type.getColorCode() + "「 Domain Expansion: " + type.getDisplayName() + " 」"));
        return true;
    }

    private static boolean resolveClash(ServerWorld world, ServerPlayerEntity caster,
                                        DomainInstance challenger, List<DomainInstance> colliding) {
        boolean challengerAlive = true;

        for (DomainInstance defender : colliding) {
            BlockPos mid = new BlockPos(
                    (challenger.getCenter().getX() + defender.getCenter().getX()) / 2,
                    Math.max(challenger.getCenter().getY(), defender.getCenter().getY()) + 2,
                    (challenger.getCenter().getZ() + defender.getCenter().getZ()) / 2
            );

            world.playSound(null, mid.getX(), mid.getY(), mid.getZ(),
                    SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.HOSTILE, 3.0F, 0.65F);
            world.playSound(null, mid.getX(), mid.getY(), mid.getZ(),
                    SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 3.0F, 0.5F);
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, mid.getX(), mid.getY(), mid.getZ(),
                    3, 1.5D, 1.5D, 1.5D, 0.0D);
            world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, mid.getX(), mid.getY(), mid.getZ(),
                    60, 4.0D, 3.0D, 4.0D, 0.25D);

            int pNew = challenger.getType().getClashPower();
            int pOld = defender.getType().getClashPower();

            if (pNew == pOld) {
                broadcastNearby(world, mid, 72.0D,
                        Text.literal("§e[Domain Clash!] §f" + challenger.getType().getDisplayName()
                                + " §7vs §f" + defender.getType().getDisplayName()
                                + " §c— kedua penghalang hancur bersamaan!"));
                defender.rollback(world, true);
                ACTIVE_DOMAINS.remove(defender);
                challengerAlive = false;
                knockbackAt(world, mid, 12.0D);
            } else if (pNew > pOld) {
                broadcastNearby(world, mid, 72.0D,
                        Text.literal("§e[Domain Clash!] " + challenger.getType().getColorCode()
                                + challenger.getType().getDisplayName() + " §fmenghancurkan §7"
                                + defender.getType().getDisplayName() + "!"));
                defender.rollback(world, true);
                ACTIVE_DOMAINS.remove(defender);
            } else {
                broadcastNearby(world, mid, 72.0D,
                        Text.literal("§e[Domain Clash!] " + defender.getType().getColorCode()
                                + defender.getType().getDisplayName() + " §fmenolak & memecahkan §7"
                                + challenger.getType().getDisplayName() + "!"));
                challengerAlive = false;
                knockbackAt(world, mid, 9.0D);
            }
        }
        return challengerAlive;
    }

    private static void knockbackAt(ServerWorld world, BlockPos mid, double radius) {
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.getBlockPos().isWithinDistance(mid, radius)) {
                Vec3d dir = new Vec3d(player.getX() - mid.getX(), 0.4D, player.getZ() - mid.getZ()).normalize();
                player.addVelocity(dir.x * 1.1D, 0.45D, dir.z * 1.1D);
                player.velocityModified = true;
            }
        }
    }

    public static void tick(MinecraftServer server) {
        Iterator<DomainInstance> it = ACTIVE_DOMAINS.iterator();
        while (it.hasNext()) {
            DomainInstance domain = it.next();
            ServerWorld world = server.getWorld(domain.getDimensionKey());
            if (world == null) {
                it.remove();
                continue;
            }
            domain.tick(world);
            if (domain.isExpired()) {
                it.remove();
            }
        }
    }

    public static boolean isInsideAnyDomain(ServerWorld world, BlockPos pos) {
        for (DomainInstance domain : ACTIVE_DOMAINS) {
            if (!domain.isExpired()
                    && domain.getDimensionKey().equals(world.getRegistryKey())
                    && domain.isInside(pos)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isInsideDomainOfType(ServerWorld world, BlockPos pos, DomainType type) {
        for (DomainInstance domain : ACTIVE_DOMAINS) {
            if (!domain.isExpired()
                    && domain.getType() == type
                    && domain.getDimensionKey().equals(world.getRegistryKey())
                    && domain.isInside(pos)) {
                return true;
            }
        }
        return false;
    }

    public static int getActiveCount() {
        return ACTIVE_DOMAINS.size();
    }

    public static int clearAllAndRollback(MinecraftServer server) {
        int count = ACTIVE_DOMAINS.size();
        for (DomainInstance domain : new ArrayList<>(ACTIVE_DOMAINS)) {
            ServerWorld world = server.getWorld(domain.getDimensionKey());
            if (world != null) {
                domain.rollback(world, false);
            }
        }
        ACTIVE_DOMAINS.clear();
        return count;
    }

    private static void broadcastNearby(ServerWorld world, BlockPos center, double range, Text message) {
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.getBlockPos().isWithinDistance(center, range)) {
                player.sendMessage(message, false);
            }
        }
    }
}
