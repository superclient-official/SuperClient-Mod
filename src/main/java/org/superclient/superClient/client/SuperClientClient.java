package org.superclient.superClient.client;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.superclient.superClient.client.api.SuperClientAPI;
import org.superclient.superClient.client.api.SuperClientEntrypoint;
import org.superclient.superClient.client.gui.ColorPickerWindow;
import org.superclient.superClient.client.gui.ModuleSettingsWindow;
import org.superclient.superClient.client.gui.MultiSelectWindow;
import org.superclient.superClient.client.gui.SocialsWindow;
import org.superclient.superClient.client.gui.SuperClientScreen;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.managers.ScreenManager;
import org.superclient.superClient.client.managers.WindowManager;
import org.superclient.superClient.client.modules.ESP;
import org.superclient.superClient.client.modules.Tracers;

public class SuperClientClient implements ClientModInitializer {
    public static final String MOD_ID = "superclient";
    public static final String MOD_NAME = "SuperClient";
    public static final String MOD_CONTAINER_ID = "super-client";
    public static final String ENTRYPOINT_KEY = "superclient";
    private static int openGuiKey = GLFW.GLFW_KEY_RIGHT_SHIFT;
    public static String getVersion() {
        return FabricLoader.getInstance().getModContainer(MOD_CONTAINER_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("dev");
    }
    public static int getOpenGuiKey() {
        return openGuiKey;
    }
    public static void setOpenGuiKey(int keyCode) {
        openGuiKey = keyCode;
    }
    public static final Component PREFIX = Component.literal("[SuperClient] ");
    private static final Logger LOG = LoggerFactory.getLogger(MOD_NAME);
    @Override
    public void onInitializeClient() {
        LOG.info(PREFIX.getString() + "Initialized successfully!");
        ModuleManager.register(new ESP());
        ModuleManager.register(new Tracers());

        WindowManager.register(new SocialsWindow());
        WindowManager.register(new ModuleSettingsWindow());
        WindowManager.register(new ColorPickerWindow());
        WindowManager.register(new MultiSelectWindow());

        ScreenManager.register(ScreenManager.MAIN, SuperClientScreen::new);

        ClientTickEvents.END_CLIENT_TICK.register(client -> ModuleManager.onTick());
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath(MOD_ID, "module_esp"),
                (graphics, tracker) -> ModuleManager.onHudRender(graphics, tracker.getGameTimeDeltaPartialTick(false)));
        loadExternalEntrypoints();
        LOG.info(PREFIX + "Loaded " + ModuleManager.getModules().size() + " modules.");
    }
    private static void loadExternalEntrypoints() {
        SuperClientAPI api = SuperClientAPI.get();
        for (EntrypointContainer<SuperClientEntrypoint> container
                : FabricLoader.getInstance().getEntrypointContainers(ENTRYPOINT_KEY, SuperClientEntrypoint.class)) {
            String modId = container.getProvider().getMetadata().getId();
            try {
                container.getEntrypoint().onInitializeSuperClient(api);
                LOG.info(PREFIX + "Loaded SuperClient integration from " + modId);
            } catch (Throwable t) {
                LOG.error(PREFIX + "Failed to load SuperClient integration from " + modId, t);
            }
        }
    }
}
