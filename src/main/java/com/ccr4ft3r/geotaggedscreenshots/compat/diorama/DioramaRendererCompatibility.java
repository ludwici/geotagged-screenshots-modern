package com.ccr4ft3r.geotaggedscreenshots.compat.diorama;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;

public final class DioramaRendererCompatibility {
    private static final String OVERLAY = "dev/diorama/render/AddonOverlay";
    private static final String VIEW = "dev/diorama/render/MapViewport$View";
    private static final String MAP = "dev/diorama/MapScreen";
    private static final String WAYPOINTS = "dev/diorama/waypoint/WaypointOverlay";
    private static final String DRAW = "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;L" + VIEW + ";Ldev/diorama/api/DimensionId;Z)V";
    private static final String MARKER = "(L" + OVERLAY + "$Quads;Ldev/diorama/api/Marker;IFFFD)V";
    private static final String MOUSE_RELEASED = "(Lnet/minecraft/client/input/MouseButtonEvent;)Z";
    private static final String RELEASE = "(DDI)Z";
    private static final String UNDER = "(Ljava/util/List;DD)L" + WAYPOINTS + "$Pin;";

    private DioramaRendererCompatibility() {
    }

    public static boolean check(ClassSource source, boolean click) {
        try {
            ClassNode overlay = read(source, OVERLAY);
            ClassNode view = read(source, VIEW);
            boolean rendering = hasMethod(overlay, "marker", MARKER)
                    && invokes(overlay, "drawMarkers", DRAW, OVERLAY, "marker", MARKER)
                    && hasMethod(view, "x", "()I")
                    && hasMethod(view, "y", "()I")
                    && hasMethod(view, "width", "()I")
                    && hasMethod(view, "height", "()I");

            if (rendering && (!click || hasClickHooks(read(source, MAP)))) {
                return true;
            }
        } catch (IOException | RuntimeException exception) {
            LoggerFactory.getLogger(DioramaRendererCompatibility.class).warn("Could not inspect Diorama hooks; location markers remain available", exception);
            return false;
        }

        LoggerFactory.getLogger(DioramaRendererCompatibility.class).warn("Diorama rendering hooks changed; location markers remain available");
        return false;
    }

    static boolean hasClickHooks(ClassNode map) {
        return hasMethod(map, "spotTooltip", "(II)Ljava/util/List;")
                && hasMethod(map, "overControls", "(DD)Z")
                && invokes(map, "mouseReleased", MOUSE_RELEASED, MAP, "released", RELEASE)
                && invokes(map, "released", RELEASE, WAYPOINTS, "under", UNDER);
    }

    private static ClassNode read(ClassSource source, String name) throws IOException {
        try (InputStream stream = source.open(name + ".class")) {
            if (stream == null) {
                throw new IOException("Missing Diorama class " + name);
            }

            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }

    private static MethodNode method(ClassNode node, String name, String descriptor) {
        return node.methods.stream().filter(method -> name.equals(method.name) && descriptor.equals(method.desc)
                && (method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) == 0).findFirst().orElse(null);
    }

    private static boolean hasMethod(ClassNode node, String name, String descriptor) {
        return method(node, name, descriptor) != null;
    }

    private static boolean invokes(ClassNode node, String name, String descriptor, String owner, String called, String calledDescriptor) {
        MethodNode method = method(node, name, descriptor);
        if (method == null) {
            return false;
        }

        for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode invocation && owner.equals(invocation.owner)
                    && called.equals(invocation.name) && calledDescriptor.equals(invocation.desc)) {
                return true;
            }
        }
        return false;
    }

    @FunctionalInterface
    public interface ClassSource {
        InputStream open(String path) throws IOException;
    }
}
