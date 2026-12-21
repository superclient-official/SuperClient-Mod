package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;

import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class AutoReconnect extends Module {

    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Seconds to wait before reconnecting", 3.5f, 0.5f, 30.0f, 0.5f)
    );
    private final BooleanSetting hideButtons = register(
            new BooleanSetting("Hide Buttons", "Hide the reconnect buttons on the disconnect screen", false)
    );

    public static volatile ServerAddress lastServerAddress;
    public static volatile ServerData lastServerData;

    public AutoReconnect() {
        super("AutoReconnect", "Automatically reconnects when disconnected from a server", Category.UTILITY);
    }

    /** Called from the ConnectScreen mixin whenever a connection attempt begins. */
    public static void onServerConnect(ServerAddress address, ServerData data) {
        if (address == null) return;
        lastServerAddress = address;
        lastServerData = data;
    }

    public int getDelayTicks() {
        return Math.max(0, Math.round(delay.getValue() * 20.0f));
    }

    public boolean isHidingButtons() {
        return hideButtons.getValue();
    }
}
