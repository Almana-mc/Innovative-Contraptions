package me.almana.innovativecontraptions.api.energy;

import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public interface EuItemHandler {
    long getAmountAsLong();

    long getCapacityAsLong();

    int getTier();

    boolean canCharge();

    boolean canDischarge();

    int charge(int amount, int chargerTier, boolean ignoreTransferLimit, TransactionContext transaction);

    int discharge(int amount, int receiverTier, boolean ignoreTransferLimit, TransactionContext transaction);
}
