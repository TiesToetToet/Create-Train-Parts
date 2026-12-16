package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.tiestoettoet.create_train_parts.infrastructure.config.CTPServerConfig;

import com.tiestoettoet.create_train_parts.foundation.utility.CreateTrainPartsLang;

import java.util.function.IntSupplier;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Energy (FE) stored in a generator or connector. Fed by other mods, like
 * Create Crafts & Additions' wires, it powers the overhead wire without any
 * rotation. A turning generator also fills it, for other mods to take out.
 * Sizes come from the server config, read when used.
 */
public class CatenaryEnergy implements IEnergyStorage {

	private final boolean output;
	private final Runnable onChange;
	private final IntSupplier capacity, transfer;
	private int energy;

	/** @param output whether other blocks may take energy out */
	public CatenaryEnergy(boolean output, Runnable onChange) {
		this(output, onChange, () -> CTPServerConfig.orDefault(CTPServerConfig.CATENARY_ENERGY_CAPACITY),
			() -> CTPServerConfig.orDefault(CTPServerConfig.CATENARY_ENERGY_TRANSFER));
	}

	public CatenaryEnergy(boolean output, Runnable onChange, IntSupplier capacity, IntSupplier transfer) {
		this.output = output;
		this.onChange = onChange;
		this.capacity = capacity;
		this.transfer = transfer;
	}

	private int capacity() {
		return capacity.getAsInt();
	}

	private int transfer() {
		return transfer.getAsInt();
	}

	@Override
	public int receiveEnergy(int toReceive, boolean simulate) {
		int received = Math.max(0, Math.min(capacity() - energy, Math.min(transfer(), toReceive)));
		if (!simulate && received > 0)
			change(received);
		return received;
	}

	@Override
	public int extractEnergy(int toExtract, boolean simulate) {
		if (!output)
			return 0;
		int extracted = Math.max(0, Math.min(energy, Math.min(transfer(), toExtract)));
		if (!simulate && extracted > 0)
			change(-extracted);
		return extracted;
	}

	/** Adds energy made inside, up to the capacity. */
	public void generate(int amount) {
		int added = Math.max(0, Math.min(capacity() - energy, amount));
		if (added > 0)
			change(added);
	}

	/** Uses up to this much energy, returning how much there was to use. */
	public int consume(int amount) {
		int used = Math.max(0, Math.min(energy, amount));
		if (used > 0)
			change(-used);
		return used;
	}

	private void change(int amount) {
		energy += amount;
		onChange.run();
	}

	@Override
	public int getEnergyStored() {
		return energy;
	}

	@Override
	public int getMaxEnergyStored() {
		return capacity();
	}

	/** At least this share of a full store, enough to start powering the wire. */
	public boolean holds(double share) {
		return energy > 0 && energy >= capacity() * share;
	}

	/** How full the store must be to start powering the wire, so an empty one doesn't flicker on and off. */
	private static final double START_SHARE = .05;
	private boolean powering;

	/**
	 * Powers the wire from storage for one tick, using energy for the trains'
	 * load. Returns false once it runs dry, and starts again only when it holds
	 * a little more than that.
	 */
	public boolean power(double trainLoad) {
		if (!powering && !holds(START_SHARE))
			return false;
		int needed = (int) Math.ceil(trainLoad * CTPServerConfig.ENERGY_PER_STRESS_UNIT.get());
		powering = energy > 0 && consume(needed) >= needed;
		return powering;
	}

	public void stopPowering() {
		powering = false;
	}

	@Override
	public boolean canExtract() {
		return output;
	}

	@Override
	public boolean canReceive() {
		return true;
	}

	/** The stored energy, for a goggle tooltip, when there is any. */
	public static void addGoggleInfo(IEnergyStorage energy, java.util.List<net.minecraft.network.chat.Component> tooltip) {
		if (energy.getEnergyStored() <= 0)
			return;
		CreateTrainPartsLang.translate("catenary.energy")
			.style(ChatFormatting.GRAY)
			.forGoggles(tooltip);
		CreateTrainPartsLang.number(energy.getEnergyStored())
			.text(" / ")
			.add(CreateTrainPartsLang.number(energy.getMaxEnergyStored()))
			.text(" FE")
			.style(ChatFormatting.AQUA)
			.forGoggles(tooltip, 1);
	}

	public void write(CompoundTag tag) {
		tag.putInt("Energy", energy);
	}

	public void read(CompoundTag tag) {
		energy = Math.min(tag.getInt("Energy"), capacity());
	}

}
