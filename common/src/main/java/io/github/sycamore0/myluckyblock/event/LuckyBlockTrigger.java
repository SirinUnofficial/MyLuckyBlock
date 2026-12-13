package io.github.sycamore0.myluckyblock.event;

import io.github.sycamore0.myluckyblock.config.ConfigManager;
import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.block.LuckyBlock;
import io.github.sycamore0.myluckyblock.block.LuckyBlockData;
import io.github.sycamore0.myluckyblock.block.LuckyBlockEntity;
import io.github.sycamore0.myluckyblock.component.ModDataComponentsCommon;
import io.github.sycamore0.myluckyblock.lucky.EventType;
import io.github.sycamore0.myluckyblock.lucky.LuckyEventDataManager;
import io.github.sycamore0.myluckyblock.lucky.LuckyEventDispatcher;
import io.github.sycamore0.myluckyblock.lucky.reader.EventDefinition;
import io.github.sycamore0.myluckyblock.utils.helper.PosHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class LuckyBlockTrigger {
    public static volatile LuckyEventDataManager manager;

    public static LuckyBlockData getBlockData(@Nullable BlockEntity blockEntity) {
        return blockEntity instanceof LuckyBlockEntity luckyBlockEntity ? luckyBlockEntity.toData() : LuckyBlockData.DEFAULT;
    }

    public static void onRedstoneSignal(ServerLevel serverLevel, BlockPos blockPos, LuckyBlock luckyBlock) {
        if (!ConfigManager.get().enableRedstoneTrigger || !serverLevel.getBlockState(blockPos).is(luckyBlock)) {
            return;
        }
        LuckyEventDataManager eventManager = manager;
        if (eventManager == null || !eventManager.isDataReady()) {
            return;
        }
        LuckyBlockData data = getBlockData(serverLevel.getBlockEntity(blockPos));
        if (serverLevel.setBlockAndUpdate(blockPos, Blocks.AIR.defaultBlockState())) {
            trigger(serverLevel, null, blockPos, luckyBlock, data, false);
        }
    }

    public static void trigger(ServerLevel serverLevel, @Nullable Player player, BlockPos blockPos, LuckyBlock luckyBlock, LuckyBlockData data, boolean silkTouch) {
        if (!ConfigManager.get().enableCreativeTrigger && player != null && player.isCreative()) {
            return;
        }

        if (silkTouch) {
            dropSelf(serverLevel, blockPos, luckyBlock, data);
            return;
        }

        LuckyEventDataManager eventManager = manager;
        if (eventManager == null || !eventManager.isDataReady()) {
            Constants.LOG.warn("Lucky event data is not ready yet, ignoring break at {}", blockPos);
            return;
        }

        String eventPackGroupName = luckyBlock.getEventPackGroupName();
        boolean includeDefaultEventGroup = luckyBlock.includesDefaultEventGroup();
        if (!eventManager.isLoaded(eventPackGroupName, includeDefaultEventGroup)) {
            eventManager.loadEvents(eventPackGroupName, includeDefaultEventGroup);
        }

        EventDefinition event = selectEvent(eventManager, luckyBlock, data);
        if (event != null) {
            LuckyEventDispatcher.executeLuckyFunction(serverLevel, player, blockPos, event);
        }
    }

    @Nullable
    private static EventDefinition selectEvent(LuckyEventDataManager eventManager, LuckyBlock luckyBlock, LuckyBlockData luckyBlockData) {
        String group = luckyBlock.getEventPackGroupName();
        if (luckyBlockData.isLimitedOutcomes() && !luckyBlockData.limitedOutcomes().isEmpty()) {
            List<String> pool = new ArrayList<>(luckyBlockData.limitedOutcomes());
            while (!pool.isEmpty()) {
                String pick = pool.remove(ThreadLocalRandom.current().nextInt(pool.size()));
                EventDefinition event = resolveOutcome(eventManager, pick);
                if (event != null) return event;
            }
            Constants.LOG.warn("All limited outcomes invalid, fallback to random. group={}", group);
        }

        if (!luckyBlock.allowsLuckyValue()) {
            return eventManager.getRandomEvent(group);
        }

        EventType chosenType = chooseTypeByLuckyValue(luckyBlockData.luckyValue());
        EventDefinition event = eventManager.getRandomEvent(group, chosenType);
        if (event == null) {
            event = eventManager.getRandomEvent(group);
        }
        return event;
    }

    @Nullable
    private static EventDefinition resolveOutcome(LuckyEventDataManager eventManager, String entry) {
        if (entry == null) return null;
        int hashIdx = entry.indexOf('#');
        if (hashIdx <= 0 || hashIdx == entry.length() - 1) {
            Constants.LOG.warn("Invalid outcome entry (missing '#'): {}", entry);
            return null;
        }
        String packKey = entry.substring(0, hashIdx).trim();
        int eventId;
        try {
            eventId = Integer.parseInt(entry.substring(hashIdx + 1).trim());
        } catch (NumberFormatException e) {
            Constants.LOG.warn("Invalid outcome entry (bad id): {}", entry);
            return null;
        }
        EventDefinition event = eventManager.getEventByFullId(packKey, eventId);
        if (event == null) {
            Constants.LOG.warn("Outcome not found: {}", entry);
        }
        return event;
    }

    private static EventType chooseTypeByLuckyValue(int luckyValue) {
        LuckyBlockData.EventProbabilities prob = LuckyBlockData.probabilitiesFor(luckyValue);
        double rand = ThreadLocalRandom.current().nextDouble(100.0);
        if (rand < prob.lucky()) return EventType.LUCKY;
        if (rand < prob.lucky() + prob.unlucky()) return EventType.UNLUCKY;
        if (rand < prob.lucky() + prob.unlucky() + prob.ultraLucky()) return EventType.ULTRA_LUCKY;
        if (rand < prob.lucky() + prob.unlucky() + prob.ultraLucky() + prob.ultraUnlucky()) return EventType.ULTRA_UNLUCKY;
        return EventType.COMMON;
    }

    private static void dropSelf(ServerLevel serverLevel, BlockPos blockPos, LuckyBlock luckyBlock, LuckyBlockData luckyBlockData) {
        ItemStack stack = new ItemStack(luckyBlock);
        if (luckyBlockData != null && !luckyBlockData.isEmpty()) {
            stack.set(ModDataComponentsCommon.luckyBlockData(), luckyBlockData);
        }
        Vec3 dropPos = PosHelper.parseBlockPos(blockPos);
        serverLevel.addFreshEntity(new ItemEntity(serverLevel, dropPos.x, dropPos.y, dropPos.z, stack));
    }
}
