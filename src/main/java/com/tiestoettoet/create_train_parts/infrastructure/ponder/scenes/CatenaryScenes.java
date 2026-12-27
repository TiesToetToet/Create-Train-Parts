package com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes;

import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryConnectorBlock;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryFeature;
import com.tiestoettoet.create_train_parts.content.trains.catenary.PantographBlock;
import com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes.CatenaryPonder.Wiring;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.ItemStack;

/** Ponder scenes for the overhead wire: connectors, the generator, pantographs and electric trains. */
public class CatenaryScenes {

	public static void overheadWire(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("overhead_wire", "Stringing Overhead Wire");
		CatenaryPonder.sideView(scene);
		scene.configureBasePlate(0, 0, 12);
		scene.scaleSceneView(.65f);
		scene.setSceneOffsetY(-1);
		scene.showBasePlate();
		scene.idle(10);

		BlockPos first = util.grid().at(1, 5, 5);
		BlockPos second = util.grid().at(10, 5, 5);
		BlockPos post = util.grid().at(5, 2, 1);
		BlockPos generator = util.grid().at(2, 1, 2);
		ItemStack wire = CatenaryFeature.CATENARY_WIRE.asStack();
		ItemStack cable = CatenaryFeature.POWER_CABLE.asStack();

		scene.world().showSection(util.select().fromTo(0, 1, 5, 11, 1, 5), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(1, 1, 5, 1, 6, 8).substract(util.select().position(first)),
			Direction.DOWN);
		scene.world().showSection(util.select().fromTo(10, 1, 5, 10, 6, 8).substract(util.select().position(second)),
			Direction.DOWN);
		scene.idle(20);

		scene.overlay().showText(70)
			.text("Catenary Connectors hold up the overhead wire that powers electric trains")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(1, 6, 5));
		scene.idle(80);

		// placed against the girder: on a brace
		scene.overlay().showControls(util.vector().blockSurface(first.above(), Direction.DOWN), Pointing.UP, 30)
			.rightClick()
			.withItem(CatenaryFeature.CATENARY_CONNECTOR.asStack());
		scene.idle(7);
		scene.world().showSection(util.select().position(first), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(70)
			.text("Placed against a girder, a connector stands on a brace")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().centerOf(first));
		scene.idle(80);

		// under a beam: click to swap the brace for the hook
		scene.overlay().showControls(util.vector().centerOf(first), Pointing.UP, 30).rightClick();
		scene.idle(7);
		scene.world().modifyBlock(first, s -> s.setValue(CatenaryConnectorBlock.HOOK, true), false);
		scene.idle(15);
		scene.overlay().showText(70)
			.text("Under a beam, click it to hang it from a hook instead")
			.placeNearTarget()
			.pointAt(util.vector().centerOf(first));
		scene.idle(80);

		scene.world().showSection(util.select().position(second), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(5, 1, 1, 5, 2, 1), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(70)
			.text("On a plain block, it mounts on the face you click: a floor, a wall or a ceiling")
			.placeNearTarget()
			.pointAt(util.vector().centerOf(post));
		scene.idle(80);

		// string the wire
		Wiring wiring = new Wiring()
			.hanging(first, Axis.Z)
			.hanging(second, Axis.Z)
			.generator(generator);
		scene.overlay().showControls(util.vector().centerOf(first), Pointing.DOWN, 20).rightClick().withItem(wire);
		scene.idle(25);
		scene.overlay().showControls(util.vector().centerOf(second), Pointing.DOWN, 20).rightClick().withItem(wire);
		scene.idle(10);
		wiring.link(first, second).show(scene, false);
		scene.idle(15);
		scene.overlay().showText(80)
			.text("Right-click two connectors with Catenary Wire to hang a catenary between them, up to 32 blocks apart")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().of(5, 5.7, 5.5));
		scene.idle(90);

		// power it
		Selection kinetics = util.select().fromTo(2, 1, 2, 3, 1, 2);
		scene.world().showSection(kinetics, Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(kinetics, 32);
		scene.idle(10);
		scene.overlay().showText(70)
			.text("A Catenary Generator turns rotation into power for the wire")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(generator));
		scene.idle(80);

		scene.overlay().showControls(util.vector().topOf(generator), Pointing.DOWN, 20).rightClick().withItem(cable);
		scene.idle(25);
		scene.overlay().showControls(util.vector().centerOf(first), Pointing.DOWN, 20).rightClick().withItem(cable);
		scene.idle(10);
		wiring.link(generator, first).show(scene, true);
		scene.idle(15);
		scene.overlay().showText(70)
			.text("Wired to a connector with Power Cable, it makes the whole wire live")
			.colored(PonderPalette.GREEN)
			.placeNearTarget()
			.pointAt(util.vector().of(5, 5.7, 5.5));
		scene.idle(80);
		scene.overlay().showText(80)
			.text("Power Cable carries power but trains can't draw from it: use it to feed the catenary, or to join stretches of it")
			.placeNearTarget()
			.pointAt(util.vector().centerOf(generator));
		scene.idle(90);

		scene.overlay().showText(80)
			.text("The faster it turns, the higher the voltage: a slow generator makes electric trains slower")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(generator));
		scene.idle(90);
		scene.overlay().showText(80)
			.text("Trains drawing power put extra stress on the generators feeding their wire")
			.placeNearTarget()
			.pointAt(util.vector().topOf(generator));
		scene.idle(90);
		scene.overlay().showText(80)
			.text("Connectors and generators also take Forge Energy (FE) from other mods, which powers the wire without any rotation")
			.placeNearTarget()
			.pointAt(util.vector().centerOf(second));
		scene.idle(90);
		scene.markAsFinished();
	}

	public static void pantograph(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("pantograph", "Picking Up Power with a Pantograph");
		CatenaryPonder.sideView(scene);
		scene.configureBasePlate(0, 0, 12);
		scene.scaleSceneView(.65f);
		scene.setSceneOffsetY(-1);
		scene.showBasePlate();
		scene.idle(10);

		BlockPos pantograph = util.grid().at(6, 4, 6);
		scene.world().showSection(util.select().fromTo(0, 1, 6, 11, 1, 6), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(1, 1, 6, 1, 6, 9), Direction.DOWN);
		scene.world().showSection(util.select().fromTo(10, 1, 6, 10, 6, 9), Direction.DOWN);
		scene.idle(10);
		BlockPos first = util.grid().at(1, 5, 6);
		BlockPos second = util.grid().at(10, 5, 6);
		new Wiring().hanging(first, Axis.Z).hanging(second, Axis.Z).link(first, second).show(scene, true);
		scene.idle(15);
		scene.overlay().showText(60)
			.text("This wire is live: a running generator feeds it")
			.colored(PonderPalette.GREEN)
			.placeNearTarget()
			.pointAt(util.vector().of(6, 5.7, 6.5));
		scene.idle(70);

		scene.world().showIndependentSection(util.select().fromTo(4, 2, 5, 8, 4, 7), Direction.DOWN);
		scene.idle(20);
		scene.overlay().showText(70)
			.text("Place a Pantograph on the roof of a train")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().centerOf(pantograph));
		scene.idle(80);

		scene.world().modifyBlock(pantograph, s -> s.setValue(PantographBlock.RAISED, true), false);
		scene.idle(25);
		scene.overlay().showText(80)
			.text("On a train, it rises to a live wire above it by itself, and folds down where there is none")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().of(6.5, 5.6, 6.5));
		scene.idle(90);
		scene.overlay().showText(80)
			.text("The wire must run right over it, along the middle of the track")
			.placeNearTarget()
			.pointAt(util.vector().of(6.5, 5.6, 6.5));
		scene.idle(90);
		scene.overlay().showText(80)
			.text("While it touches the wire, the train drives on electricity and uses no fuel")
			.placeNearTarget()
			.pointAt(util.vector().topOf(8, 3, 6));
		scene.idle(90);

		// for show: a placed pantograph folds and rises when clicked
		scene.overlay().showControls(util.vector().topOf(pantograph), Pointing.DOWN, 30).rightClick();
		scene.idle(7);
		scene.world().modifyBlock(pantograph, s -> s.setValue(PantographBlock.RAISED, false), false);
		scene.idle(25);
		scene.overlay().showText(70)
			.text("A placed pantograph can be clicked to raise or fold it, just for show")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().centerOf(pantograph));
		scene.idle(50);
		scene.overlay().showControls(util.vector().topOf(pantograph), Pointing.DOWN, 30).rightClick();
		scene.idle(7);
		scene.world().modifyBlock(pantograph, s -> s.setValue(PantographBlock.RAISED, true), false);
		scene.idle(40);

		// a wrench switches the head between one and two blocks wide
		ItemStack wrench = AllItems.WRENCH.asStack();
		scene.overlay().showControls(util.vector().topOf(pantograph), Pointing.DOWN, 30).rightClick().withItem(wrench);
		scene.idle(7);
		scene.world().modifyBlock(pantograph, s -> s.setValue(PantographBlock.WIDTH, 2), false);
		scene.idle(25);
		scene.overlay().showText(70)
			.text("Click it with a Wrench to make its head two blocks wide")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().of(6.5, 5.6, 6.5));
		scene.idle(80);
		scene.overlay().showText(80)
			.text("A wider head stands taller, and still touches a wire running further to the side")
			.placeNearTarget()
			.pointAt(util.vector().of(6.5, 5.6, 6.5));
		scene.idle(90);
		scene.overlay().showControls(util.vector().topOf(pantograph), Pointing.DOWN, 30).rightClick().withItem(wrench);
		scene.idle(7);
		scene.world().modifyBlock(pantograph, s -> s.setValue(PantographBlock.WIDTH, 1), false);
		scene.idle(25);
		scene.overlay().showText(60)
			.text("Click it again to switch back")
			.placeNearTarget()
			.pointAt(util.vector().centerOf(pantograph));
		scene.idle(70);
		scene.markAsFinished();
	}

	public static void electricTrain(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("electric_train", "Assembling Electric Trains");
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
		BlockPos pantograph = util.grid().at(6, 4, 6);
		scene.world().showSection(util.select().position(station), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(2, 1, 6, 2, 6, 9), Direction.DOWN);
		scene.world().showSection(util.select().fromTo(12, 1, 6, 12, 6, 9), Direction.DOWN);
		scene.idle(10);
		BlockPos first = util.grid().at(2, 5, 6);
		BlockPos second = util.grid().at(12, 5, 6);
		new Wiring().hanging(first, Axis.Z).hanging(second, Axis.Z).link(first, second).show(scene, true);
		scene.idle(10);

		ElementLink<WorldSectionElement> train =
			scene.world().showIndependentSection(util.select().fromTo(3, 2, 5, 10, 4, 7), Direction.DOWN);
		scene.idle(20);
		scene.overlay().showText(70)
			.text("A train with a Pantograph on its roof can run on the overhead wire")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().centerOf(pantograph));
		scene.idle(80);

		scene.overlay().showControls(util.vector().topOf(station), Pointing.DOWN, 40).rightClick();
		scene.idle(10);
		scene.overlay().showText(80)
			.text("Assemble it at a Train Station as usual, from the station's screen")
			.attachKeyFrame()
			.placeNearTarget()
			.pointAt(util.vector().topOf(station));
		scene.idle(90);
		scene.overlay().showText(90)
			.text("The Assemble Electric Train button builds a train that runs on the wire alone: no coal, no steam")
			.placeNearTarget()
			.pointAt(util.vector().topOf(station));
		scene.idle(100);
		scene.overlay().showText(90)
			.text("Assembled the normal way, it uses the wire where there is one, before any fuel, and its fuel elsewhere")
			.placeNearTarget()
			.pointAt(util.vector().topOf(station));
		scene.idle(100);

		scene.world().animateTrainStation(station, true);
		scene.world().modifyBlock(pantograph, s -> s.setValue(PantographBlock.RAISED, true), false);
		scene.idle(25);
		scene.overlay().showText(80)
			.text("Once assembled, the pantograph rises to the wire and the train drives on electricity")
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.placeNearTarget()
			.pointAt(util.vector().of(6.5, 5.6, 6.5));
		scene.idle(90);
		scene.overlay().showText(90)
			.text("Without a live wire above it, an electric train can't drive, unless it carries charged Train Accumulators")
			.colored(PonderPalette.RED)
			.placeNearTarget()
			.pointAt(util.vector().centerOf(pantograph));
		scene.idle(100);

		scene.world().animateTrainStation(station, false);
		scene.world().moveSection(train, util.vector().of(12, 0, 0), 80);
		scene.world().animateBogey(util.grid().at(4, 2, 6), 12, 80);
		scene.world().animateBogey(util.grid().at(9, 2, 6), 12, 80);
		scene.idle(40);
		// fade it out before it leaves the plate
		scene.world().hideIndependentSection(train, Direction.EAST);
		scene.idle(20);
		scene.markAsFinished();
	}

}
