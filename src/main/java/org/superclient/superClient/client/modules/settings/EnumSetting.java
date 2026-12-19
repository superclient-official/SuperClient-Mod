package org.superclient.superClient.client.modules.settings;
public class EnumSetting<E extends Enum<E>> extends ModuleSetting<E> {
    private final E[] values;
    public EnumSetting(String name, String description, E defaultValue) {
        super(name, description, defaultValue);
        this.values = defaultValue.getDeclaringClass().getEnumConstants();
    }
    public void cycle() {
        int next = (getValue().ordinal() + 1) % values.length;
        setValue(values[next]);
    }
    public void cyclePrevious() {
        int prev = (getValue().ordinal() - 1 + values.length) % values.length;
        setValue(values[prev]);
    }
    public E[] getValues() {
        return values;
    }
    @Override
    public String getDisplayValue() {
        return getValue().name();
    }
}
