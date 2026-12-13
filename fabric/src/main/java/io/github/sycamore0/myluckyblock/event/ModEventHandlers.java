package io.github.sycamore0.myluckyblock.event;

import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.block.LuckyBlock;
import io.github.sycamore0.myluckyblock.block.LuckyBlockData;
import io.github.sycamore0.myluckyblock.event.listener.LuckyEventsReloadListener;
import io.github.sycamore0.myluckyblock.lucky.LuckyEventDataManager;
import io.github.sycamore0.myluckyblock.utils.helper.EnchantmentsHelper;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class ModEventHandlers {
    private static void onBreakBlock(Level level, Player player, BlockPos blockPos, BlockState blockState, BlockEntity blockEntity) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!(blockState.getBlock() instanceof LuckyBlock luckyBlock)) {
            return;
        }

        LuckyBlockData data = LuckyBlockTrigger.getBlockData(blockEntity);
        LuckyBlockTrigger.trigger(serverLevel, player, blockPos, luckyBlock, data, EnchantmentsHelper.checkSilkTouch(player));
    }

    public static void onInitialize() {
        PlayerBlockBreakEvents.AFTER.register(ModEventHandlers::onBreakBlock);

        LuckyEventsReloadListener reloadListener = new LuckyEventsReloadListener();
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Constants.DATA_LOADER_ID, reloadListener);
        LuckyBlockTrigger.manager = new LuckyEventDataManager(reloadListener);
    }
}
