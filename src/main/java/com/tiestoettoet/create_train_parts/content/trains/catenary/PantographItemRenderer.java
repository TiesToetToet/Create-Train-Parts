package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModelRenderer;
import com.simibubi.create.foundation.item.render.PartialItemModelRenderer;
import com.simibubi.create.foundation.item.render.SimpleCustomRenderer;

import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Shows the pantograph item partly raised, which a plain item model can't do. */
public class PantographItemRenderer extends CustomRenderedItemModelRenderer {

	/**
	 * The client extension that draws a pantograph item with this renderer.
	 * Registration calls this instead of creating the renderer itself, so
	 * dedicated servers, which lack the renderer's client superclasses, never
	 * have to load this class.
	 */
	public static IClientItemExtensions extension(Item item) {
		return SimpleCustomRenderer.create(item, new PantographItemRenderer());
	}

	@Override
	protected void render(ItemStack stack, CustomRenderedItemModel model, PartialItemModelRenderer renderer,
		ItemDisplayContext transformType, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
		renderer.render(model.getOriginalModel(), light);
		boolean wooden = stack.getItem() instanceof BlockItem item && Pantograph.isWooden(item.getBlock().defaultBlockState());
		Pantograph.render(0, Pantograph.ITEM_ANGLE, wooden, (partial, transform) -> {
			ms.pushPose();
			// the parts are placed from the block's corner, the renderer works from its centre
			ms.translate(-.5f, -.5f, -.5f);
			transform.accept(TransformStack.of(ms));
			ms.translate(.5f, .5f, .5f);
			renderer.render(partial.get(), light);
			ms.popPose();
		});
	}

}
