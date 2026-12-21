package org.superclient.superClient.client.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.EOFException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Minimal, dependency-free Discord IPC client used by the DiscordPresence module.
 * It talks to the local Discord client over its IPC pipe / unix socket and keeps
 * the connection alive on a background thread, reconnecting automatically.
 */
public final class DiscordIpc {
    private static final int OP_HANDSHAKE = 0;
    private static final int OP_FRAME = 1;
    private static final int OP_CLOSE = 2;
    private static final int OP_PING = 3;
    private static final int OP_PONG = 4;
    private static final int MAX_FRAME_LENGTH = 1 << 20;
    private static final long RETRY_DELAY_MS = 5000L;
    private static final String[] UNIX_TEMP_PATHS = {"XDG_RUNTIME_DIR", "TMPDIR", "TMP", "TEMP"};

    private final Object writeLock = new Object();
    private final long pid = ProcessHandle.current().pid();
    private final long startTime = System.currentTimeMillis() / 1000L;

    private volatile boolean running;
    private volatile boolean ready;
    private volatile String clientId;
    private volatile String details;
    private volatile String state;
    private volatile Pipe pipe;
    private volatile long generation;
    private Thread worker;

    public synchronized void start(String clientId) {
        stop();
        if (clientId == null || clientId.isBlank()) return;
        this.clientId = clientId.trim();
        this.running = true;
        long gen = ++generation;
        this.worker = new Thread(() -> run(gen), "SuperClient Discord IPC");
        this.worker.setDaemon(true);
        this.worker.start();
    }

    public synchronized void stop() {
        running = false;
        generation++;
        ready = false;
        closePipe();
        if (worker != null) {
            worker.interrupt();
            worker = null;
        }
    }

    private boolean isActive(long gen) {
        return running && generation == gen;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isReady() {
        return running && ready;
    }

    public void setActivity(String details, String state) {
        this.details = details;
        this.state = state;
        if (running && ready) {
            pushActivity();
        }
    }

    private void run(long gen) {
        while (isActive(gen)) {
            Pipe conn = null;
            try {
                conn = Pipe.open();
                if (conn == null) {
                    sleep(RETRY_DELAY_MS);
                    continue;
                }
                if (!isActive(gen)) break;
                pipe = conn;

                JsonObject handshake = new JsonObject();
                handshake.addProperty("v", 1);
                handshake.addProperty("client_id", clientId);
                if (!writePacket(conn, OP_HANDSHAKE, handshake)) {
                    sleep(RETRY_DELAY_MS);
                    continue;
                }

                while (isActive(gen)) {
                    byte[] header = new byte[8];
                    conn.readFully(header, 0, header.length);
                    ByteBuffer hb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
                    int opcode = hb.getInt();
                    int length = hb.getInt();
                    if (length < 0 || length > MAX_FRAME_LENGTH) {
                        throw new IOException("Invalid Discord IPC frame length: " + length);
                    }
                    byte[] data = new byte[length];
                    conn.readFully(data, 0, length);
                    if (!handlePacket(conn, opcode, new String(data, StandardCharsets.UTF_8))) {
                        break;
                    }
                }
            } catch (Exception ignored) {
                // Pipe closed / Discord not reachable: reconnect below.
            } finally {
                if (generation == gen) ready = false;
                if (pipe == conn) pipe = null;
                if (conn != null) conn.close();
            }
            if (isActive(gen)) sleep(RETRY_DELAY_MS);
        }
    }

    private boolean handlePacket(Pipe conn, int opcode, String text) {
        JsonObject json;
        try {
            json = JsonParser.parseString(text).getAsJsonObject();
        } catch (Exception e) {
            return true;
        }

        switch (opcode) {
            case OP_PING -> writePacket(conn, OP_PONG, json);
            case OP_CLOSE -> {
                return false;
            }
            case OP_FRAME -> {
                if (json.has("cmd") && "DISPATCH".equals(json.get("cmd").getAsString())) {
                    JsonObject data = json.getAsJsonObject("data");
                    if (data != null && data.has("user")) {
                        ready = true;
                        pushActivity();
                    }
                }
            }
            default -> {
            }
        }
        return true;
    }

    private void pushActivity() {
        Pipe conn = pipe;
        if (conn == null || !ready || !running) return;

        JsonObject activity = new JsonObject();
        if (details != null && !details.isBlank()) activity.addProperty("details", details);
        if (state != null && !state.isBlank()) activity.addProperty("state", state);
        JsonObject timestamps = new JsonObject();
        timestamps.addProperty("start", startTime);
        activity.add("timestamps", timestamps);

        JsonObject args = new JsonObject();
        args.addProperty("pid", pid);
        args.add("activity", activity);

        JsonObject payload = new JsonObject();
        payload.addProperty("cmd", "SET_ACTIVITY");
        payload.add("args", args);
        writePacket(conn, OP_FRAME, payload);
    }

    private boolean writePacket(Pipe conn, int opcode, JsonObject payload) {
        JsonObject body = payload.deepCopy();
        body.addProperty("nonce", UUID.randomUUID().toString());
        byte[] data = body.toString().getBytes(StandardCharsets.UTF_8);
        ByteBuffer buffer = ByteBuffer.allocate(data.length + 8).order(ByteOrder.LITTLE_ENDIAN);
        buffer.putInt(opcode);
        buffer.putInt(data.length);
        buffer.put(data);
        byte[] bytes = buffer.array();

        synchronized (writeLock) {
            try {
                conn.write(bytes);
                return true;
            } catch (IOException e) {
                closePipe();
                return false;
            }
        }
    }

    private void closePipe() {
        Pipe conn = pipe;
        pipe = null;
        if (conn != null) conn.close();
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    private abstract static class Pipe {
        abstract void readFully(byte[] buffer, int offset, int length) throws IOException;

        abstract void write(byte[] data) throws IOException;

        abstract void close();

        static Pipe open() {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (os.contains("win")) {
                for (int i = 0; i < 10; i++) {
                    try {
                        return new WindowsPipe("\\\\.\\pipe\\discord-ipc-" + i);
                    } catch (IOException ignored) {
                    }
                }
                return null;
            }

            String base = null;
            for (String key : UNIX_TEMP_PATHS) {
                String value = System.getenv(key);
                if (value != null && !value.isBlank()) {
                    base = value;
                    break;
                }
            }
            if (base == null) base = "/tmp";
            if (!base.endsWith("/")) base += "/";
            for (int i = 0; i < 10; i++) {
                try {
                    return new UnixPipe(base + "discord-ipc-" + i);
                } catch (IOException ignored) {
                }
            }
            return null;
        }
    }

    private static final class WindowsPipe extends Pipe {
        private final RandomAccessFile raf;
        private final FileChannel channel;

        WindowsPipe(String path) throws IOException {
            this.raf = new RandomAccessFile(path, "rw");
            this.channel = raf.getChannel();
        }

        @Override
        void readFully(byte[] buffer, int offset, int length) throws IOException {
            ByteBuffer target = ByteBuffer.wrap(buffer, offset, length);
            while (target.hasRemaining()) {
                int read = channel.read(target);
                if (read < 0) throw new EOFException("Discord IPC pipe closed");
            }
        }

        @Override
        void write(byte[] data) throws IOException {
            ByteBuffer source = ByteBuffer.wrap(data);
            while (source.hasRemaining()) {
                channel.write(source);
            }
        }

        @Override
        void close() {
            try {
                raf.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static final class UnixPipe extends Pipe {
        private final SocketChannel channel;

        UnixPipe(String path) throws IOException {
            this.channel = SocketChannel.open(UnixDomainSocketAddress.of(Path.of(path)));
        }

        @Override
        void readFully(byte[] buffer, int offset, int length) throws IOException {
            ByteBuffer target = ByteBuffer.wrap(buffer, offset, length);
            while (target.hasRemaining()) {
                int read = channel.read(target);
                if (read < 0) throw new EOFException("Discord IPC socket closed");
            }
        }

        @Override
        void write(byte[] data) throws IOException {
            ByteBuffer source = ByteBuffer.wrap(data);
            while (source.hasRemaining()) {
                channel.write(source);
            }
        }

        @Override
        void close() {
            try {
                channel.close();
            } catch (IOException ignored) {
            }
        }
    }
}
