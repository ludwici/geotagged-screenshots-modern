package com.ccr4ft3r.geotaggedscreenshots.mixin;

import net.neoforged.fml.loading.LoadingModList;

import com.ccr4ft3r.geotaggedscreenshots.compat.diorama.DioramaRendererCompatibility;
import com.ccr4ft3r.geotaggedscreenshots.compat.journey.JourneyRendererCompatibility;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public class GeotaggedMixinPlugin implements IMixinConfigPlugin {
    private Boolean journeyRendererCompatible;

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
            var diorama = LoadingModList.get().getModFileById("diorama");
            return diorama != null && DioramaRendererCompatibility.check(diorama.getFile().getContents()::openFile,
                    (mixinClassName.endsWith(".MapScreenMixin") || mixinClassName.endsWith(".DioramaMouseHandlerMixin")));
        }

        if (mixinClassName.contains(".journey.")) {
            if (journeyRendererCompatible == null) {
                var journeyMap = LoadingModList.get().getModFileById("journeymap");
                journeyRendererCompatible = journeyMap != null
                        && JourneyRendererCompatibility.check(journeyMap.getFile().getContents()::openFile);
            }
            return journeyRendererCompatible;
        }

        if (!mixinClassName.contains(".xaero.")) {
            return true;
        }

        return LoadingModList.get().getModFileById("xaeroworldmap") != null && LoadingModList.get().getModFileById("xaerominimap") != null;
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
