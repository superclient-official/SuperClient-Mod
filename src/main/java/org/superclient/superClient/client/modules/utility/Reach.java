package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;

import org.superclient.superClient.client.modules.settings.SliderSetting;

public class Reach extends Module {
    private final SliderSetting extraBlockReach = register(
            new SliderSetting("Extra Block Reach", "The distance to add to your block reach", 0.0f, 0.0f, 1.0f, 0.05f)
    );
    private final SliderSetting extraEntityReach = register(
            new SliderSetting("Extra Entity Reach", "The distance to add to your entity reach", 0.0f, 0.0f, 1.0f, 0.05f)
    );

    public Reach() {
        super("Reach", "Gives you super long arms", Category.UTILITY);
    }

    public double blockReach() {
        return isEnabled() ? extraBlockReach.getValue() : 0;
    }

    public double entityReach() {
        return isEnabled() ? extraEntityReach.getValue() : 0;
    }
}
