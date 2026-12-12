package io.github.sycamore0.myluckyblock.block;

import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.item.LuckyBlockItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public class ModBlocks {
    public static final String MY_LUCKY_BLOCK_ID = "my_lucky_block";

    public static final Block MY_LUCKY_BLOCK;

    static {
        MY_LUCKY_BLOCK = register(MY_LUCKY_BLOCK_ID, new LuckyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.5f).explosionResistance(5000000.0f)), Constants.EVENT_PACK_GROUP_NAME);
        ModBlocksCommon.setLuckyBlock(() -> MY_LUCKY_BLOCK);
    }

    public static <T extends Block> T register(String path, T block, String modId) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(modId, path);
        Registry.register(BuiltInRegistries.BLOCK, id, block);
        registerBlockItem(id, block);
        return block;
    }

    public static void registerBlockItem(ResourceLocation id, Block block) {
        LuckyBlockItem item = Registry.register(BuiltInRegistries.ITEM, id, new LuckyBlockItem(block, new Item.Properties()));
        item.registerBlocks(Item.BY_BLOCK, item);
    }

    public static void onInitialize() {
    }
}
