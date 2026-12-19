package org.superclient.superClient.client.modules.settings;
import java.util.function.Consumer;
public abstract class ModuleSetting<T> {
    private final String name;
    private final String description;
    private T value;
    private Consumer<T> onChange = null;
    protected ModuleSetting(String name, String description,T defaultValue) {
        this.name = name;
        this.description = description;
        this.value = defaultValue;
    }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public T getValue() { return value; }
    public void setValue(T value) {
        this.value = value;
        if (onChange != null) onChange.accept(value);
    }
    public ModuleSetting<T> onChange(Consumer<T> callback) {
        this.onChange = callback;
        return this;
    }
    public boolean isVisible() { return true; }
    public abstract String getDisplayValue();
}
