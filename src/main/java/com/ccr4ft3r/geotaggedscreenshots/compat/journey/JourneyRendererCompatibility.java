package com.ccr4ft3r.geotaggedscreenshots.compat.journey;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;

public final class JourneyRendererCompatibility {
    private static final String MINIMAP = "journeymap/client/ui/minimap/MiniMap";
    private static final String DRAW_UTIL = "journeymap/client/render/draw/DrawUtil";
    private static final String GRAPHICS = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;";

    private JourneyRendererCompatibility() {
    }

    public static boolean check(ClassSource source) {
        try {
            ClassNode minimap = read(source, MINIMAP);
            ClassNode drawUtil = read(source, DRAW_UTIL);
            if (compatible(minimap, drawUtil)) {
                return true;
            }
        } catch (IOException | RuntimeException exception) {
            LoggerFactory.getLogger(JourneyRendererCompatibility.class).warn("Could not inspect JourneyMap renderer; disabling screenshot minimap clipping", exception);
            return false;
        }

        LoggerFactory.getLogger(JourneyRendererCompatibility.class).warn("JourneyMap renderer is incompatible; disabling screenshot minimap clipping");
        return false;
    }

    private static ClassNode read(ClassSource source, String name) throws IOException {
        try (InputStream stream = source.open(name + ".class")) {
            if (stream == null) {
                throw new IOException("Missing JourneyMap class " + name);
            }

            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }

    static boolean compatible(ClassNode minimap, ClassNode drawUtil) {
        return MINIMAP.equals(minimap.name)
                && DRAW_UTIL.equals(drawUtil.name)
                && hasField(minimap, "centerPoint", "Ljava/awt/geom/Point2D$Double;")
                && hasField(minimap, "centerRect", "Ljava/awt/geom/Rectangle2D$Double;")
                && hasMethod(minimap, "isOnScreen", "(Ljava/awt/geom/Point2D$Double;Ljava/awt/geom/Point2D;Ljava/awt/geom/Rectangle2D$Double;)Z", false)
                && hasMethod(minimap, "drawOverlays", "(" + GRAPHICS + "D)V", false)
                && hasMethod(minimap, "drawMap", "(" + GRAPHICS + "Z)V", false)
                && hasMethod(drawUtil, "drawOnMapImage", "(" + GRAPHICS + "Lnet/minecraft/resources/Identifier;IFDDDDFFFFDZ)V", true);
    }

    private static boolean hasField(ClassNode node, String name, String descriptor) {
        return node.fields.stream().anyMatch(field -> name.equals(field.name)
                && descriptor.equals(field.desc) && (field.access & Opcodes.ACC_STATIC) == 0);
    }

    private static boolean hasMethod(ClassNode node, String name, String descriptor, boolean isStatic) {
        return node.methods.stream().anyMatch(method -> name.equals(method.name)
                && descriptor.equals(method.desc) && ((method.access & Opcodes.ACC_STATIC) != 0) == isStatic
                && (method.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) == 0);
    }

    @FunctionalInterface
    public interface ClassSource {
        InputStream open(String path) throws IOException;
    }
}
