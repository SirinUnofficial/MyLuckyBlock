package io.github.sycamore0.myluckyblock.block;

import io.github.sycamore0.myluckyblock.event.LuckyBlockTrigger;
import io.github.sycamore0.myluckyblock.utils.helper.EnchantmentsHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class NeoForgeLuckyBlock extends LuckyBlock {
    public NeoForgeLuckyBlock(Properties settings, String eventPackGroupName) {
        super(settings, eventPackGroupName);
    }

    public NeoForgeLuckyBlock(Properties settings, String eventPackGroupName, boolean supportsLuckModifiers, boolean allowsLuckyValue) {
        super(settings, eventPackGroupName, false, supportsLuckModifiers, allowsLuckyValue);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, ItemStack tool, boolean willHarvest, FluidState fluid) {
        return onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return level.setBlock(pos, fluid.createLegacyBlock(), 11);
        }
        if (!level.getBlockState(pos).is(this)) {
            return false;
        }
        if (willHarvest) {
            return level.removeBlock(pos, false);
        }

        LuckyBlockData data = LuckyBlockTrigger.getBlockData(level.getBlockEntity(pos));
        boolean silkTouch = player.isCreative() && EnchantmentsHelper.checkSilkTouch(player);
        boolean removed = level.removeBlock(pos, false);
        if (removed) {
            LuckyBlockTrigger.trigger(serverLevel, player, pos, this, data, silkTouch);
        }
        return removed;
    }

    @Override
    public void playerDestroy(@NotNull Level level, @NotNull Player player, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable BlockEntity blockEntity, @NotNull ItemStack tool) {
        if (level instanceof ServerLevel serverLevel) {
            LuckyBlockData data = LuckyBlockTrigger.getBlockData(blockEntity);
            boolean silkTouch = EnchantmentsHelper.getEnchantmentLevel(tool, Enchantments.SILK_TOUCH) > 0;
            LuckyBlockTrigger.trigger(serverLevel, player, pos, this, data, silkTouch);
        }
    }
}
