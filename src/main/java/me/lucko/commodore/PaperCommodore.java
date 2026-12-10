/*
 * This file is part of commodore, licensed under the MIT License.
 *
 *  Copyright (c) lucko (Luck) <luck@lucko.me>
 *  Copyright (c) contributors
 *
 *  Permission is hereby granted, free of charge, to any person obtaining a copy
 *  of this software and associated documentation files (the "Software"), to deal
 *  in the Software without restriction, including without limitation the rights
 *  to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 *  copies of the Software, and to permit persons to whom the Software is
 *  furnished to do so, subject to the following conditions:
 *
 *  The above copyright notice and this permission notice shall be included in all
 *  copies or substantial portions of the Software.
 *
 *  THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 *  IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 *  FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 *  AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 *  LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 *  OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 *  SOFTWARE.
 */

package me.lucko.commodore;

import com.destroystokyo.paper.event.brigadier.AsyncPlayerSendCommandsEvent;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import io.papermc.paper.command.brigadier.argument.SerializableArgumentMapper;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.suggestions.AskServer;
import net.minecraft.commands.suggestions.CustomSuggestion;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

final class PaperCommodore extends AbstractCommodore implements Commodore, Listener {

    static {
        try {
            Class.forName("com.destroystokyo.paper.event.brigadier.AsyncPlayerSendCommandsEvent");
        } catch (ClassNotFoundException e) {
            throw new UnsupportedOperationException("Not running on modern Paper!", e);
        }
    }

    private final List<CommandRegistration> commands = new ArrayList<>();
    private final CompatibilityMapper compatibilityMapper = CompatibilityMapper.create();

    PaperCommodore(Plugin plugin) {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public void register(LiteralCommandNode<?> node) {
        Objects.requireNonNull(node, "node");
        this.commands.add(new CommandRegistration(Collections.singletonList(node), null));
    }

    @SuppressWarnings("unchecked")
    @Override
    public void register(Command command, LiteralCommandNode<?> node, Predicate<? super Player> permissionTest) {
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(node, "node");
        Objects.requireNonNull(permissionTest, "permissionTest");

        setRequiredHackyFieldsRecursively(node, this.compatibilityMapper.suggestionProvider());

        this.compatibilityMapper.replaceArgumentTypes(node);

        Collection<String> aliases = getAliases(command);
        if (!aliases.contains(node.getLiteral())) {
            node = renameLiteralNode(node, command.getName());
        }

        List<LiteralCommandNode<?>> nodes = new ArrayList<>(aliases.size());

        for (String alias : aliases) {
            if (node.getLiteral().equals(alias)) {
                nodes.add(node);
            } else {
                nodes.add(LiteralArgumentBuilder.literal(alias)
                        .redirect((LiteralCommandNode<Object>) node)
                        .build()
                );
            }
        }

        if (!nodes.isEmpty()) {
            this.commands.add(new CommandRegistration(nodes, permissionTest));
        }
    }

    @EventHandler
    @SuppressWarnings("UnstableApiUsage")
    public void onPlayerSendCommandsEvent(AsyncPlayerSendCommandsEvent<?> event) {
        if (event.isAsynchronous() || !event.hasFiredAsync()) {
            for (CommandRegistration command : this.commands) {
                command.apply(event.getPlayer(), event.getCommandNode());
            }
        }
    }

    private static final class CommandRegistration {
        private final List<LiteralCommandNode<?>> nodes;
        private final Predicate<? super Player> permissionTest;

        private CommandRegistration(List<LiteralCommandNode<?>> nodes, Predicate<? super Player> permissionTest) {
            this.nodes = nodes;
            this.permissionTest = permissionTest;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        public void apply(Player player, RootCommandNode<?> root) {
            if (this.permissionTest != null && !this.permissionTest.test(player)) {
                return;
            }
            for (LiteralCommandNode<?> node : this.nodes) {
                BrigadierReflection.removeChild(root, node.getName());
                root.addChild((CommandNode) node);
            }
        }
    }

    /**
     * Starting in Minecraft 26.4, the game is more fussy about:
     * - the types of argument nodes used in the command tree - must be a {@link SerializableArgument}
     * - the suggestion providers used in the command tree - must be a {@link CustomSuggestion}
     *
     * This interface is used to make these overrides for command nodes submitted to the API transparently.
     */
    interface CompatibilityMapper {
        static CompatibilityMapper create() {
            try {
                return new CompatibilityMapperImpl();
            } catch (Throwable e) {
                if (System.getProperty("commodore.debug") != null) {
                    System.err.println("Exception while initialising Paper compatibility mapper:");
                    e.printStackTrace(System.err);
                }
                return new CompatibilityMapperFallback();
            }
        }

        SuggestionProvider<?> suggestionProvider();
        void replaceArgumentTypes(CommandNode<?> node);
    }

    static final class CompatibilityMapperImpl implements CompatibilityMapper {
        private final SuggestionProvider<?> askServerSuggestionProvider = AskServer.INSTANCE.toBrigadier();

        @SuppressWarnings("RedundantThrows")
        CompatibilityMapperImpl() throws ClassNotFoundException {
            // AskServer is not present before MC 26.4
        }

        @Override
        public SuggestionProvider<?> suggestionProvider() {
            return this.askServerSuggestionProvider;
        }

        @Override
        public void replaceArgumentTypes(CommandNode<?> node) {
            if (node instanceof ArgumentCommandNode) {
                ArgumentCommandNode<?, ?> argumentNode = (ArgumentCommandNode<?, ?>) node;
                ArgumentType<?> argumentType = argumentNode.getType();

                if (SerializableArgumentMapper.canMapToSerializable(argumentType)) {
                    ArgumentType<?> replacementArgumentType = SerializableArgumentMapper.serializableOrThrow(argumentType);
                    BrigadierReflection.setArgumentType(argumentNode, replacementArgumentType);
                }
            }

            for (CommandNode<?> child : node.getChildren()) {
                replaceArgumentTypes(child);
            }
        }
    }

    static final class CompatibilityMapperFallback implements CompatibilityMapper {
        private static final SuggestionProvider<?> DUMMY_SUGGESTION_PROVIDER = (context, builder) -> {
            throw new UnsupportedOperationException();
        };

        @Override
        public SuggestionProvider<?> suggestionProvider() {
            return DUMMY_SUGGESTION_PROVIDER;
        }

        @Override
        public void replaceArgumentTypes(CommandNode<?> node) {
            // no-op
        }
    }

    static void ensureSetup() {
        // do nothing - this is only called to trigger the static initializer
    }

}
