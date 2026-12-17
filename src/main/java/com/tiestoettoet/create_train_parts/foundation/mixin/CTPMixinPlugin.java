package com.tiestoettoet.create_train_parts.foundation.mixin;

import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import net.minecraftforge.fml.loading.LoadingModList;

/**
 * Leaves out the mixins into other mods when those mods are not installed. A
 * mixin in {@code compat.<mod id>} only applies with that mod there.
 */
public class CTPMixinPlugin implements IMixinConfigPlugin {

	private static final String COMPAT = ".compat.";

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		int start = mixinClassName.indexOf(COMPAT);
		if (start < 0)
			return true;
		start += COMPAT.length();
		int end = mixinClassName.indexOf('.', start);
		if (end < 0)
			return true;
		String modId = mixinClassName.substring(start, end);
		return LoadingModList.get() != null && LoadingModList.get().getModFileById(modId) != null;
	}

	@Override
	public void onLoad(String mixinPackage) {}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

}
