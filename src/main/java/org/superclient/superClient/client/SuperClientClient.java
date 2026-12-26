package org.superclient.superClient.client;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.superclient.superClient.client.api.SuperClientAPI;
import org.superclient.superClient.client.api.SuperClientEntrypoint;
import org.superclient.superClient.client.commands.ClientCommandRegistrar;
import org.superclient.superClient.client.gui.ColorPickerWindow;
import org.superclient.superClient.client.gui.EntityColorWindow;
import org.superclient.superClient.client.gui.ModuleSettingsWindow;
import org.superclient.superClient.client.gui.MultiSelectWindow;
import org.superclient.superClient.client.gui.SocialsWindow;
import org.superclient.superClient.client.gui.SuperClientScreen;
import org.superclient.superClient.client.managers.CommandManager;
import org.superclient.superClient.client.managers.ConfigManager;
import org.superclient.superClient.client.managers.ModuleManager;
import org.superclient.superClient.client.managers.NotificationManager;
import org.superclient.superClient.client.managers.ScreenManager;
import org.superclient.superClient.client.managers.TrustedManager;
import org.superclient.superClient.client.managers.WindowManager;
import org.superclient.superClient.client.modules.movement.AirJump;
import org.superclient.superClient.client.modules.utility.AirPlace;
import org.superclient.superClient.client.modules.visual.ArmorHUD;
import org.superclient.superClient.client.modules.utility.AutoClicker;
import org.superclient.superClient.client.modules.utility.AutoEat;
import org.superclient.superClient.client.modules.movement.AutoJump;
import org.superclient.superClient.client.modules.utility.AutoReconnect;
import org.superclient.superClient.client.modules.utility.AutoRespawn;
import org.superclient.superClient.client.modules.movement.AutoSprint;
import org.superclient.superClient.client.modules.utility.AutoTool;
import org.superclient.superClient.client.modules.combat.AutoTotem;
import org.superclient.superClient.client.modules.movement.Blink;
import org.superclient.superClient.client.modules.utility.ChestSwap;
import org.superclient.superClient.client.modules.movement.ClickTP;
import org.superclient.superClient.client.modules.utility.Coordinates;
import org.superclient.superClient.client.modules.utility.DiscordPresence;
import org.superclient.superClient.client.modules.visual.ESP;
import org.superclient.superClient.client.modules.movement.FastClimb;
import org.superclient.superClient.client.modules.utility.FastUse;
import org.superclient.superClient.client.modules.movement.Flight;
import org.superclient.superClient.client.modules.movement.GUIMove;
import org.superclient.superClient.client.modules.movement.Jesus;
import org.superclient.superClient.client.modules.Module;
import org.superclient.superClient.client.modules.utility.NameProtect;
import org.superclient.superClient.client.modules.movement.NoSlow;
import org.superclient.superClient.client.modules.movement.Parkour;
import org.superclient.superClient.client.modules.utility.Reach;
import org.superclient.superClient.client.modules.movement.SafeWalk;
import org.superclient.superClient.client.modules.movement.Scaffold;
import org.superclient.superClient.client.modules.utility.SpeedMine;
import org.superclient.superClient.client.modules.movement.Spider;
import org.superclient.superClient.client.modules.utility.Fullbright;
import org.superclient.superClient.client.modules.visual.Nametags;
import org.superclient.superClient.client.modules.movement.NoFall;
import org.superclient.superClient.client.modules.visual.Tracers;
import org.superclient.superClient.client.modules.visual.Trajectories;
import org.superclient.superClient.client.modules.combat.AnchorAura;
import org.superclient.superClient.client.modules.combat.AttributeSwap;
import org.superclient.superClient.client.modules.combat.AutoArmor;
import org.superclient.superClient.client.modules.combat.AutoEXP;
import org.superclient.superClient.client.modules.combat.AutoWeapon;
import org.superclient.superClient.client.modules.combat.AutoWeb;
import org.superclient.superClient.client.modules.combat.BowAimbot;
import org.superclient.superClient.client.modules.combat.BowSpam;
import org.superclient.superClient.client.modules.combat.Criticals;
import org.superclient.superClient.client.modules.combat.CrystalAura;
import org.superclient.superClient.client.modules.combat.Hitboxes;
import org.superclient.superClient.client.modules.combat.KillAura;
import org.superclient.superClient.client.modules.combat.Offhand;
import org.superclient.superClient.client.modules.combat.Surround;
import org.superclient.superClient.client.modules.utility.BookBot;
import org.superclient.superClient.client.modules.utility.InventoryTweaks;
import org.superclient.superClient.client.modules.utility.MessageAura;
import org.superclient.superClient.client.modules.utility.Notebot;
import org.superclient.superClient.client.modules.utility.Notifier;
import org.superclient.superClient.client.modules.utility.Nuker;
import org.superclient.superClient.client.modules.utility.PacketCanceller;
import org.superclient.superClient.client.modules.utility.PacketLogger;
import org.superclient.superClient.client.modules.utility.ServerSpoof;
import org.superclient.superClient.client.modules.utility.SoundBlocker;
import org.superclient.superClient.client.modules.utility.Spam;
import org.superclient.superClient.client.util.Debug;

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
    @Override
    public void onInitializeClient() {
        NotificationManager.registerSounds();
        ModuleManager.register(new ESP());
        ModuleManager.register(new Tracers());
        ModuleManager.register(new Nametags());
        ModuleManager.register(new Fullbright());
        ModuleManager.register(new NoFall());
        ModuleManager.register(new AutoSprint());
        ModuleManager.register(new Coordinates());
        ModuleManager.register(new ArmorHUD());
        ModuleManager.register(new AutoJump());
        ModuleManager.register(new AutoTool());
        ModuleManager.register(new AutoEat());
        ModuleManager.register(new AutoRespawn());
        ModuleManager.register(new AutoTotem());
        ModuleManager.register(new Trajectories());
        ModuleManager.register(new AutoReconnect());
        ModuleManager.register(new DiscordPresence());
        ModuleManager.register(new AutoClicker());
        ModuleManager.register(new AirPlace());
        ModuleManager.register(new ChestSwap());
        ModuleManager.register(new AirJump());
        ModuleManager.register(new Blink());
        ModuleManager.register(new ClickTP());
        ModuleManager.register(new FastClimb());
        ModuleManager.register(new Flight());
        ModuleManager.register(new GUIMove());
        ModuleManager.register(new Jesus());
        ModuleManager.register(new NoSlow());
        ModuleManager.register(new Parkour());
        ModuleManager.register(new SafeWalk());
        ModuleManager.register(new Scaffold());
        ModuleManager.register(new Spider());
        ModuleManager.register(new FastUse());
        ModuleManager.register(new NameProtect());
        ModuleManager.register(new Reach());
        ModuleManager.register(new SpeedMine());

        // Combat
        ModuleManager.register(new AnchorAura());
        ModuleManager.register(new AttributeSwap());
        ModuleManager.register(new AutoArmor());
        ModuleManager.register(new AutoEXP());
        ModuleManager.register(new AutoWeapon());
        ModuleManager.register(new AutoWeb());
        ModuleManager.register(new BowAimbot());
        ModuleManager.register(new BowSpam());
        ModuleManager.register(new Criticals());
        ModuleManager.register(new CrystalAura());
        ModuleManager.register(new Hitboxes());
        ModuleManager.register(new KillAura());
        ModuleManager.register(new Offhand());
        ModuleManager.register(new Surround());

        // Utility
        ModuleManager.register(new Nuker());
        ModuleManager.register(new InventoryTweaks());
        ModuleManager.register(new BookBot());
        ModuleManager.register(new MessageAura());
        ModuleManager.register(new Notebot());
        ModuleManager.register(new Notifier());
        ModuleManager.register(new PacketCanceller());
        ModuleManager.register(new PacketLogger());
        ModuleManager.register(new ServerSpoof());
        ModuleManager.register(new SoundBlocker());
        ModuleManager.register(new Spam());

        ConfigManager.load();
        TrustedManager.init();

        CommandManager.registerDefaults();
        ClientCommandRegistrar.register();

        Debug.log("Starting SuperClient v{} (Minecraft {})", getVersion(), FabricLoader.getInstance()
                .getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown"));
        Debug.log("Registered {} modules", ModuleManager.getModules().size());
        for (Module module : ModuleManager.getModules()) {
            Debug.log("  module '{}' [{}] enabled={}", module.getName(),
                    module.getCategory() == null ? "?" : module.getCategory().getName(), module.isEnabled());
        }

        WindowManager.register(new SocialsWindow());
        WindowManager.register(new ModuleSettingsWindow());
        WindowManager.register(new EntityColorWindow());
        WindowManager.register(new ColorPickerWindow());
        WindowManager.register(new MultiSelectWindow());

        ScreenManager.register(ScreenManager.MAIN, SuperClientScreen::new);

        ClientTickEvents.END_CLIENT_TICK.register(client -> ModuleManager.onTick());
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath(MOD_ID, "module_esp"),
                (graphics, tracker) -> ModuleManager.onHudRender(graphics, tracker.getGameTimeDeltaPartialTick(false)));
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath(MOD_ID, "toggle_messages"),
                (graphics, tracker) -> NotificationManager.renderOverlay(graphics));
        loadExternalEntrypoints();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            Debug.log("Client stopping: saving config and disabling modules");
            ConfigManager.save();
            for (Module module : ModuleManager.getModules()) {
                if (module.isEnabled()) {
                    Debug.log("Disabling module '{}'", module.getName());
                }
                module.setEnabled(false);
            }
            Debug.log("Shutdown complete");
        });
        Debug.log("Initialization complete");
    }
    private static void loadExternalEntrypoints() {
        SuperClientAPI api = SuperClientAPI.get();
        for (EntrypointContainer<SuperClientEntrypoint> container
                : FabricLoader.getInstance().getEntrypointContainers(ENTRYPOINT_KEY, SuperClientEntrypoint.class)) {
            String modId = container.getProvider().getMetadata().getId();
            try {
                container.getEntrypoint().onInitializeSuperClient(api);
                Debug.log("Loaded SuperClient integration from {}", modId);
            } catch (Throwable t) {
                Debug.error("Failed to load SuperClient integration from " + modId, t);
            }
        }
    }
}
