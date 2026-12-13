package io.github.sycamore0.myluckyblock.lucky.action.builtin;

import com.google.gson.JsonObject;
import io.github.sycamore0.myluckyblock.lucky.action.ActionContext;
import io.github.sycamore0.myluckyblock.lucky.action.LuckyAction;
import io.github.sycamore0.myluckyblock.lucky.action.LuckyActions;
import io.github.sycamore0.myluckyblock.lucky.action.spec.DisplayMessageSpec;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class DisplayMessagesAction implements LuckyAction {
    @Override
    public void execute(ActionContext context, JsonObject step) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        for (DisplayMessageSpec message : LuckyActions.spec(step, DisplayMessageSpec.class)) {
            player.sendSystemMessage(Component.translatableEscape(message.getMsg()), message.getOverlay());
        }
    }
}
