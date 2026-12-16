package com.tiestoettoet.create_train_parts.compat.createaddition;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryConnectorBlockEntity;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryGeneratorBlockEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

/**
 * Create Crafts & Additions, when it is installed: its wires attach to our
 * generators and connectors, and our wires to its connectors. Nothing here
 * touches its classes; they are only loaded, through {@link CreateAdditionNodes},
 * once it is known to be there.
 */
public final class CreateAdditionCompat {

	public static final String MOD_ID = "createaddition";
	private static Boolean loaded;

	private CreateAdditionCompat() {}

	public static boolean isLoaded() {
		if (loaded == null)
			loaded = ModList.get() != null && ModList.get().isLoaded(MOD_ID);
		return loaded;
	}

	/** A generator, which takes Crafts & Additions wires when that mod is there. */
	public static CatenaryGeneratorBlockEntity generator(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		return isLoaded() ? CreateAdditionNodes.generator(type, pos, state) : new CatenaryGeneratorBlockEntity(type, pos, state);
	}

	/** A connector, which takes Crafts & Additions wires when that mod is there. */
	public static CatenaryConnectorBlockEntity connector(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		return isLoaded() ? CreateAdditionNodes.connector(type, pos, state) : new CatenaryConnectorBlockEntity(type, pos, state);
	}

	/** Whether there is a Crafts & Additions wire node here, like one of its connectors, that isn't one of ours. */
	public static boolean isForeignNode(Level level, BlockPos pos) {
		return isLoaded() && CreateAdditionNodes.isForeignNode(level, pos);
	}

	/** Where our wire attaches to the Crafts & Additions node here, or null if there is none. */
	@Nullable
	public static Vec3 foreignAttach(Level level, BlockPos pos) {
		return isLoaded() ? CreateAdditionNodes.foreignAttach(level, pos) : null;
	}

	/** Takes up to this much energy from the Crafts & Additions network of the node here, returning how much it got. */
	public static int drawFromForeign(Level level, BlockPos pos, int amount) {
		return isLoaded() ? CreateAdditionNodes.draw(level, pos, amount) : 0;
	}

	/** Draws the Crafts & Additions wires of one of our blocks. Client only. */
	public static void renderWires(BlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light,
		int overlay) {
		if (isLoaded())
			CreateAdditionClient.renderWires(be, partialTicks, ms, buffer, light, overlay);
	}

}
