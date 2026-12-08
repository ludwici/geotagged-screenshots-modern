package com.ccr4ft3r.geotaggedscreenshots.compat.journey;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JourneyRendererCompatibilityTest {
    private static final String GRAPHICS = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;";

    @Test
    void acceptsMatchingRendererWithoutCheckingModVersion() {
        assertTrue(JourneyRendererCompatibility.compatible(minimap(), drawUtil()));
    }

    @Test
    void rejectsMissingFieldOrChangedSignature() {
        ClassNode minimap = minimap();
        minimap.fields.removeFirst();
        assertFalse(JourneyRendererCompatibility.compatible(minimap, drawUtil()));

        minimap = minimap();
        minimap.methods.getFirst().desc = "()Z";
        assertFalse(JourneyRendererCompatibility.compatible(minimap, drawUtil()));
    }

    @Test
    void rejectsIncompatibleDrawMethodEvenWithMatchingMinimap() {
        ClassNode draw = drawUtil();
        draw.methods.getFirst().access = Opcodes.ACC_PUBLIC;
        assertFalse(JourneyRendererCompatibility.compatible(minimap(), draw));

        draw = drawUtil();
        draw.methods.clear();
        assertFalse(JourneyRendererCompatibility.compatible(minimap(), draw));
    }

    private static ClassNode minimap() {
        ClassNode node = new ClassNode();
        node.name = "journeymap/client/ui/minimap/MiniMap";
        node.fields.add(new FieldNode(Opcodes.ACC_PRIVATE, "centerPoint", "Ljava/awt/geom/Point2D$Double;", null, null));
        node.fields.add(new FieldNode(Opcodes.ACC_PRIVATE, "centerRect", "Ljava/awt/geom/Rectangle2D$Double;", null, null));
        node.methods.add(new MethodNode(Opcodes.ACC_PRIVATE, "isOnScreen", "(Ljava/awt/geom/Point2D$Double;Ljava/awt/geom/Point2D;Ljava/awt/geom/Rectangle2D$Double;)Z", null, null));
        node.methods.add(new MethodNode(Opcodes.ACC_PRIVATE, "drawOverlays", "(" + GRAPHICS + "D)V", null, null));
        node.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "drawMap", "(" + GRAPHICS + "Z)V", null, null));
        return node;
    }

    private static ClassNode drawUtil() {
        ClassNode node = new ClassNode();
        node.name = "journeymap/client/render/draw/DrawUtil";
        node.methods.add(new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "drawOnMapImage", "(" + GRAPHICS + "Lnet/minecraft/resources/Identifier;IFDDDDFFFFDZ)V", null, null));
        return node;
    }
}
