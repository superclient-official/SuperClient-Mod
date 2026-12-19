package org.superclient.superClient.client.modules.settings;
public class SliderSetting extends ModuleSetting<Float> {
    private final float min;
    private final float max;
    private final float step;
    public SliderSetting(String name, String description, float defaultValue, float min, float max, float step) {
        super(name, description, defaultValue);
        this.min = min;
        this.max = max;
        this.step = step;
    }
    public SliderSetting(String name, String description, float defaultValue, float min, float max) {
        this(name, description, defaultValue, min, max, 0.1f);
    }
    @Override
    public void setValue(Float value) {
        super.setValue(Math.max(min, Math.min(max, snapToStep(value))));
    }
    private float snapToStep(float value) {
        return Math.round(value / step) * step;
    }
    public float getMin() { return min; }
    public float getMax() { return max; }
    public float getStep() { return step; }
    public float getPercent() {
        return (getValue() - min) / (max - min);
    }
    @Override
    public String getDisplayValue() {
        return String.valueOf(getValue());
    }
}
