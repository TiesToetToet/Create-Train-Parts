package com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes;

import java.util.List;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.tiestoettoet.create_train_parts.content.trains.accumulator.TrainAccumulatorBlock;
import com.tiestoettoet.create_train_parts.content.trains.catenary.PantographBlock;
import com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes.CatenaryPonder.Wiring;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;

/** Ponder scenes for the train accumulator, placed and on a train. */
public class AccumulatorScenes {

	public static void accumulator(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("accumulator", "Storing Energy in Train Accumulators");
		CatenaryPonder.sideView(scene);
		scene.configureBasePlate(0, 0, 7);
		scene.showBasePlate();
		scene.idle(10);

		BlockPos bottom = util.grid().at(3, 1, 3);
		BlockPos middle = bottom.above();
		BlockPos top = middle.above();
		BlockPos generator = util.grid().at(4, 1, 3);

		// alone at first
		scene.world().modifyBlock(bottom, s -> s.setValue(TrainAccumulatorBlock.UP, false), false);
		scene.world().showSection(util.select().position(bottom), Direction.DOWN);
		scene.idle(20);
		scene.overlay().showText(60)
			.text("Train Accumulators store energy (FE)")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().centerOf(bottom));
		scene.idle(70);

		Selection kinetics = util.select().fromTo(4, 1, 3, 5, 1, 3);
		scene.world().showSection(kinetics, Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(kinetics, 32);
		scene.overlay().showText(70)
			.text("They charge from anything that gives out FE, like a turning Catenary Generator next to them")
			.placeNearTarget()
			.pointAt(util.vector().topOf(generator));
		List<List<BlockPos>> single = List.of(List.of(bottom));
		CatenaryPonder.chargeOver(scene, util, single, 0, .7, 60);
		scene.idle(20);
		scene.overlay().showText(60)
			.text("The bar inside shows how full it is")
			.placeNearTarget()
			.pointAt(util.vector().centerOf(bottom));
		scene.idle(70);

		// stacked: one tall battery, filled from the bottom up
		scene.world().modifyBlock(bottom, s -> s.setValue(TrainAccumulatorBlock.UP, true), false);
		scene.world().showSection(util.select().position(middle), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(top), Direction.DOWN);
		scene.idle(20);
		scene.overlay().showText(70)
			.text("Stacked on top of each other, accumulators join into one taller battery")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().centerOf(middle));
		List<List<BlockPos>> stack = List.of(List.of(bottom, middle, top));
		CatenaryPonder.charge(scene, util, stack, .7 / 3);
		scene.idle(80);
		scene.overlay().showText(80)
			.text("It fills from the bottom up, like a tank, and empties from the top down")
			.placeNearTarget()
			.pointAt(util.vector().centerOf(middle));
		CatenaryPonder.chargeOver(scene, util, stack, .7 / 3, .8, 80);
		scene.idle(20);
		scene.overlay().showText(70)
			.text("Energy taken from or given to any of its blocks counts for the whole stack")
			.placeNearTarget()
			.pointAt(util.vector().centerOf(top));
		scene.idle(80);

		// read by a comparator
		BlockPos comparator = util.grid().at(2, 1, 3);
		BlockPos lamp = util.grid().at(1, 1, 3);
		scene.world().showSection(util.select().fromTo(1, 1, 3, 2, 1, 3), Direction.DOWN);
		scene.idle(10);
		scene.world().modifyBlock(comparator, s -> s.setValue(ComparatorBlock.POWERED, true), false);
		scene.world().modifyBlock(lamp, s -> s.setValue(RedstoneLampBlock.LIT, true), false);
		scene.effects().indicateRedstone(comparator);
		scene.overlay().showText(70)
			.text("A Comparator reads how full the whole stack is")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(comparator));
		scene.idle(80);
		scene.overlay().showText(70)
			.text("Engineer's Goggles show the energy it holds")
			.placeNearTarget()
			.pointAt(util.vector().centerOf(top));
		scene.idle(80);
		scene.markAsFinished();
	}

	public static void onTrain(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("accumulator_train", "Train Accumulators on Trains");
		CatenaryPonder.sideView(scene);
		scene.configureBasePlate(0, 0, 15);
		scene.scaleSceneView(.65f);
		scene.setSceneOffsetY(-1);
		scene.showBasePlate();

		for (int x = 14; x >= 0; x--) {
			scene.world().showSection(util.select().position(x, 1, 6), Direction.DOWN);
			scene.idle(1);
		}
		scene.world().showSection(util.select().fromTo(1, 1, 6, 1, 6, 9), Direction.DOWN);
		scene.world().showSection(util.select().fromTo(7, 1, 6, 7, 6, 9), Direction.DOWN);
		scene.idle(10);
		BlockPos first = util.grid().at(1, 5, 6);
		BlockPos second = util.grid().at(7, 5, 6);
		new Wiring().hanging(first, Axis.Z).hanging(second, Axis.Z).link(first, second).show(scene, true);

		BlockPos pantograph = util.grid().at(4, 4, 6);
		// in a row behind the pantograph, so it stays in sight
		List<List<BlockPos>> stacks = List.of(
			List.of(util.grid().at(3, 3, 7), util.grid().at(3, 4, 7)),
			List.of(util.grid().at(4, 3, 7), util.grid().at(4, 4, 7)),
			List.of(util.grid().at(5, 3, 7), util.grid().at(5, 4, 7)));
		CatenaryPonder.charge(scene, util, stacks, .15);
		ElementLink<WorldSectionElement> train =
			scene.world().showIndependentSection(util.select().fromTo(2, 2, 5, 6, 4, 7), Direction.DOWN);
		scene.idle(15);
		scene.world().modifyBlock(pantograph, s -> s.setValue(PantographBlock.RAISED, true), false);
		scene.idle(15);

		scene.overlay().showText(70)
			.text("Train Accumulators can ride along on a train")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().centerOf(3, 4, 7));
		scene.idle(80);
		scene.overlay().showText(70)
			.text("Together, they work as one battery for the whole train")
			.placeNearTarget()
			.pointAt(util.vector().centerOf(5, 4, 7));
		scene.idle(80);

		scene.overlay().showText(80)
			.text("Under a live wire, they charge, which adds to the load on the wire's generators")
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.placeNearTarget()
			.pointAt(util.vector().of(4.5, 5.6, 6.5));
		CatenaryPonder.chargeOver(scene, util, stacks, .15, .9, 70);
		scene.idle(20);

		scene.overlay().showText(80)
			.text("Away from the wire, they drive the train, slower than the wire does, until they run down")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().centerOf(5, 4, 7));
		scene.idle(30);
		scene.world().modifyBlock(pantograph, s -> s.setValue(PantographBlock.RAISED, false), false);
		scene.world().moveSection(train, util.vector().of(7, 0, 0), 80);
		scene.world().animateBogey(util.grid().at(3, 2, 6), 7, 80);
		scene.world().animateBogey(util.grid().at(5, 2, 6), 7, 80);
		CatenaryPonder.chargeOver(scene, util, stacks, .9, .45, 80);
		scene.idle(20);

		scene.overlay().showText(90)
			.text("This lets even an electric train drive where there is no wire, as long as the charge lasts")
			.placeNearTarget()
			.pointAt(util.vector().centerOf(10, 4, 7));
		scene.idle(100);
		scene.overlay().showText(90)
			.text("Rolling to a stop puts some energy back; braking with the brake key doesn't")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().centerOf(12, 4, 7));
		scene.idle(100);
		scene.overlay().showText(90)
			.text("Only so many stacks count on one train, as set in the server config, however tall each stack is")
			.placeNearTarget()
			.pointAt(util.vector().centerOf(10, 4, 7));
		scene.idle(100);
		scene.overlay().showText(80)
			.text("While driving, the train's speedometer shows the charge")
			.placeNearTarget()
			.pointAt(util.vector().topOf(13, 3, 6));
		scene.idle(90);
		scene.markAsFinished();
	}

}
