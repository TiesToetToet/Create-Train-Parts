package com.tiestoettoet.create_train_parts.content.trains.turntable;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * A turntable's stops setting. Its own behaviour type, save key and network
 * id, beside the radius: a block entity keeps one behaviour a type, both
 * would save their value as ScrollValue, and a change sent for id 0 goes to
 * the first setting with it.
 */
public class TurntableStopsBehaviour extends ScrollOptionBehaviour<TurntableStops> {

	public static final BehaviourType<TurntableStopsBehaviour> TYPE = new BehaviourType<>();

	public TurntableStopsBehaviour(Component label, SmartBlockEntity be, ValueBoxTransform slot) {
		super(TurntableStops.class, label, be, slot);
	}

	@Override
	public BehaviourType<?> getType() {
		return TYPE;
	}

	/** Which of the block's settings a change from the client is for: the radius is 0. */
	@Override
	public int netId() {
		return 1;
	}

	@Override
	public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		nbt.putInt("TurntableStops", value);
	}

	@Override
	public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		value = Mth.clamp(nbt.getInt("TurntableStops"), 0, TurntableStops.values().length - 1);
	}

}
