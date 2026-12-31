package com.example.domainmod.event;

import com.example.domainmod.data.MegumiSkillData;
import com.example.domainmod.domain.DomainManager;
import com.example.domainmod.entity.MahoragaEntity;
import com.example.domainmod.registry.ModItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

public final class ModEvents {

    private ModEvents() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(DomainManager::tick);

        ServerLifecycleEvents.SERVER_STARTING.register(MegumiSkillData::load);

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            DomainManager.clearAllAndRollback(server);
            MegumiSkillData.save(server);
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (!(entity instanceof MahoragaEntity mahoraga)) {
                return;
            }
            // Jangan unlock jika yang kalah adalah Mahoraga 1/4 milik Megumi
            if (mahoraga.isTamedShikigami()) {
                return;
            }

            ServerPlayerEntity killer = null;
            Entity sourceEntity = damageSource.getAttacker();
            if (sourceEntity instanceof ServerPlayerEntity sp) {
                killer = sp;
            } else if (mahoraga.getPrimeAdversary() instanceof ServerPlayerEntity sp) {
                killer = sp;
            }

            if (killer == null || !(killer.getEntityWorld() instanceof ServerWorld serverWorld)) {
                return;
            }

            if (!MegumiSkillData.isMahoragaUnlocked(killer)) {
                MegumiSkillData.unlockMahoraga(serverWorld.getServer(), killer);

                serverWorld.playSound(null, killer.getX(), killer.getY(), killer.getZ(),
                        SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 2.0F, 1.0F);
                serverWorld.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        killer.getX(), killer.getY() + 1.0D, killer.getZ(),
                        35, 0.7D, 0.9D, 0.7D, 0.15D);

                killer.sendMessage(Text.literal(
                        "§5[Ten Shadows] §dRitual Penaklukan Selesai! "
                                + "§fSkill Megumi terbuka: sekarang kamu bisa memanggil §6Mahoraga (1/4 Kekuatan)§f."), false);

                boolean hasItem = false;
                for (int i = 0; i < killer.getInventory().size(); i++) {
                    if (killer.getInventory().getStack(i).isOf(ModItems.MEGUMI_MAHORAGA_ITEM)) {
                        hasItem = true;
                        break;
                    }
                }
                if (!hasItem) {
                    killer.getInventory().insertStack(new ItemStack(ModItems.MEGUMI_MAHORAGA_ITEM));
                }
            }
        });
    }
}
