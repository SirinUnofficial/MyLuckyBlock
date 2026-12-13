package io.github.sycamore0.myluckyblock.item;

import io.github.sycamore0.myluckyblock.block.LuckyBlock;
import io.github.sycamore0.myluckyblock.block.LuckyBlockData;
import io.github.sycamore0.myluckyblock.block.LuckyBlockEntity;
import io.github.sycamore0.myluckyblock.config.ConfigManager;
import io.github.sycamore0.myluckyblock.lucky.addon.AddonClientState;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

public class LuckyBlockItem extends BlockItem {
    public LuckyBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public @NotNull InteractionResult place(@NotNull BlockPlaceContext context) {
        Level level = context.getLevel();
        if (level.isClientSide()) {
            return AddonClientState.isDisabled(getBlock()) ? InteractionResult.FAIL : super.place(context);
        }
        LuckyBlockData data = LuckyBlockData.fromItemStack(context.getItemInHand());
        InteractionResult result = super.place(context);
        if (result.consumesAction()) {
            BlockPos pos = context.getClickedPos();
            if (level.getBlockState(pos).is(getBlock()) && level.getBlockEntity(pos) instanceof LuckyBlockEntity be) {
                be.applyData(data);
            }
        }
        return result;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack itemStack, @NotNull TooltipContext context, @NotNull TooltipDisplay display, @NotNull Consumer<Component> tooltip, @NotNull TooltipFlag flag) {
        super.appendHoverText(itemStack, context, display, tooltip, flag);

        if (AddonClientState.isDisabled(getBlock())) {
            tooltip.accept(Component.translatable("tooltip.myluckyblock.addon_disabled").withStyle(ChatFormatting.RED));
        }

        LuckyBlockData data = LuckyBlockData.fromItemStack(itemStack);
        boolean showLuckyValue = !(getBlock() instanceof LuckyBlock luckyBlock) || luckyBlock.allowsLuckyValue();
        boolean showProbabilities = showLuckyValue && ConfigManager.get().showTooltipProbabilities;
        boolean hasLimitedOutcomes = data.isLimitedOutcomes() && !data.limitedOutcomes().isEmpty();

        if (showLuckyValue) {
            int luckyValue = data.luckyValue();
            ChatFormatting valueColor = luckyValue > 0 ? ChatFormatting.GREEN : luckyValue < 0 ? ChatFormatting.RED : ChatFormatting.GRAY;
            tooltip.accept(Component.translatable("tooltip.myluckyblock.lucky_value", Component.literal(Integer.toString(luckyValue)).withStyle(valueColor)).withStyle(ChatFormatting.GRAY));
        }

        if ((showProbabilities || hasLimitedOutcomes) && Minecraft.getInstance().hasShiftDown()) {
            if (showProbabilities) {
                LuckyBlockData.EventProbabilities p = LuckyBlockData.probabilitiesFor(data.luckyValue());
                tooltip.accept(Component.translatable("tooltip.myluckyblock.prob.common", Component.literal(p.common() + "%").withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY));
                tooltip.accept(Component.translatable("tooltip.myluckyblock.prob.lucky", Component.literal(p.lucky() + "%").withStyle(ChatFormatting.GREEN)).withStyle(ChatFormatting.GRAY));
                tooltip.accept(Component.translatable("tooltip.myluckyblock.prob.unlucky", Component.literal(p.unlucky() + "%").withStyle(ChatFormatting.RED)).withStyle(ChatFormatting.GRAY));
                tooltip.accept(Component.translatable("tooltip.myluckyblock.prob.ultra_lucky", Component.literal(p.ultraLucky() + "%").withStyle(ChatFormatting.LIGHT_PURPLE)).withStyle(ChatFormatting.GRAY));
                tooltip.accept(Component.translatable("tooltip.myluckyblock.prob.ultra_unlucky", Component.literal(p.ultraUnlucky() + "%").withStyle(ChatFormatting.DARK_RED)).withStyle(ChatFormatting.GRAY));
            }

            if (hasLimitedOutcomes) {
                tooltip.accept(Component.translatable("tooltip.myluckyblock.limited_outcomes").withStyle(ChatFormatting.GOLD));
                for (String outcome : data.limitedOutcomes()) {
                    tooltip.accept(Component.literal(" - " + outcome).withStyle(ChatFormatting.DARK_GRAY));
                }
            }
        } else if (showProbabilities || hasLimitedOutcomes) {
            String key = showProbabilities ? "tooltip.myluckyblock.hold_shift" : "tooltip.myluckyblock.hold_shift_limited_outcomes";
            tooltip.accept(Component.translatable(key).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
