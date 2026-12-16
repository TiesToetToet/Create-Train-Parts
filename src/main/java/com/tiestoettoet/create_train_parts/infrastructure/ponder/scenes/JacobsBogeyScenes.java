package com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.trains.bogey.StandardBogeyBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.tiestoettoet.create_train_parts.content.trains.bogey.JacobsBogey;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class JacobsBogeyScenes {

	/**
	 * Two carriages, one block apart, meeting over x = 6: the front one's Jacobs
	 * bogey at x = 7, the back one's at x = 5.
	 */
	public static void jacobsBogey(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("jacobs_bogey", "Sharing a Bogey with Jacobs Bogies");
		CatenaryPonder.sideView(scene);
		scene.configureBasePlate(1, 0, 12);
		scene.scaleSceneView(.6f);
		scene.setSceneOffsetY(-1);
		scene.showBasePlate();

		for (int x = 13; x >= 0; x--) {
			scene.world().showSection(util.select().position(x, 1, 6), Direction.DOWN);
			scene.idle(1);
		}
		BlockPos station = util.grid().at(11, 1, 3);
		scene.world().showSection(util.select().position(station), Direction.DOWN);
		scene.idle(10);

		BlockPos front = util.grid().at(7, 2, 6), back = util.grid().at(5, 2, 6);
		BlockPos frontOther = util.grid().at(11, 2, 6), backOther = util.grid().at(2, 2, 6);
		// the front carriage's bogeys first: shown together, small bogeys this close would overlap
		scene.world().setBlock(front, AllBlocks.SMALL_BOGEY.getDefaultState(), false);
		ElementLink<WorldSectionElement> train = scene.world().showIndependentSection(
			util.select().position(frontOther), Direction.DOWN);
		scene.idle(3);
		scene.world().showSectionAndMerge(util.select().position(front), Direction.DOWN, train);
		scene.idle(20);

		Vec3 between = util.vector().topOf(6, 1, 6);
		scene.overlay().showText(80)
			.text("Where two carriages meet, they can share one bogie: a Jacobs bogie")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(between);
		scene.idle(90);

		// small, large, then Jacobs, as Create's station cycles bogey designs
		Vec3 frontTrack = util.vector().topOf(8, 0, 6);
		scene.overlay().showControls(frontTrack, Pointing.RIGHT, 15).rightClick();
		scene.idle(6);
		scene.world().setBlock(front, AllBlocks.LARGE_BOGEY.getDefaultState(), false);
		scene.idle(20);
		scene.overlay().showControls(frontTrack, Pointing.RIGHT, 15).rightClick();
		scene.idle(6);
		scene.world().restoreBlocks(util.select().position(front));
		scene.idle(10);
		scene.overlay().showText(90)
			.text("During assembly, click the track next to a bogey to cycle its design: after the large bogey comes the Jacobs bogey")
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.placeNearTarget()
			.pointAt(util.vector().blockSurface(front, Direction.UP));
		scene.idle(100);

		// the next carriage's Jacobs bogey, which joins the first one's straight away
		joinBogeys(scene, front, back);
		scene.world().showSectionAndMerge(util.select().position(back), Direction.DOWN, train);
		scene.idle(3);
		scene.world().showSectionAndMerge(util.select().position(backOther), Direction.DOWN, train);
		scene.idle(15);

		Selection jacobs = util.select().position(front).add(util.select().position(back));
		scene.overlay().showOutline(PonderPalette.GREEN, jacobs, jacobs, 80);
		scene.overlay().showText(100)
			.text("Give the next carriage a Jacobs bogey at the end facing it, with at most "
				+ JacobsBogey.MAX_GAP + " blocks between the carriages: the two join into one bogie under the coupling")
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.placeNearTarget()
			.pointAt(between);
		scene.idle(110);

		scene.world().showSectionAndMerge(util.select().fromTo(7, 2, 5, 12, 3, 7)
			.substract(util.select().position(front))
			.substract(util.select().position(frontOther)), Direction.DOWN, train);
		scene.idle(10);
		scene.world().showSectionAndMerge(util.select().fromTo(1, 2, 5, 5, 2, 7)
			.substract(util.select().position(back))
			.substract(util.select().position(backOther)), Direction.DOWN, train);
		scene.idle(20);

		scene.overlay().showControls(util.vector().topOf(station), Pointing.DOWN, 30).rightClick();
		scene.idle(10);
		scene.world().animateTrainStation(station, true);
		scene.idle(20);
		scene.overlay().showText(90)
			.text("Once assembled, both carriages ride on the shared bogie")
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.placeNearTarget()
			.pointAt(between);
		scene.idle(100);
		scene.overlay().showText(80)
			.text("A Jacobs bogey with no partner works and looks like a small bogey")
			.placeNearTarget()
			.pointAt(util.vector().blockSurface(frontOther, Direction.UP));
		scene.idle(90);

		scene.world().animateTrainStation(station, false);
		scene.world().moveSection(train, util.vector().of(12, 0, 0), 80);
		for (BlockPos bogey : new BlockPos[] { frontOther, front, back, backOther })
			scene.world().animateBogey(bogey, 12, 80);
		scene.idle(40);
		// fade it out before it leaves the plate
		scene.world().hideIndependentSection(train, Direction.EAST);
		scene.idle(20);
		scene.markAsFinished();
	}

	/**
	 * Writes the pairing the client works out for an assembled train into the
	 * two bogeys' data: both point at the coupling, a block away, and the front
	 * one draws the shared frame. On an X-axis bogey, its length runs along +X.
	 */
	private static void joinBogeys(CreateSceneBuilder scene, BlockPos front, BlockPos back) {
		double halfway = (front.getX() - back.getX()) / 2d;
		join(scene, front, (float) -halfway, true);
		join(scene, back, (float) halfway, false);
	}

	private static void join(CreateSceneBuilder scene, BlockPos pos, float offset, boolean drawFrame) {
		JacobsBogey.Placement placement = new JacobsBogey.Placement(offset, 0, 0);
		scene.world().modifyBlockEntity(pos, StandardBogeyBlockEntity.class, be ->
			JacobsBogey.write(be.getBogeyData(), new JacobsBogey.Half(placement, placement, drawFrame, false)));
	}

}
