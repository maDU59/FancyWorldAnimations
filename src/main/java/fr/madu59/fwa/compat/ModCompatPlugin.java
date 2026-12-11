package fr.madu59.fwa.compat;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;


import fr.madu59.fwa.platform.PlatformHelper;

import java.util.List;
import java.util.Set;

public class ModCompatPlugin implements IMixinConfigPlugin {
    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.contains(".sodium.")) {
            return PlatformHelper.isModLoaded("sodium") || PlatformHelper.isModLoaded("embeddium");
        }
        if (mixinClassName.contains(".embeddium.")) {
            return PlatformHelper.isModLoaded("embeddium");
        }
        if (mixinClassName.contains(".iris.")) {
            return PlatformHelper.isModLoaded("iris") || PlatformHelper.isModLoaded("oculus");
        }
        if (mixinClassName.contains(".scholar.")) {
            return PlatformHelper.isModLoaded("scholar");
        }
        if (mixinClassName.contains(".entityculling.")) {
            return PlatformHelper.isModLoaded("entityculling");
        }
        if (mixinClassName.contains(".vulkanmod.")) {
            return PlatformHelper.isModLoaded("vulkanmod");
        }
        return true;
    }

    // Leave these empty/default
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode targetClass, String mixin, IMixinInfo mixinInfo) {}
    @Override public void postApply(String target, ClassNode targetClass, String mixin, IMixinInfo mixinInfo) {}
}