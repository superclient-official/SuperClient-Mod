package org.superclient.superClient.client.modules.settings;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
public class MultiSelectSetting<T> extends ModuleSetting<Set<T>> {
    private final List<T> options;
    private final Function<T, String> labeler;
    public MultiSelectSetting(String name, String description, Collection<T> options,
                              Function<T, String> labeler, Collection<T> defaults) {
        super(name, description, new LinkedHashSet<>(defaults));
        this.options = List.copyOf(options);
        this.labeler = labeler;
    }
    public List<T> getOptions() { return options; }
    public String getLabel(T option) { return labeler.apply(option); }
    public boolean isSelected(T option) {
        Set<T> selected = getValue();
        return selected != null && selected.contains(option);
    }
    public void toggle(T option) {
        Set<T> next = new LinkedHashSet<>(getValue());
        if (!next.remove(option)) next.add(option);
        setValue(next);
    }
    @Override
    public void setValue(Set<T> value) {
        super.setValue(new LinkedHashSet<>(value));
    }
    @Override
    public String getDisplayValue() {
        Set<T> selected = getValue();
        if (selected == null || selected.isEmpty()) return "None";
        return selected.stream().map(labeler).collect(Collectors.joining(", "));
    }
}
