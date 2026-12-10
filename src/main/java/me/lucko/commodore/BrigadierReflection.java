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
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;

import java.lang.reflect.Field;
import java.util.Map;

/**
 * A utility class which uses reflection to access private fields in Brigadier classes.
 */
final class BrigadierReflection {

    // ArgumentCommandNode#type field
    private static final Field ARGUMENT_COMMAND_NODE_TYPE_FIELD;

    // ArgumentCommandNode#customSuggestions field
    private static final Field ARGUMENT_COMMAND_NODE_CUSTOM_SUGGESTIONS_FIELD;

    // CommandNode#command
    private static final Field COMMAND_NODE_COMMAND_FIELD;

    // CommandNode#children, CommandNode#literals, CommandNode#arguments fields
    private static final Field COMMAND_NODE_CHILDREN_FIELD;
    private static final Field COMMAND_NODE_LITERALS_FIELD;
    private static final Field COMMAND_NODE_ARGUMENTS_FIELD;

    // An array of the CommandNode fields above: [#children, #literals, #arguments]
    private static final Field[] COMMAND_NODE_CHILDREN_FIELDS;

    static {
        try {
            ARGUMENT_COMMAND_NODE_CUSTOM_SUGGESTIONS_FIELD = ArgumentCommandNode.class.getDeclaredField("customSuggestions");
            ARGUMENT_COMMAND_NODE_CUSTOM_SUGGESTIONS_FIELD.setAccessible(true);

            ARGUMENT_COMMAND_NODE_TYPE_FIELD = ArgumentCommandNode.class.getDeclaredField("type");
            ARGUMENT_COMMAND_NODE_TYPE_FIELD.setAccessible(true);

            COMMAND_NODE_COMMAND_FIELD = CommandNode.class.getDeclaredField("command");
            COMMAND_NODE_COMMAND_FIELD.setAccessible(true);

            COMMAND_NODE_CHILDREN_FIELD = CommandNode.class.getDeclaredField("children");
            COMMAND_NODE_LITERALS_FIELD = CommandNode.class.getDeclaredField("literals");
            COMMAND_NODE_ARGUMENTS_FIELD = CommandNode.class.getDeclaredField("arguments");
            COMMAND_NODE_CHILDREN_FIELDS = new Field[]{COMMAND_NODE_CHILDREN_FIELD, COMMAND_NODE_LITERALS_FIELD, COMMAND_NODE_ARGUMENTS_FIELD};
            for (Field field : COMMAND_NODE_CHILDREN_FIELDS) {
                field.setAccessible(true);
            }

        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /**
     * Sets the custom suggestions for the given argument command node.
     *
     * @param node the argument command node
     * @param suggestionProvider the suggestion provider to set
     */
    public static void setCustomSuggestions(ArgumentCommandNode<?, ?> node, SuggestionProvider<?> suggestionProvider) {
        try {
            ARGUMENT_COMMAND_NODE_CUSTOM_SUGGESTIONS_FIELD.set(node, suggestionProvider);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Sets the argument type for the given argument command node.
     *
     * @param node the argument command node
     * @param argumentType the argument type to set
     */
    public static void setArgumentType(ArgumentCommandNode<?, ?> node, Object argumentType) {
        try {
            ARGUMENT_COMMAND_NODE_TYPE_FIELD.set(node, argumentType);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Sets the command execute function for the given command node.
     *
     * @param node the command node
     * @param command the command execute function to set
     */
    public static void setCommandExecuteFunction(CommandNode<?> node, Command<?> command) {
        try {
            COMMAND_NODE_COMMAND_FIELD.set(node, command);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Removes a child node from the given command node.
     *
     * @param node the command node
     * @param name the name of the child node to remove
     */
    @SuppressWarnings("unchecked")
    public static void removeChild(CommandNode<?> node, String name) {
        try {
            for (Field field : COMMAND_NODE_CHILDREN_FIELDS) {
                Map<String, ?> children = (Map<String, ?>) field.get(node);
                children.remove(name);
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private BrigadierReflection() {}

    static void ensureSetup() {
        // do nothing - this is only called to trigger the static initializer
    }

}
