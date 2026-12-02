package me.almana.innovativecontraptions.api.energy;

import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public class SimpleEuHandler implements EuHandler {
    protected final int capacity;
    protected final int inputVoltage;
    protected final int outputVoltage;
    protected int energy;
    private final EuJournal journal = new EuJournal(() -> this.energy, value -> this.energy = value, this::onEnergyChanged);

    public SimpleEuHandler(int capacity, int inputVoltage, int outputVoltage) {
        this.capacity = capacity;
        this.inputVoltage = inputVoltage;
        this.outputVoltage = outputVoltage;
    }

    public int getAmount() {
        return energy;
    }

    public void set(int amount) {
        int clamped = Math.clamp(amount, 0, capacity);
        if (clamped == energy) return;
        energy = clamped;
        onEnergyChanged();
    }

    protected void onEnergyChanged() {
    }

    @Override
    public long getAmountAsLong() {
        return energy;
    }

    @Override
    public long getCapacityAsLong() {
        return capacity;
    }

    @Override
    public int getInputVoltage() {
        return inputVoltage;
    }

    @Override
    public int getOutputVoltage() {
        return outputVoltage;
    }

    @Override
    public int insert(int amount, int voltage, TransactionContext transaction) {
        if (voltage <= 0 || voltage > getInputVoltage()) return 0;
        int accepted = Math.clamp(amount, 0, Math.max(0, capacity - energy));
        if (accepted > 0) {
            journal.updateSnapshots(transaction);
            energy += accepted;
        }
        return accepted;
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        if (getOutputVoltage() <= 0) return 0;
        int extracted = Math.clamp(amount, 0, Math.max(0, energy));
        if (extracted > 0) {
            journal.updateSnapshots(transaction);
            energy -= extracted;
        }
        return extracted;
    }
}
