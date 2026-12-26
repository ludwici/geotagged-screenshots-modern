package com.ccr4ft3r.geotaggedscreenshots.mixin;

import net.neoforged.fml.loading.FMLLoader;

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
            var diorama = FMLLoader.getCurrent().getLoadingModList().getModFileById("diorama");
            return diorama != null && DioramaRendererCompatibility.check(diorama.getFile().getContents()::openFile,
                    mixinClassName.endsWith(".MapScreenMixin"));
        }

        if (mixinClassName.contains(".journey.")) {
            if (journeyRendererCompatible == null) {
                var journeyMap = FMLLoader.getCurrent().getLoadingModList().getModFileById("journeymap");
                journeyRendererCompatible = journeyMap != null
                        && JourneyRendererCompatibility.check(journeyMap.getFile().getContents()::openFile);
            }
            return journeyRendererCompatible;
        }

        if (!mixinClassName.contains(".xaero.")) {
            return true;
        }

        return FMLLoader.getCurrent().getLoadingModList().getModFileById("xaeroworldmap") != null && FMLLoader.getCurrent().getLoadingModList().getModFileById("xaerominimap") != null;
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
