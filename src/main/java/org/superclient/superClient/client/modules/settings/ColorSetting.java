package org.superclient.superClient.client.modules.settings;
public class ColorSetting extends ModuleSetting<Integer> {
    public ColorSetting(String name, String description, int defaultArgb) {
        super(name, description, defaultArgb);
    }
    public int getAlpha() { return (getValue() >> 24) & 0xFF; }
    public int getRed() { return (getValue() >> 16) & 0xFF; }
    public int getGreen() { return (getValue() >> 8) & 0xFF; }
    public int getBlue() { return getValue() & 0xFF; }
    public void setRGBA(int r, int g, int b, int a) {
        setValue(((a & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF));
    }
    public void setRGB(int r, int g, int b) {
        setRGBA(r, g, b, getAlpha());
    }
    public void setAlpha(int a) {
        setRGBA(getRed(), getGreen(), getBlue(), a);
    }
    public void setRed(int r) {
        setRGBA(r, getGreen(), getBlue(), getAlpha());
    }
    public void setGreen(int g) {
        setRGBA(getRed(), g, getBlue(), getAlpha());
    }
    public void setBlue(int b) {
        setRGBA(getRed(), getGreen(), b, getAlpha());
    }
    @Override
    public String getDisplayValue() {
        return String.format("#%08X", getValue());
    }
}
