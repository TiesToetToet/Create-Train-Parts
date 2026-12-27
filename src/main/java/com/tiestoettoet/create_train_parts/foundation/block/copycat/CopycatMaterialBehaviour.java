package com.tiestoettoet.create_train_parts.foundation.block.copycat;

import javax.annotation.Nullable;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.copycat.CopycatModel;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Stores the block a copycat train part imitates, along with the item that was
 * used up to apply it. Only copycat variants add this behaviour, so the regular
 * steps, slides and windows are unaffected.
 */
public class CopycatMaterialBehaviour extends BlockEntityBehaviour {

	public static final BehaviourType<CopycatMaterialBehaviour> TYPE = new BehaviourType<>();

	private final BehaviourType<CopycatMaterialBehaviour> type;
	/** Put before the names it is saved under, for a block entity keeping more than one. */
	private final String prefix;
	private BlockState material = AllBlocks.COPYCAT_BASE.getDefaultState();
	private ItemStack consumedItem = ItemStack.EMPTY;

	public CopycatMaterialBehaviour(SmartBlockEntity be) {
		this(be, TYPE, "");
	}

	/**
	 * A second material of the same block entity, such as the top half of a
	 * door, kept apart by its own type and saved names.
	 */
	public CopycatMaterialBehaviour(SmartBlockEntity be, BehaviourType<CopycatMaterialBehaviour> type, String prefix) {
		super(be);
		this.type = type;
		this.prefix = prefix;
	}

	@Override
	public BehaviourType<?> getType() {
		return type;
	}

	public BlockState getMaterial() {
		return material;
	}

	public boolean hasCustomMaterial() {
		return !AllBlocks.COPYCAT_BASE.has(material);
	}

	public ItemStack getConsumedItem() {
		return consumedItem;
	}

	public void setMaterial(BlockState material, ItemStack consumedItem) {
		this.material = material;
		this.consumedItem = consumedItem.copyWithCount(1);
		blockEntity.setChanged();
		if (getWorld() == null)
			return;
		if (!getWorld().isClientSide()) {
			blockEntity.sendData();
			return;
		}
		redraw();
	}

	/**
	 * The copied block turned to its next orientation, the same way Create's
	 * copycats cycle theirs. Null when it has nothing to turn.
	 */
	@Nullable
	public BlockState cycledMaterial() {
		if (material.hasProperty(TrapDoorBlock.HALF) && material.getOptionalValue(TrapDoorBlock.OPEN).orElse(false))
			return material.cycle(TrapDoorBlock.HALF);
		if (material.hasProperty(BlockStateProperties.FACING))
			return material.cycle(BlockStateProperties.FACING);
		if (material.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
			return material.setValue(BlockStateProperties.HORIZONTAL_FACING,
				material.getValue(BlockStateProperties.HORIZONTAL_FACING).getClockWise());
		if (material.hasProperty(BlockStateProperties.AXIS))
			return material.cycle(BlockStateProperties.AXIS);
		if (material.hasProperty(BlockStateProperties.HORIZONTAL_AXIS))
			return material.cycle(BlockStateProperties.HORIZONTAL_AXIS);
		if (material.hasProperty(BlockStateProperties.LIT))
			return material.cycle(BlockStateProperties.LIT);
		return null;
	}

	public void clearMaterial() {
		setMaterial(AllBlocks.COPYCAT_BASE.getDefaultState(), ItemStack.EMPTY);
	}

	private void redraw() {
		if (!blockEntity.isVirtual())
			blockEntity.requestModelDataUpdate();
		getWorld().sendBlockUpdated(getPos(), blockEntity.getBlockState(), blockEntity.getBlockState(), 16);
	}

	@Override
	public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		BlockState previous = material;
		consumedItem = ItemStack.parseOptional(registries, nbt.getCompound(prefix + "Item"));
		material = readMaterial(nbt, prefix);
		if (clientPacket && previous != material && getWorld() != null)
			redraw();
	}

	@Override
	public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		nbt.put(prefix + "Item", consumedItem.saveOptional(registries));
		nbt.put(prefix + "Material", NbtUtils.writeBlockState(material));
	}

	public ModelData getModelData() {
		return ModelData.builder()
			.with(CopycatModel.MATERIAL_PROPERTY, material)
			.build();
	}

	/**
	 * The material saved in block entity data, which is all a contraption keeps
	 * of a block entity.
	 */
	public static BlockState readMaterial(@Nullable CompoundTag nbt) {
		return readMaterial(nbt, "");
	}

	/** As above, for a material saved with a prefix to its names. */
	public static BlockState readMaterial(@Nullable CompoundTag nbt, String prefix) {
		String key = prefix + "Material";
		if (nbt == null || !nbt.contains(key))
			return AllBlocks.COPYCAT_BASE.getDefaultState();
		return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), nbt.getCompound(key));
	}

	@Nullable
	public static CopycatMaterialBehaviour get(BlockGetter level, BlockPos pos) {
		return BlockEntityBehaviour.get(level, pos, TYPE);
	}

	/**
	 * The applied material at a position, or null when there is no copycat part
	 * there.
	 */
	@Nullable
	public static BlockState getMaterial(BlockGetter level, BlockPos pos) {
		CopycatMaterialBehaviour behaviour = get(level, pos);
		return behaviour == null ? null : behaviour.getMaterial();
	}

	/**
	 * Copycat parts only join up with neighbours that copy the same block.
	 * Regular parts have no material and always match each other.
	 */
	public static boolean sameMaterial(BlockGetter level, BlockPos pos, BlockPos otherPos) {
		BlockState material = getMaterial(level, pos);
		BlockState otherMaterial = getMaterial(level, otherPos);
		if (material == null || otherMaterial == null)
			return material == otherMaterial;
		return material.getBlock() == otherMaterial.getBlock();
	}
}
