package io.github.sycamore0.myluckyblock.block;

import io.github.sycamore0.myluckyblock.CommonClass;
import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.event.LuckyBlockTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class LuckyBlock extends Block implements EntityBlock {
    private final String eventPackGroupName;
    private final boolean includeDefaultEventGroup;
    private final boolean supportsLuckModifiers;
    private final boolean allowsLuckyValue;

    public LuckyBlock(BlockBehaviour.Properties settings) {
        this(settings, Constants.EVENT_PACK_GROUP_NAME);
    }

    public LuckyBlock(BlockBehaviour.Properties settings, String eventPackGroupName) {
        this(settings, eventPackGroupName, false);
    }

    public LuckyBlock(BlockBehaviour.Properties settings, String eventPackGroupName, boolean includeDefaultEventGroup) {
        this(settings, eventPackGroupName, includeDefaultEventGroup, true);
    }

    public LuckyBlock(BlockBehaviour.Properties settings, String eventPackGroupName, boolean includeDefaultEventGroup, boolean supportsLuckModifiers) {
        this(settings, eventPackGroupName, includeDefaultEventGroup, supportsLuckModifiers, true);
    }

    public LuckyBlock(BlockBehaviour.Properties settings, String eventPackGroupName, boolean includeDefaultEventGroup, boolean supportsLuckModifiers, boolean allowsLuckyValue) {
        super(settings);
        this.eventPackGroupName = eventPackGroupName;
        this.includeDefaultEventGroup = includeDefaultEventGroup;
        this.supportsLuckModifiers = supportsLuckModifiers;
        this.allowsLuckyValue = allowsLuckyValue;
        CommonClass.addEventPackGroup(eventPackGroupName);
    }

    public String getEventPackGroupName() {
        return eventPackGroupName;
    }

    public boolean includesDefaultEventGroup() {
        return includeDefaultEventGroup;
    }

    public boolean supportsLuckModifiers() {
        return allowsLuckyValue && supportsLuckModifiers;
    }

    public boolean allowsLuckyValue() {
        return allowsLuckyValue;
    }

    public int effectiveLuckyValue(int luckyValue) {
        return allowsLuckyValue ? luckyValue : 0;
    }

    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos blockPos, @NotNull BlockState blockState) {
        return new LuckyBlockEntity(blockPos, blockState);
    }

    @Override
    protected void neighborChanged(@NotNull BlockState blockState, Level level, @NotNull BlockPos blockPos, @NotNull Block sourceBlock, @Nullable Orientation orientation, boolean notify) {
        if (level instanceof ServerLevel serverLevel && level.hasNeighborSignal(blockPos)) {
            LuckyBlockTrigger.onRedstoneSignal(serverLevel, blockPos, this);
        }
    }
}
