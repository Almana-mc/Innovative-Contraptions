package me.almana.innovativecontraptions.content.energy.net;

import me.almana.innovativecontraptions.api.energy.EuCapabilities;
import me.almana.innovativecontraptions.api.energy.EuHandler;
import me.almana.innovativecontraptions.api.energy.EuTransfer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class EuAdjacent {
    private final Map<BlockPos, Faces> faces = new HashMap<>();

    private static final class Faces {
        private final List<BlockCapabilityCache<EuHandler, Direction>> own = new ArrayList<>();
        private final List<BlockCapabilityCache<EuHandler, Direction>> facing = new ArrayList<>();
        private boolean alive = true;

        Faces(ServerLevel level, BlockPos pos) {
            for (Direction side : Direction.values()) {
                own.add(cache(level, pos, side));
                facing.add(cache(level, pos.relative(side), side.getOpposite()));
            }
        }

        // invalidation clears; next query refreshes
        private BlockCapabilityCache<EuHandler, Direction> cache(ServerLevel level, BlockPos pos, Direction side) {
            return BlockCapabilityCache.create(EuCapabilities.BLOCK, level, pos, side, () -> alive, () -> {});
        }
    }

    void distribute(ServerLevel level, Set<BlockPos> positions, EuTickBudget budget, EuTickEffects effects,
                    TransactionContext transaction) {
        faces.keySet().stream().filter(pos -> !positions.contains(pos)).toList()
                .forEach(pos -> faces.remove(pos).alive = false);
        for (BlockPos pos : Set.copyOf(positions)) {
            if (!level.hasChunkAt(pos)) continue;
            Faces at = faces.computeIfAbsent(pos, key -> new Faces(level, key));
            for (Direction side : Direction.values()) {
                var own = at.own.get(side.ordinal());
                var facing = at.facing.get(side.ordinal());
                send(own, facing, budget, effects, transaction);
                // pull from untracked sources
                if (!positions.contains(facing.pos()) && level.hasChunkAt(facing.pos())) {
                    send(facing, own, budget, effects, transaction);
                }
            }
        }
    }
    private static void send(BlockCapabilityCache<EuHandler, Direction> from, BlockCapabilityCache<EuHandler, Direction> to,
                             EuTickBudget budget, EuTickEffects effects, TransactionContext transaction) {
        BlockPos pos = from.pos();
        BlockPos target = to.pos();
        if (!from.level().hasChunkAt(target)) return;
        EuHandler source = from.getCapability();
        if (source == null || source.getOutputVoltage() <= 0) return;
        EuHandler sink = to.getCapability();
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
}
