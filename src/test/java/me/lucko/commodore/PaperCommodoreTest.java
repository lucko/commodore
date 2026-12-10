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

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.argument.SerializableArgumentMapper;
import net.minecraft.commands.arguments.IntegerArgument;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaperCommodoreTest {

    @Test
    void replaceArgumentTypesRecursively() throws Exception {
        PaperCommodore.CompatibilityMapperImpl mapper = new PaperCommodore.CompatibilityMapperImpl();

        IntegerArgumentType type = IntegerArgumentType.integer();
        assertTrue(SerializableArgumentMapper.canMapToSerializable(type));

        LiteralCommandNode<Object> root = LiteralArgumentBuilder.literal("root").build();
        ArgumentCommandNode<Object, Integer> first = RequiredArgumentBuilder.argument("first", type).build();
        ArgumentCommandNode<Object, Integer> nested = RequiredArgumentBuilder.argument("nested", type).build();
        first.addChild(nested);
        root.addChild(first);

        mapper.replaceArgumentTypes(root);

        assertEquals(IntegerArgument.integer(), first.getType());
        assertEquals(IntegerArgument.integer(), nested.getType());    }

}
