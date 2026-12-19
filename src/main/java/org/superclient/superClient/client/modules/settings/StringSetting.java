package org.superclient.superClient.client.modules.settings;
public class StringSetting extends ModuleSetting<String> {
    public StringSetting(String name, String description, String defaultValue) {
        super(name, description, defaultValue == null ? "" : defaultValue);
    }
    @Override
    public void setValue(String value) {
        super.setValue(value == null ? "" : value);
    }
    @Override
    public String getDisplayValue() {
        String value = getValue();
        return value == null || value.isEmpty() ? "..." : value;
    }
}
