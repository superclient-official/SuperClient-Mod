package org.superclient.superClient.client.modules.utility;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WritableBookContent;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.modules.settings.StringSetting;
import org.superclient.superClient.client.util.BlockUtils;
import org.superclient.superClient.client.util.CombatUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BookBot extends Module {
    private enum Stage {
        WRITE,
        SIGN
    }

    private final StringSetting file = register(
            new StringSetting("File", "Text file inside config/superclient/books/ to write into books", "book.txt")
    );
    private final SliderSetting pageLength = register(
            new SliderSetting("Page Length", "Maximum characters per book page", 256.0f, 1.0f, 1000.0f, 1.0f)
    );
    private final BooleanSetting sign = register(
            new BooleanSetting("Sign", "Sign the book after writing it", true)
    );
    private final StringSetting title = register(
            new StringSetting("Title", "Title used when signing the book", "SuperClient Book")
    );
    private final SliderSetting delay = register(
            new SliderSetting("Delay", "Ticks to wait between writing and signing", 10.0f, 1.0f, 100.0f, 1.0f)
    );

    private Stage stage = Stage.WRITE;
    private int timer;
    private int bookSlot = -1;
    private List<String> pages;

    public BookBot() {
        super("BookBot", "Automatically writes text from a file into writable books", Category.UTILITY);
    }

    @Override
    protected void onEnable() {
        stage = Stage.WRITE;
        timer = 0;
        bookSlot = -1;
        pages = null;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.getConnection() == null) return;
        if (mc.player.isSpectator() || mc.player.isDeadOrDying()) return;
        if (mc.screen != null) return;

        if (timer > 0) {
            timer--;
            return;
        }

        if (stage == Stage.WRITE) {
            int slot = findCleanBookSlot();
            if (slot == -1) return;

            List<String> loaded = loadPages();
            if (loaded == null) return;

            pages = loaded;
            bookSlot = slot;
            BlockUtils.setHotbarSlot(slot);

            List<Filterable<String>> filterable = new ArrayList<>();
            for (String page : pages) {
                filterable.add(Filterable.passThrough(page));
            }
            ItemStack stack = mc.player.getInventory().getItem(slot);
            stack.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(filterable));

            mc.getConnection().send(new ServerboundEditBookPacket(slot, pages, Optional.empty()));

            if (sign.getValue()) {
                stage = Stage.SIGN;
                timer = Math.round(delay.getValue());
            }
        } else {
            if (bookSlot < 0 || pages == null) {
                stage = Stage.WRITE;
                return;
            }
            String bookTitle = title.getValue();
            if (bookTitle == null) bookTitle = "";
            if (bookTitle.length() > 32) bookTitle = bookTitle.substring(0, 32);
            mc.getConnection().send(new ServerboundEditBookPacket(bookSlot, pages, Optional.of(bookTitle)));
            stage = Stage.WRITE;
            bookSlot = -1;
            pages = null;
            timer = Math.round(delay.getValue());
        }
    }

    private int findCleanBookSlot() {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.player.getInventory().getItem(slot);
            if (stack.isEmpty() || !stack.is(Items.WRITABLE_BOOK)) continue;
            WritableBookContent content = stack.get(DataComponents.WRITABLE_BOOK_CONTENT);
            if (content == null || content.pages().isEmpty()) return slot;
        }
        return -1;
    }

    private List<String> loadPages() {
        String name = file.getValue();
        if (name == null || name.isBlank() || name.contains("..") || name.contains("/") || name.contains("\\")) {
            CombatUtil.notifyChat("[BookBot] Invalid file name; disabling.");
            setEnabled(false);
            return null;
        }

        Path path = FabricLoader.getInstance().getConfigDir().resolve("superclient").resolve("books").resolve(name);
        if (!Files.isRegularFile(path)) {
            CombatUtil.notifyChat("[BookBot] File not found: " + path + "; disabling.");
            setEnabled(false);
            return null;
        }

        String text;
        try {
            text = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            CombatUtil.notifyChat("[BookBot] Failed to read file: " + e.getMessage() + "; disabling.");
            setEnabled(false);
            return null;
        }

        text = text.replace("\r\n", "\n").replace('\r', '\n');
        int length = Math.max(1, Math.round(pageLength.getValue()));
        List<String> result = new ArrayList<>();
        for (int start = 0; start < text.length() && result.size() < WritableBookContent.MAX_PAGES;
             start += length) {
            int end = Math.min(text.length(), start + length);
            result.add(text.substring(start, end));
        }
        if (result.isEmpty()) {
            CombatUtil.notifyChat("[BookBot] File is empty; disabling.");
            setEnabled(false);
            return null;
        }
        return result;
    }

    @Override
    protected void onDisable() {
        stage = Stage.WRITE;
        timer = 0;
        bookSlot = -1;
        pages = null;
    }
}
