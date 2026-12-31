package com.example.domainmod.item;

import com.example.domainmod.entity.MahoragaEntity;
import com.example.domainmod.registry.ModEntities;
import net.minecraft.component.type.TooltipDisplayComponent;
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

import java.util.function.Consumer;

public class SummonMahoragaItem extends Item {

    private static final int COOLDOWN_TICKS = 400; // 20 detik

    public SummonMahoragaItem(Settings settings) {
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
        if (player.getItemCooldownManager().isCoolingDown(stack)) {
            return ActionResult.FAIL;
        }

        Vec3d look = player.getRotationVector();
        Vec3d spawnPos = player.getEntityPos().add(look.x * 5.0D, 0.0D, look.z * 5.0D);

        MahoragaEntity boss = ModEntities.MAHORAGA.create(serverWorld, SpawnReason.TRIGGERED);
        if (boss == null) {
            return ActionResult.FAIL;
        }

        boss.refreshPositionAndAngles(spawnPos.x, player.getY(), spawnPos.z, player.getYaw() + 180.0F, 0.0F);
        boss.setPersistent();
        boss.startSummonAnimation();
        serverWorld.spawnEntity(boss);

        player.getItemCooldownManager().set(stack, COOLDOWN_TICKS);
        player.sendMessage(Text.literal("§6「 Dengan harta karun suci ini, aku memanggil... 」 §cBos Mahoraga!"), true);
        return ActionResult.SUCCESS;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context,
                              TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        textConsumer.accept(Text.literal("Memanggil Bos Mahoraga dengan animasi muncul 3 fase.")
                .formatted(Formatting.GOLD));
        textConsumer.accept(Text.literal("Kalahkan untuk membuka skill Megumi (Mahoraga 1/4 Kekuatan).")
                .formatted(Formatting.GRAY));
    }
}
