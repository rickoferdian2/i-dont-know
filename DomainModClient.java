package com.example.domainmod.client;

import com.example.domainmod.DomainMod;
import com.example.domainmod.client.model.MahoragaModel;
import com.example.domainmod.client.render.FugaArrowRenderer;
import com.example.domainmod.client.render.MahoragaRenderer;
import com.example.domainmod.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;

public class DomainModClient implements ClientModInitializer {

    public static final EntityModelLayer MAHORAGA_LAYER =
            new EntityModelLayer(Identifier.of(DomainMod.MOD_ID, "mahoraga"), "main");

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(MAHORAGA_LAYER, MahoragaModel::getTexturedModelData);
        EntityRendererRegistry.register(ModEntities.MAHORAGA, MahoragaRenderer::new);
        EntityRendererRegistry.register(ModEntities.FUGA_ARROW, FugaArrowRenderer::new);
    }
}
