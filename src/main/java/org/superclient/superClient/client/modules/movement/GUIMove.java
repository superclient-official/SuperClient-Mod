package org.superclient.superClient.client.modules.movement;

import org.superclient.superClient.client.modules.Module;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractCommandBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.StructureBlockEditScreen;
import net.minecraft.util.Mth;
import org.superclient.superClient.client.gui.SuperClientScreen;
import org.superclient.superClient.client.mixin.KeyMappingAccessor;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.EnumSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;

public class GUIMove extends Module {
    public enum Screens {
        GUI,
        INVENTORY,
        BOTH
    }

    private final EnumSetting<Screens> screens = register(
            new EnumSetting<>("GUIs", "Which GUIs to move in", Screens.INVENTORY)
    );
    public final BooleanSetting jump = register(
            new BooleanSetting("Jump", "Allows you to jump while in GUIs", true)
    );
    public final BooleanSetting sneak = register(
            new BooleanSetting("Sneak", "Allows you to sneak while in GUIs", true)
    );
    public final BooleanSetting sprint = register(
            new BooleanSetting("Sprint", "Allows you to sprint while in GUIs", true)
    );
    private final BooleanSetting arrowsRotate = register(
            new BooleanSetting("Arrows Rotate", "Allows arrow keys to rotate while in GUIs", true)
    );
    private final SliderSetting rotateSpeed = register(
            new SliderSetting("Rotate Speed", "Rotation speed while in GUIs", 4.0f, 0.0f, 20.0f, 0.5f)
    );

    private boolean wasSkipped = true;

    public GUIMove() {
        super("GUIMove", "Allows you to perform various actions while in GUIs", Category.MOVEMENT);
        jump.onChange(value -> {
            if (isEnabled() && !value && mc.options != null) mc.options.keyJump.setDown(false);
        });
        sneak.onChange(value -> {
            if (isEnabled() && !value && mc.options != null) mc.options.keyShift.setDown(false);
        });
        sprint.onChange(value -> {
            if (isEnabled() && !value && mc.options != null) mc.options.keySprint.setDown(false);
        });
    }

    @Override
    protected void onEnable() {
        wasSkipped = true;
    }

    @Override
    protected void onDisable() {
        wasSkipped = true;
        unpress();
    }

    private void unpress() {
        if (mc == null || mc.options == null) return;
        mc.options.keyUp.setDown(false);
        mc.options.keyDown.setDown(false);
        mc.options.keyLeft.setDown(false);
        mc.options.keyRight.setDown(false);
        if (jump.getValue()) mc.options.keyJump.setDown(false);
        if (sneak.getValue()) mc.options.keyShift.setDown(false);
        if (sprint.getValue()) mc.options.keySprint.setDown(false);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.options == null || mc.getWindow() == null) return;
        if (checkSkip()) return;

        com.mojang.blaze3d.platform.Window window = mc.getWindow();
        press(mc.options.keyUp, window);
        press(mc.options.keyDown, window);
        press(mc.options.keyLeft, window);
        press(mc.options.keyRight, window);
        if (jump.getValue()) press(mc.options.keyJump, window);
        if (sneak.getValue()) press(mc.options.keyShift, window);
        if (sprint.getValue()) press(mc.options.keySprint, window);

        if (arrowsRotate.getValue()) {
            float rotationDelta = rotateSpeed.getValue();
            float yaw = mc.player.getYRot();
            float pitch = mc.player.getXRot();

            if (InputConstants.isKeyDown(window, InputConstants.KEY_LEFT)) yaw -= rotationDelta;
            if (InputConstants.isKeyDown(window, InputConstants.KEY_RIGHT)) yaw += rotationDelta;
            if (InputConstants.isKeyDown(window, InputConstants.KEY_UP)) pitch -= rotationDelta;
            if (InputConstants.isKeyDown(window, InputConstants.KEY_DOWN)) pitch += rotationDelta;

            pitch = Mth.clamp(pitch, -90.0f, 90.0f);
            mc.player.setYRot(yaw);
            mc.player.setXRot(pitch);
        }
    }

    private void press(KeyMapping bind, com.mojang.blaze3d.platform.Window window) {
        int key = ((KeyMappingAccessor) bind).superclient$getKey().getValue();
        if (key < 0) return;
        bind.setDown(InputConstants.isKeyDown(window, key));
    }

    private boolean checkSkip() {
        if (skip()) {
            if (!wasSkipped) {
                wasSkipped = true;
                unpress();
            }
            return true;
        }
        wasSkipped = false;
        return false;
    }

    public boolean skip() {
        return mc == null || mc.screen == null || skip(mc.screen);
    }

    public boolean skip(Screen screen) {
        if (screen == null) return true;
        if (screen instanceof ChatScreen
                || screen instanceof AbstractSignEditScreen
                || screen instanceof AnvilScreen
                || screen instanceof AbstractCommandBlockEditScreen
                || screen instanceof StructureBlockEditScreen) return true;
        if (screen instanceof CreativeModeInventoryScreen && screen.getFocused() instanceof EditBox) return true;
        if (screen.getFocused() instanceof EditBox editBox && editBox.canConsumeInput()) return true;

        boolean customGui = screen instanceof SuperClientScreen;
        boolean inventory = screen instanceof AbstractContainerScreen<?>;
        return switch (screens.getValue()) {
            case GUI -> !customGui;
            case INVENTORY -> !inventory;
            case BOTH -> !(customGui || inventory);
        };
    }

    public boolean disableSpace() {
        return isEnabled() && jump.getValue() && mc.options != null && mc.options.keyJump.isDefault() && !skip();
    }

    public boolean disableArrows() {
        return isEnabled() && arrowsRotate.getValue() && !skip();
    }
}
