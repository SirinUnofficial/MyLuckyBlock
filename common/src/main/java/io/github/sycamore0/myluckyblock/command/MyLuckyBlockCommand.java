package io.github.sycamore0.myluckyblock.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.config.ConfigManager;
import io.github.sycamore0.myluckyblock.event.LuckyBlockTrigger;
import io.github.sycamore0.myluckyblock.lucky.EventType;
import io.github.sycamore0.myluckyblock.lucky.LuckyEventDataManager;
import io.github.sycamore0.myluckyblock.lucky.LuckyEventDispatcher;
import io.github.sycamore0.myluckyblock.lucky.addon.AddonLuckyBlockDefinition;
import io.github.sycamore0.myluckyblock.lucky.addon.AddonSource;
import io.github.sycamore0.myluckyblock.lucky.reader.EventPack;
import io.github.sycamore0.myluckyblock.platform.Services;
import io.github.sycamore0.myluckyblock.utils.helper.StringHelper;
import io.github.sycamore0.myluckyblock.lucky.reader.EventDefinition;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MyLuckyBlockCommand {
    private static final SimpleCommandExceptionType ERR_NOT_LOADED = new SimpleCommandExceptionType(Component.translatable("commands.myluckyblock.not_loaded"));
    private static final SimpleCommandExceptionType ERR_NO_SUCH_EVENT = new SimpleCommandExceptionType(Component.translatable("commands.myluckyblock.no_such_event"));
    private static final SimpleCommandExceptionType ERR_DEBUG_DISABLED = new SimpleCommandExceptionType(Component.translatable("commands.myluckyblock.debug_disabled"));

    private MyLuckyBlockCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("myluckyblock")
                        .then(Commands.literal("debug")
                                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("fullEventPackId", StringArgument.string())
                                        .suggests(SuggestionProviders.serverOnly((server, ctx, builder) -> {
                                            LuckyEventDataManager eventManager = LuckyBlockTrigger.manager;
                                            if (eventManager == null) return builder.buildFuture();
                                            eventManager.ensureAllGroupsLoaded();
                                            for (String packId : eventManager.getAllPackKeys()) {
                                                builder.suggest(StringHelper.quote(packId));
                                            }
                                            return builder.buildFuture();
                                        }))
                                        .then(Commands.argument("eventId", IntegerArgument.integer(1))
                                                .suggests(SuggestionProviders.serverOnly((server, ctx, builder) -> {
                                                    LuckyEventDataManager eventManager = LuckyBlockTrigger.manager;
                                                    if (eventManager == null) return builder.buildFuture();
                                                    eventManager.ensureAllGroupsLoaded();
                                                    String eventPackKey = StringArgument.getString(ctx, "fullEventPackId");
                                                    for (int id : eventManager.getEventIdsByFullId(eventPackKey)) {
                                                        builder.suggest(id);
                                                    }
                                                    return builder.buildFuture();
                                                }))
                                                .executes(MyLuckyBlockCommand::execute))))

                        .then(Commands.literal("list")
                                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_MODERATORS))
                                .executes(MyLuckyBlockCommand::executeList))

                        .then(Commands.literal("addons")
                                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_MODERATORS))
                                .executes(MyLuckyBlockCommand::executeAddons))
        );
    }

    private static int execute(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();

        if (!ConfigManager.get().enableDebugCommand) {
            throw ERR_DEBUG_DISABLED.create();
        }
        ServerLevel serverLevel = source.getLevel();

        LuckyEventDataManager manager = LuckyBlockTrigger.manager;
        if (manager == null) {
            throw ERR_NOT_LOADED.create();
        }
        manager.ensureAllGroupsLoaded();

        String fullEventPackId = StringArgument.getString(ctx, "fullEventPackId");
        int eventId = IntegerArgument.getInteger(ctx, "eventId");

        EventDefinition event = manager.getEventByFullId(fullEventPackId, eventId);
        if (event == null) {
            Constants.LOG.warn("no such event {}:{}", fullEventPackId, eventId);
            throw ERR_NO_SUCH_EVENT.create();
        }

        @Nullable Player player = source.getPlayer();
        BlockPos pos = BlockPos.containing(source.getPosition());

        LuckyEventDispatcher.executeLuckyFunction(serverLevel, player, pos, event);

        Component triggered = Component.translatable("commands.myluckyblock.triggered", fullEventPackId, eventId);
        source.sendSuccess(() -> triggered, true);
        if (player != null) {
            Constants.LOG.info("[DEBUG]Triggered event {}:{} at {} in {} by {}", fullEventPackId, eventId, pos, serverLevel.dimension().identifier(), player.getName());
        } else {
            Constants.LOG.info("[DEBUG]Triggered event {}:{} at {} in {}", fullEventPackId, eventId, pos, serverLevel.dimension().identifier());
        }
        return 1;
    }

    private static int executeList(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();

        LuckyEventDataManager manager = LuckyBlockTrigger.manager;
        if (manager == null) {
            throw ERR_NOT_LOADED.create();
        }
        manager.ensureAllGroupsLoaded();

        List<LuckyEventDataManager.LoadedPack> loadedPacks = manager.getAllLoadedPacks();

        Component header = Component.translatable("commands.myluckyblock.list", loadedPacks.size());
        source.sendSuccess(() -> header, false);

        if (loadedPacks.isEmpty()) {
            source.sendSuccess(
                    () -> Component.literal("  (none)").withStyle(ChatFormatting.GRAY),
                    true
            );
            return 0;
        }

        for (LuckyEventDataManager.LoadedPack pack : loadedPacks) {
            for (Component line : buildPackLines(pack)) {
                source.sendSuccess(() -> line, true);
            }
        }
        return loadedPacks.size();
    }

    private static int executeAddons(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        Path addonsDir = Services.PLATFORM.getConfigDir().resolve(Constants.ADDONS_PATH);
        List<AddonSource> addons = AddonSource.scan(addonsDir);

        Component header = Component.translatable("commands.myluckyblock.addons", addons.size());
        source.sendSuccess(() -> header, false);

        if (addons.isEmpty()) {
            source.sendSuccess(
                    () -> Component.literal("  (none)").withStyle(ChatFormatting.GRAY),
                    false
            );
            return 0;
        }

        for (AddonSource addon : addons) {
            for (Component line : buildAddonLines(addon)) {
                source.sendSuccess(() -> line, false);
            }
        }
        return addons.size();
    }

    private static List<Component> buildAddonLines(AddonSource addon) {
        String kind = addon.hasPackMeta() ? "resource pack" : "blocks only";
        List<Component> lines = new ArrayList<>(1 + addon.definitions().size());
        lines.add(Component.literal(addon.fileName() + " (" + addon.definitions().size() + " block(s), " + kind + ")")
                .withStyle(ChatFormatting.AQUA));
        for (AddonLuckyBlockDefinition definition : addon.definitions()) {
            AddonLuckyBlockDefinition.Properties properties = definition.propertiesOrDefault();
            String suffix = isBlockRegistered(definition.id()) ? "" : " (not registered)";
            lines.add(Component.literal(String.format(Locale.ROOT, "  - %s -> group=%s, strength=%.2f, resistance=%.1f%s",
                            definition.id(),
                            definition.eventPackGroupNameOrDefault(Constants.EVENT_PACK_GROUP_NAME),
                            properties.strengthOrDefault(),
                            properties.explosionResistanceOrDefault(),
                            suffix))
                    .withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    private static boolean isBlockRegistered(String blockId) {
        Identifier id = Identifier.tryParse(blockId);
        return id != null && BuiltInRegistries.BLOCK.containsKey(id);
    }

    private static List<Component> buildPackLines(LuckyEventDataManager.LoadedPack pack) {
        EventPack meta = pack.eventPack();
        int luckyCount = pack.eventCountOf(EventType.LUCKY);
        int unluckyCount = pack.eventCountOf(EventType.UNLUCKY);
        int ultraLuckyCount = pack.eventCountOf(EventType.ULTRA_LUCKY);
        int ultraUnluckyCount = pack.eventCountOf(EventType.ULTRA_UNLUCKY);
        int commonCount = pack.eventCountOf(EventType.COMMON);
        int totalCount = pack.eventCount();

        String stat = String.format("(total=%d, lucky=%d, unlucky=%d, ultra_lucky=%d, ultra_unlucky=%d, common=%d)",
                totalCount, luckyCount, unluckyCount, ultraLuckyCount, ultraUnluckyCount, commonCount);

        List<Component> lines = new ArrayList<>(4);
        lines.add(Component.literal(pack.packKey() + " " + stat).withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal("Name: " + meta.getName()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Version: " + meta.getVersion()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Info: " + meta.getInfo()).withStyle(ChatFormatting.GRAY));
        return lines;
    }
}
