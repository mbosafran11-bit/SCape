package dev.localcapes;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.List;

/** /scape list | use <name> | off | reload | folder  (client-side only, never sent to a server) */
public final class ScapeCommand {
    private ScapeCommand() { }

    public static void register(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(ClientCommandManager.literal("scape")
            .then(ClientCommandManager.literal("list").executes(c -> {
                List<String> l = CapeStore.list();
                say(c.getSource(), l.isEmpty()
                        ? "No capes yet. Put .png files in: " + CapeStore.dir()
                        : "Capes: " + String.join(", ", l));
                return 1;
            }))
            .then(ClientCommandManager.literal("use")
                .then(ClientCommandManager.argument("name", StringArgumentType.greedyString())
                    .suggests((c, b) -> SharedSuggestionProvider.suggest(CapeStore.list(), b))
                    .executes(c -> {
                        say(c.getSource(), CapeStore.use(StringArgumentType.getString(c, "name").trim()));
                        return 1;
                    })))
            .then(ClientCommandManager.literal("off").executes(c -> {
                say(c.getSource(), CapeStore.off());
                return 1;
            }))
            .then(ClientCommandManager.literal("reload").executes(c -> {
                say(c.getSource(), "Found " + CapeStore.list().size() + " cape(s): " + String.join(", ", CapeStore.list()));
                return 1;
            }))
            .then(ClientCommandManager.literal("folder").executes(c -> {
                say(c.getSource(), "Cape folder: " + CapeStore.dir());
                return 1;
            })));
    }

    private static void say(FabricClientCommandSource src, String msg) {
        src.sendFeedback(Component.literal("[SCape] " + msg));
    }
}
