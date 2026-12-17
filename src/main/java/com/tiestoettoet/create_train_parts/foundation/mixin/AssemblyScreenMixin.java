package com.tiestoettoet.create_train_parts.foundation.mixin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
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
import net.neoforged.neoforge.network.PacketDistributor;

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
	/** The buttons along the bottom besides ours, found once the screen is set up. */
	@Unique
	private List<AbstractWidget> createTrainParts$row;
	@Unique
	private int createTrainParts$rowSource;
	@Unique
	private static final int createTrainParts$GAP = 3;

	private AssemblyScreenMixin(StationBlockEntity be, GlobalStation station) {
		super(be, station);
	}

	@Inject(method = "init", at = @At("RETURN"))
	private void createTrainParts$addElectricButton(CallbackInfo ci) {
		int by = guiTop + background.getHeight() - 24;
		createTrainParts$electricButton = new ElectricAssembleButton(guiLeft + 122, by);
		createTrainParts$electricButton.withCallback(() -> PacketDistributor.sendToServer(
			new AssembleElectricTrainPacket(blockEntity.getBlockPos())));
		createTrainParts$scanCooldown = 0;
		createTrainParts$row = null;
		createTrainParts$updateElectricButton();
		addRenderableWidget(createTrainParts$electricButton);
	}

	@Inject(method = "tick", at = @At("RETURN"))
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

		createTrainParts$layOutRow();
	}

	/**
	 * Lines up the buttons along the bottom, centred on the window like
	 * Create does its two: Create's, any other mods put there, such as
	 * Loconautics' "Assemble as Sable Train", in the order they came in, and
	 * ours last while it shows.
	 */
	@Unique
	private void createTrainParts$layOutRow() {
		int y = guiTop + background.getHeight() - 24;
		// other mods may add theirs after us, so look again when the screen gains one
		if (createTrainParts$row == null || createTrainParts$rowSource != renderables.size()) {
			createTrainParts$rowSource = renderables.size();
			createTrainParts$row = new ArrayList<>();
			for (Renderable renderable : renderables)
				if (renderable instanceof AbstractWidget widget && widget != createTrainParts$electricButton
					&& widget.getY() == y)
					createTrainParts$row.add(widget);
			createTrainParts$row.sort(Comparator.comparingInt(AbstractWidget::getX));
		}
		List<AbstractWidget> row = new ArrayList<>();
		for (AbstractWidget widget : createTrainParts$row)
			if (widget.visible)
				row.add(widget);
		if (createTrainParts$hasPantograph)
			row.add(createTrainParts$electricButton);

		int width = -createTrainParts$GAP;
		for (AbstractWidget widget : row)
			width += widget.getWidth() + createTrainParts$GAP;
		int x = guiLeft + (background.getWidth() - width) / 2;
		for (AbstractWidget widget : row) {
			widget.setX(x);
			x += widget.getWidth() + createTrainParts$GAP;
		}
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
