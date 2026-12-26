package com.ccr4ft3r.geotaggedscreenshots.mixin;

import net.fabricmc.loader.api.FabricLoader;

import com.ccr4ft3r.geotaggedscreenshots.compat.diorama.DioramaRendererCompatibility;
import com.ccr4ft3r.geotaggedscreenshots.compat.journey.JourneyRendererCompatibility;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.nio.file.Files;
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
            boolean click = (mixinClassName.endsWith(".MapScreenMixin") || mixinClassName.endsWith(".DioramaMouseHandlerMixin"));
            return FabricLoader.getInstance().getModContainer("diorama").map(mod -> DioramaRendererCompatibility.check(path -> {
                var resource = mod.findPath(path);
                return resource.isPresent() ? Files.newInputStream(resource.get()) : null;
            }, click)).orElse(false);
        }

        if (mixinClassName.contains(".journey.")) {
            if (journeyRendererCompatible == null) {
                var journeyMap = FabricLoader.getInstance().getModContainer("journeymap");
                journeyRendererCompatible = journeyMap.map(mod -> JourneyRendererCompatibility.check(path -> {
                    var resource = mod.findPath(path);
                    return resource.isPresent() ? Files.newInputStream(resource.get()) : null;
                })).orElse(false);
            }
            return journeyRendererCompatible;
        }

        if (!mixinClassName.contains(".xaero.")) {
            return true;
        }

        return FabricLoader.getInstance().isModLoaded("xaeroworldmap") && FabricLoader.getInstance().isModLoaded("xaerominimap");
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
