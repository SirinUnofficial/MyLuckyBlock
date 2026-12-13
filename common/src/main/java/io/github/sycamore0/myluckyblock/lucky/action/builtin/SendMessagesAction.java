package io.github.sycamore0.myluckyblock.lucky.action.builtin;

import com.google.gson.JsonObject;
import io.github.sycamore0.myluckyblock.lucky.action.ActionContext;
import io.github.sycamore0.myluckyblock.lucky.action.LuckyAction;
import io.github.sycamore0.myluckyblock.lucky.action.LuckyActions;
import io.github.sycamore0.myluckyblock.lucky.action.spec.SendMessageSpec;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class SendMessagesAction implements LuckyAction {
    @Override
    public void execute(ActionContext context, JsonObject step) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        for (SendMessageSpec message : LuckyActions.spec(step, SendMessageSpec.class)) {
            player.sendSystemMessage(Component.translatableEscape(message.getMsg()));
        }
    }
}
