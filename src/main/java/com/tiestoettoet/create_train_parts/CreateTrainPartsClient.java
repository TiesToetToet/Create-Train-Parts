package com.tiestoettoet.create_train_parts;

import com.simibubi.create.content.trains.bogey.BogeyStyle;
import com.tiestoettoet.create_train_parts.content.trains.bogey.JacobsBogeyRenderer;
import com.tiestoettoet.create_train_parts.content.trains.bogey.JacobsBogeyVisual;
import com.tiestoettoet.create_train_parts.foundation.mixin.BogeyStyleRendererAccessor;
import com.simibubi.create.CreateClient;
import com.simibubi.create.compat.Mods;
import com.simibubi.create.compat.ftb.FTBIntegration;
//import com.simibubi.create.compat.sodium.SodiumCompat;
import com.simibubi.create.content.contraptions.glue.SuperGlueSelectionHandler;
import com.simibubi.create.content.decoration.encasing.CasingConnectivity;
import com.simibubi.create.content.equipment.bell.SoulPulseEffectHandler;
import com.simibubi.create.content.equipment.potatoCannon.PotatoCannonRenderHandler;
import com.simibubi.create.content.equipment.zapper.ZapperRenderHandler;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.CogWheelBlock;
import com.simibubi.create.content.kinetics.waterwheel.WaterWheelRenderer;
import com.simibubi.create.content.schematics.client.ClientSchematicLoader;
import com.simibubi.create.content.schematics.client.SchematicAndQuillHandler;
import com.simibubi.create.content.schematics.client.SchematicHandler;
import com.simibubi.create.content.trains.GlobalRailwayManager;
import com.tiestoettoet.create_train_parts.foundation.ClientResourceReloadListener;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsClient;
import com.simibubi.create.foundation.model.ModelSwapper;
import com.simibubi.create.foundation.ponder.CreatePonderPlugin;
import com.simibubi.create.foundation.render.AllInstanceTypes;

import com.tiestoettoet.create_train_parts.foundation.ponder.CreateTrainPartsPonderPlugin;
import com.tiestoettoet.create_train_parts.foundation.render.CTPartialModels;
import com.tiestoettoet.create_train_parts.foundation.render.CopycatTextures;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBufferCache;
import net.createmod.ponder.foundation.PonderIndex;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.common.MinecraftForge;

@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = CreateTrainParts.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class CreateTrainPartsClient {


	public static final ClientResourceReloadListener RESOURCE_RELOAD_LISTENER = new ClientResourceReloadListener();

    public static void onCtorClient(IEventBus modEventBus, IEventBus forgeEventBus) {

        modEventBus.addListener(CreateTrainPartsClient::clientInit);

        AllInstanceTypes.init();
        // Partial models must exist before the first model bake, which can run
        // alongside client setup, or they stay unbaked until a resource reload.
        AllPartialModels.init();
        ((BogeyStyleRendererAccessor) com.simibubi.create.AllBogeyStyles.STANDARD).createTrainParts$getSizeRenderers()
                .put(AllBogeySizes.JACOBS, new BogeyStyle.SizeRenderer(new JacobsBogeyRenderer(), JacobsBogeyVisual::new));

//        AllCreateTrainPartsPonderScenes.register();

        Mods.FTBLIBRARY.executeIfInstalled(() -> () -> FTBIntegration.init(modEventBus, forgeEventBus));
    }

    public static void clientInit(final FMLClientSetupEvent event) {
        SuperByteBufferCache.getInstance().registerCompartment(CachedBuffers.PARTIAL);
        SuperByteBufferCache.getInstance().registerCompartment(CTPartialModels.CT_PARTIAL);
        SuperByteBufferCache.getInstance().registerCompartment(CopycatTextures.COPYCAT_PARTIAL);

        PonderIndex.addPlugin(new CreateTrainPartsPonderPlugin());
    }
}
