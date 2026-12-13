package io.github.sycamore0.myluckyblock.event;

import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.event.listener.LuckyEventsReloadListener;
import io.github.sycamore0.myluckyblock.lucky.LuckyEventDataManager;
import net.minecraft.server.ReloadableServerResources;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

public class ModEventHandlers {
    private static final Map<ReloadableServerResources, LuckyEventDataManager> PENDING_MANAGERS = Collections.synchronizedMap(new WeakHashMap<>());

    @SubscribeEvent
    public static void onAddReloadListeners(AddServerReloadListenersEvent event) {
        LuckyEventsReloadListener listener = new LuckyEventsReloadListener();
        event.addListener(Constants.DATA_LOADER_ID, listener);
        PENDING_MANAGERS.put(event.getServerResources(), new LuckyEventDataManager(listener));
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        LuckyBlockTrigger.manager = PENDING_MANAGERS.remove(event.getServer().getServerResources().managers());
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) return;

        ReloadableServerResources resources = event.getPlayerList().getServer().getServerResources().managers();
        LuckyEventDataManager manager = PENDING_MANAGERS.remove(resources);
        if (manager != null) {
            LuckyBlockTrigger.manager = manager;
        }
    }
}
