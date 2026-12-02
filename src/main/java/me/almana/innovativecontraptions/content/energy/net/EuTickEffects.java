package me.almana.innovativecontraptions.content.energy.net;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

final class EuTickEffects {
    final LongOpenHashSet melt = new LongOpenHashSet();
    final Set<BlockPos> explode = new LinkedHashSet<>();

    void apply(ServerLevel level) {
        for (long packed : melt) level.destroyBlock(BlockPos.of(packed), false, null, 512);
        for (BlockPos pos : explode) EuOverload.destroy(level, pos);
    }
}
