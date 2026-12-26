package ru.flags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class FlagEntity extends BlockEntity {
    Flags.FlagData data = Flags.FlagData.EMPTY;

    public FlagEntity(BlockPos pos, BlockState state) { super(Flags.ENTITY.get(), pos, state); }

    void set(Flags.FlagData d) {
        data = d;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider r) {
        super.saveAdditional(tag, r);
        tag.putString("image", data.image());
        tag.putInt("width", data.width());
        tag.putInt("height", data.height());
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider r) {
        super.loadAdditional(tag, r);
        if (tag.contains("width"))
            data = new Flags.FlagData(tag.getString("image"), tag.getInt("width"), tag.getInt("height"));
    }
    @Override protected void applyImplicitComponents(DataComponentInput in) {
        super.applyImplicitComponents(in);
        data = in.getOrDefault(Flags.DATA.get(), Flags.FlagData.EMPTY);
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder out) {
        super.collectImplicitComponents(out);
        out.set(Flags.DATA.get(), data);
    }
    @Override public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("image");
        tag.remove("width");
        tag.remove("height");
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
