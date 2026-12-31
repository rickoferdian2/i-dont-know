package com.example.domainmod.registry;

import com.example.domainmod.DomainMod;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class ModItemGroups {

    public static final ItemGroup DOMAINMOD_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            Identifier.of(DomainMod.MOD_ID, "main"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.domainmod.main"))
                    .icon(() -> new ItemStack(ModItems.SUMMON_MAHORAGA_ITEM))
                    .entries((displayContext, entries) -> {
                        entries.add(ModItems.MALEVOLENT_SHRINE_ITEM);
                        entries.add(ModItems.UNLIMITED_VOID_ITEM);
                        entries.add(ModItems.CHIMERA_SHADOW_GARDEN_ITEM);
                        entries.add(ModItems.FUGA_ITEM);
                        entries.add(ModItems.SUMMON_MAHORAGA_ITEM);
                        entries.add(ModItems.MEGUMI_MAHORAGA_ITEM);
                        entries.add(ModItems.MAHORAGA_SPAWN_EGG);
                    })
                    .build()
    );

    private ModItemGroups() {}

    public static void register() {
        DomainMod.LOGGER.info("Mendaftarkan tab kreatif {}", DomainMod.MOD_ID);
    }
}
