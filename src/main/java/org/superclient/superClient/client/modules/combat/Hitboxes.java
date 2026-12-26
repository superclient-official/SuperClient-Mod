package org.superclient.superClient.client.modules.combat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.EntitySelectorSetting;
import org.superclient.superClient.client.modules.settings.SliderSetting;
import org.superclient.superClient.client.util.CombatUtil;

public class Hitboxes extends Module {
    private final EntitySelectorSetting entities = register(
            new EntitySelectorSetting("Entities", "Entities whose hitbox should be expanded", EntityType.PLAYER)
    );
    private final SliderSetting expand = register(
            new SliderSetting("Expand", "How much to expand the selected entity hitboxes", 0.2f, 0.0f, 1.0f, 0.01f)
    );
    private final BooleanSetting onlyOnWeapon = register(
            new BooleanSetting("Only On Weapon", "Only expand hitboxes while holding a weapon", false)
    );

    public Hitboxes() {
        super("Hitboxes", "Expands the hitboxes of selected entities", Category.COMBAT);
    }

    /** Returns the hitbox inflation for the given entity, or 0 if it should not be expanded. */
    public double getEntityValue(Entity entity) {
        if (!isEnabled() || entity == null || mc.player == null) return 0.0;
        if (entity == mc.player) return 0.0;
        if (!entities.isSelected(entity.getType())) return 0.0;
        if (onlyOnWeapon.getValue() && !CombatUtil.isWeapon(mc.player.getMainHandItem())) return 0.0;
        return expand.getValue();
    }
}
