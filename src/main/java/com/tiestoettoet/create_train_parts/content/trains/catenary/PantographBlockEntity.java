package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.tiestoettoet.create_train_parts.infrastructure.config.CTPServerConfig;

import dev.ryanhcode.sable.companion.SableCompanion;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Draws the arms while the pantograph is not on a Create train: folded, or
 * raised when clicked, just for show: half way, or up to a live wire above it.
 * <p>
 * On a Sable train, like one of Loconautics, the pantograph is a block like
 * any other rather than part of a Create train, so it does here what it does
 * on one: it rises to a live wire on its own. There is no Create train to
 * power, so it hands the wire's power as energy to the blocks next to it, such
 * as an electric motor turning the train's axle, and the wire's generators
 * carry the load.
 */
public class PantographBlockEntity extends SmartBlockEntity {

	private final LerpedFloat angle = LerpedFloat.linear().startWithValue(Pantograph.FOLDED);
	private final WireEnergy energy = new WireEnergy();

	public PantographBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		boolean onSubLevel = SableCompanion.INSTANCE.getContaining(this) != null;
		if (level.isClientSide)
			angle.chase(targetAngle(onSubLevel), .15, LerpedFloat.Chaser.EXP);
		else
			energy.tick(onSubLevel);
		angle.tickChaser();
	}

	private float targetAngle(boolean onSubLevel) {
		boolean raised = getBlockState().getValue(PantographBlock.RAISED);
		if (!raised && !onSubLevel)
			return Pantograph.FOLDED;
		BlockState state = getBlockState();
		int width = Pantograph.width(state);
		double rise = ClientCatenary.liveWireRise(level, wirePoint(), Pantograph.reach(state), Pantograph.maxRise(width));
		if (!Double.isNaN(rise))
			return Pantograph.angleFor(rise, width);
		return raised ? Pantograph.showAngle(width) : Pantograph.FOLDED;
	}

	/** Where the wires are looked for: the bottom of the block, in the world even on a Sable sub-level. */
	private Vec3 wirePoint() {
		return SableCompanion.INSTANCE.projectOutOfSubLevel(level, Vec3.atBottomCenterOf(worldPosition));
	}

	public float getAngle(float partialTicks) {
		return angle.getValue(partialTicks);
	}

	/** Energy taken from the wire, for the blocks next to it to take. */
	public IEnergyStorage getEnergy() {
		return energy;
	}

	@Override
	protected AABB createRenderBoundingBox() {
		return new AABB(worldPosition).inflate(1).expandTowards(0, 2, 0);
	}

	/**
	 * What the pantograph may give out this tick: some of the wire's power,
	 * while on a Sable train under a live wire, and nothing otherwise. What it
	 * gives out is a load on the wire's generators.
	 */
	private class WireEnergy implements IEnergyStorage {

		@Nullable
		private CatenaryNetwork.Contact contact;
		private int available;

		void tick(boolean onSubLevel) {
			contact = null;
			available = 0;
			int output = CTPServerConfig.PANTOGRAPH_ENERGY_OUTPUT.get();
			if (!onSubLevel || output <= 0 || CTPServerConfig.ENERGY_PER_STRESS_UNIT.get() <= 0
				|| !(level instanceof ServerLevel serverLevel))
				return;
			contact = CatenaryNetwork.get(serverLevel)
				.findContact(wirePoint(), Pantograph.reach(getBlockState()), Pantograph.maxRise(getBlockState()));
			if (contact == null)
				return;
			available = (int) (output * contact.voltage());

			// the wire is above; give to whatever is beside or below
			for (Direction side : Direction.values()) {
				if (side == Direction.UP || available <= 0)
					continue;
				IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK,
					worldPosition.relative(side), side.getOpposite());
				if (target == null || target == this || !target.canReceive())
					continue;
				extractEnergy(target.receiveEnergy(available, false), false);
			}
		}

		@Override
		public int extractEnergy(int toExtract, boolean simulate) {
			int taken = Math.max(0, Math.min(available, toExtract));
			if (simulate || taken == 0 || contact == null || !(level instanceof ServerLevel serverLevel))
				return taken;
			available -= taken;
			CatenaryNetwork.get(serverLevel)
				.addLoad(contact, taken / CTPServerConfig.ENERGY_PER_STRESS_UNIT.get(), level.getGameTime());
			return taken;
		}

		@Override
		public int receiveEnergy(int toReceive, boolean simulate) {
			return 0;
		}

		@Override
		public int getEnergyStored() {
			return available;
		}

		@Override
		public int getMaxEnergyStored() {
			return Math.max(available, CTPServerConfig.orDefault(CTPServerConfig.PANTOGRAPH_ENERGY_OUTPUT));
		}

		@Override
		public boolean canExtract() {
			return true;
		}

		@Override
		public boolean canReceive() {
			return false;
		}

	}

}
