package com.tiestoettoet.create_train_parts.foundation.mixin.compat.electroenergetics;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.tiestoettoet.create_train_parts.content.trains.catenary.ClientCatenary;

import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Lets a placed Create: Electro Energetics pantograph, as on a Sable train,
 * reach up to a live wire of ours as it does to its own. Only how it moves:
 * our wires don't join its circuits.
 */
@Mixin(targets = "com.george_vi.electroenergetics.content.railway_electrification.pantograph.PantographBlockEntity",
	remap = false)
public class PantographBlockEntityMixin {

	/** How far sideways of its head a wire still touches it. */
	private static final double REACH = 1;
	/** Its furthest stretch, and the stretch it is set to when it finds no wire of its own. */
	private static final float MAX_EXTENSION = 2.7f, NO_WIRE = 1;

	@Shadow
	public float targetExtensionState;
	@Shadow
	public boolean extended;

	@Shadow
	Vec3 getConnectorPos(float extensionState) {
		throw new AssertionError();
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void create_train_parts$reachOurWire(CallbackInfo ci) {
		BlockEntity self = (BlockEntity) (Object) this;
		Level level = self.getLevel();
		if (level == null || !level.isClientSide || !extended)
			return;
		// where it stands, which on a Sable sub-level is far off in its plot
		SubLevelAccess subLevel = SableCompanion.INSTANCE.getContaining(self);
		Vec3 folded = getConnectorPos(0);
		Vec3 base = new Vec3(folded.x, self.getBlockPos().getY(), folded.z);
		Vec3 worldBase = subLevel == null ? base : subLevel.logicalPose().transformPosition(base);
		double maxRise = getConnectorPos(MAX_EXTENSION).y - base.y;
		double rise = ClientCatenary.liveWireRise(level, worldBase, REACH, maxRise);
		if (Double.isNaN(rise))
			return;
		Vec3 worldWire = worldBase.add(0, rise, 0);
		double wire = (subLevel == null ? worldWire : subLevel.logicalPose().transformPositionInverse(worldWire)).y;
		// it already reaches for one of its own wires, lower than ours
		if (targetExtensionState != NO_WIRE && getConnectorPos(targetExtensionState).y <= wire)
			return;
		// the stretch that puts its head at our wire, found as it finds its own
		float lo = 0, hi = MAX_EXTENSION;
		for (int i = 0; i < 20; i++) {
			float m1 = lo + (hi - lo) / 3, m2 = hi - (hi - lo) / 3;
			if (Math.abs(getConnectorPos(m1).y - wire) < Math.abs(getConnectorPos(m2).y - wire))
				hi = m2;
			else
				lo = m1;
		}
		targetExtensionState = (lo + hi) / 2;
	}

}
