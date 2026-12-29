package com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes;

import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.content.kinetics.transmission.sequencer.SequencedGearshiftBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.tiestoettoet.create_train_parts.content.trains.turntable.TrackTurntableBlockEntity;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.ParrotElement;
import net.createmod.ponder.api.element.ParrotPose;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.createmod.ponder.foundation.instruction.RotateSceneInstruction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackShape;
import net.minecraft.world.phys.Vec3;

/** Ponder scenes for the Turntable Bearing. */
public class TurntableScenes {

	/** How far the camera tilts to look at the underside, and back. */
	private static final float LOOK_UP = 60;

	public static void turntable(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("turntable_bearing", "Turning Trains with the Turntable Bearing");
		scene.configureBasePlate(0, -1, 15);
		scene.scaleSceneView(.55f);
		scene.setSceneOffsetY(-2);

		BlockPos motor = util.grid().at(9, 0, 4);
		BlockPos gearshift = util.grid().at(9, 1, 4);
		BlockPos receiver = util.grid().at(9, 1, 3);
		BlockPos turntable = util.grid().at(9, 2, 4);
		BlockPos station = util.grid().at(12, 4, 0);
		BlockPos comparator = util.grid().at(11, 4, 0);
		BlockPos transmitter = util.grid().at(10, 4, 0);
		BlockPos seat = util.grid().at(3, 6, 4);

		// it starts out inactive, in the standard mode
		scene.world().modifyBlockEntityNBT(util.select().position(turntable), TrackTurntableBlockEntity.class, nbt -> {
			nbt.putBoolean("Active", false);
			nbt.putInt("TurntableStops", 0);
		});
		scene.world().setKineticSpeed(util.select().position(turntable), 0);

		// what turns: the casings within its radius and the track on them, laid either way:
		// the other way is empty until the turn is done. Under the casings, a stand-in for
		// the station, so its marker turns with the track.
		BlockPos markerStandIn = util.grid().at(9, 2, 5);
		Selection turnTrack = util.select().fromTo(6, 4, 4, 12, 4, 4).add(util.select().fromTo(9, 4, 1, 9, 4, 7));
		Selection ground = util.select().layer(3).substract(casings(util));
		Selection track = util.select().fromTo(0, 4, 4, 5, 4, 4).add(util.select().fromTo(9, 4, 8, 9, 4, 11));
		Selection stationBlocks = util.select().fromTo(10, 4, 0, 12, 4, 0);
		Selection trainBlocks = util.select().fromTo(0, 5, 3, 5, 6, 5);

		// the ground and the track on it
		scene.world().showSection(ground, Direction.UP);
		ElementLink<WorldSectionElement> table = scene.world().showIndependentSection(
			casings(util).add(util.select().position(markerStandIn)), Direction.UP);
		scene.idle(10);
		scene.world().showSection(track, Direction.DOWN);
		scene.world().showSectionAndMerge(turnTrack, Direction.DOWN, table);
		scene.idle(20);

		// down below
		scene.addInstruction(new RotateSceneInstruction(LOOK_UP, 0, true));
		scene.idle(25);

		scene.world().showSectionAndMerge(util.select().position(turntable), Direction.DOWN, table);
		scene.idle(15);
		scene.overlay().showText(80)
			.text("The Turntable Bearing goes two blocks below the middle of a straight track, a block between them")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().blockSurface(turntable, Direction.DOWN));
		scene.idle(90);

		scene.world().showSection(util.select().position(gearshift).add(util.select().position(receiver)),
			Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(motor), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.text("A shaft turns it from below. Through a Sequenced Gearshift, it turns by the angle set there each time")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().blockSurface(gearshift, Direction.WEST));
		scene.idle(100);

		scene.overlay().showControls(util.vector().blockSurface(turntable, Direction.DOWN), Pointing.UP, 40)
			.rightClick();
		scene.idle(10);
		scene.overlay().showText(80)
			.text("Right-click it with an empty hand to make it active: only then does it turn what stands on it")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().blockSurface(turntable, Direction.DOWN));
		scene.idle(90);

		// the radius
		Vec3 radiusSlot = util.vector().blockSurface(turntable, Direction.NORTH).add(0, -2 / 16f, 0);
		scene.overlay().showFilterSlotInput(radiusSlot, Direction.NORTH, 90);
		scene.overlay().showControls(radiusSlot, Pointing.LEFT, 60).rightClick();
		scene.idle(10);
		scene.overlay().showOutline(PonderPalette.WHITE, "radius", casings(util), 90);
		scene.overlay().showText(90)
			.text("On its front, the radius: how far around it the track and blocks it turns may reach")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(radiusSlot);
		scene.idle(100);

		// back on top
		scene.addInstruction(new RotateSceneInstruction(-LOOK_UP, 0, true));
		scene.idle(25);

		scene.world().showSection(stationBlocks, Direction.DOWN);
		scene.idle(10);
		ElementLink<WorldSectionElement> train = scene.world().showIndependentSection(trainBlocks, Direction.DOWN);
		ElementLink<ParrotElement> birb =
			scene.special().createBirb(util.vector().centerOf(seat), ParrotPose.FacePointOfInterestPose::new);
		// it looks ahead
		scene.special().movePointOfInterest(util.vector().of(16, 6.5, 4.5));
		scene.idle(20);

		// glue what stands within the radius to the track
		scene.overlay().showOutline(PonderPalette.GREEN, "glue",
			casings(util).add(util.select().fromTo(6, 4, 4, 12, 4, 4)), 80);
		scene.overlay().showControls(util.vector().topOf(9, 3, 6), Pointing.DOWN, 40)
			.withItem(AllItems.SUPER_GLUE.asStack());
		scene.idle(10);
		for (Direction d : new Direction[] { Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST })
			scene.effects().superGlue(util.grid().at(9, 3, 4).relative(d), d.getOpposite(), true);
		scene.overlay().showText(80)
			.text("Glue the blocks around the track to it with Super Glue, and they turn along")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(9, 3, 6));
		scene.idle(90);

		scene.overlay().showControls(util.vector().blockSurface(turntable, Direction.NORTH), Pointing.RIGHT, 40)
			.rightClick();
		scene.idle(10);
		scene.world().modifyBlockEntityNBT(util.select().position(turntable), TrackTurntableBlockEntity.class,
			nbt -> nbt.putBoolean("Active", true));
		scene.overlay().showText(70)
			.text("Activate the bearing, then drive the train onto it")
			.placeNearTarget()
			.pointAt(util.vector().blockSurface(turntable, Direction.NORTH));
		scene.idle(80);

		// the train drives onto it, to the station
		scene.world().moveSection(train, util.vector().of(7, 0, 0), 60);
		scene.special().moveParrot(birb, util.vector().of(7, 0, 0), 60);
		scene.world().animateBogey(util.grid().at(1, 5, 4), 7, 60);
		scene.world().animateBogey(util.grid().at(4, 5, 4), 7, 60);
		scene.idle(60);
		scene.world().animateTrainStation(station, true);
		scene.special().movePointOfInterest(util.vector().of(12.5, 5, 0.5));
		scene.idle(10);
		scene.overlay().showText(80)
			.text("A train standing on it, the station it stops at can give a redstone signal")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(station));
		scene.idle(70);

		// the station's pulse, through the redstone links, to the gearshift
		scene.world().toggleRedstonePower(util.select().position(comparator).add(util.select().position(transmitter)));
		scene.effects().indicateRedstone(transmitter);
		scene.special().movePointOfInterest(util.vector().of(10.5, 4.5, 0.5));
		scene.world().toggleRedstonePower(util.select().position(receiver));
		scene.effects().indicateRedstone(receiver);
		scene.world().cycleBlockProperty(gearshift, SequencedGearshiftBlock.STATE);
		scene.world().setKineticSpeed(util.select().position(turntable), 16);
		scene.overlay().showText(80)
			.text("Through Redstone Links, the pulse starts the gearshift, and the turntable turns a quarter, train and all")
			.placeNearTarget()
			.pointAt(util.vector().topOf(9, 4, 4));

		// the station's marker turns with the track, on the stand-in
		scene.world().setBlock(markerStandIn, com.simibubi.create.AllBlocks.TRACK_STATION.getDefaultState(), false);
		scene.world().modifyBlockEntityNBT(util.select().position(markerStandIn), StationBlockEntity.class,
			nbt -> target(nbt, station.offset(0, 0, 4).subtract(markerStandIn)));
		scene.world().modifyBlockEntityNBT(util.select().position(station), StationBlockEntity.class,
			nbt -> target(nbt, new BlockPos(0, -20, 0)));

		Vec3 pivot = util.vector().of(9.5, 0, 4.5);
		scene.world().configureCenterOfRotation(table, pivot);
		// the train has moved over: its own frame
		scene.world().configureCenterOfRotation(train, pivot.subtract(7, 0, 0));
		scene.world().rotateSection(table, 0, -90, 0, 60);
		scene.world().rotateSection(train, 0, -90, 0, 60);
		// the seat is a block past the middle: the parrot swings round with it
		scene.special().moveParrot(birb, util.vector().of(-1, 0, 1), 60);
		scene.idle(10);
		scene.special().movePointOfInterest(util.vector().of(9.5, 4.5, 11.5));
		scene.world().toggleRedstonePower(util.select().position(comparator).add(util.select().position(transmitter)));
		scene.world().toggleRedstonePower(util.select().position(receiver));
		scene.idle(50);
		// laid down: the track now runs the other way, and the station marks it there
		scene.world().rotateSection(table, 0, 90, 0, 0);
		scene.world().setBlocks(util.select().fromTo(6, 4, 4, 12, 4, 4).substract(util.select().position(9, 4, 4)),
			Blocks.AIR.defaultBlockState(), false);
		scene.world().setBlocks(util.select().fromTo(9, 4, 1, 9, 4, 7), com.simibubi.create.AllBlocks.TRACK
			.getDefaultState().setValue(TrackBlock.SHAPE, TrackShape.ZO), false);
		scene.world().setBlock(markerStandIn, Blocks.AIR.defaultBlockState(), false);
		scene.world().modifyBlockEntityNBT(util.select().position(station), StationBlockEntity.class,
			nbt -> target(nbt, util.grid().at(9, 4, 7).subtract(station)));
		scene.world().cycleBlockProperty(gearshift, SequencedGearshiftBlock.STATE);
		scene.world().setKineticSpeed(util.select().position(turntable), 0);
		scene.world().animateTrainStation(station, false);
		scene.idle(30);

		// and off it goes, the other way
		scene.special().movePointOfInterest(util.vector().of(9.5, 6.5, 24));
		scene.world().moveSection(train, util.vector().of(0, 0, 8), 70);
		scene.special().moveParrot(birb, util.vector().of(0, 0, 8), 70);
		scene.world().animateBogey(util.grid().at(1, 5, 4), 8, 70);
		scene.world().animateBogey(util.grid().at(4, 5, 4), 8, 70);
		scene.overlay().showText(70)
			.text("Laid down on the other track, the train drives off")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(9, 4, 9));
		scene.idle(50);
		scene.world().hideIndependentSection(train, Direction.SOUTH);
		scene.special().hideElement(birb, Direction.SOUTH);
		scene.idle(30);
		scene.markAsFinished();
	}

	public static void turntable45(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("turntable_bearing_diagonal", "Turning Trains by an Eighth");
		scene.configureBasePlate(0, -1, 15);
		scene.scaleSceneView(.55f);
		scene.setSceneOffsetY(-2);

		BlockPos gearshift = util.grid().at(9, 1, 4);
		BlockPos receiver = util.grid().at(9, 1, 3);
		BlockPos turntable = util.grid().at(9, 2, 4);
		BlockPos station = util.grid().at(12, 4, 0);
		BlockPos comparator = util.grid().at(11, 4, 0);
		BlockPos transmitter = util.grid().at(10, 4, 0);
		BlockPos seat = util.grid().at(3, 6, 4);

		// it starts out in the standard mode
		scene.world().modifyBlockEntityNBT(util.select().position(turntable), TrackTurntableBlockEntity.class,
			nbt -> nbt.putInt("TurntableStops", 0));
		scene.world().setKineticSpeed(util.select().position(turntable), 0);

		// the casings turn and stay turned; the track on them is laid down diagonally once
		// turned. Under the casings, a stand-in for the station, so its marker turns along.
		BlockPos markerStandIn = util.grid().at(9, 2, 5);
		Selection straight = util.select().fromTo(6, 4, 4, 12, 4, 4);
		Selection diagonal = util.select().position(7, 4, 2);
		for (int d = 1; d <= 4; d++)
			diagonal = diagonal.add(util.select().position(7 + d, 4, 2 + d));
		Selection ground = util.select().layer(3).substract(casings(util));
		Selection below = util.select().fromTo(9, 0, 3, 9, 2, 4);
		Selection track = util.select().fromTo(0, 4, 4, 5, 4, 4).add(util.select().fromTo(9, 4, 8, 9, 4, 11));
		Selection diagonalTrack = util.select().position(12, 4, 7).add(util.select().position(13, 4, 8))
			.add(util.select().position(14, 4, 9));
		Selection stationBlocks = util.select().fromTo(10, 4, 0, 12, 4, 0);
		Selection trainBlocks = util.select().fromTo(0, 5, 3, 5, 6, 5);

		// everything but the track and the train
		scene.world().showSection(ground.add(below).add(stationBlocks), Direction.UP);
		ElementLink<WorldSectionElement> table = scene.world().showIndependentSection(
			casings(util).add(util.select().position(markerStandIn)), Direction.UP);
		scene.idle(20);

		scene.world().showSection(track, Direction.DOWN);
		ElementLink<WorldSectionElement> turnTrack =
			scene.world().showIndependentSection(straight.add(diagonal), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80)
			.text("A turntable can also turn trains by an eighth, onto diagonal track")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(9, 4, 4));
		scene.idle(90);

		scene.world().showSection(diagonalTrack, Direction.DOWN);
		scene.idle(10);
		scene.overlay().showOutline(PonderPalette.WHITE, "diagonal", diagonalTrack, 80);
		scene.overlay().showText(80)
			.text("Lay the diagonal track so it would run on through the turntable's middle")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(13, 4, 8));
		scene.idle(90);

		// down below
		scene.addInstruction(new RotateSceneInstruction(LOOK_UP, 0, true));
		scene.idle(25);

		Vec3 modes = util.vector().blockSurface(turntable, Direction.WEST).add(0, -2 / 16f, 0);
		scene.overlay().showFilterSlotInput(modes, Direction.WEST, 30);
		scene.overlay().showControls(modes, Pointing.LEFT, 30).showing(AllIcons.I_TOOL_ROTATE);
		scene.overlay().showText(70)
			.text("By default it stops every quarter turn")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(modes);
		scene.idle(80);

		scene.overlay().showFilterSlotInput(modes, Direction.WEST, 70);
		scene.overlay().showControls(modes, Pointing.LEFT, 30).rightClick();
		scene.idle(35);
		scene.world().modifyBlockEntityNBT(util.select().position(turntable), TrackTurntableBlockEntity.class,
			nbt -> nbt.putInt("TurntableStops", 1));
		scene.overlay().showControls(modes, Pointing.LEFT, 40).showing(AllIcons.I_FOLLOW_DIAGONAL);
		scene.overlay().showText(70)
			.text("Set its mode to stop every eighth turn")
			.placeNearTarget()
			.pointAt(modes);
		scene.idle(80);

		scene.overlay().showText(70)
			.text("And let the Sequenced Gearshift turn it by 45 degrees")
			.placeNearTarget()
			.pointAt(util.vector().blockSurface(gearshift, Direction.WEST));
		scene.idle(80);

		// back on top
		scene.addInstruction(new RotateSceneInstruction(-LOOK_UP, 0, true));
		scene.idle(25);

		ElementLink<WorldSectionElement> train = scene.world().showIndependentSection(trainBlocks, Direction.DOWN);
		ElementLink<ParrotElement> birb =
			scene.special().createBirb(util.vector().centerOf(seat), ParrotPose.FacePointOfInterestPose::new);
		// it looks ahead
		scene.special().movePointOfInterest(util.vector().of(16, 6.5, 4.5));
		scene.idle(20);

		scene.world().moveSection(train, util.vector().of(7, 0, 0), 60);
		scene.special().moveParrot(birb, util.vector().of(7, 0, 0), 60);
		scene.world().animateBogey(util.grid().at(1, 5, 4), 7, 60);
		scene.world().animateBogey(util.grid().at(4, 5, 4), 7, 60);
		scene.idle(60);
		scene.world().animateTrainStation(station, true);
		scene.special().movePointOfInterest(util.vector().of(12.5, 5, 0.5));
		scene.idle(20);

		// the station's pulse, through the redstone links, to the gearshift
		scene.world().toggleRedstonePower(util.select().position(comparator).add(util.select().position(transmitter)));
		scene.effects().indicateRedstone(transmitter);
		scene.special().movePointOfInterest(util.vector().of(10.5, 4.5, 0.5));
		scene.world().toggleRedstonePower(util.select().position(receiver));
		scene.effects().indicateRedstone(receiver);
		scene.world().cycleBlockProperty(gearshift, SequencedGearshiftBlock.STATE);
		scene.world().setKineticSpeed(util.select().position(turntable), 16);

		// the station's marker turns with the track, on the stand-in
		scene.world().setBlock(markerStandIn, com.simibubi.create.AllBlocks.TRACK_STATION.getDefaultState(), false);
		scene.world().modifyBlockEntityNBT(util.select().position(markerStandIn), StationBlockEntity.class,
			nbt -> target(nbt, station.offset(0, 0, 4).subtract(markerStandIn)));
		scene.world().modifyBlockEntityNBT(util.select().position(station), StationBlockEntity.class,
			nbt -> target(nbt, new BlockPos(0, -20, 0)));

		Vec3 pivot = util.vector().of(9.5, 0, 4.5);
		scene.world().configureCenterOfRotation(table, pivot);
		scene.world().configureCenterOfRotation(turnTrack, pivot);
		scene.world().configureCenterOfRotation(train, pivot.subtract(7, 0, 0));
		scene.world().rotateSection(table, 0, -45, 0, 40);
		scene.world().rotateSection(turnTrack, 0, -45, 0, 40);
		scene.world().rotateSection(train, 0, -45, 0, 40);
		// the seat is a block past the middle: the parrot swings round with it
		double c = Math.sqrt(.5);
		scene.special().moveParrot(birb, util.vector().of(c - 1, 0, c), 40);
		scene.idle(10);
		scene.special().movePointOfInterest(util.vector().of(13.5, 4.5, 8.5));
		scene.world().toggleRedstonePower(util.select().position(comparator).add(util.select().position(transmitter)));
		scene.world().toggleRedstonePower(util.select().position(receiver));
		scene.idle(30);

		// laid down diagonally
		scene.world().rotateSection(turnTrack, 0, 45, 0, 0);
		scene.world().setBlocks(straight, Blocks.AIR.defaultBlockState(), false);
		scene.world().setBlocks(diagonal, com.simibubi.create.AllBlocks.TRACK.getDefaultState()
			.setValue(TrackBlock.SHAPE, TrackShape.PD), false);
		scene.world().cycleBlockProperty(gearshift, SequencedGearshiftBlock.STATE);
		scene.world().setKineticSpeed(util.select().position(turntable), 0);
		scene.overlay().showText(70)
			.text("It stops on the diagonal, and the track on it is laid down diagonally")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(10, 4, 5));
		scene.idle(40);
		scene.world().animateTrainStation(station, false);
		scene.idle(40);

		// and off it goes, diagonally
		Vec3 off = util.vector().of(6, 0, 6);
		scene.special().movePointOfInterest(util.vector().of(20, 6.5, 15));
		scene.world().moveSection(train, off, 80);
		scene.special().moveParrot(birb, off, 80);
		scene.world().animateBogey(util.grid().at(1, 5, 4), 8.5f, 80);
		scene.world().animateBogey(util.grid().at(4, 5, 4), 8.5f, 80);
		scene.idle(60);
		scene.world().hideIndependentSection(train, Direction.SOUTH);
		scene.special().hideElement(birb, Direction.SOUTH);
		scene.idle(30);
		scene.markAsFinished();
	}

	/** The casings within the turntable's radius, under the track. */
	private static Selection casings(SceneBuildingUtil util) {
		Selection casings = util.select().position(9, 3, 4);
		for (int x = 6; x <= 12; x++)
			for (int z = 1; z <= 7; z++) {
				int dx = x - 9, dz = z - 4;
				if (dx * dx + dz * dz <= 10)
					casings = casings.add(util.select().position(x, 3, z));
			}
		return casings;
	}

	/** Points a station at the track this far from it. */
	private static void target(CompoundTag nbt, BlockPos offset) {
		nbt.putIntArray("TargetTrack", new int[] { offset.getX(), offset.getY(), offset.getZ() });
	}

}
