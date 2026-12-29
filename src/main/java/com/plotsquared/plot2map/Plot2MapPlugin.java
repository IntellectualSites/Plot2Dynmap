package com.plotsquared.plot2map;

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.world.PlotAreaManager;
import com.plotsquared.core.util.query.PlotQuery;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.stream.Stream;

@SuppressWarnings("unused")
public class Plot2MapPlugin extends JavaPlugin implements Runnable {

    /**
     * Name of this plugin before version 8.
     */
    private static final String OLD_NAME = "Plot2Dynmap";

    /**
     * Delay between a change and the update in ticks. Many events are called before the change is made, and all changes in the
     * meantime are part of the same update.
     */
    private static final long CHANGE_DELAY = 100L;

    private final List<PlotMap> maps = new ArrayList<>();
    private long updatePeriod;
    private PlotTemplates templates;
    private AreaStyle defStyle;
    private Map<String, AreaStyle> cusStyle;
    private Map<String, AreaStyle> cusWildStyle;
    private Map<String, AreaStyle> ownerStyle;
    private final Map<String, PlotIcon> icons = new HashMap<>();
    private final AtomicBoolean updatePending = new AtomicBoolean();
    private PlotChangeListener changeListener;
    private volatile boolean stop;
    private final BiomeCache biomeCache = new BiomeCache();
    private PlotAreaManager plotAreaManager;

    private AreaStyle getStyle(final PlotDetails plot) {
        final String plotId = plot.id();
        AreaStyle areaStyle = this.cusStyle.get(plot.world() + "/" + plotId);
        if (areaStyle == null) {
            areaStyle = this.cusStyle.get(plotId);
        }
        if (areaStyle == null) { /* Check for wildcard style matches */
            for (final String wc : this.cusWildStyle.keySet()) {
                final String[] tok = wc.split("\\|");
                if ((tok.length == 1) && plotId.startsWith(tok[0])) {
                    areaStyle = this.cusWildStyle.get(wc);
                } else if ((tok.length >= 2) && plotId.startsWith(tok[0]) && plotId.endsWith(tok[1])) {
                    areaStyle = this.cusWildStyle.get(wc);
                }
            }
        }
        if (areaStyle == null) { /* Check for owner style matches */
            areaStyle = this.ownerStyle.get(plot.owner().toLowerCase());
        }
        return areaStyle == null ? this.defStyle : areaStyle;
    }

    private PlotMarker createMarker(final World world, final Plot plot) {
        final PlotDetails details = PlotDetails.of(world.getName(), plot, this.biomeCache.get(plot));
        final AreaStyle style = getStyle(details);
        final String title;
        if (style.label() != null) {
            title = style.label();
        } else {
            title = details.hidden() || details.alias().isEmpty() ? details.defaultTitle() : details.alias();
        }
        return new PlotMarker(
                details.isServerPlot() ? PlotLayer.SERVER : PlotLayer.PLAYERS,
                world,
                details.id(),
                title,
                this.templates.hover(details, title),
                this.templates.popup(details, title),
                plot.getRegions(),
                style,
                this.icons.get(style.icon())
        );
    }

    /**
     * Updates the markers periodically.
     */
    @Override
    public void run() {
        updateMarkers();
        if (!this.stop) {
            getServer().getScheduler().runTaskLaterAsynchronously(this, this, updatePeriod);
        }
    }

    /**
     * Updates the markers soon, without affecting the periodic updates.
     */
    private void requestUpdate() {
        if (this.stop || !this.updatePending.compareAndSet(false, true)) {
            return;
        }
        getServer().getScheduler().runTaskLaterAsynchronously(this, () -> {
            // Changes made from now on may not be part of this update anymore
            this.updatePending.set(false);
            updateMarkers();
        }, CHANGE_DELAY);
    }

    private synchronized void updateMarkers() {
        if (this.stop) {
            return;
        }

        final List<PlotMarker> markers = new ArrayList<>();
        try {
            for (final World world : getServer().getWorlds()) {
                if (plotAreaManager.hasPlotArea(world.getName())) {
                    // Merged plots share a single marker, which is drawn for their base plot
                    final List<Plot> plots = PlotQuery.newQuery().inWorld(world.getName()).asList().stream()
                            .filter(plot -> plot.hasOwner() && plot.isBasePlot())
                            .toList();
                    if (this.templates.usesBiome()) {
                        this.biomeCache.update(world, plots);
                    }
                    for (final Plot plot : plots) {
                        markers.add(createMarker(world, plot));
                    }
                }
            }
        } catch (final Exception e) {
            e.printStackTrace();
        }

        for (final PlotMap map : this.maps) {
            try {
                map.update(markers);
            } catch (final Exception e) {
                getLogger().log(Level.SEVERE, "Failed to update the plot markers", e);
            }
        }
    }

    @Override
    public void onEnable() {
        // Just to be safe on our side. Prior versions should not load anyway...
        if (!Bukkit.getPluginManager().getPlugin("PlotSquared").getDescription().getVersion().startsWith("7")) {
            getLogger().severe("PlotSquared 7.x is required for Plot2Map to work!");
            getLogger().severe("Please update PlotSquared: https://www.spigotmc.org/resources/77506/");
            getLogger().severe("Disabling Plot2Map...");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        if (Bukkit.getPluginManager().getPlugin(OLD_NAME) != null) {
            getLogger().severe("Plot2Dynmap has been renamed to Plot2Map, but both plugins are installed!");
            getLogger().severe("Please delete the old Plot2Dynmap jar from your plugins folder and restart the server.");
            getLogger().severe("Disabling Plot2Map...");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        createConfig();
        final FileConfiguration config = getConfig();
        this.plotAreaManager = PlotSquared.get().getPlotAreaManager();

        addMaps(LayerSettings.of(config));
        if (this.maps.isEmpty()) {
            getLogger().severe("Plot2Map requires dynmap or squaremap to work, but none of them is available!");
            getLogger().severe("Disabling Plot2Map...");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        final Metrics metrics = new Metrics(this, 6400);

        this.templates = new PlotTemplates(config);

        /* Get style information */
        this.defStyle = AreaStyle.of(config, "plotstyle");
        this.cusStyle = new HashMap<>();
        this.ownerStyle = new HashMap<>();
        this.cusWildStyle = new HashMap<>();
        ConfigurationSection configurationSection = config.getConfigurationSection("custstyle");
        if (configurationSection != null) {
            final Set<String> ids = configurationSection.getKeys(false);

            for (final String id : ids) {
                if (id.indexOf('|') >= 0) {
                    this.cusWildStyle.put(id, AreaStyle.of(config, "custstyle." + id, this.defStyle));
                } else {
                    this.cusStyle.put(id, AreaStyle.of(config, "custstyle." + id, this.defStyle));
                }
            }
        }
        configurationSection = config.getConfigurationSection("ownerstyle");
        if (configurationSection != null) {
            final Set<String> ids = configurationSection.getKeys(false);

            for (final String id : ids) {
                this.ownerStyle.put(id.toLowerCase(), AreaStyle.of(config, "ownerstyle." + id, this.defStyle));
            }
        }

        loadIcons();
        getCommand("plotmap").setExecutor(new PlotMapCommand(this.maps));

        /* Set up update job - based on period */
        int per = config.getInt("update.period");
        if (per < 15) {
            per = 15;
        }
        this.updatePeriod = per * 20L;
        this.stop = false;
        getServer().getScheduler().runTaskLaterAsynchronously(this, this, 420L);

        if (config.getBoolean("update.onchange")) {
            this.changeListener = new PlotChangeListener(this::requestUpdate);
            PlotSquared.get().getEventDispatcher().registerListener(this.changeListener);
        }
    }

    @Override
    public void onDisable() {
        this.stop = true;
        if (this.changeListener != null) {
            PlotSquared.get().getEventDispatcher().unregisterListener(this.changeListener);
            this.changeListener = null;
        }
    }

    /**
     * Creates the config on the first start, with the settings of Plot2Dynmap if it was installed before.
     */
    private void createConfig() {
        final File config = new File(getDataFolder(), "config.yml");
        if (config.exists()) {
            return;
        }
        saveDefaultConfig();
        final File oldConfig = getDataFolder().toPath().resolveSibling(OLD_NAME).resolve("config.yml").toFile();
        if (oldConfig.exists()) {
            ConfigMigration.migrate(YamlConfiguration.loadConfiguration(oldConfig), getConfig());
            saveConfig();
            getLogger().info("Took over the settings of Plot2Dynmap, except for the popup, which has a new format");
        }
    }

    private void loadIcons() {
        final Path folder = getDataFolder().toPath().resolve("icons");
        if (!Files.exists(folder)) {
            saveResource("icons/star.png", false);
        }
        Stream.of(Stream.of(this.defStyle), this.cusStyle.values().stream(), this.cusWildStyle.values().stream(),
                        this.ownerStyle.values().stream())
                .flatMap(Function.identity())
                .map(AreaStyle::icon)
                .filter(icon -> !icon.isBlank())
                .distinct()
                .forEach(icon -> {
                    try {
                        this.icons.put(icon, PlotIcon.load(folder, icon));
                    } catch (final IOException e) {
                        getLogger().warning("Failed to load the icon " + icon + ": " + e.getMessage());
                    }
                });
    }

    private MapLink getLink(final String map) {
        try {
            return MapLink.of(getConfig(), map);
        } catch (final IllegalArgumentException e) {
            getLogger().warning("The address of " + map + " in the config is invalid: " + e.getMessage());
            return null;
        }
    }

    private void addMaps(final Map<PlotLayer, LayerSettings> settings) {
        final PluginManager pluginManager = getServer().getPluginManager();
        final Plugin dynmap = pluginManager.getPlugin("dynmap");
        if (dynmap != null && dynmap.isEnabled()) {
            try {
                this.maps.add(DynmapPlotMap.create(dynmap, settings, getLink("dynmap")));
                getLogger().info("Displaying plots on dynmap");
            } catch (final IllegalStateException e) {
                getLogger().severe("Failed to set up dynmap: " + e.getMessage());
            }
        }
        if (pluginManager.isPluginEnabled("squaremap")) {
            this.maps.add(SquaremapPlotMap.create(settings, getLink("squaremap")));
            getLogger().info("Displaying plots on squaremap");
        }
    }

}
