package me.almana.innovativecontraptions.api.energy;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public class SimpleEuItemHandler implements EuItemHandler {
    protected final ItemAccess access;
    protected final Item item;
    protected final DataComponentType<Integer> component;
    protected final int capacity;
    protected final int tier;
    protected final int transferLimit;
    protected final boolean chargeable;
    protected final boolean dischargeable;

    public SimpleEuItemHandler(ItemAccess access, DataComponentType<Integer> component, int capacity, int tier,
                               int transferLimit, boolean chargeable, boolean dischargeable) {
        this.access = access;
        this.item = access.getResource().getItem();
        this.component = component;
        this.capacity = capacity;
        this.tier = tier;
        this.transferLimit = transferLimit;
        this.chargeable = chargeable;
        this.dischargeable = dischargeable;
    }

    protected int stored() {
        var resource = access.getResource();
        return resource.is(item) ? resource.getOrDefault(component, 0) : 0;
    }

    @Override
    public long getAmountAsLong() {
        return stored();
    }

    @Override
    public long getCapacityAsLong() {
        return access.getResource().is(item) ? capacity : 0;
    }

    @Override
    public int getTier() {
        return tier;
    }

    @Override
    public boolean canCharge() {
        return chargeable;
    }

    @Override
    public boolean canDischarge() {
        return dischargeable;
    }

    @Override
    public int charge(int amount, int chargerTier, boolean ignoreTransferLimit, TransactionContext transaction) {
        if (!chargeable || tier > chargerTier) return 0;
        int current = stored();
        int accepted = Math.clamp(limit(amount, ignoreTransferLimit), 0, Math.max(0, capacity - current));
        return accepted > 0 && update(current + accepted, transaction) ? accepted : 0;
    }

    @Override
    public int discharge(int amount, int receiverTier, boolean ignoreTransferLimit, TransactionContext transaction) {
        if (!dischargeable || tier > receiverTier) return 0;
        int current = stored();
        int taken = Math.clamp(limit(amount, ignoreTransferLimit), 0, Math.max(0, current));
        return taken > 0 && update(current - taken, transaction) ? taken : 0;
    }

    private int limit(int amount, boolean ignoreTransferLimit) {
        return ignoreTransferLimit ? amount : Math.min(amount, transferLimit);
    }

    // ponytail: single-item stacks only
    private boolean update(int value, TransactionContext transaction) {
        return access.getAmount() == 1
                && access.exchange(access.getResource().with(component, value), 1, transaction) == 1;
    }
}
