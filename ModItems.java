package com.example.domainmod.registry;

import com.example.domainmod.DomainMod;
import com.example.domainmod.domain.DomainType;
import com.example.domainmod.item.DomainItem;
import com.example.domainmod.item.FugaItem;
import com.example.domainmod.item.MegumiMahoragaItem;
import com.example.domainmod.item.SummonMahoragaItem;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

import java.util.function.Function;

public final class ModItems {

    public static final Item MALEVOLENT_SHRINE_ITEM = register("malevolent_shrine_item",
            settings -> new DomainItem(settings.maxCount(1), DomainType.MALEVOLENT_SHRINE));

    public static final Item UNLIMITED_VOID_ITEM = register("unlimited_void_item",
            settings -> new DomainItem(settings.maxCount(1), DomainType.UNLIMITED_VOID));

    public static final Item CHIMERA_SHADOW_GARDEN_ITEM = register("chimera_shadow_garden_item",
            settings -> new DomainItem(settings.maxCount(1), DomainType.CHIMERA_SHADOW_GARDEN));

    public static final Item SUMMON_MAHORAGA_ITEM = register("summon_mahoraga_item",
            settings -> new SummonMahoragaItem(settings.maxCount(1)));

    public static final Item MEGUMI_MAHORAGA_ITEM = register("megumi_mahoraga_item",
            settings -> new MegumiMahoragaItem(settings.maxCount(1)));

    public static final Item FUGA_ITEM = register("fuga_item",
            settings -> new FugaItem(settings.maxCount(1)));

    public static final Item MAHORAGA_SPAWN_EGG = register("mahoraga_spawn_egg",
            settings -> new SpawnEggItem(settings.spawnEgg(ModEntities.MAHORAGA)));

    private ModItems() {}

    private static Item register(String name, Function<Item.Settings, Item> factory) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(DomainMod.MOD_ID, name));
        Item item = factory.apply(new Item.Settings().registryKey(key));
        return Registry.register(Registries.ITEM, key, item);
    }

    public static void register() {
        DomainMod.LOGGER.info("Mendaftarkan item {}", DomainMod.MOD_ID);
    }
}
