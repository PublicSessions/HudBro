package com.ciallo;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.ciallo.command.CommandManager;
import com.ciallo.config.HudConfig;
import com.ciallo.config.GlobalConfig;
import com.ciallo.gui.HudDragManager;
import com.ciallo.gui.HudEditorScreen;
import com.ciallo.gui.HudMainScreen;
import com.ciallo.gui.HudSettingsScreen;
import com.ciallo.module.Module;
import com.ciallo.module.ModuleManager;
import com.ciallo.module.ModuleScanner;
import com.ciallo.module.client.HudEditor;
import com.ciallo.module.hud.AbstractHudModule;
import com.ciallo.util.MC;
import com.ciallo.util.KeyBinds;
import com.ciallo.module.hud.ArmorHud;
import com.ciallo.module.hud.BrandHud;
import com.ciallo.module.hud.CoordsHud;
import com.ciallo.module.hud.FPS;
import com.ciallo.module.hud.IPHud;
import com.ciallo.module.hud.InventoryViewer;
import com.ciallo.module.hud.KeystrokesHud;
import com.ciallo.module.hud.ComboHud;
import com.ciallo.module.hud.CpsHud;
import com.ciallo.module.hud.DamageHud;
import com.ciallo.module.hud.InGameTime;
import com.ciallo.module.hud.MovementHud;
import com.ciallo.module.hud.Ping;
import com.ciallo.module.hud.PlayerModel;
import com.ciallo.module.hud.PotionEffectsHud;
import com.ciallo.module.hud.ReachHud;
import com.ciallo.module.hud.SpeedHud;
import com.ciallo.module.hud.TimeHud;
import com.ciallo.module.hud.TPSHud;
import com.ciallo.module.hud.TntHud;
import com.ciallo.module.hud.SprintHud;
import com.ciallo.module.hud.SneakHud;
import com.ciallo.module.render.Chams;
import com.ciallo.module.render.Nick;
import com.ciallo.module.render.PopChams;
import com.ciallo.module.render.NoRender;
import com.ciallo.module.render.ParrotPet;
import com.ciallo.module.render.FreeLook;
import com.ciallo.module.render.TotemParticle;
import com.ciallo.module.render.ViewModel;
import com.ciallo.module.hud.TotemHud;
import com.ciallo.module.render.Chams;

public class HudBro implements ClientModInitializer {
    public static final String MOD_ID = "hudbro";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    /**
     * A screen requested by a command or a key bind. It is opened on the next client tick, after the
     * chat screen (or whatever handled the input) has had its chance to close itself.
     */
    private static Screen pendingScreen = null;
    private static boolean keyConflictsChecked = false;

    public static void openScreen(Screen screen) {
        pendingScreen = screen;
    }

    public static void openSettingsScreen(Module module) {
        pendingScreen = new HudSettingsScreen(module);
    }

    @Override
    public void onInitializeClient() {
        try {
            Class.forName("net.minecraft.client.gui.screens.Screen");
        } catch (ClassNotFoundException e) {
            LOGGER.error("Failed to pre-load Screen class", e);
        }

        ModuleManager manager = ModuleManager.INSTANCE;

        // Register key bindings before the game options are built.
        KeyBinds.init();

        manager.register(new HudEditor());
        manager.register(new TotemHud());
        manager.register(new CoordsHud());
        manager.register(new ArmorHud());
        manager.register(new FPS());
        manager.register(new InventoryViewer());
        manager.register(new Ping());
        manager.register(new PlayerModel());
        manager.register(new TPSHud());
        manager.register(new IPHud());
        manager.register(new TimeHud());
        manager.register(new SpeedHud());
        manager.register(new BrandHud());
        manager.register(new KeystrokesHud());
        manager.register(new PotionEffectsHud());
        manager.register(new MovementHud());
        manager.register(new InGameTime());
        manager.register(new CpsHud());
        manager.register(new DamageHud());
        manager.register(new ComboHud());
        manager.register(new ReachHud());
        manager.register(new TntHud());
        manager.register(new SprintHud());
        manager.register(new SneakHud());
        manager.register(new Nick());
        manager.register(new Chams());
        manager.register(new PopChams());
        manager.register(new ViewModel());
        manager.register(new TotemParticle());
        manager.register(new NoRender());
        manager.register(new ParrotPet());
        manager.register(new FreeLook());

        // Picks up every module class that is not registered above, so newly added HUDs appear in the
        // editor without touching this file. Has to run before the configs are read.
        ModuleScanner.discover(manager);

        HudConfig.load();
        GlobalConfig.load();

        CommandManager.registerCommands();

        // Fires on every normal way out of the game, including the window close button.
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> saveConfigs());

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (player == MC.getMc().player && world.isClientSide()) {
                ReachHud.onAttack(player, entity);
                if (entity != null) {
                    ComboHud.onHit();
                }
            }
            return InteractionResult.PASS;
        });

        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(MOD_ID, "hud"),
                (context, deltaTracker) -> {
                    for (AbstractHudModule hud : manager.getHudModules()) {
                        if (hud.isEnabled()) {
                            hud.render(context, deltaTracker.getGameTimeDeltaTicks());
                        }
                    }
                    HudDragManager.getInstance().renderHoverHighlight(context);
                    HudDragManager.getInstance().update();
                    HudDragManager.getInstance().renderAlignmentLines(context);
                }
        );

        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (FreeLook.INSTANCE != null) {
                FreeLook.INSTANCE.startTick();
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Commands run from inside the chat screen. ChatScreen closes itself right after a
            // command returns, so opening a screen directly from the command would be undone
            // immediately; open queued screens here, on the following tick.
            Screen queued = pendingScreen;
            if (queued != null) {
                pendingScreen = null;
                if (client.player != null) {
                    client.gui.setScreen(queued);
                }
            }
            migrateConflictingEditorKey(client);
            if (Chams.INSTANCE != null && Chams.INSTANCE.isEnabled()) {
                Chams.INSTANCE.onTick();
            }
            if (PopChams.INSTANCE != null) {
                PopChams.INSTANCE.onTick();
            }
            Module sprint = manager.getModuleByName("Sprint");
            if (sprint instanceof SprintHud sh && sh.isEnabled()) {
                sh.onTick();
            }
            Module sneak = manager.getModuleByName("Sneak");
            if (sneak instanceof SneakHud sn && sn.isEnabled()) {
                sn.onTick();
            }
            while (KeyBinds.OPEN_MENU.consumeClick()) {
                if (client.gui.screen() == null && client.player != null) {
                    openScreen(new HudMainScreen());
                }
            }
            while (KeyBinds.OPEN_EDITOR.consumeClick()) {
                if (client.gui.screen() == null && client.player != null) {
                    openScreen(new HudEditorScreen());
                }
            }
            while (KeyBinds.TOGGLE_SPRINT.consumeClick()) {
                if (client.gui.screen() == null && client.player != null) {
                    toggleModule(manager, "Sprint");
                }
            }
            while (KeyBinds.TOGGLE_SNEAK.consumeClick()) {
                if (client.gui.screen() == null && client.player != null) {
                    toggleModule(manager, "Sneak");
                }
            }
            // FreeLook reads the key binds itself, so it must not be drained here.
            if (FreeLook.INSTANCE != null) {
                FreeLook.INSTANCE.onTick(client);
            }
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (FreeLook.INSTANCE != null) {
                FreeLook.INSTANCE.onServerJoined();
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            if (FreeLook.INSTANCE != null) {
                FreeLook.INSTANCE.onServerLeft();
            }
        });

        Runtime.getRuntime().addShutdownHook(new Thread(() -> saveConfigs(), "hudbro-config-save"));
        LOGGER.info("HudBro initialized!");
    }

    private static void toggleModule(ModuleManager manager, String name) {
        Module module = manager.getModuleByName(name);
        if (module == null) {
            return;
        }
        module.toggle();
        HudConfig.save();
        var player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendSystemMessage(Component.literal(name + ": " + (module.isEnabled() ? "ON" : "OFF")));
        }
    }

    /**
     * Right Shift is the historical default for the HUD editor, but some other mods (for example
     * BBS) use it as well. When another key binding already owns the editor key, the key press is
     * won by whichever handler runs first, so HudBro silently never opens. Move the default out of
     * the way once, but never touch a key the player chose explicitly.
     */
    private static void migrateConflictingEditorKey(Minecraft client) {
        if (keyConflictsChecked) {
            return;
        }
        Options options = client.options;
        if (options == null) {
            return;
        }
        keyConflictsChecked = true;

        KeyMapping editor = KeyBinds.OPEN_EDITOR;
        String current = editor.saveString();
        boolean untouchedDefault = current.equals(editor.getDefaultKey().getName())
                || current.equals(KeyBinds.LEGACY_OPEN_EDITOR_KEY);
        if (!untouchedDefault || !hasKeyConflict(options, editor, current)) {
            return;
        }

        for (int candidate : KeyBinds.EDITOR_FALLBACK_KEYS) {
            InputConstants.Key key = InputConstants.Type.KEYBOARD.getOrCreate(candidate);
            if (key.getName().equals(current) || hasKeyConflict(options, editor, key.getName())) {
                continue;
            }
            editor.setKey(key);
            KeyMapping.resetMapping();
            options.save();
            LOGGER.info("HudBro: {} is already used by another mod, rebinding the HUD editor to {}",
                    current, key.getName());
            var player = client.player;
            if (player != null) {
                String oldName = InputConstants.getKey(current).getDisplayName().getString();
                player.sendSystemMessage(Component.literal("HudBro: " + oldName
                        + " is already used by another mod; HUD Editor is now bound to "
                        + key.getDisplayName().getString() + " (Options > Controls > HudBro)."));
            }
            return;
        }
        LOGGER.warn("HudBro: no free key found for the HUD editor, please bind one in Options > Controls > HudBro");
    }

    /** Whether any normal key mapping other than {@code self} uses the given key name. */
    private static boolean hasKeyConflict(Options options, KeyMapping self, String keyName) {
        for (KeyMapping other : options.keyMappings) {
            if (other == self || other.isUnbound()) {
                continue;
            }
            // Debug keys are only active while the debug modifier is held, so they do not conflict.
            if (other.getCategory() == KeyMapping.Category.DEBUG) {
                continue;
            }
            if (other.saveString().equals(keyName)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Writes both config files. Called while the client shuts down and from a JVM shutdown hook, so a
     * config is stored on every way out of the game.
     */
    public static void saveConfigs() {
        HudConfig.save();
        GlobalConfig.save();
    }
}
