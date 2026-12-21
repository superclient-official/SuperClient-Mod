package org.superclient.superClient.client.modules.settings;
import org.lwjgl.glfw.GLFW;
public class KeySetting extends ModuleSetting<Integer> {
    private boolean listening = false;
    public KeySetting(String name, String description, int defaultKeyCode) {
        super(name, description, defaultKeyCode);
    }
    public KeySetting(String name, String description) {
        this(name, description, GLFW.GLFW_KEY_UNKNOWN);
    }
    public boolean isListening() { return listening; }
    public void startListening() { listening = true; }
    public void stopListening() { listening = false; }
    public void onKeyInput(int keyCode) {
        if (!listening) return;
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            setValue(GLFW.GLFW_KEY_UNKNOWN);
        } else {
            setValue(keyCode);
        }
        listening = false;
    }
    public boolean isBound() {
        return getValue() != GLFW.GLFW_KEY_UNKNOWN;
    }
    public static final int MOUSE_CODE_OFFSET = 2;
    /** Encodes a GLFW mouse button as a bind code (mouse buttons are negative, below GLFW_KEY_UNKNOWN). */
    public static int mouseCode(int button) {
        return -MOUSE_CODE_OFFSET - button;
    }
    public static boolean isMouseCode(int code) {
        return code <= -MOUSE_CODE_OFFSET;
    }
    public static int mouseButton(int code) {
        return -MOUSE_CODE_OFFSET - code;
    }
    public static String keyName(int keyCode) {
        if (keyCode == GLFW.GLFW_KEY_UNKNOWN) return "None";
        if (isMouseCode(keyCode)) {
            int button = mouseButton(keyCode);
            return switch (button) {
                case GLFW.GLFW_MOUSE_BUTTON_LEFT -> "Mouse Left";
                case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> "Mouse Right";
                case GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> "Mouse Middle";
                default -> "Mouse " + (button + 1);
            };
        }
        String special = switch (keyCode) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "Right Shift";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "Left Shift";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "Left Ctrl";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "Right Ctrl";
            case GLFW.GLFW_KEY_LEFT_ALT -> "Left Alt";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "Right Alt";
            case GLFW.GLFW_KEY_SPACE -> "Space";
            case GLFW.GLFW_KEY_TAB -> "Tab";
            case GLFW.GLFW_KEY_CAPS_LOCK -> "Caps Lock";
            case GLFW.GLFW_KEY_ENTER -> "Enter";
            case GLFW.GLFW_KEY_BACKSPACE -> "Backspace";
            default -> null;
        };
        if (special != null) return special.toUpperCase();
        String name = GLFW.glfwGetKeyName(keyCode, 0);
        return name != null ? name.toUpperCase() : "Key " + keyCode;
    }
    @Override
    public String getDisplayValue() {
        if (listening) return "...";
        if (!isBound()) return "None";
        return keyName(getValue());
    }
}
