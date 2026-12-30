package com.tiestoettoet.create_train_parts.content.trains.speedometer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsHandler;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.TrainHUD;
import com.tiestoettoet.create_train_parts.content.trains.accumulator.TrainBattery;
import com.tiestoettoet.create_train_parts.content.trains.accumulator.TrainBatteryClient;
import com.tiestoettoet.create_train_parts.content.trains.accumulator.TrainBatteryPacket;
import com.tiestoettoet.create_train_parts.content.trains.catenary.ElectricContraption;
import net.minecraft.network.chat.Component;
import com.simibubi.create.infrastructure.config.AllConfigs;
import com.simibubi.create.infrastructure.config.CTrains;
import com.tiestoettoet.create_train_parts.CreateTrainParts;
import com.tiestoettoet.create_train_parts.compat.loconautics.LoconauticsSpeedometer;
import com.tiestoettoet.create_train_parts.compat.sable.SableCompat;
import net.neoforged.fml.ModList;
import com.tiestoettoet.create_train_parts.content.trains.catenary.ElectricTrain;
import com.tiestoettoet.create_train_parts.infrastructure.config.CTPClientConfig;
import com.tiestoettoet.create_train_parts.infrastructure.config.CTPServerConfig;

import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * A round speedometer beside the hotbar while driving a train with goggles on.
 * The scale runs up to the fastest a driven train may go by the configs; ticks
 * past what an unpowered train can reach are red, and fuel or a live wire
 * lets the needle into them.
 */
@EventBusSubscriber(value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class TrainSpeedometer {

	private static final ResourceLocation DIAL = CreateTrainParts.asResource("textures/gui/speedometer.png");
	private static final ResourceLocation ELECTRIC = CreateTrainParts.asResource("textures/gui/speedometer_electric.png");
	private static final int SIZE = 64;
	/** Degrees from straight up to the ends of the scale. */
	private static final float SWEEP = 135;
	/** One block per second in kilometres (blocks) per hour. */
	private static final float KMH = 3.6f;

	private static final int TICK = 0xFFE8DCC8;
	private static final int TICK_OVER = 0xFFA83A2E;
	private static final int NEEDLE = 0xFFE0402A;
	private static final int HUB = 0xFFD89A3C;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int TEXT_FUEL = 0xFFFFB060;
	private static final int TEXT_ELECTRIC = 0xFF80CCFF;
	private static final int TEXT_BATTERY = 0xFF9BE07A;
	private static final int BAR_FRAME = 0xFF2A2420;
	private static final int BAR_BACK = 0xFF4A3F36;
	private static final int BAR_FULL = 0xFF6CC24A;
	private static final int BAR_HALF = 0xFFE0C040;
	private static final int BAR_LOW = 0xFFD0402A;
	private static final int BAR_CHARGING = 0xFF60B8F0;

	public static final LayeredDraw.Layer LAYER = TrainSpeedometer::render;

	private static final LerpedFloat needle = LerpedFloat.linear();
	private static Power power = Power.NONE;
	private static float topSpeed;
	/** The train's accumulators, if it has any: what the server last said, and the bar easing to it. */
	private static TrainBatteryPacket battery;
	private static final LerpedFloat charge = LerpedFloat.linear();

	private enum Power { NONE, FUEL, ELECTRIC, BATTERY, NO_WIRE }

	private static final boolean LOCONAUTICS = ModList.get().isLoaded(SableCompat.LOCONAUTICS);
	/** Driving a Loconautics train from its Analog Controller, rather than Create's controls. */
	private static boolean analog;
	/** The top of the scale while driving a Loconautics train: its own top speed counts too. */
	private static int analogMax;

	private static final Component NO_WIRE = Component.translatable("create_train_parts.train.no_wire");
	private static final Component BATTERY_EMPTY = Component.translatable("create_train_parts.train.battery_empty");

	@SubscribeEvent
	public static void registerLayer(RegisterGuiLayersEvent event) {
		event.registerAbove(VanillaGuiLayers.HOTBAR, CreateTrainParts.asResource("train_speedometer"), LAYER);
	}

	public static void tick() {
		Train train = train();
		analog = train == null && tickAnalog();
		if (analog)
			return;
		if (train == null) {
			needle.setValue(0);
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		CTrains config = AllConfigs.server().trains;
		boolean electric = ((ElectricTrain) train).createTrainParts$touchingWire(mc.level.getGameTime());
		boolean fuel = train.fuelTicks > 0;
		boolean electricOnly = ControlsHandler.getContraption() instanceof CarriageContraptionEntity cce
			&& ElectricContraption.isElectricOnly(cce.getContraption());
		battery = TrainBatteryClient.get(train.id);
		boolean onBattery = !electric && battery != null && battery.powering();
		power = electric ? Power.ELECTRIC : onBattery ? Power.BATTERY : electricOnly ? Power.NO_WIRE
			: fuel ? Power.FUEL : Power.NONE;
		if (battery != null && battery.capacity() > 0) {
			float target = (float) battery.energy() / battery.capacity();
			if (charge.getChaseTarget() == 0 && charge.getValue() == 0)
				charge.setValue(target);
			charge.chase(target, .3f, Chaser.EXP);
			charge.tickChaser();
		} else
			charge.setValue(0);

		// an electric train away from a live wire says so, above Create's train bar, goggles or not
		Component prompt = battery != null ? BATTERY_EMPTY : NO_WIRE;
		if (power == Power.NO_WIRE && (TrainHUD.currentPrompt == null || TrainHUD.currentPrompt == NO_WIRE
			|| TrainHUD.currentPrompt == BATTERY_EMPTY)) {
			TrainHUD.currentPrompt = prompt;
			TrainHUD.currentPromptShadow = false;
			TrainHUD.promptKeepAlive = 5;
		}

		// the red starts where an unpowered train tops out, so fuel or a wire drives into it
		topSpeed = config.trainTopSpeed.getF() * manual() * KMH;

		needle.chase(Math.abs(train.speed) * 20 * KMH, .4f, Chaser.EXP);
		needle.tickChaser();
	}

	/**
	 * A Loconautics train driven from its Analog Controller: the same dial, its
	 * red past the train's own top speed. It runs on neither fuel nor a wire.
	 */
	private static boolean tickAnalog() {
		double[] driven = LOCONAUTICS ? LoconauticsSpeedometer.driven() : null;
		if (driven == null)
			return false;
		power = Power.NONE;
		battery = null;
		charge.setValue(0);
		float top = (float) driven[1] * 20 * KMH;
		topSpeed = top > 0 ? top : Float.MAX_VALUE;
		analogMax = Math.max(dialMax(), top > 0 ? (int) Math.ceil(top / 20) * 20 : 0);
		needle.chase(Math.abs(driven[0]) * 20 * KMH, .4f, Chaser.EXP);
		needle.tickChaser();
		return true;
	}

	private static Train train() {
		if (!(ControlsHandler.getContraption() instanceof CarriageContraptionEntity cce))
			return null;
		Carriage carriage = cce.getCarriage();
		return carriage == null ? null : carriage.train;
	}

	/** Driving by hand, Create caps a train at this share of its top speed. */
	private static float manual() {
		return AllConfigs.server().trains.manualTrainSpeedModifier.getF();
	}

	/** The top of the scale: the fastest a driven train may go, rounded up to the next 20. */
	private static int dialMax() {
		CTrains config = AllConfigs.server().trains;
		float fastest = Math.max(config.trainTopSpeed.getF(), Math.max(config.poweredTrainTopSpeed.getF(),
			Math.max(CTPServerConfig.ELECTRIC_TRAIN_TOP_SPEED.get().floatValue(),
				CTPServerConfig.BATTERY_TRAIN_TOP_SPEED.get().floatValue())));
		return Math.max(20, (int) Math.ceil(fastest * manual() * KMH / 20) * 20);
	}

	/** A little battery, 6 by 10, for running on the accumulators. */
	private static void drawBattery(GuiGraphics graphics, int x, int y, int colour) {
		graphics.fill(x + 2, y, x + 4, y + 1, colour);
		graphics.fill(x, y + 1, x + 6, y + 10, colour);
		graphics.fill(x + 1, y + 2, x + 5, y + 9, BAR_FRAME);
		graphics.fill(x + 1, y + 5, x + 5, y + 9, colour);
	}

	/**
	 * The accumulators' charge: a bar beside the dial, its top the most the
	 * train can store. Green, yellow, then red as it empties; blue while
	 * charging under a wire or braking, with the share above it.
	 */
	private static void drawChargeBar(GuiGraphics graphics, Font font, int x, int y, float partialTicks, long gameTime) {
		int width = 6, height = 52;
		float share = Math.max(0, Math.min(1, charge.getValue(partialTicks)));
		TrainBattery.Mode mode = TrainBatteryClient.mode(battery);
		boolean charging = mode == TrainBattery.Mode.CHARGING || mode == TrainBattery.Mode.REGENERATING;
		int fill = charging ? BAR_CHARGING : share > .5f ? BAR_FULL : share > .2f ? BAR_HALF : BAR_LOW;

		// percentage on top, then the frame, then the charge from the bottom up
		String label = Math.round(share * 100) + "%";
		PoseStack ms = graphics.pose();
		ms.pushPose();
		ms.translate(x + width / 2f, y - 4, 0);
		ms.scale(.5f, .5f, 1);
		graphics.drawString(font, label, -font.width(label) / 2, -4, charging ? BAR_CHARGING : TICK, false);
		ms.popPose();
		graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, BAR_FRAME);
		graphics.fill(x, y, x + width, y + height, BAR_BACK);
		int filled = Math.round(height * share);
		// nearly empty, the last bit blinks
		if (filled > 0 && !(share < .1f && !charging && (gameTime / 10) % 2 == 0))
			graphics.fill(x, y + height - filled, x + width, y + height, fill);
		// notches every quarter
		for (int i = 1; i < 4; i++)
			graphics.fill(x, y + height * i / 4, x + width, y + height * i / 4 + 1, BAR_FRAME);
		// charging, a chevron climbs the bar
		if (charging) {
			int climb = (int) ((gameTime / 2) % height);
			int cy = y + height - climb;
			graphics.fill(x + 2, cy - 2, x + 4, cy - 1, 0xFFFFFFFF);
			graphics.fill(x + 1, cy - 1, x + 5, cy, 0xFFFFFFFF);
		}
	}

	private static float angle(float value, int max) {
		return -SWEEP + 2 * SWEEP * Math.min(value, max) / max;
	}

	private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (!CTPClientConfig.SHOW_SPEEDOMETER.get() || mc.options.hideGui || mc.player == null || mc.gameMode.getPlayerMode() == GameType.SPECTATOR)
			return;
		if (!GogglesItem.isWearingGoggles(mc.player))
			return;
		if (!analog && (ControlsHandler.getControlsPos() == null || train() == null))
			return;

		float partialTicks = deltaTracker.getGameTimeDeltaPartialTick(false);
		Font font = mc.font;
		PoseStack ms = graphics.pose();
		int max = analog ? analogMax : dialMax();
		// right of the hotbar, resting on the bottom of the screen
		int x = graphics.guiWidth() / 2 + 91 + 6;
		int y = graphics.guiHeight() - SIZE - 1;
		float cx = x + SIZE / 2f;
		float cy = y + SIZE / 2f;

		graphics.blit(DIAL, x, y, 0, 0, SIZE, SIZE, SIZE, SIZE);

		// ticks every 10, longer every 20
		for (int v = 0; v <= max; v += 10) {
			boolean major = v % 20 == 0;
			ms.pushPose();
			ms.translate(cx, cy, 0);
			ms.mulPose(Axis.ZP.rotationDegrees(angle(v, max)));
			ms.translate(-.5f, 0, 0);
			graphics.fill(0, -26, 1, major ? -21 : -23, v > topSpeed + .5f ? TICK_OVER : TICK);
			ms.popPose();
		}

		// numbers, few enough that they don't crowd
		int step = max <= 120 ? 20 : max <= 240 ? 40 : 80;
		for (int v = 0; v <= max; v += step) {
			double a = Math.toRadians(angle(v, max));
			String label = String.valueOf(v);
			ms.pushPose();
			ms.translate(cx + Math.sin(a) * 15.5, cy - Math.cos(a) * 15.5, 0);
			ms.scale(.5f, .5f, 1);
			graphics.drawString(font, label, -font.width(label) / 2, -4, v > topSpeed + .5f ? TICK_OVER : TICK, false);
			ms.popPose();
		}

		// read out, coloured by what powers the train
		float speed = needle.getValue(partialTicks);
		int colour = power == Power.ELECTRIC ? TEXT_ELECTRIC : power == Power.BATTERY ? TEXT_BATTERY
			: power == Power.FUEL ? TEXT_FUEL : TEXT;
		String value = String.valueOf(Math.round(speed));
		graphics.drawString(font, value, (int) cx - font.width(value) / 2, (int) cy + 8, colour);
		// below it, what powers the train: coal, a lightning bolt or nothing
		if (power == Power.FUEL) {
			ms.pushPose();
			ms.translate(cx - 4, cy + 17, 0);
			ms.scale(.5f, .5f, 1);
			graphics.renderItem(new ItemStack(Items.COAL), 0, 0);
			ms.popPose();
		} else if (power == Power.ELECTRIC)
			graphics.blit(ELECTRIC, (int) cx - 4, (int) cy + 17, 0, 0, 8, 10, 8, 10);
		else if (power == Power.BATTERY)
			drawBattery(graphics, (int) cx - 3, (int) cy + 17, TEXT_BATTERY);
		else if (power == Power.NO_WIRE && (mc.level.getGameTime() / 10) % 2 == 0) {
			// a dark red, blinking bolt: electric, but no wire to run on
			RenderSystem.setShaderColor(.75f, .2f, .15f, 1);
			graphics.blit(ELECTRIC, (int) cx - 4, (int) cy + 17, 0, 0, 8, 10, 8, 10);
			RenderSystem.setShaderColor(1, 1, 1, 1);
		}

		if (battery != null && battery.capacity() > 0)
			drawChargeBar(graphics, font, x + SIZE + 2, y + 4, partialTicks, mc.level.getGameTime());

		// needle and hub
		ms.pushPose();
		ms.translate(cx, cy, 100);
		ms.mulPose(Axis.ZP.rotationDegrees(angle(speed, max)));
		ms.translate(-.5f, 0, 0);
		graphics.fill(0, -24, 1, 4, NEEDLE);
		ms.popPose();
		ms.pushPose();
		ms.translate(0, 0, 100);
		graphics.fill((int) cx - 2, (int) cy - 2, (int) cx + 2, (int) cy + 2, HUB);
		ms.popPose();
	}

}
