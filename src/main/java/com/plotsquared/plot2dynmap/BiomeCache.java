package com.plotsquared.plot2dynmap;

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.location.Location;
import com.plotsquared.core.plot.Plot;
import com.sk89q.worldedit.world.biome.BiomeType;
import org.bukkit.World;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Remembers the biomes of plots, so the chunk of a plot has to be loaded only once and not on every marker update. The biome
 * can't change while the chunk is unloaded.
 */
final class BiomeCache {

    private static final int MAX_CONCURRENT_LOADS = 50;
    private static final int TIMEOUT_SECONDS = 5;

    private final Map<Plot, String> biomes = new ConcurrentHashMap<>();

    void update(final World world, final Collection<Plot> plots) throws InterruptedException {
        final Semaphore loads = new Semaphore(MAX_CONCURRENT_LOADS);
        for (final Plot plot : plots) {
            final Location location = plot.getBottomAbs();
            if (world.isChunkLoaded(location.getX() >> 4, location.getZ() >> 4)) {
                this.biomes.put(plot, format(PlotSquared.platform().worldUtil().getBiomeSynchronous(
                        world.getName(),
                        location.getX(),
                        location.getZ()
                )));
            } else if (!this.biomes.containsKey(plot)) {
                if (!loads.tryAcquire(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    return;
                }
                PlotSquared.platform().worldUtil().getBiome(world.getName(), location.getX(), location.getZ(), biome -> {
                    this.biomes.put(plot, format(biome));
                    loads.release();
                });
            }
        }
        loads.tryAcquire(MAX_CONCURRENT_LOADS, TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    String get(final Plot plot) {
        return this.biomes.getOrDefault(plot, "Unknown");
    }

    private static String format(final BiomeType biome) {
        return biome.id();
    }

}
