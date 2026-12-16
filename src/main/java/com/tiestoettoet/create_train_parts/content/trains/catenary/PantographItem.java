package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.function.Consumer;

import com.simibubi.create.foundation.item.render.SimpleCustomRenderer;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** A pantograph's item, shown partly raised by {@link PantographItemRenderer}. */
public class PantographItem extends BlockItem {

	public PantographItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(SimpleCustomRenderer.create(this, new PantographItemRenderer()));
	}

}
