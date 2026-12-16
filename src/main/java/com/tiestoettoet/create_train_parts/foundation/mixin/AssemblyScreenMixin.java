package com.tiestoettoet.create_train_parts.foundation.mixin;

import com.simibubi.create.content.trains.station.AbstractStationScreen;
import com.simibubi.create.content.trains.station.AssemblyScreen;
import com.simibubi.create.content.trains.station.GlobalStation;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.foundation.gui.widget.IconButton;
import com.tiestoettoet.create_train_parts.content.trains.catenary.AssembleElectricTrainPacket;
import com.tiestoettoet.create_train_parts.content.trains.catenary.ElectricAssembleButton;
import com.tiestoettoet.create_train_parts.content.trains.catenary.PantographBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import com.tiestoettoet.create_train_parts.foundation.network.CTPPackets;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Next to Create's "Assemble Train" button, an "Assemble Electric Train"
 * button, shown while a pantograph stands on the train being assembled.
 */
@Mixin(value = AssemblyScreen.class, remap = false)
public abstract class AssemblyScreenMixin extends AbstractStationScreen {

	/** How far round the track to look for a pantograph: sideways and up from the rails. */
	@Unique
	private static final int createTrainParts$SIDE = 3, createTrainParts$UP = 10;

	@Shadow
	private IconButton quitAssembly;
	@Shadow
	private IconButton toggleAssemblyButton;

	@Unique
	private ElectricAssembleButton createTrainParts$electricButton;
	@Unique
	private boolean createTrainParts$hasPantograph;
	@Unique
	private int createTrainParts$scanCooldown;

	private AssemblyScreenMixin(StationBlockEntity be, GlobalStation station) {
		super(be, station);
	}

	@Inject(method = "init", remap = true, at = @At("RETURN"))
	private void createTrainParts$addElectricButton(CallbackInfo ci) {
		int by = guiTop + background.getHeight() - 24;
		createTrainParts$electricButton = new ElectricAssembleButton(guiLeft + 122, by);
		createTrainParts$electricButton.withCallback(() -> CTPPackets.CHANNEL.sendToServer(
			new AssembleElectricTrainPacket(blockEntity.getBlockPos())));
		createTrainParts$scanCooldown = 0;
		createTrainParts$updateElectricButton();
		addRenderableWidget(createTrainParts$electricButton);
	}

	@Inject(method = "tick", remap = true, at = @At("RETURN"))
	private void createTrainParts$tickElectricButton(CallbackInfo ci) {
		if (createTrainParts$electricButton != null)
			createTrainParts$updateElectricButton();
	}

	@Unique
	private void createTrainParts$updateElectricButton() {
		if (createTrainParts$scanCooldown-- <= 0) {
			createTrainParts$scanCooldown = 10;
			createTrainParts$hasPantograph = createTrainParts$findPantograph();
		}
		StationBlockEntityAccessor station = (StationBlockEntityAccessor) blockEntity;
		createTrainParts$electricButton.visible = createTrainParts$hasPantograph;
		createTrainParts$electricButton.active = createTrainParts$hasPantograph && station.createTrainParts$getBogeyCount() > 0;

		// with three buttons (18 + 3 + 26 + 2 + 26 wide), centre them on the window like Create does its two
		int quitX = createTrainParts$hasPantograph ? (background.getWidth() - 75) / 2 : 73;
		quitAssembly.setX(guiLeft + quitX);
		toggleAssemblyButton.setX(guiLeft + quitX + 21);
		createTrainParts$electricButton.setX(guiLeft + quitX + 49);
	}

	/** Whether a pantograph stands over the track the train is being assembled on. */
	@Unique
	private boolean createTrainParts$findPantograph() {
		Level level = blockEntity.getLevel();
		if (level == null || !blockEntity.edgePoint.hasValidTrack())
			return false;
		int length = ((StationBlockEntityAccessor) blockEntity).createTrainParts$getAssemblyLength();
		Direction direction = blockEntity.getAssemblyDirection();
		BlockPos track = blockEntity.edgePoint.getGlobalPosition();
		if (direction == null || track == null)
			return false;
		Direction side = direction.getClockWise();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 1; i <= length; i++)
			for (int s = -createTrainParts$SIDE; s <= createTrainParts$SIDE; s++)
				for (int up = -1; up <= createTrainParts$UP; up++) {
					pos.set(track).move(direction, i).move(side, s).move(Direction.UP, up);
					if (level.getBlockState(pos).getBlock() instanceof PantographBlock)
						return true;
				}
		return false;
	}

}
