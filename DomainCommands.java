package com.example.domainmod.command;

import com.example.domainmod.data.MegumiSkillData;
import com.example.domainmod.domain.DomainManager;
import com.example.domainmod.entity.MahoragaEntity;
import com.example.domainmod.registry.ModEntities;
import com.example.domainmod.registry.ModItems;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

public final class DomainCommands {

    private DomainCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("domainmod")
                        .then(CommandManager.literal("status").executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            boolean unlocked = MegumiSkillData.isMahoragaUnlocked(player);
                            ctx.getSource().sendFeedback(() -> Text.literal(
                                    "§6[DomainMod] §fDomain Aktif: §e" + DomainManager.getActiveCount()
                                            + " §7| Skill Megumi Mahoraga (1/4): "
                                            + (unlocked ? "§aTERBUKA" : "§cTERKUNCI")), false);
                            return 1;
                        }))
                        .then(CommandManager.literal("clear")
                                .requires(src -> src.hasPermissionLevel(2))
                                .executes(ctx -> {
                                    int cleared = DomainManager.clearAllAndRollback(ctx.getSource().getServer());
                                    ctx.getSource().sendFeedback(() -> Text.literal(
                                            "§aRollback selesai untuk " + cleared + " domain aktif."), true);
                                    return cleared;
                                }))
                        .then(CommandManager.literal("summonboss")
                                .requires(src -> src.hasPermissionLevel(2))
                                .executes(ctx -> {
                                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                    ServerWorld w = (ServerWorld) p.getEntityWorld();
                                    MahoragaEntity boss = ModEntities.MAHORAGA.create(w, SpawnReason.COMMAND);
                                    if (boss == null) return 0;
                                    boss.refreshPositionAndAngles(p.getX() + 4.0D, p.getY(), p.getZ(), p.getYaw() + 180.0F, 0.0F);
                                    boss.setPersistent();
                                    boss.startSummonAnimation();
                                    w.spawnEntity(boss);
                                    ctx.getSource().sendFeedback(() -> Text.literal("§6Bos Mahoraga dipanggil!"), true);
                                    return 1;
                                }))
                        .then(CommandManager.literal("unlock")
                                .requires(src -> src.hasPermissionLevel(2))
                                .then(CommandManager.argument("target", EntityArgumentType.player())
                                        .executes(ctx -> {
                                            ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "target");
                                            MegumiSkillData.unlockMahoraga(ctx.getSource().getServer(), target);
                                            boolean hasItem = false;
                                            for (int i = 0; i < target.getInventory().size(); i++) {
                                                if (target.getInventory().getStack(i).isOf(ModItems.MEGUMI_MAHORAGA_ITEM)) {
                                                    hasItem = true;
                                                    break;
                                                }
                                            }
                                            if (!hasItem) {
                                                target.getInventory().insertStack(new ItemStack(ModItems.MEGUMI_MAHORAGA_ITEM));
                                            }
                                            ctx.getSource().sendFeedback(() -> Text.literal(
                                                    "§5Skill Megumi Mahoraga (1/4) dibuka untuk " + target.getName().getString()), true);
                                            return 1;
                                        })))
                        .then(CommandManager.literal("reset")
                                .requires(src -> src.hasPermissionLevel(2))
                                .then(CommandManager.argument("target", EntityArgumentType.player())
                                        .executes(ctx -> {
                                            ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "target");
                                            MegumiSkillData.revokeMahoraga(ctx.getSource().getServer(), target);
                                            ctx.getSource().sendFeedback(() -> Text.literal(
                                                    "§cSkill Megumi Mahoraga (1/4) di-reset untuk " + target.getName().getString()), true);
                                            return 1;
                                        })))
                ));
    }
}
