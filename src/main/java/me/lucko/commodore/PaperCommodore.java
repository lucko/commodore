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
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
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

    private static final SuggestionProvider<?> DUMMY_SUGGESTION_PROVIDER = (context, builder) -> {
        throw new UnsupportedOperationException();
    };

    static {
        try {
            Class.forName("com.destroystokyo.paper.event.brigadier.AsyncPlayerSendCommandsEvent");
        } catch (ClassNotFoundException e) {
            throw new UnsupportedOperationException("Not running on modern Paper!", e);
        }
    }

    private final List<CommandRegistration> commands = new ArrayList<>();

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

        setRequiredHackyFieldsRecursively(node, DUMMY_SUGGESTION_PROVIDER);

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

    static void ensureSetup() {
        // do nothing - this is only called to trigger the static initializer
    }

}
