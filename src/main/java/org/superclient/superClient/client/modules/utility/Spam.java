package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.modules.settings.StringSetting;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class Spam extends Module {
    private final StringSetting messages = register(
            new StringSetting("Messages", "Messages to send in chat, separated by ';'", "Hello!")
    );
    private final BooleanSetting random = register(
            new BooleanSetting("Random", "Pick a random message each time instead of cycling through them", false)
    );
    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Seconds between messages", 3.0f, 0.5f, 60.0f, 0.5f)
    );
    private final BooleanSetting commands = register(
            new BooleanSetting("Commands", "Messages starting with '/' are sent as commands", true)
    );

    private int timer;
    private int messageIndex;

    public Spam() {
        super("Spam", "Automatically sends messages or commands in chat", Category.UTILITY);
    }

    @Override
    protected void onEnable() {
        messageIndex = 0;
        timer = delayTicks();
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.getConnection() == null) return;

        List<String> list = getMessages();
        if (list.isEmpty()) return;

        if (timer > 0) {
            timer--;
            return;
        }

        int index;
        if (random.getValue()) {
            index = ThreadLocalRandom.current().nextInt(list.size());
        } else {
            index = messageIndex % list.size();
            messageIndex++;
        }
        String text = list.get(index);

        if (commands.getValue() && text.startsWith("/")) {
            mc.getConnection().sendCommand(text.substring(1));
        } else {
            if (text.length() > 256) text = text.substring(0, 256);
            mc.getConnection().sendChat(text);
        }

        timer = delayTicks();
    }

    private int delayTicks() {
        return Math.max(1, Math.round(delay.getValue() * 20.0f));
    }

    private List<String> getMessages() {
        List<String> result = new ArrayList<>();
        String raw = messages.getValue();
        if (raw == null) return result;
        for (String part : raw.split(";")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) result.add(trimmed);
        }
        return result;
    }

    @Override
    protected void onDisable() {
        timer = 0;
        messageIndex = 0;
    }
}
