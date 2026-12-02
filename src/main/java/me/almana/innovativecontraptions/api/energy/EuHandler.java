package me.almana.innovativecontraptions.api.energy;

import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public interface EuHandler {
    long getAmountAsLong();

    long getCapacityAsLong();

    default int getInputVoltage() {
        return 0;
    }

    default int getOutputVoltage() {
        return 0;
    }

    default int getOutputPackets() {
        return 1;
    }

    default int insert(int amount, int voltage, TransactionContext transaction) {
        return 0;
    }

    default int extract(int amount, TransactionContext transaction) {
        return 0;
    }
}
