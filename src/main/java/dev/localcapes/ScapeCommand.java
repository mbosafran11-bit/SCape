
package dev.localcapes;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Client-side SCape commands.
 *
 * /scape list
 * /scape use <name>
 * /scape off
 * /scape reload
 * /scape folder
 */
public final class ScapeCommand {

    private ScapeCommand() {
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {

        dispatcher.register(ClientCommands.literal("scape")

            .then(ClientCommands.literal("list").executes(context -> {
                List<String> capes = CapeStore.list();

                say(context.getSource(), capes.isEmpty()
                    ? "No capes yet. Put PNG files in: " + CapeStore.dir()
                    : "Capes: " + String.join(", ", capes));

                return 1;
            }))

            .then(ClientCommands.literal("use")
                .then(ClientCommands.argument("name", StringArgumentType.greedyString())
                    .suggests((context, builder) ->
                        SharedSuggestionProvider.suggest(CapeStore.list(), builder))
                    .executes(context -> {
                        String name = StringArgumentType
                            .getString(context, "name")
                            .trim();

                        say(context.getSource(), CapeStore.use(name));
                        return 1;
                    })
                )
            )

            .then(ClientCommands.literal("off").executes(context -> {
                say(context.getSource(), CapeStore.off());
                return 1;
            }))

            .then(ClientCommands.literal("reload").executes(context -> {
                List<String> capes = CapeStore.list();

                say(context.getSource(),
                    "Found " + capes.size() + " cape(s): "
                    + String.join(", ", capes));

                return 1;
            }))

            .then(ClientCommands.literal("folder").executes(context -> {
                say(context.getSource(), "Cape folder: " + CapeStore.dir());
                return 1;
            }))
        );
    }

    private static void say(FabricClientCommandSource source, String message) {
        source.sendFeedback(Component.literal("[SCape] " + message));
    }
}
