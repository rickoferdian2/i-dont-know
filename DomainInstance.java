package com.example.domainmod.domain;

import com.example.domainmod.entity.MahoragaEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class DomainInstance {

    private final UUID instanceId;
    private final UUID casterUuid;
    private final String casterName;
    private final RegistryKey<World> dimensionKey;
    private final BlockPos center;
    private final DomainType type;
    private int remainingTicks;
    private final int maxTicks;
    private final Map<BlockPos, BlockState> savedBlocks = new LinkedHashMap<>();
    private boolean built = false;
    private boolean rolledBack = false;

    public DomainInstance(UUID casterUuid, String casterName, RegistryKey<World> dimensionKey,
                          BlockPos center, DomainType type) {
        this.instanceId = UUID.randomUUID();
        this.casterUuid = casterUuid;
        this.casterName = casterName;
        this.dimensionKey = dimensionKey;
        this.center = center.toImmutable();
        this.type = type;
        this.maxTicks = type.getDurationTicks();
        this.remainingTicks = this.maxTicks;
    }

    public UUID getInstanceId() { return instanceId; }
    public UUID getCasterUuid() { return casterUuid; }
    public String getCasterName() { return casterName; }
    public RegistryKey<World> getDimensionKey() { return dimensionKey; }
    public BlockPos getCenter() { return center; }
    public DomainType getType() { return type; }
    public int getRemainingTicks() { return remainingTicks; }
    public boolean isExpired() { return remainingTicks <= 0 || rolledBack; }

    public boolean isInside(BlockPos pos) {
        double dx = pos.getX() - center.getX();
        double dy = pos.getY() - center.getY();
        double dz = pos.getZ() - center.getZ();
        int r = type.getRadius();
        return (dx * dx + dz * dz) <= (r * r) && dy >= -4 && dy <= r + 4;
    }

    public boolean intersects(DomainInstance other) {
        if (!this.dimensionKey.equals(other.dimensionKey)) {
            return false;
        }
        double distSq = this.center.getSquaredDistance(other.center);
        double combined = this.type.getRadius() + other.type.getRadius();
        return distSq <= combined * combined;
    }

    public void buildStructure(ServerWorld world) {
        if (built) return;
        built = true;

        int r = type.getRadius();
        int cx = center.getX();
        int cy = center.getY() - 1;
        int cz = center.getZ();

        switch (type) {
            case MALEVOLENT_SHRINE -> buildShrine(world, cx, cy, cz, r);
            case UNLIMITED_VOID -> buildVoid(world, cx, cy, cz, r);
            case CHIMERA_SHADOW_GARDEN -> buildShadowGarden(world, cx, cy, cz, r);
        }
    }

    private void buildShrine(ServerWorld world, int cx, int cy, int cz, int r) {
        int rSq = r * r;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int dSq = dx * dx + dz * dz;
                if (dSq > rSq) continue;
                BlockPos floor = new BlockPos(cx + dx, cy, cz + dz);
                if (dSq > (r - 2) * (r - 2)) {
                    replaceBlockSafely(world, floor, Blocks.RED_NETHER_BRICKS.getDefaultState());
                } else if ((Math.abs(dx) + Math.abs(dz)) % 4 == 0) {
                    replaceBlockSafely(world, floor, Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState());
                } else if (dSq <= 16) {
                    replaceBlockSafely(world, floor, Blocks.CRIMSON_NYLIUM.getDefaultState());
                }
            }
        }
        // Pilar & atap kuil pusat sederhana
        int[][] corners = {{-3, -3}, {-3, 3}, {3, -3}, {3, 3}};
        for (int[] c : corners) {
            for (int h = 1; h <= 5; h++) {
                replaceBlockSafely(world, new BlockPos(cx + c[0], cy + h, cz + c[1]),
                        Blocks.RED_NETHER_BRICKS.getDefaultState());
            }
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                replaceBlockSafely(world, new BlockPos(cx + dx, cy + 6, cz + dz),
                        Blocks.BLACKSTONE.getDefaultState());
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                replaceBlockSafely(world, new BlockPos(cx + dx, cy + 7, cz + dz),
                        Blocks.RED_NETHER_BRICKS.getDefaultState());
            }
        }
    }

    private void buildVoid(ServerWorld world, int cx, int cy, int cz, int r) {
        int rSq = r * r;
        int innerSq = (r - 1) * (r - 1);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int dHoriz = dx * dx + dz * dz;
                if (dHoriz > rSq) continue;

                // Lantai gelap kosmik
                BlockPos floor = new BlockPos(cx + dx, cy, cz + dz);
                if (dHoriz <= 9) {
                    replaceBlockSafely(world, floor, Blocks.SEA_LANTERN.getDefaultState());
                } else if (dHoriz % 11 == 0) {
                    replaceBlockSafely(world, floor, Blocks.BLUE_ICE.getDefaultState());
                } else {
                    replaceBlockSafely(world, floor, Blocks.OBSIDIAN.getDefaultState());
                }

                // Kubah penghalang tipis (langkah vertikal 2 untuk performa)
                for (int dy = 1; dy <= r; dy++) {
                    int dist3 = dHoriz + dy * dy;
                    if (dist3 >= innerSq && dist3 <= rSq) {
                        BlockPos shell = new BlockPos(cx + dx, cy + dy, cz + dz);
                        BlockState st = ((dx + dy + dz) % 7 == 0)
                                ? Blocks.BLUE_STAINED_GLASS.getDefaultState()
                                : ((dx * dy + dz) % 19 == 0)
                                ? Blocks.SEA_LANTERN.getDefaultState()
                                : Blocks.BLACK_CONCRETE.getDefaultState();
                        replaceBlockSafely(world, shell, st);
                    }
                }
            }
        }
    }

    private void buildShadowGarden(ServerWorld world, int cx, int cy, int cz, int r) {
        int rSq = r * r;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int dSq = dx * dx + dz * dz;
                if (dSq > rSq) continue;
                BlockPos floor = new BlockPos(cx + dx, cy, cz + dz);
                if (dSq % 9 == 0) {
                    replaceBlockSafely(world, floor, Blocks.CRYING_OBSIDIAN.getDefaultState());
                } else if ((dx + dz) % 2 == 0) {
                    replaceBlockSafely(world, floor, Blocks.BLACK_CONCRETE.getDefaultState());
                } else {
                    replaceBlockSafely(world, floor, Blocks.COAL_BLOCK.getDefaultState());
                }
            }
        }
        // Pilar bayangan bergerigi di sekeliling perimeter (tanpa kubah tertutup)
        for (int i = 0; i < 12; i++) {
            double ang = (2.0D * Math.PI * i) / 12.0D;
            int sx = cx + (int) Math.round(Math.cos(ang) * (r - 1));
            int sz = cz + (int) Math.round(Math.sin(ang) * (r - 1));
            int spireH = 4 + (i % 4);
            for (int h = 1; h <= spireH; h++) {
                replaceBlockSafely(world, new BlockPos(sx, cy + h, sz),
                        h == spireH ? Blocks.CRYING_OBSIDIAN.getDefaultState() : Blocks.OBSIDIAN.getDefaultState());
            }
        }
    }

    private void replaceBlockSafely(ServerWorld world, BlockPos pos, BlockState newState) {
        BlockPos immutable = pos.toImmutable();
        if (savedBlocks.containsKey(immutable)) {
            return;
        }
        BlockState existing = world.getBlockState(immutable);
        // Jangan timpa bedrock, portal, barrier, atau blok yang memiliki BlockEntity (chest/furnace/dll.)
        if (existing.getHardness(world, immutable) < 0 || existing.hasBlockEntity() || existing.isOf(Blocks.BEDROCK)) {
            return;
        }
        savedBlocks.put(immutable, existing);
        world.setBlockState(immutable, newState, Block.NOTIFY_LISTENERS);
    }

    public void tick(ServerWorld world) {
        if (rolledBack) return;
        remainingTicks--;

        int r = type.getRadius();
        Box area = new Box(
                center.getX() - r, center.getY() - 4, center.getZ() - r,
                center.getX() + r, center.getY() + r + 4, center.getZ() + r
        );
        List<LivingEntity> entities = world.getEntitiesByClass(LivingEntity.class, area, LivingEntity::isAlive);

        switch (type) {
            case MALEVOLENT_SHRINE -> tickShrine(world, entities);
            case UNLIMITED_VOID -> tickVoid(world, entities);
            case CHIMERA_SHADOW_GARDEN -> tickShadowGarden(world, entities);
        }

        if (remainingTicks <= 0) {
            rollback(world, false);
        }
    }

    private void tickShrine(ServerWorld world, List<LivingEntity> entities) {
        // Visual tebasan merah-hitam acak
        if (remainingTicks % 4 == 0) {
            double r = type.getRadius() * 0.8D;
            for (int i = 0; i < 6; i++) {
                double ox = center.getX() + (world.random.nextDouble() * 2.0D - 1.0D) * r;
                double oy = center.getY() + 1.0D + world.random.nextDouble() * 4.5D;
                double oz = center.getZ() + (world.random.nextDouble() * 2.0D - 1.0D) * r;
                world.spawnParticles(ParticleTypes.SWEEP_ATTACK, ox, oy, oz, 1, 0.2D, 0.2D, 0.2D, 0.0D);
                world.spawnParticles(new DustParticleEffect(0xDD1A1A, 1.4F), ox, oy, oz, 2, 0.3D, 0.3D, 0.3D, 0.0D);
            }
        }
        // Tebasan sure-hit setiap 10 tick (0.5 detik)
        if (remainingTicks % 10 == 0) {
            LivingEntity caster = world.getEntity(casterUuid) instanceof LivingEntity le ? le : null;
            for (LivingEntity target : entities) {
                if (isFriendly(target)) continue;
                if (target instanceof MahoragaEntity mahoraga) {
                    mahoraga.recordDomainExposure();
                    if (mahoraga.isAdaptedToDomain()) continue;
                }
                target.damage(world, world.getDamageSources().magic(), 12.0F);
                world.spawnParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0D, target.getZ(),
                        8, 0.4D, 0.6D, 0.4D, 0.1D);
                world.playSound(null, target.getX(), target.getY(), target.getZ(),
                        SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.HOSTILE, 0.7F, 1.4F);
                if (caster != null && target != caster) {
                    target.setAttacker(caster);
                }
            }
        }
    }

    private void tickVoid(ServerWorld world, List<LivingEntity> entities) {
        if (remainingTicks % 5 == 0) {
            double r = type.getRadius() * 0.75D;
            for (int i = 0; i < 6; i++) {
                double ox = center.getX() + (world.random.nextDouble() * 2.0D - 1.0D) * r;
                double oy = center.getY() + 1.0D + world.random.nextDouble() * 5.0D;
                double oz = center.getZ() + (world.random.nextDouble() * 2.0D - 1.0D) * r;
                world.spawnParticles(new DustParticleEffect(0x55BFFF, 1.5F), ox, oy, oz, 2, 0.2D, 0.2D, 0.2D, 0.0D);
                world.spawnParticles(ParticleTypes.END_ROD, ox, oy, oz, 1, 0.1D, 0.1D, 0.1D, 0.01D);
            }
        }
        if (remainingTicks % 10 == 0) {
            for (LivingEntity target : entities) {
                if (isFriendly(target)) continue;
                if (target instanceof MahoragaEntity mahoraga) {
                    mahoraga.recordDomainExposure();
                    if (mahoraga.isAdaptedToDomain()) continue; // Bypass barrier Unlimited Void!
                }
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 6, false, false));
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 30, 4, false, false));
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 30, 0, false, false));
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 25, 0, false, false));
                target.setVelocity(Vec3d.ZERO);
                target.velocityModified = true;
            }
        }
    }

    private void tickShadowGarden(ServerWorld world, List<LivingEntity> entities) {
        if (remainingTicks % 6 == 0) {
            double r = type.getRadius() * 0.85D;
            for (int i = 0; i < 8; i++) {
                double ox = center.getX() + (world.random.nextDouble() * 2.0D - 1.0D) * r;
                double oz = center.getZ() + (world.random.nextDouble() * 2.0D - 1.0D) * r;
                world.spawnParticles(ParticleTypes.SQUID_INK, ox, center.getY() + 0.3D, oz, 2, 0.25D, 0.2D, 0.25D, 0.02D);
                world.spawnParticles(new DustParticleEffect(0x7B2CFF, 1.6F), ox, center.getY() + 0.5D, oz, 2, 0.3D, 0.2D, 0.3D, 0.01D);
            }
        }
        if (remainingTicks % 20 == 0) {
            for (LivingEntity target : entities) {
                if (isFriendly(target)) {
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 40, 1, false, false));
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 40, 1, false, false));
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 40, 0, false, false));
                    // Sinergi Ten Shadows: perpanjang durasi hidup Mahoraga 1/4 di dalam domain Megumi
                    if (target instanceof MahoragaEntity m && m.isTamedShikigami()) {
                        m.extendShikigamiLife(10);
                    }
                } else {
                    if (target instanceof MahoragaEntity mahoraga) {
                        mahoraga.recordDomainExposure();
                        if (mahoraga.isAdaptedToDomain()) continue;
                    }
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 35, 1, false, false));
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 35, 0, false, false));
                    target.damage(world, world.getDamageSources().magic(), 6.0F);
                    world.spawnParticles(ParticleTypes.SOUL, target.getX(), target.getY() + 0.6D, target.getZ(),
                            6, 0.35D, 0.5D, 0.35D, 0.03D);
                }
            }
        }
    }

    private boolean isFriendly(LivingEntity entity) {
        if (entity.getUuid().equals(casterUuid)) return true;
        if (entity instanceof MahoragaEntity m && m.isTamedShikigami()) {
            return casterUuid.equals(m.getOwnerUuid());
        }
        return false;
    }

    public void rollback(ServerWorld world, boolean shatteredByClash) {
        if (rolledBack) return;
        rolledBack = true;

        for (Map.Entry<BlockPos, BlockState> entry : savedBlocks.entrySet()) {
            world.setBlockState(entry.getKey(), entry.getValue(), Block.NOTIFY_LISTENERS);
        }
        savedBlocks.clear();

        if (shatteredByClash) {
            world.playSound(null, center.getX(), center.getY() + 2, center.getZ(),
                    SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 3.0F, 0.65F);
            world.playSound(null, center.getX(), center.getY() + 2, center.getZ(),
                    SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 2.5F, 0.7F);
            world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, center.getX(), center.getY() + 2.0D, center.getZ(),
                    2, 1.5D, 1.5D, 1.5D, 0.0D);
        } else {
            world.playSound(null, center.getX(), center.getY() + 1, center.getZ(),
                    SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 2.0F, 0.7F);
        }
    }
}
