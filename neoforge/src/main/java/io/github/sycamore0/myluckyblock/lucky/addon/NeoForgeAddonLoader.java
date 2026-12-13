package io.github.sycamore0.myluckyblock.lucky.addon;

import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.block.ModBlocks;
import io.github.sycamore0.myluckyblock.block.NeoForgeLuckyBlock;
import io.github.sycamore0.myluckyblock.item.LuckyBlockItem;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(bus = EventBusSubscriber.Bus.MOD)
public final class NeoForgeAddonLoader {
    private static final Map<AddonLuckyBlockDefinition, Holder<Block>> REGISTERED_BLOCKS = new LinkedHashMap<>();
    private static AddonManifest plannedManifest = AddonManifest.EMPTY;
    private static AddonManifest registeredManifest = AddonManifest.EMPTY;

    private NeoForgeAddonLoader() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.BLOCK)) {
            registerBlocks(event);
        } else if (event.getRegistryKey().equals(Registries.ITEM)) {
            registerItems(event);
        }
    }

    private static void registerBlocks(RegisterEvent event) {
        Path addonsDir = FMLPaths.CONFIGDIR.get().resolve(Constants.ADDONS_PATH);
        List<AddonSource> sources = AddonSource.forRegistration(addonsDir, ModBlocks.MY_LUCKY_BLOCK.getId());
        plannedManifest = AddonManifest.create(sources);
        for (AddonSource source : sources) {
            for (AddonLuckyBlockDefinition definition : source.definitions()) {
                ResourceLocation id = ResourceLocation.parse(definition.id());
                AddonLuckyBlockDefinition.Properties properties = definition.propertiesOrDefault();
                String eventPackGroupName = definition.eventPackGroupNameOrDefault(Constants.EVENT_PACK_GROUP_NAME);

                event.register(Registries.BLOCK, id, () -> new NeoForgeLuckyBlock(
                        BlockBehaviour.Properties.of()
                                .setId(ResourceKey.create(Registries.BLOCK, id))
                                .mapColor(MapColor.COLOR_PINK)
                                .strength(properties.strengthOrDefault())
                                .explosionResistance(properties.explosionResistanceOrDefault()),
                        eventPackGroupName, definition.supportsLuckModifiers(), definition.allowsLuckyValue()
                ));

                Holder<Block> holder = BuiltInRegistries.BLOCK.getOrThrow(ResourceKey.create(Registries.BLOCK, id));
                REGISTERED_BLOCKS.put(definition, holder);
                Constants.LOG.info("[Addon] Registered block {}", id);
            }
        }
    }

    private static void registerItems(RegisterEvent event) {
        for (Map.Entry<AddonLuckyBlockDefinition, Holder<Block>> entry : REGISTERED_BLOCKS.entrySet()) {
            AddonLuckyBlockDefinition def = entry.getKey();
            Holder<Block> blockHolder = entry.getValue();
            ResourceLocation id = ResourceLocation.parse(def.id());
            if (BuiltInRegistries.ITEM.containsKey(id)) {
                throw new IllegalStateException("[Addon] Item " + id + " conflicts with an already registered item");
            }
            event.register(Registries.ITEM, id, () -> new LuckyBlockItem(blockHolder.value(), new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, id))
                    .useBlockDescriptionPrefix()));
            Constants.LOG.info("[Addon] Registered item {}", id);
        }
        registeredManifest = plannedManifest;
    }

    public static List<Holder<Block>> getAddonBlocks() {
        return new ArrayList<>(REGISTERED_BLOCKS.values());
    }

    public static AddonManifest getManifest() {
        return registeredManifest;
    }
}
