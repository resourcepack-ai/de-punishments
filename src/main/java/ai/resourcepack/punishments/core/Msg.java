package ai.resourcepack.punishments.core;

import ai.resourcepack.common.text.Messages;
import ai.resourcepack.common.text.MessagesFile;
import ai.resourcepack.punishments.api.Punishment;
import ai.resourcepack.punishments.core.platform.Platform;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Every word the plugin says, out of messages.yml and nowhere in the code; a
 * line the server's copy does not have is the English one from the jar.
 *
 * <p>Values handed in through {@link Vars#text} are escaped, so a reason
 * somebody typed is printed as typed; {@link Vars#raw} is for pieces that are
 * themselves from messages.yml, and for the panel, which draws plain text.
 */
public final class Msg {

    public static final MiniMessage MM = MiniMessage.miniMessage();

    /** Reads the server's messages.yml, bringing it up to date with this version's first. */
    public Msg(Plugin plugin) {
        Messages.format(UnaryOperator.identity(), MM::escapeTags);
        MessagesFile.load(plugin.getDataFolder().toPath(), plugin.getLogger()::warning);
    }

    /** Each placeholder's name and value. */
    public static final class Vars {
        private final List<Object> values = new ArrayList<>();

        public Vars text(String key, Object value) {
            return put(key, value == null ? "" : value);
        }

        public Vars raw(String key, String value) {
            return put(key, Messages.markup(value == null ? "" : value));
        }

        /** A value already in here, as it was handed in. */
        public String get(String key) {
            int at = values.indexOf(key);
            return at < 0 ? "" : String.valueOf(values.get(at + 1));
        }

        private Vars put(String key, Object value) {
            values.add(key);
            values.add(value);
            return this;
        }
    }

    public static Vars vars() {
        return new Vars();
    }

    public String raw(String path) {
        return raw(path, null);
    }

    /** A message, its placeholders filled in and its MiniMessage not read yet. */
    public String raw(String path, Vars vars) {
        return Messages.get(path, vars == null ? new Object[0] : vars.values.toArray());
    }

    public Component component(String path, Vars vars) {
        return MM.deserialize(raw(path, vars));
    }

    /** With the prefix in front: what staff are told. */
    public void tell(CommandSender to, String path, Vars vars) {
        tell(to, path, vars, "");
    }

    /** {@link #tell(CommandSender, String, Vars)} with MiniMessage to go after it. */
    public void tell(CommandSender to, String path, Vars vars, String after) {
        String line = raw(path, vars);
        if (!line.isEmpty()) Platform.send(to, MM.deserialize(raw("prefix") + line + after));
    }

    /** Without the prefix: what a punished player is told. */
    public void send(CommandSender to, String path, Vars vars) {
        String line = raw(path, vars);
        if (!line.isEmpty()) Platform.send(to, MM.deserialize(line));
    }

    public String type(Punishment p) {
        return raw("types." + p.kind());
    }

    /** A line for the console. */
    public static String console(String key, Object... values) {
        return Messages.get("console." + key, values);
    }
}
