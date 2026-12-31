package com.example.domainmod.item;

import com.example.domainmod.domain.DomainManager;
import com.example.domainmod.entity.FugaArrowEntity;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.UseAction;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.function.Consumer;

public class FugaItem extends Item {

    private static final int MIN_CHARGE_TICKS = 30;  // 1.5 detik
    private static final int FULL_CHARGE_TICKS = 50; // 2.5 detik
    private static final int COOLDOWN_TICKS = 160;   // 8 detik

    public FugaItem(Settings settings) {
        super(settings);
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.getItemCooldownManager().isCoolingDown(stack)) {
            return ActionResult.FAIL;
        }
        user.setCurrentHand(hand);
        if (!world.isClient()) {
            world.playSound(null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 1.5F, 0.65F);
        }
        return ActionResult.CONSUME;
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (!(world instanceof ServerWorld serverWorld) || !(user instanceof ServerPlayerEntity player)) {
            return;
        }

        int usedTicks = this.getMaxUseTime(stack, user) - remainingUseTicks;
        int pct = Math.min(100, (int) ((usedTicks / (float) FULL_CHARGE_TICKS) * 100));

        Vec3d front = player.getEyePos().add(player.getRotationVector().multiply(1.6D)).subtract(0.0D, 0.2D, 0.0D);
        DustParticleEffect goldFlame = new DustParticleEffect(0xFFB81A, 1.4F);
        serverWorld.spawnParticles(ParticleTypes.FLAME, front.x, front.y, front.z, 4, 0.25D, 0.25D, 0.25D, 0.02D);
        serverWorld.spawnParticles(goldFlame, front.x, front.y, front.z, 3, 0.18D, 0.18D, 0.18D, 0.0D);

        if (usedTicks % 5 == 0) {
            String readyTag = usedTicks >= MIN_CHARGE_TICKS ? " §c[SIAP!]" : "";
            player.sendMessage(Text.literal("§6「 開 — FUGA 」 §eCharge: " + pct + "%" + readyTag), true);
        }
        if (usedTicks == FULL_CHARGE_TICKS) {
            serverWorld.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_BLAZE_AMBIENT, SoundCategory.PLAYERS, 1.8F, 1.35F);
        }
    }

    @Override
    public boolean onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (!(world instanceof ServerWorld serverWorld) || !(user instanceof ServerPlayerEntity player)) {
            return false;
        }

        int usedTicks = this.getMaxUseTime(stack, user) - remainingUseTicks;
        if (usedTicks < MIN_CHARGE_TICKS) {
            player.sendMessage(Text.literal("§cCharge Fuga belum cukup! (Tahan minimal 1.5 detik)"), true);
            return false;
        }

        boolean insideDomain = DomainManager.isInsideAnyDomain(serverWorld, player.getBlockPos());
        FugaArrowEntity arrow = new FugaArrowEntity(serverWorld, player, insideDomain);
        serverWorld.spawnEntity(arrow);

        serverWorld.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 2.5F, 0.55F);
        serverWorld.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 2.2F, 0.5F);

        String title = insideDomain
                ? "§4「 開 — FUGA (DOMAIN THERMOBARIC) 」"
                : "§6「 開 — FUGA 」";
        player.sendMessage(Text.literal(title), true);

        player.getItemCooldownManager().set(stack, COOLDOWN_TICKS);
        return true;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context,
                              TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        textConsumer.accept(Text.literal("Tahan klik kanan (1.5-2.5d) untuk menembakkan panah api Ilahi.")
                .formatted(Formatting.GOLD));
        textConsumer.accept(Text.literal("Di dalam Domain Expansion: menjadi Thermobaric Fuga.")
                .formatted(Formatting.RED));
    }
}
