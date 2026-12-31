package com.example.domainmod.item;

import com.example.domainmod.domain.DomainManager;
import com.example.domainmod.domain.DomainType;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.function.Consumer;

public class DomainItem extends Item {

    private final DomainType domainType;

    public DomainItem(Settings settings, DomainType domainType) {
        super(settings);
        this.domainType = domainType;
    }

    public DomainType getDomainType() {
        return domainType;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (!(user instanceof ServerPlayerEntity serverPlayer)) {
            return ActionResult.PASS;
        }
        if (serverPlayer.getItemCooldownManager().isCoolingDown(user.getStackInHand(hand))) {
            return ActionResult.FAIL;
        }

        boolean cast = DomainManager.castDomain(serverPlayer, domainType);
        if (cast) {
            serverPlayer.getItemCooldownManager().set(user.getStackInHand(hand), domainType.getCooldownTicks());
            return ActionResult.SUCCESS;
        }
        return ActionResult.FAIL;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context,
                              TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        textConsumer.accept(Text.literal("Aktifkan Domain Expansion: " + domainType.getDisplayName())
                .formatted(Formatting.GOLD));
        textConsumer.accept(Text.literal("Radius: " + domainType.getRadius()
                + " blok | Durasi: " + (domainType.getDurationTicks() / 20) + " detik")
                .formatted(Formatting.GRAY));
        textConsumer.accept(Text.literal("Terrain aman (rollback otomatis). Mendukung Domain Clash.")
                .formatted(Formatting.DARK_GRAY, Formatting.ITALIC));
    }
}
