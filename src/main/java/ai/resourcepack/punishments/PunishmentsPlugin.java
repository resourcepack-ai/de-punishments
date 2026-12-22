package ai.resourcepack.punishments;

import ai.resourcepack.punishments.core.*;
import ai.resourcepack.punishments.core.dialog.DialogHook;
import ai.resourcepack.punishments.core.dialog.Dialogs;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Punishments: warn, mute, kick, temp-ban and ban, from a dialog or a command.
 * The panel needs Dialog Engine (its dialogs ship in this jar); the commands
 * need nothing.
 */
public final class PunishmentsPlugin extends JavaPlugin {

    private Settings settings;
    private Msg msg;
    private Service service;
    private Commands commands;
    private Dialogs dialogs;
    private ai.resourcepack.common.update.UpdateCheck updates;

    /** The SpigotMC resource the update check asks about. */
    static final int SPIGOT_RESOURCE = 139570;
    /** The first Dialog Engine with what the panel needs: installDrawn and setting. */
    static final String DIALOG_ENGINE_MIN = "0.4.1";

    @Override
    public void onLoad() {
        // Asked before the worlds load, so the answer is back for the startup banner.
        if (SPIGOT_RESOURCE > 0) {
            ai.resourcepack.common.update.UpdateCheck.early(this, SPIGOT_RESOURCE);
        }
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        msg = new Msg(this);
        if (updates != null) updates.stop();
        updates = SPIGOT_RESOURCE > 0 ? ai.resourcepack.common.update.UpdateCheck.spigot(this, SPIGOT_RESOURCE)
                .name("Punishments")
                .permission("punishments.update")
                .enabledWhen(() -> getConfig().getBoolean("update-check", true))
                .player((player, update) -> msg.tell(player, "update", Msg.vars().text("latest", update.latest())
                        .text("running", update.running()).raw("url", update.url()),
                        " <dark_gray>·</dark_gray> <#8c9eff><u><click:open_url:'" + ai.resourcepack.common.banner.StartupBanner.DISCORD
                        + "'><hover:show_text:'" + ai.resourcepack.common.banner.StartupBanner.DISCORD + "'>Discord</hover></click></u></#8c9eff>")) : null;
        ai.resourcepack.common.banner.StartupBanner banner = ai.resourcepack.common.banner.StartupBanner.begin(this)
                .name("Punishments")
                .addonOf("Dialog Engine")
                .tagline(Msg.console("tagline"))
                .docs("https://resourcepack.ai/docs/punishments");
        if (updates != null) banner.updates(updates);
        loadSettings();

        Storage storage = new Storage(getConfig().getConfigurationSection("storage") == null
                ? new YamlConfiguration() : getConfig().getConfigurationSection("storage"), getDataFolder());
        try {
            storage.open();
        } catch (Exception e) {
            getLogger().severe(Msg.console("database-not-opened", "error", e.getMessage()));
            getLogger().severe(Msg.console("disabled"));
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        service = new Service(this, storage);
        ai.resourcepack.punishments.api.Punishments.set(new ai.resourcepack.punishments.core.Api(service));
        commands = new Commands(this);
        commands.register();
        getServer().getPluginManager().registerEvents(new Listeners(this), this);

        Plugin engine = getServer().getPluginManager().getPlugin("DialogEngine");
        if (engine != null && engine.isEnabled()) {
            try {
                dialogs = DialogHook.attach(this);
                banner.ok("Panel", Msg.console("panel-ready"));
            } catch (LinkageError | RuntimeException e) {
                getLogger().warning(Msg.console("dialog-engine-unusable", "error", e, "needed", DIALOG_ENGINE_MIN));
                dialogs = null;
            }
        } else {
            banner.ok("Panel", Msg.console("panel-none"));
        }

        if (updates != null) updates.start();
        banner.print();
    }

    @Override
    public void onDisable() {
        if (updates != null) updates.stop();
        if (commands != null) commands.unregister();
        ai.resourcepack.punishments.api.Punishments.set(null);
        if (service != null) service.shutdown();
    }

    private void loadSettings() {
        reloadConfig();
        settings = new Settings(getConfig());
        // A permission nobody declared is granted to every op. A cap or an
        // exemption must be given on purpose, so declare them off for everyone.
        var pm = getServer().getPluginManager();
        java.util.List<String> offByDefault = new java.util.ArrayList<>();
        for (Settings.Limit l : settings.limits) offByDefault.add(l.permission());
        offByDefault.add(settings.exemptPermission);
        for (String node : offByDefault) {
            if (pm.getPermission(node) == null) {
                pm.addPermission(new org.bukkit.permissions.Permission(node, org.bukkit.permissions.PermissionDefault.FALSE));
            }
        }
    }

    public void reloadEverything() {
        msg = new Msg(this);
        loadSettings();
        commands.register();
    }

    public Settings settings() {
        return settings;
    }

    public Msg msg() {
        return msg;
    }

    public Service service() {
        return service;
    }

    public Dialogs dialogs() {
        return dialogs;
    }
}
