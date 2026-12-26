package com.dwurdy.dungeonworld.commands;

import com.dwurdy.dungeonworld.Permissions;
import com.dwurdy.dungeonworld.Setting;
import com.dwurdy.dungeonworld.Texts;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

/** {@code /dungeonworld config}: every server setting, without opening a file. */
final class ConfigCommand {
    private ConfigCommand() {
    }

    private interface Action {
        int run(CommandSourceStack source, Setting setting, String text);
    }

    static LiteralArgumentBuilder<CommandSourceStack> create() {
        return Commands.literal("config").requires(s -> Permissions.has(s, "config"))
            .executes(c -> list(c.getSource(), null))
            .then(Commands.literal("list")
                .executes(c -> list(c.getSource(), null))
                .then(Commands.argument("group", StringArgumentType.word())
                    .suggests((c, b) -> SharedSuggestionProvider.suggest(Setting.all().stream().map(Setting::group).distinct(), b))
                    .executes(c -> list(c.getSource(), StringArgumentType.getString(c, "group")))))
            .then(Commands.literal("get").then(key(s -> true)
                .executes(c -> with(c, ConfigCommand::get))))
            .then(Commands.literal("reset").then(key(s -> true)
                .executes(c -> with(c, (source, setting, text) -> change(source, setting, () -> setting.set(setting.getDefault()))))))
            .then(Commands.literal("set").then(key(s -> !s.isList())
                .then(value((setting, c) -> setting.choices())
                    .executes(c -> with(c, ConfigCommand::set)))))
            .then(Commands.literal("add").then(key(Setting::isList)
                .then(value((setting, c) -> List.of())
                    .executes(c -> with(c, ConfigCommand::add)))))
            .then(Commands.literal("remove").then(key(Setting::isList)
                .then(value((setting, c) -> setting.isList() ? setting.entries() : List.of())
                    .executes(c -> with(c, ConfigCommand::remove)))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> key(Predicate<Setting> fits) {
        return Commands.argument("key", StringArgumentType.word())
            .suggests((c, b) -> SharedSuggestionProvider.suggest(Setting.all().stream().filter(fits).map(Setting::key), b));
    }

    private interface Suggestions {
        List<String> of(Setting setting, CommandContext<CommandSourceStack> context);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> value(Suggestions suggestions) {
        return Commands.argument("value", StringArgumentType.greedyString()).suggests((c, b) -> {
            Setting setting = Setting.find(StringArgumentType.getString(c, "key"));
            return setting == null ? b.buildFuture() : SharedSuggestionProvider.suggest(suggestions.of(setting, c), b);
        });
    }

    private static int with(CommandContext<CommandSourceStack> context, Action action) {
        String key = StringArgumentType.getString(context, "key");
        Setting setting = Setting.find(key);
        if (setting == null) {
            return fail(context.getSource(), Texts.of("config.unknown", key));
        }
        boolean hasValue = context.getNodes().stream().anyMatch(node -> node.getNode().getName().equals("value"));
        return action.run(context.getSource(), setting, hasValue ? unquoted(StringArgumentType.getString(context, "value")) : "");
    }

    /** People copy values from the file, where texts stand in quotes. */
    private static String unquoted(String text) {
        String value = text.strip();
        return value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"") ? value.substring(1, value.length() - 1) : value;
    }

    private static int fail(CommandSourceStack source, Component text) {
        source.sendFailure(text);
        return 0;
    }

    private static void line(CommandSourceStack source, Component text) {
        source.sendSuccess(() -> text, false);
    }

    private static Component shown(Setting setting, Object value) {
        String text = value instanceof List<?> entries ? String.join(", ", entries.stream().map(String::valueOf).toList()) : String.valueOf(value);
        return text.isEmpty() ? Texts.of(setting.isMessage() ? "config.normal_text" : "config.empty") : Component.literal(text);
    }

    private static Component describe(Setting setting) {
        MutableComponent line = Component.literal("  " + setting.key() + ": ").withStyle(ChatFormatting.GRAY)
            .append(shown(setting, setting.get()).copy().withStyle(setting.changed() ? ChatFormatting.YELLOW : ChatFormatting.WHITE));
        if (setting.changed()) {
            line.append(Texts.of("config.default", shown(setting, setting.getDefault())).withStyle(ChatFormatting.DARK_GRAY));
        }
        String command = "/dungeonworld config " + (setting.isList() ? "add " : "set ") + setting.key() + " ";
        return line.withStyle(style -> style
            .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command))
            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(setting.description()))));
    }

    private static int list(CommandSourceStack source, String group) {
        List<Setting> chosen = Setting.all().stream()
            .filter(setting -> group == null ? !setting.isMessage() : setting.group().equalsIgnoreCase(group)).toList();
        if (chosen.isEmpty()) {
            return fail(source, Texts.of("config.unknown_group", group));
        }
        String current = "";
        for (Setting setting : chosen) {
            if (!setting.group().equals(current)) {
                current = setting.group();
                line(source, Component.literal(current).withStyle(ChatFormatting.GOLD));
            }
            line(source, describe(setting));
        }
        long changed = chosen.stream().filter(Setting::changed).count();
        line(source, Texts.of("config.changed", changed, chosen.size()).withStyle(ChatFormatting.GRAY));
        if (group == null) {
            List<Setting> messages = Setting.all().stream().filter(Setting::isMessage).toList();
            line(source, Texts.of("config.messages", messages.size(), messages.stream().filter(Setting::changed).count()).withStyle(ChatFormatting.GRAY));
        }
        return chosen.size();
    }

    private static int get(CommandSourceStack source, Setting setting, String ignored) {
        line(source, describe(setting));
        line(source, Component.literal(setting.description()).withStyle(ChatFormatting.GRAY));
        line(source, Texts.of(setting.applies()).withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static int set(CommandSourceStack source, Setting setting, String text) {
        if (setting.isList()) {
            return fail(source, Texts.of("config.use_add", setting.key(), setting.key(), setting.key()));
        }
        Object value = setting.parse(text);
        return value == null ? badValue(source, setting, text) : change(source, setting, () -> setting.set(value));
    }

    private static int add(CommandSourceStack source, Setting setting, String text) {
        if (!setting.isList()) {
            return fail(source, Texts.of("config.not_a_list", setting.key(), setting.key()));
        }
        Object entry = setting.parse(text);
        if (entry == null) {
            return badValue(source, setting, text);
        }
        if (setting.contains(entry)) {
            return fail(source, Texts.of("config.already_in", setting.key(), text));
        }
        if (!setting.known(source.getServer(), text)) {
            return fail(source, Texts.of("config.no_such_entry", text, setting.key()));
        }
        return change(source, setting, () -> setting.add(entry));
    }

    private static int remove(CommandSourceStack source, Setting setting, String text) {
        if (!setting.isList()) {
            return fail(source, Texts.of("config.not_a_list", setting.key(), setting.key()));
        }
        // By its text, so an entry that was mistyped in the file can be taken out too.
        int index = setting.entries().indexOf(text);
        if (index < 0) {
            return fail(source, Texts.of("config.not_in", setting.key(), text));
        }
        return change(source, setting, () -> setting.remove(((List<?>) setting.get()).get(index)));
    }

    private static int badValue(CommandSourceStack source, Setting setting, String text) {
        return fail(source, Texts.of("config.bad_value", setting.key(), text, setting.type()));
    }

    private static int change(CommandSourceStack source, Setting setting, Runnable change) {
        int level = source.getServer().getFunctionCompilationLevel();
        if (setting.runsCommands() && !source.hasPermission(level)) {
            return fail(source, Texts.of("config.needs_level", level));
        }
        try {
            change.run();
        } catch (RuntimeException e) {
            LogUtils.getLogger().error("Dungeon World: could not save {}", setting.key(), e);
            return fail(source, Texts.of("config.save_failed"));
        }
        source.sendSuccess(() -> Texts.of("config.set", setting.key(), shown(setting, setting.get()), Texts.of(setting.applies())), true);
        return 1;
    }
}
