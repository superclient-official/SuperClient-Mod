package org.superclient.superClient.client.modules.utility;

import org.superclient.superClient.client.modules.Module;

import org.superclient.superClient.client.modules.settings.BooleanSetting;
import org.superclient.superClient.client.modules.settings.StringSetting;

public class NameProtect extends Module {
    private final BooleanSetting nameProtect = register(
            new BooleanSetting("Name Protect", "Hides your name client-side", true)
    );
    private final StringSetting name = register(
            new StringSetting("Name", "Name to be replaced with", "Player")
    );
    private final BooleanSetting skinProtect = register(
            new BooleanSetting("Skin Protect", "Make players become Steves", true)
    );

    private String username = "";

    public NameProtect() {
        super("NameProtect", "Hide player names and skins", Category.UTILITY);
    }

    @Override
    protected void onEnable() {
        if (mc.getUser() != null) {
            username = mc.getUser().getName();
        }
    }

    public String replaceName(String string) {
        if (string != null && isEnabled() && nameProtect.getValue() && !username.isEmpty()) {
            return string.replace(username, name.getValue());
        }
        return string;
    }

    public String getName(String original) {
        if (isEnabled() && nameProtect.getValue() && !name.getValue().isEmpty()) {
            return name.getValue();
        }
        return original;
    }

    public boolean skinProtect() {
        return isEnabled() && skinProtect.getValue();
    }
}
