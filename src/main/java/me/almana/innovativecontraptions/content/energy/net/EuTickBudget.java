package me.almana.innovativecontraptions.content.energy.net;

import me.almana.innovativecontraptions.api.energy.EuHandler;
import me.almana.innovativecontraptions.api.energy.EuTransfer;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import java.util.HashMap;
import java.util.Map;

public final class EuTickBudget {
    private final Map<BlockPos, Allowance> sources = new HashMap<>();
    private static final class Allowance {
        int packets;
        int energy;
        Allowance(EuHandler source, TransactionContext transaction) {
            packets = source.getOutputPackets();
            energy = EuTransfer.simulateExtract(source, source.getOutputVoltage() * packets, transaction);
        }
    }
    public int packet(BlockPos pos, EuHandler source, TransactionContext transaction) {
        Allowance budget = sources.computeIfAbsent(pos.immutable(), ignored -> new Allowance(source, transaction));
        if (budget.packets <= 0) return 0;
        return EuTransfer.simulateExtract(source, Math.min(source.getOutputVoltage(), budget.energy), transaction);
    }
    public void spent(BlockPos pos, int energy) {
        Allowance budget = sources.get(pos);
        budget.packets--;
        budget.energy -= energy;
    }
}
