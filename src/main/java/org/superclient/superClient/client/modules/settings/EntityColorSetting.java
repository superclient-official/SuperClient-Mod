package org.superclient.superClient.client.modules.settings;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EntityColorSetting extends ModuleSetting<Map<EntityType<?>, Integer>> {
    private static final List<EntityType<?>> ALL_TYPES = BuiltInRegistries.ENTITY_TYPE.stream()
            .sorted((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(
                    a.getDescription().getString(), b.getDescription().getString()))
            .toList();

    public EntityColorSetting(String name, String description) {
        super(name, description, new LinkedHashMap<>());
    }

    public List<EntityType<?>> getOptions() { return ALL_TYPES; }

    public String getLabel(EntityType<?> type) {
        return type.getDescription().getString();
    }

    public static String keyOf(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
    }

    public boolean hasOverride(EntityType<?> type) {
        Map<EntityType<?>, Integer> map = getValue();
        return map != null && map.containsKey(type);
    }

    public int getColor(EntityType<?> type, int fallback) {
        Map<EntityType<?>, Integer> map = getValue();
        if (map == null) return fallback;
        Integer color = map.get(type);
        return color != null ? color : fallback;
    }

    public void setColor(EntityType<?> type, int color) {
        Map<EntityType<?>, Integer> next = new LinkedHashMap<>(getValue());
        next.put(type, color);
        setValue(next);
    }

    public void removeColor(EntityType<?> type) {
        Map<EntityType<?>, Integer> current = getValue();
        if (current == null || !current.containsKey(type)) return;
        Map<EntityType<?>, Integer> next = new LinkedHashMap<>(current);
        next.remove(type);
        setValue(next);
    }

    public void clearColors() {
        setValue(new LinkedHashMap<>());
    }

    @Override
    public void setValue(Map<EntityType<?>, Integer> value) {
        super.setValue(value == null ? new LinkedHashMap<>() : new LinkedHashMap<>(value));
    }

    @Override
    public String getDisplayValue() {
        Map<EntityType<?>, Integer> map = getValue();
        if (map == null || map.isEmpty()) return "Default";
        return map.size() + " custom";
    }
}
