package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;

import org.superclient.superClient.client.SuperClientClient;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.modules.settings.StringSetting;
import org.superclient.superClient.client.util.DiscordIpc;

public class DiscordPresence extends Module {

    private final StringSetting clientId = register(
            new StringSetting("Client ID", "Discord application Client ID (create one at discord.com/developers)", "")
    );
    private final StringSetting details = register(
            new StringSetting("Details", "First line of the presence. Supports {player}, {server}, {version}", "SuperClient {version}")
    );
    private final StringSetting state = register(
            new StringSetting("State", "Second line of the presence. Supports {player}, {server}, {version}", "{server}")
    );
    private final SliderSetting updateDelay = register(
            new SliderSetting("Update Delay", "How often to refresh the presence in ticks", 100.0f, 20.0f, 200.0f, 20.0f)
    );

    private final DiscordIpc ipc = new DiscordIpc();
    private String startedClientId = "";
    private String lastDetails = null;
    private String lastState = null;
    private int ticks = 0;

    public DiscordPresence() {
        super("DiscordPresence", "Shows SuperClient as your Discord Rich Presence", Category.UTILITY);
    }

    @Override
    protected void onEnable() {
        startedClientId = clientId.getValue().trim();
        lastDetails = null;
        lastState = null;
        ticks = 0;
        if (!startedClientId.isEmpty()) {
            ipc.start(startedClientId);
        }
    }

    @Override
    protected void onDisable() {
        ipc.stop();
        lastDetails = null;
        lastState = null;
        ticks = 0;
    }

    @Override
    public void onTick() {
        if (mc == null) return;

        String id = clientId.getValue().trim();
        if (!id.equals(startedClientId)) {
            startedClientId = id;
            lastDetails = null;
            lastState = null;
            ipc.stop();
            if (!id.isEmpty()) ipc.start(id);
        }
        if (startedClientId.isEmpty() || !ipc.isRunning()) return;

        int interval = Math.max(1, Math.round(updateDelay.getValue()));
        if (ticks++ < interval && lastDetails != null) return;
        ticks = 0;

        String newDetails = truncate(resolve(details.getValue()), 128);
        String newState = truncate(resolve(state.getValue()), 128);
        if (!newDetails.equals(lastDetails) || !newState.equals(lastState)) {
            lastDetails = newDetails;
            lastState = newState;
            ipc.setActivity(newDetails, newState);
        }
    }

    private String resolve(String template) {
        String result = template == null ? "" : template;
        String player = mc.player != null ? mc.player.getName().getString() : "Main Menu";
        String server;
        if (mc.getCurrentServer() != null) {
            server = mc.getCurrentServer().ip;
        } else if (mc.hasSingleplayerServer()) {
            server = "Singleplayer";
        } else {
            server = "Main Menu";
        }
        result = result.replace("{player}", player)
                .replace("{server}", server)
                .replace("{version}", SuperClientClient.getVersion());
        return result;
    }

    private static String truncate(String value, int max) {
        if (value == null) return "";
        return value.length() <= max ? value : value.substring(0, max);
    }
}
