package com.example.domainmod;

import com.example.domainmod.command.DomainCommands;
import com.example.domainmod.entity.MahoragaEntity;
import com.example.domainmod.event.ModEvents;
import com.example.domainmod.registry.ModEntities;
import com.example.domainmod.registry.ModItemGroups;
import com.example.domainmod.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DomainMod implements ModInitializer {
    public static final String MOD_ID = "domainmod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModEntities.register();
        ModItems.register();
        ModItemGroups.register();
        FabricDefaultAttributeRegistry.register(ModEntities.MAHORAGA, MahoragaEntity.createAttributes());
        ModEvents.register();
        DomainCommands.register();
        LOGGER.info("[{}] Berhasil dimuat untuk Fabric 1.21.11!", MOD_ID);
    }
}
