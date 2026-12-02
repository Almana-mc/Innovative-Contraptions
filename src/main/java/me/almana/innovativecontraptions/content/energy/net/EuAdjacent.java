package me.almana.innovativecontraptions.content.energy.net;

import me.almana.innovativecontraptions.api.energy.EuCapabilities;
import me.almana.innovativecontraptions.api.energy.EuHandler;
import me.almana.innovativecontraptions.api.energy.EuTransfer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import java.util.Set;

public final class EuAdjacent {
    static void distribute(ServerLevel level, Set<BlockPos> positions, EuTickBudget budget, EuTickEffects effects,
                           TransactionContext transaction) {
        for (BlockPos pos : Set.copyOf(positions)) {
            if (!level.hasChunkAt(pos)) continue;
            for (Direction side : Direction.values()) {
                send(level, pos, side, budget, effects, transaction);
                BlockPos neighbor = pos.relative(side);
                // pull from untracked sources
                if (!positions.contains(neighbor) && level.hasChunkAt(neighbor)) {
                    send(level, neighbor, side.getOpposite(), budget, effects, transaction);
                }
            }
        }
    }
    private static void send(ServerLevel level, BlockPos pos, Direction side, EuTickBudget budget, EuTickEffects effects,
                             TransactionContext transaction) {
        BlockPos target = pos.relative(side);
        if (!level.hasChunkAt(target)) return;
        EuHandler source = EuCapabilities.BLOCK.getCapability(level, pos, null, null, side);
        if (source == null || source.getOutputVoltage() <= 0) return;
        EuHandler sink = EuCapabilities.BLOCK.getCapability(level, target, null, null, side.getOpposite());
        if (sink == null || sink.getInputVoltage() <= 0 || effects.explode.contains(target)) return;
        for (int index = 0; index < source.getOutputPackets(); index++) {
            int voltage = budget.packet(pos, source, transaction);
            int safe = Math.min(voltage, sink.getInputVoltage());
            int packet = Math.min(voltage, EuTransfer.simulateInsert(sink, voltage, safe, transaction));
            if (packet <= 0) return;
            if (voltage > sink.getInputVoltage()) {
                if (EnergySettings.MACHINE_EXPLOSIONS.get()) {
                    budget.spent(pos, source.extract(packet, transaction));
                    effects.explode.add(target);
                }
                return;
            }
            int delivered = EuTransfer.move(source, sink, packet, voltage, 0, transaction);
            if (delivered <= 0) return;
            budget.spent(pos, delivered);
        }
    }
    private EuAdjacent() {}
}
