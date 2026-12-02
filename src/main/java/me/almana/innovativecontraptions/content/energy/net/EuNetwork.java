package me.almana.innovativecontraptions.content.energy.net;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import me.almana.innovativecontraptions.api.energy.EuCapabilities;
import me.almana.innovativecontraptions.api.energy.EuHandler;
import me.almana.innovativecontraptions.api.energy.EuTransfer;
import me.almana.innovativecontraptions.content.energy.cable.CableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

public class EuNetwork {
    private final LongOpenHashSet cables = new LongOpenHashSet();
    private final List<Endpoint> endpoints = new ArrayList<>();
    private final LongOpenHashSet chunks = new LongOpenHashSet();
    private final LongOpenHashSet unloadedChunks = new LongOpenHashSet();
    private final Map<Long, Route> routes = new HashMap<>();
    private boolean alive = true;

    private record Endpoint(long cablePos, BlockPos blockPos, BlockCapabilityCache<EuHandler, Direction> cache) {
        EuHandler handler() {
            return cache.getCapability();
        }
    }

    private record Route(Map<Long, Double> lossTo, Map<Long, Integer> capTo, Map<Long, Long> prev) {}

    public LongOpenHashSet cables() {
        return cables;
    }

    public boolean isEmpty() {
        return cables.isEmpty();
    }

    void retire() {
        alive = false;
    }

    public void build(ServerLevel level, BlockPos seed) {
        cables.clear();
        endpoints.clear();

        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(seed.immutable());
        cables.add(seed.asLong());

        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            chunks.add(BlockPos.asLong(pos.getX() & ~15, 0, pos.getZ() & ~15));
            for (Direction dir : Direction.values()) {
                BlockPos next = pos.relative(dir);
                if (!level.hasChunkAt(next)) continue;
                if (level.getBlockState(next).getBlock() instanceof CableBlock) {
                    if (cables.add(next.asLong())) queue.add(next.immutable());
                } else if (level.getBlockEntity(next) != null
                        || EuCapabilities.BLOCK.getCapability(level, next, null, null, dir.getOpposite()) != null) {
                    endpoints.add(endpoint(level, pos, next.immutable(), dir.getOpposite()));
                }
            }
        }
    }

    private Endpoint endpoint(ServerLevel level, BlockPos cable, BlockPos at, Direction side) {
        var cache = BlockCapabilityCache.create(EuCapabilities.BLOCK, level, at, side,
                () -> alive, () -> EuGrids.markDirty(level, at));
        return new Endpoint(cable.asLong(), at, cache);
    }

    public boolean hasChargedSource() {
        for (Endpoint endpoint : endpoints) {
            EuHandler handler = endpoint.handler();
            if (handler != null && handler.getOutputVoltage() > 0 && handler.getAmountAsLong() > 0) return true;
        }
        return false;
    }

    void distribute(ServerLevel level, Map<Long, Integer> debugOut, EuTickBudget budget, EuShockExposure exposure,
                    EuTickEffects effects, TransactionContext transaction) {
        if (endpoints.isEmpty()) return;
        if (debugOut != null) cables.forEach((long cable) -> debugOut.putIfAbsent(cable, 0));
        for (Endpoint endpoint : endpoints) {
            distributeSource(level, endpoint, budget, exposure, effects, debugOut, transaction);
        }
    }

    private void distributeSource(ServerLevel level, Endpoint endpoint, EuTickBudget budget, EuShockExposure exposure,
                                  EuTickEffects effects, Map<Long, Integer> debugOut, TransactionContext transaction) {
        EuHandler source = endpoint.handler();
        if (source == null || source.getOutputVoltage() <= 0) return;
        if (budget.packet(endpoint.blockPos, source, transaction) <= 0) return;
        Route route = route(level, endpoint.cablePos);
        Map<Long, Double> lossTo = route.lossTo();
        Map<Long, Integer> capTo = route.capTo();
        Map<Long, Long> prev = route.prev();
        for (Endpoint target : endpoints) {
            if (target.blockPos.equals(endpoint.blockPos) || !lossTo.containsKey(target.cablePos)) continue;
            EuHandler sink = target.handler();
            if (sink == null || sink.getInputVoltage() <= 0 || effects.explode.contains(target.blockPos)) continue;
            int loss = (int) Math.ceil(lossTo.get(target.cablePos));
            for (int index = 0; index < source.getOutputPackets(); index++) {
                int voltage = budget.packet(endpoint.blockPos, source, transaction) - loss;
                if (voltage <= 0) break;
                int safe = Math.min(voltage, sink.getInputVoltage());
                int arriving = Math.min(voltage, EuTransfer.simulateInsert(sink, voltage, safe, transaction));
                if (arriving <= 0) break;
                int conducted = arriving + loss;
                boolean melted = pathOverloaded(level, target.cablePos, conducted, prev, effects.melt);
                if (melted || voltage > sink.getInputVoltage()) {
                    if (melted || EnergySettings.MACHINE_EXPLOSIONS.get()) {
                        budget.spent(endpoint.blockPos, source.extract(conducted, transaction));
                        if (!melted) effects.explode.add(target.blockPos);
                    }
                    break;
                }
                int delivered = EuTransfer.move(source, sink, arriving, voltage, loss, transaction);
                if (delivered <= 0) break;
                budget.spent(endpoint.blockPos, delivered + loss);
                markPath(target.cablePos, delivered + loss, prev, capTo, effects.melt);
                exposure.record(level, endpoint.blockPos, target.blockPos, target.cablePos, delivered + loss, prev);
                if (debugOut != null) EuFlow.accumulatePath(target.cablePos, delivered, lossTo, prev, debugOut);
            }
        }
    }

    private boolean pathOverloaded(ServerLevel level, long start, int packet, Map<Long, Long> prev, LongOpenHashSet melted) {
        Long node = start;
        boolean overloaded = false;
        while (node != null) {
            if (melted.contains(node)) return true;
            if (packet > cableMaxVoltage(level, node) && EnergySettings.CABLE_MELTING.get()) {
                melted.add(node);
                overloaded = true;
            }
            node = prev.get(node);
        }
        return overloaded;
    }

    private Route route(ServerLevel level, long start) {
        boolean changed = false;
        for (LongIterator it = chunks.iterator(); it.hasNext(); ) {
            long chunk = it.nextLong();
            boolean loaded = level.hasChunkAt(BlockPos.getX(chunk), BlockPos.getZ(chunk));
            changed |= loaded ? unloadedChunks.remove(chunk) : unloadedChunks.add(chunk);
        }
        // routes skip unloaded cables
        if (changed) routes.clear();
        return routes.computeIfAbsent(start, key -> dijkstra(level, key));
    }

    private Route dijkstra(ServerLevel level, long start) {
        Map<Long, Double> lossTo = new HashMap<>();
        Map<Long, Integer> capTo = new HashMap<>();
        Map<Long, Long> prev = new HashMap<>();
        PriorityQueue<long[]> frontier = new PriorityQueue<>((a, b) -> Double.compare(
                Double.longBitsToDouble(a[1]), Double.longBitsToDouble(b[1])));
        lossTo.put(start, 0.0);
        capTo.put(start, cableMaxVoltage(level, start));
        frontier.add(new long[]{start, Double.doubleToLongBits(0.0)});

        while (!frontier.isEmpty()) {
            long[] head = frontier.poll();
            long pos = head[0];
            double dist = Double.longBitsToDouble(head[1]);
            if (dist > lossTo.getOrDefault(pos, Double.MAX_VALUE)) {
                continue;
            }
            BlockPos blockPos = BlockPos.of(pos);
            for (Direction dir : Direction.values()) {
                long next = blockPos.relative(dir).asLong();
                if (!cables.contains(next) || !level.hasChunkAt(BlockPos.of(next))) {
                    continue;
                }
                double edge = cableLoss(level, next);
                double newDist = dist + edge;
                if (newDist < lossTo.getOrDefault(next, Double.MAX_VALUE)) {
                    lossTo.put(next, newDist);
                    capTo.put(next, Math.min(capTo.getOrDefault(pos, Integer.MAX_VALUE), cableMaxVoltage(level, next)));
                    prev.put(next, pos);
                    frontier.add(new long[]{next, Double.doubleToLongBits(newDist)});
                }
            }
        }
        return new Route(lossTo, capTo, prev);
    }

    private void markPath(long sinkCable, int voltage, Map<Long, Long> prev,
                          Map<Long, Integer> capTo, LongOpenHashSet toMelt) {
        Long node = sinkCable;
        while (node != null) {
            if (voltage > capTo.getOrDefault(node, Integer.MAX_VALUE) && EnergySettings.CABLE_MELTING.get()) {
                toMelt.add(node);
            }
            node = prev.get(node);
        }
    }

    private int cableMaxVoltage(ServerLevel level, long packed) {
        return level.getBlockState(BlockPos.of(packed)).getBlock() instanceof CableBlock cable
                ? cable.spec().maxVoltage() + (cable.spec().maxVoltage() == 2048 ? 1 : 0) : Integer.MAX_VALUE;
    }

    private double cableLoss(ServerLevel level, long packed) {
        return level.getBlockState(BlockPos.of(packed)).getBlock() instanceof CableBlock cable
                ? cable.spec().lossPerBlock() : 0.0;
    }
}
