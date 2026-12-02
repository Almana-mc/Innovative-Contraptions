package me.almana.innovativecontraptions.content.energy.debug;

import me.almana.innovativecontraptions.api.energy.SimpleEuHandler;
import me.almana.innovativecontraptions.compat.SavedBlockEntity;
import me.almana.innovativecontraptions.content.energy.net.EuGrids;
import me.almana.innovativecontraptions.registry.ICBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class EnergyStorageBlockEntity extends SavedBlockEntity {
    public static final int CAPACITY = 100_000;

    private final SimpleEuHandler buffer = new SimpleEuHandler(CAPACITY, Integer.MAX_VALUE, 0) {
        @Override
        protected void onEnergyChanged() {
            setChanged();
        }
    };

    public EnergyStorageBlockEntity(BlockPos pos, BlockState state) {
        super(ICBlockEntities.ENERGY_STORAGE.get(), pos, state);
    }

    public int stored() {
        return buffer.getAmount();
    }

    public SimpleEuHandler buffer() {
        return buffer;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) {
            EuGrids.markDirty(level, worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide()) {
            EuGrids.markDirty(level, worldPosition);
        }
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("stored", buffer.getAmount());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        buffer.set(input.getIntOr("stored", 0));
    }
}
