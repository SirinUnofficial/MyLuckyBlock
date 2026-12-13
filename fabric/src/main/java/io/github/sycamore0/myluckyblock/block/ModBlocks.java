package io.github.sycamore0.myluckyblock.block;

import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.item.LuckyBlockItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public class ModBlocks {
    public static final String MY_LUCKY_BLOCK_ID = "my_lucky_block";

    public static final Block MY_LUCKY_BLOCK;

    static {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, MY_LUCKY_BLOCK_ID);
        MY_LUCKY_BLOCK = register(id, new LuckyBlock(BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, id))
                .mapColor(MapColor.COLOR_PINK)
                .strength(0.5f)
                .explosionResistance(5000000.0f)));
        ModBlocksCommon.setLuckyBlock(() -> MY_LUCKY_BLOCK);
    }

    public static <T extends Block> T register(ResourceLocation id, T block) {
        Registry.register(BuiltInRegistries.BLOCK, id, block);
        registerBlockItem(id, block);
        return block;
    }

    public static void registerBlockItem(ResourceLocation id, Block block) {
        Item.Properties properties = new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, id))
                .useBlockDescriptionPrefix();
        LuckyBlockItem item = Registry.register(BuiltInRegistries.ITEM, id, new LuckyBlockItem(block, properties));
        item.registerBlocks(Item.BY_BLOCK, item);
    }

    public static void onInitialize() {
    }
}
