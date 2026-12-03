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
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Stores the block a copycat train part imitates, along with the item that was
 * used up to apply it. Only copycat variants add this behaviour, so the regular
 * steps, slides and windows are unaffected.
 */
public class CopycatMaterialBehaviour extends BlockEntityBehaviour {

	public static final BehaviourType<CopycatMaterialBehaviour> TYPE = new BehaviourType<>();

	private BlockState material = AllBlocks.COPYCAT_BASE.getDefaultState();
	private ItemStack consumedItem = ItemStack.EMPTY;

	public CopycatMaterialBehaviour(SmartBlockEntity be) {
		super(be);
	}

	@Override
	public BehaviourType<?> getType() {
		return TYPE;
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
		consumedItem = ItemStack.parseOptional(registries, nbt.getCompound("Item"));
		material = readMaterial(nbt);
		if (clientPacket && previous != material && getWorld() != null)
			redraw();
	}

	@Override
	public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		nbt.put("Item", consumedItem.saveOptional(registries));
		nbt.put("Material", NbtUtils.writeBlockState(material));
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
		if (nbt == null || !nbt.contains("Material"))
			return AllBlocks.COPYCAT_BASE.getDefaultState();
		return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), nbt.getCompound("Material"));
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
