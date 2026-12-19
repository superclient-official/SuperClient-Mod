package org.superclient.superClient.client.modules.settings;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import java.util.List;
public class EntitySelectorSetting extends MultiSelectSetting<EntityType<?>> {
    private static final List<EntityType<?>> ALL_TYPES = BuiltInRegistries.ENTITY_TYPE.stream().toList();
    @SafeVarargs
    public EntitySelectorSetting(String name, String description, EntityType<?>... defaults) {
        super(name, description, ALL_TYPES, type -> type.getDescription().getString(), List.of(defaults));
    }
}
