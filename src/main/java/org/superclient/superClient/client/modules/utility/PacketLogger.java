package org.superclient.superClient.client.modules.utility;

import net.minecraft.network.protocol.Packet;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.CombatUtil;
import org.superclient.superClient.client.util.Debug;

import java.util.concurrent.ConcurrentLinkedQueue;

public class PacketLogger extends Module {
    private final BooleanSetting outgoing = register(
            new BooleanSetting("Outgoing", "Log packets sent from the client to the server", true)
    );
    private final BooleanSetting incoming = register(
            new BooleanSetting("Incoming", "Log packets sent from the server to the client", true)
    );
    private final BooleanSetting chat = register(
            new BooleanSetting("Chat", "Show logged packets in chat", true)
    );
    private final BooleanSetting console = register(
            new BooleanSetting("Console", "Write logged packets to the debug log", false)
    );
    private final BooleanSetting showData = register(
            new BooleanSetting("Show Data", "Include packet data in the log", false)
    );
    private final SliderSetting maxLength = register(
            new SliderSetting("Max Length", "Maximum characters per logged packet", 160.0f, 40.0f, 500.0f, 10.0f)
    );

    private final ConcurrentLinkedQueue<String> queue = new ConcurrentLinkedQueue<>();

    public PacketLogger() {
        super("PacketLogger", "Logs selected incoming and outgoing packets", Category.UTILITY);
    }

    /** Called from ConnectionMixin when a packet is sent. */
    public void onSend(Packet<?> packet) {
        if (!isEnabled() || !outgoing.getValue()) return;
        queue.add(format("C2S", packet));
    }

    /** Called from ConnectionMixin when a packet is received. */
    public void onReceive(Packet<?> packet) {
        if (!isEnabled() || !incoming.getValue()) return;
        queue.add(format("S2C", packet));
    }

    private String format(String direction, Packet<?> packet) {
        StringBuilder sb = new StringBuilder();
        sb.append(direction).append(' ').append(packet.getClass().getSimpleName());
        if (showData.getValue()) {
            sb.append(" ").append(packet);
        }
        String line = sb.toString();
        int limit = Math.max(1, Math.round(maxLength.getValue()));
        if (line.length() > limit) {
            line = line.substring(0, Math.max(0, limit - 3)) + "...";
        }
        return line;
    }

    @Override
    public void onTick() {
        if (queue.isEmpty()) return;

        boolean toChat = chat.getValue();
        boolean toConsole = console.getValue();
        int processed = 0;
        while (!queue.isEmpty() && processed < 20) {
            String line = queue.poll();
            processed++;
            if (line == null) continue;
            if (toChat && mc.player != null) {
                CombatUtil.notifyChat("[PacketLogger] " + line);
            }
            if (toConsole) {
                Debug.log("[PacketLogger] {}", line);
            }
        }
    }

    @Override
    protected void onDisable() {
        queue.clear();
    }
}
