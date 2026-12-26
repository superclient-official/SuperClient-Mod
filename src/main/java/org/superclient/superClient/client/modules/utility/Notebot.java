package org.superclient.superClient.client.modules.utility;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.modules.settings.StringSetting;
import org.superclient.superClient.client.util.BlockUtils;
import org.superclient.superClient.client.util.CombatUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class Notebot extends Module {
    private final StringSetting file = register(
            new StringSetting("File", "Song file inside config/superclient/notebot/", "song.txt")
    );
    private final SliderSetting radius = register(
            new SliderSetting("Radius", "Block radius to search for note blocks", 6.0f, 1.0f, 16.0f, 1.0f)
    );

    private final Map<Integer, List<Integer>> scheduled = new TreeMap<>();
    private final Map<Integer, BlockPos> noteBlocks = new HashMap<>();
    private int songTick;
    private int lastTick;
    private boolean initialized;

    public Notebot() {
        super("Notebot", "Plays songs on note blocks around you", Category.UTILITY);
    }

    @Override
    protected void onEnable() {
        scheduled.clear();
        noteBlocks.clear();
        songTick = 0;
        lastTick = 0;
        initialized = false;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null) return;

        if (!initialized) {
            initialized = true;
            if (!loadSong()) {
                setEnabled(false);
                return;
            }
            scanNoteBlocks();
        }

        if (scheduled.isEmpty()) return;

        List<Integer> pitches = scheduled.get(songTick);
        if (pitches != null) {
            for (int pitch : pitches) {
                BlockPos pos = noteBlocks.get(pitch);
                if (pos != null) {
                    playNote(pos);
                }
            }
        }

        songTick++;
        if (songTick > lastTick) {
            CombatUtil.notifyChat("[Notebot] Song finished.");
            setEnabled(false);
        }
    }

    private boolean loadSong() {
        String name = file.getValue();
        if (name == null || name.isBlank() || name.contains("..") || name.contains("/") || name.contains("\\")) {
            CombatUtil.notifyChat("[Notebot] Invalid song file name; disabling.");
            return false;
        }

        Path path = FabricLoader.getInstance().getConfigDir().resolve("superclient").resolve("notebot").resolve(name);
        if (!Files.isRegularFile(path)) {
            CombatUtil.notifyChat("[Notebot] Song file not found: " + path + "; disabling.");
            return false;
        }

        String text;
        try {
            text = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            CombatUtil.notifyChat("[Notebot] Failed to read song file: " + e.getMessage() + "; disabling.");
            return false;
        }

        scheduled.clear();
        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
            for (String entry : trimmed.split(";")) {
                String part = entry.trim();
                if (part.isEmpty()) continue;
                String[] pieces = part.split(":");
                if (pieces.length < 2) continue;
                try {
                    int time = Integer.parseInt(pieces[0].trim());
                    int pitch = Integer.parseInt(pieces[1].trim());
                    if (time < 0 || pitch < 0 || pitch > 24) continue;
                    scheduled.computeIfAbsent(time, key -> new ArrayList<>()).add(pitch);
                } catch (NumberFormatException ignored) {
                }
            }
        }

        if (scheduled.isEmpty()) {
            CombatUtil.notifyChat("[Notebot] No valid notes found in song file; disabling.");
            return false;
        }

        lastTick = 0;
        for (int tick : scheduled.keySet()) {
            if (tick > lastTick) lastTick = tick;
        }
        songTick = 0;
        return true;
    }

    private void scanNoteBlocks() {
        noteBlocks.clear();
        int r = (int) Math.ceil(radius.getValue());
        BlockPos origin = mc.player.blockPosition();
        Vec3 eye = mc.player.getEyePosition();
        Map<Integer, Double> closest = new HashMap<>();

        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, -r, -r), origin.offset(r, r, r))) {
            if (!mc.level.isLoaded(pos)) continue;
            BlockState state = mc.level.getBlockState(pos);
            if (state.getBlock() != Blocks.NOTE_BLOCK) continue;

            double distance = eye.distanceToSqr(Vec3.atCenterOf(pos));
            if (distance > radius.getValue() * radius.getValue()) continue;

            int note = state.getValue(NoteBlock.NOTE);
            Double previous = closest.get(note);
            if (previous == null || distance < previous) {
                closest.put(note, distance);
                noteBlocks.put(note, pos.immutable());
            }
        }
    }

    private void playNote(BlockPos pos) {
        int playSlot = -1;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.player.getInventory().getItem(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem)) {
                playSlot = slot;
                break;
            }
        }
        if (playSlot == -1) return;

        int previous = mc.player.getInventory().getSelectedSlot();
        BlockUtils.setHotbarSlot(playSlot);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        BlockUtils.interact(hit, InteractionHand.MAIN_HAND, true);
        BlockUtils.setHotbarSlot(previous);
    }

    @Override
    protected void onDisable() {
        scheduled.clear();
        noteBlocks.clear();
        songTick = 0;
        lastTick = 0;
        initialized = false;
    }
}
