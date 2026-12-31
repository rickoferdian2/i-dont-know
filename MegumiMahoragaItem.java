package com.example.domainmod.item;

import com.example.domainmod.data.MegumiSkillData;
import com.example.domainmod.entity.MahoragaEntity;
import com.example.domainmod.registry.ModEntities;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;
import java.util.function.Consumer;

public class MegumiMahoragaItem extends Item {

    private static final int LIFETIME_TICKS = 1200; // 60 detik
    private static final int COOLDOWN_TICKS = 900;  // 45 detik

    public MegumiMahoragaItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (!(world instanceof ServerWorld serverWorld) || !(user instanceof ServerPlayerEntity player)) {
            return ActionResult.PASS;
        }

        ItemStack stack = user.getStackInHand(hand);

        if (!MegumiSkillData.isMahoragaUnlocked(player)) {
            player.sendMessage(Text.literal("§cKalahkan Bos Mahoraga terlebih dahulu untuk menaklukkan bayangannya!"), true);
            return ActionResult.FAIL;
        }

        UUID activeId = MegumiSkillData.getActiveMahoragaUuid(player);
        Entity existing = activeId != null ? serverWorld.getEntity(activeId) : null;
        if (existing instanceof MahoragaEntity active && active.isAlive()) {
            if (player.isSneaking()) {
                active.dismissWithShadowEffect(serverWorld);
                MegumiSkillData.setActiveMahoragaUuid(serverWorld.getServer(), player, null);
                player.sendMessage(Text.literal("§5[Ten Shadows] §7Mahoraga ditarik kembali ke bayangan."), true);
                player.getItemCooldownManager().set(stack, 100);
                return ActionResult.SUCCESS;
            }
            int sisaDetik = Math.max(0, active.getShikigamiLifeRemaining() / 20);
            player.sendMessage(Text.literal("§5Mahoraga (1/4) masih aktif §7| HP: "
                    + (int) active.getHealth() + "/" + (int) active.getMaxHealth()
                    + " | Sisa: " + sisaDetik + "d (Shift+Klik untuk tarik)"), true);
            return ActionResult.FAIL;
        }

        if (player.getItemCooldownManager().isCoolingDown(stack)) {
            return ActionResult.FAIL;
        }

        Vec3d look = player.getRotationVector();
        Vec3d spawnPos = player.getEntityPos().add(look.x * 3.5D, 0.0D, look.z * 3.5D);

        MahoragaEntity shikigami = ModEntities.MAHORAGA.create(serverWorld, SpawnReason.TRIGGERED);
        if (shikigami == null) {
            return ActionResult.FAIL;
        }

        shikigami.refreshPositionAndAngles(spawnPos.x, player.getY(), spawnPos.z, player.getYaw() + 180.0F, 0.0F);
        shikigami.setTamedBy(player, LIFETIME_TICKS);
        shikigami.startSummonAnimation();
        serverWorld.spawnEntity(shikigami);

        MegumiSkillData.setActiveMahoragaUuid(serverWorld.getServer(), player, shikigami.getUuid());
        player.getItemCooldownManager().set(stack, COOLDOWN_TICKS);
        player.sendMessage(Text.literal("§5[Ten Shadows] §dMahoraga (1/4 Kekuatan) dipanggil dari bayangan!"), true);
        return ActionResult.SUCCESS;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context,
                              TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        textConsumer.accept(Text.literal("Memanggil Mahoraga sekutu (1/4 HP, ATK, Armor & Adaptasi).")
                .formatted(Formatting.DARK_PURPLE));
        textConsumer.accept(Text.literal("Syarat: Kalahkan Bos Mahoraga terlebih dahulu.")
                .formatted(Formatting.GRAY));
        textConsumer.accept(Text.literal("Shift + Klik Kanan: Tarik kembali ke bayangan.")
                .formatted(Formatting.ITALIC, Formatting.GRAY));
    }
}
