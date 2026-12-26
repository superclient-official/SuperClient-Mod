package org.superclient.superClient.client.modules.utility;

import net.minecraft.client.resources.sounds.SoundInstance;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.MultiSelectSetting;
import org.superclient.superClient.client.modules.settings.StringSetting;

import java.util.List;
import java.util.Set;

public class SoundBlocker extends Module {
    public static final List<String> SOUND_IDS = List.of(
            "minecraft:entity.enderman.scream",
            "minecraft:entity.enderman.teleport",
            "minecraft:entity.creeper.primed",
            "minecraft:entity.tnt.primed",
            "minecraft:entity.generic.explode",
            "minecraft:entity.lightning_bolt.thunder",
            "minecraft:entity.lightning_bolt.impact",
            "minecraft:entity.player.burp",
            "minecraft:entity.player.hurt",
            "minecraft:entity.player.death",
            "minecraft:entity.ghast.scream",
            "minecraft:entity.ghast.warn",
            "minecraft:entity.ghast.ambient",
            "minecraft:entity.wither.spawn",
            "minecraft:entity.wither.death",
            "minecraft:entity.warden.roar",
            "minecraft:entity.warden.sonic_boom",
            "minecraft:entity.warden.heartbeat",
            "minecraft:entity.elder_guardian.curse",
            "minecraft:entity.phantom.swoop",
            "minecraft:entity.blaze.burn",
            "minecraft:block.note_block.pling",
            "minecraft:block.note_block.bass",
            "minecraft:block.note_block.bell",
            "minecraft:block.anvil.land",
            "minecraft:block.portal.trigger",
            "minecraft:ambient.cave",
            "minecraft:ambient.weather.thunder",
            "minecraft:ui.button.click",
            "minecraft:entity.arrow.hit_player"
    );

    private final MultiSelectSetting<String> sounds = register(
            new MultiSelectSetting<>("Sounds", "Sound IDs to block", SOUND_IDS, id -> id, List.<String>of())
    );
    private final StringSetting extraSounds = register(
            new StringSetting("Extra Sounds", "Comma separated sound IDs or substrings to also block", "")
    );

    public SoundBlocker() {
        super("SoundBlocker", "Cancels out selected sounds", Category.UTILITY);
    }

    public boolean shouldBlock(SoundInstance soundInstance) {
        if (!isEnabled() || soundInstance == null) return false;
        String id = soundInstance.getIdentifier().toString();
        Set<String> selected = sounds.getValue();
        if (selected != null && selected.contains(id)) return true;

        String extra = extraSounds.getValue();
        if (extra == null || extra.isBlank()) return false;
        for (String token : extra.split(",")) {
            String trimmed = token.trim().toLowerCase();
            if (!trimmed.isEmpty() && id.toLowerCase().contains(trimmed)) return true;
        }
        return false;
    }
}
