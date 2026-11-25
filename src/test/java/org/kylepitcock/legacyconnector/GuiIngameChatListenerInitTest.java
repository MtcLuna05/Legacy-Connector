package org.kylepitcock.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

class GuiIngameChatListenerInitTest {
    private static final String GUI = "legacyconnector/v1_12_2/net/minecraft/client/gui/GuiIngame";
    private static final String NARRATOR = "legacyconnector/v1_12_2/net/minecraft/client/gui/chat/NarratorChatListener";

    @Test
    void narratorMustNotBeAnEagerGuiIngameTypeReference() throws IOException {
        List<String> referencedTypes = new ArrayList<>();
        for (String name : List.of(GUI, GUI + "$DeferredNarratorChatListener")) {
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(name + ".class")) {
                assertNotNull(in, name);
                ClassNode node = new ClassNode(9 << 16);
                new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                for (var method : node.methods) {
                    for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                        if (insn instanceof TypeInsnNode type) referencedTypes.add(type.desc);
                        if (insn instanceof FieldInsnNode field) referencedTypes.add(field.owner);
                        if (insn instanceof MethodInsnNode call) referencedTypes.add(call.owner);
                    }
                }
            }
        }
        assertFalse(referencedTypes.contains(NARRATOR),
                "The narrator shim must only be resolved by its class name after a chat callback, not during Minecraft initialization");
    }
}
