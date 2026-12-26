package com.ccr4ft3r.geotaggedscreenshots.mixin;

import net.neoforged.fml.loading.LoadingModList;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;
import org.objectweb.asm.Type;
import java.io.IOException;

import java.util.List;
import java.util.Set;

public class GeotaggedMixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.contains(".diorama.")) {
            return LoadingModList.get().getModFileById("diorama") != null && hasDioramaHooks();
        }

        if (!mixinClassName.contains(".xaero.")) {
            return true;
        }

        return LoadingModList.get().getModFileById("xaeroworldmap") != null && LoadingModList.get().getModFileById("xaerominimap") != null;
    }

    private static boolean hasDioramaHooks() {
        try {
            var provider = MixinService.getService().getBytecodeProvider();
            var overlay = provider.getClassNode("dev.diorama.render.AddonOverlay");
            boolean hasMarker = overlay.methods.stream().anyMatch(method -> method.name.equals("marker")
                    && method.desc.equals("(Ldev/diorama/render/AddonOverlay$Quads;Ldev/diorama/api/Marker;IFFFD)V"));
            boolean hasDraw = overlay.methods.stream().anyMatch(method -> {
                Type[] arguments = Type.getArgumentTypes(method.desc);
                return method.name.equals("drawMarkers") && arguments.length == 4
                        && arguments[1].getDescriptor().equals("Ldev/diorama/render/MapViewport$View;")
                        && arguments[2].getDescriptor().equals("Ldev/diorama/api/DimensionId;")
                        && arguments[3].equals(Type.BOOLEAN_TYPE) && Type.getReturnType(method.desc).equals(Type.VOID_TYPE);
            });
            return hasMarker && hasDraw;
        } catch (ClassNotFoundException | IOException | RuntimeException exception) {
            return false;
        }
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
