package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.simibubi.create.content.trains.station.WideIconButton;
import com.tiestoettoet.create_train_parts.CreateTrainParts;

import net.createmod.catnip.gui.element.ScreenElement;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Create's assemble button, with the electric train icon, for the station's assembly screen. */
public class ElectricAssembleButton extends WideIconButton {

	private static final ResourceLocation ICON = CreateTrainParts.asResource("textures/gui/assemble_electric_train.png");
	private static final ScreenElement ELECTRIC_TRAIN = (graphics, x, y) -> graphics.blit(ICON, x, y, 0, 0, 24, 16, 24, 16);

	public ElectricAssembleButton(int x, int y) {
		super(x, y, ELECTRIC_TRAIN);
		toolTip.add(Component.translatable("create_train_parts.station.assemble_electric_train"));
		toolTip.add(Component.translatable("create_train_parts.station.assemble_electric_train.description")
			.withStyle(ChatFormatting.GRAY));
	}

}
