package com.example.domainmod.registry;

import com.example.domainmod.DomainMod;
import com.example.domainmod.entity.FugaArrowEntity;
import com.example.domainmod.entity.MahoragaEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class ModEntities {

    public static final RegistryKey<EntityType<?>> MAHORAGA_KEY =
            RegistryKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(DomainMod.MOD_ID, "mahoraga"));

    public static final RegistryKey<EntityType<?>> FUGA_ARROW_KEY =
            RegistryKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(DomainMod.MOD_ID, "fuga_arrow"));

    public static final EntityType<MahoragaEntity> MAHORAGA = Registry.register(
            Registries.ENTITY_TYPE,
            MAHORAGA_KEY,
            EntityType.Builder.create(MahoragaEntity::new, SpawnGroup.MONSTER)
                    .dimensions(1.4F, 3.3F)
                    .maxTrackingRange(64)
                    .trackingTickInterval(2)
                    .build(MAHORAGA_KEY)
    );

    public static final EntityType<FugaArrowEntity> FUGA_ARROW = Registry.register(
            Registries.ENTITY_TYPE,
            FUGA_ARROW_KEY,
            EntityType.Builder.<FugaArrowEntity>create(FugaArrowEntity::new, SpawnGroup.MISC)
                    .dimensions(0.85F, 0.85F)
                    .maxTrackingRange(64)
                    .trackingTickInterval(1)
                    .build(FUGA_ARROW_KEY)
    );

    private ModEntities() {}

    public static void register() {
        DomainMod.LOGGER.info("Mendaftarkan entitas {}", DomainMod.MOD_ID);
    }
}
