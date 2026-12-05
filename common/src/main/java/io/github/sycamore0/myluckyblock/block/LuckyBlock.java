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
import org.jetbrains.annotations.NotNull;

public class LuckyBlock extends Block implements EntityBlock {
    private String eventPackGroupName = Constants.EVENT_PACK_GROUP_NAME;
    private boolean includeDefaultEventGroup = false;

    public LuckyBlock(BlockBehaviour.Properties settings) {
        super(settings);
        CommonClass.addEventPackGroup(eventPackGroupName);
    }

    public LuckyBlock(BlockBehaviour.Properties settings, String eventPackGroupName) {
        super(settings);
        this.eventPackGroupName = eventPackGroupName;
        CommonClass.addEventPackGroup(eventPackGroupName);
    }

    public LuckyBlock(BlockBehaviour.Properties settings, String eventPackGroupName, boolean includeDefaultEventGroup) {
        super(settings);
        this.eventPackGroupName = eventPackGroupName;
        this.includeDefaultEventGroup = includeDefaultEventGroup;
        CommonClass.addEventPackGroup(eventPackGroupName);
    }

    public String getEventPackGroupName() {
        return eventPackGroupName;
    }

    public boolean includesDefaultEventGroup() {
        return includeDefaultEventGroup;
    }

    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos blockPos, @NotNull BlockState blockState) {
        return new LuckyBlockEntity(blockPos, blockState);
    }

    @Override
    protected void neighborChanged(@NotNull BlockState blockState, Level level, @NotNull BlockPos blockPos, @NotNull Block sourceBlock, @NotNull BlockPos sourceBlockPos, boolean notify) {
        if (level instanceof ServerLevel serverLevel && level.hasNeighborSignal(blockPos)) {
            LuckyBlockTrigger.onRedstoneSignal(serverLevel, blockPos, this);
        }
    }
}
