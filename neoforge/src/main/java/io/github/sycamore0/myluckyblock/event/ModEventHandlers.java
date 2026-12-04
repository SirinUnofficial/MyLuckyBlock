package io.github.sycamore0.myluckyblock.event;

import io.github.sycamore0.myluckyblock.event.listener.LuckyEventsReloadListener;
import io.github.sycamore0.myluckyblock.lucky.LuckyEventDataManager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

public class ModEventHandlers {
    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        LuckyEventsReloadListener listener = new LuckyEventsReloadListener();
        event.addListener(listener);
        LuckyBlockTrigger.manager = new LuckyEventDataManager(listener);
    }
}
