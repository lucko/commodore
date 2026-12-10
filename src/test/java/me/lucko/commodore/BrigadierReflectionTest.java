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

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class BrigadierReflectionTest {

    @Test
    void ensureSetupSucceeds() {
        assertDoesNotThrow(BrigadierReflection::ensureSetup);
    }

    @Test
    void setCustomSuggestions() {
        ArgumentCommandNode<Object, Integer> node = RequiredArgumentBuilder.argument("arg", IntegerArgumentType.integer()).build();
        assertNull(node.getCustomSuggestions());

        SuggestionProvider<Object> provider = (context, builder) -> builder.buildFuture();
        BrigadierReflection.setCustomSuggestions(node, provider);
        assertSame(provider, node.getCustomSuggestions());

        BrigadierReflection.setCustomSuggestions(node, null);
        assertNull(node.getCustomSuggestions());
    }

    @Test
    void setArgumentType() {
        ArgumentCommandNode<Object, ?> node = RequiredArgumentBuilder.argument("arg", IntegerArgumentType.integer()).build();

        StringArgumentType newType = StringArgumentType.word();
        BrigadierReflection.setArgumentType(node, newType);
        assertSame(newType, node.getType());
    }

    @Test
    void setCommandExecuteFunction() {
        LiteralCommandNode<Object> node = LiteralArgumentBuilder.literal("test").build();
        assertNull(node.getCommand());

        Command<Object> command = context -> 1;
        BrigadierReflection.setCommandExecuteFunction(node, command);
        assertSame(command, node.getCommand());

        BrigadierReflection.setCommandExecuteFunction(node, null);
        assertNull(node.getCommand());
    }

    @Test
    void removeLiteralChild() {
        LiteralCommandNode<Object> root = LiteralArgumentBuilder.literal("root").build();
        root.addChild(LiteralArgumentBuilder.literal("keep").build());
        root.addChild(LiteralArgumentBuilder.literal("remove").build());

        BrigadierReflection.removeChild(root, "remove");

        assertNull(root.getChild("remove"));
        assertNotNull(root.getChild("keep"));
        assertEquals(1, root.getChildren().size());
    }

    @Test
    void removeArgumentChild() {
        LiteralCommandNode<Object> root = LiteralArgumentBuilder.literal("root").build();
        root.addChild(RequiredArgumentBuilder.argument("num", IntegerArgumentType.integer()).build());
        root.addChild(LiteralArgumentBuilder.literal("keep").build());

        BrigadierReflection.removeChild(root, "num");

        assertNull(root.getChild("num"));
        assertNotNull(root.getChild("keep"));
        assertEquals(1, root.getChildren().size());
    }

    @Test
    void removeMissingChildIsNoOp() {
        CommandNode<Object> root = LiteralArgumentBuilder.literal("root").build();
        root.addChild(LiteralArgumentBuilder.literal("keep").build());

        assertDoesNotThrow(() -> BrigadierReflection.removeChild(root, "missing"));
        assertNotNull(root.getChild("keep"));
    }

}
