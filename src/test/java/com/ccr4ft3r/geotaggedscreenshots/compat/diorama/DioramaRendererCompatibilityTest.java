package com.ccr4ft3r.geotaggedscreenshots.compat.diorama;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DioramaRendererCompatibilityTest {
    private static final String MAP = "dev/diorama/MapScreen";
    private static final String WAYPOINTS = "dev/diorama/waypoint/WaypointOverlay";
    private static final String RELEASE = "(DDI)Z";
    private static final String UNDER = "(Ljava/util/List;DD)Ldev/diorama/waypoint/WaypointOverlay$Pin;";

    @Test
    void acceptsNativeWaypointClickPath() {
        assertTrue(DioramaRendererCompatibility.hasClickHooks(map()));
    }

    @Test
    void rejectsChangedReleaseDispatch() {
        ClassNode map = map();
        map.methods.getFirst().instructions.clear();
        assertFalse(DioramaRendererCompatibility.hasClickHooks(map));
    }

    @Test
    void rejectsMissingWaypointLookup() {
        ClassNode map = map();
        map.methods.get(1).instructions.clear();
        assertFalse(DioramaRendererCompatibility.hasClickHooks(map));
    }

    @Test
    void rejectsMissingControlGuard() {
        ClassNode map = map();
        map.methods.removeLast();
        assertFalse(DioramaRendererCompatibility.hasClickHooks(map));
    }

    private static ClassNode map() {
        ClassNode map = new ClassNode();
        map.name = MAP;

        MethodNode mouseReleased = new MethodNode(Opcodes.ACC_PUBLIC, "mouseReleased", "(Lnet/minecraft/client/input/MouseButtonEvent;)Z", null, null);
        mouseReleased.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, MAP, "released", RELEASE, false));
        map.methods.add(mouseReleased);

        MethodNode released = new MethodNode(Opcodes.ACC_PRIVATE, "released", RELEASE, null, null);
        released.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, WAYPOINTS, "under", UNDER, false));
        map.methods.add(released);

        map.methods.add(new MethodNode(Opcodes.ACC_PRIVATE, "spotTooltip", "(II)Ljava/util/List;", null, null));
        map.methods.add(new MethodNode(Opcodes.ACC_PRIVATE, "overControls", "(DD)Z", null, null));
        return map;
    }
}
