package com.plotsquared.plot2map;

import com.sk89q.worldedit.math.BlockVector2;
import org.bukkit.Bukkit;
import org.bukkit.World;
import xyz.jpenilla.squaremap.api.BukkitAdapter;
import xyz.jpenilla.squaremap.api.Key;
import xyz.jpenilla.squaremap.api.LayerProvider;
import xyz.jpenilla.squaremap.api.MapWorld;
import xyz.jpenilla.squaremap.api.Point;
import xyz.jpenilla.squaremap.api.Registry;
import xyz.jpenilla.squaremap.api.Squaremap;
import xyz.jpenilla.squaremap.api.WorldIdentifier;
import xyz.jpenilla.squaremap.api.marker.Marker;
import xyz.jpenilla.squaremap.api.marker.MarkerOptions;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Displays plots on squaremap, which has a separate layer for every world.
 */
final class SquaremapPlotMap implements PlotMap {

    private final Map<PlotLayer, LayerSettings> settings;
    private final MapLink link;
    private final Set<String> registeredIcons = new HashSet<>();

    private SquaremapPlotMap(final Map<PlotLayer, LayerSettings> settings, final MapLink link) {
        this.settings = settings;
        this.link = link;
    }

    static PlotMap create(final Map<PlotLayer, LayerSettings> settings, final MapLink link) {
        return new SquaremapPlotMap(settings, link);
    }

    @Override
    public void update(final List<PlotMarker> markers) {
        final Squaremap squaremap = Bukkit.getServicesManager().load(Squaremap.class);
        if (squaremap == null) {
            return;
        }
        markers.stream()
                .map(PlotMarker::icon)
                .filter(Objects::nonNull)
                .distinct()
                .forEach(icon -> registerIcon(squaremap.iconRegistry(), icon));
        this.settings.forEach((layer, layerSettings) -> updateLayer(
                squaremap,
                Key.of(layer.squaremapKey()),
                layerSettings,
                markers.stream().filter(marker -> marker.layer() == layer).toList()
        ));
    }

    @Override
    public String name() {
        return "squaremap";
    }

    @Override
    public String link(final World world, final BlockVector2 position) {
        final Squaremap squaremap = Bukkit.getServicesManager().load(Squaremap.class);
        final WorldIdentifier identifier = BukkitAdapter.worldIdentifier(world);
        if (this.link == null || squaremap == null || squaremap.getWorldIfEnabled(identifier).isEmpty()) {
            return null;
        }
        return this.link.to("world", identifier.asString().replace(':', '_'), position.x(), position.z());
    }

    private static void updateLayer(
            final Squaremap squaremap,
            final Key key,
            final LayerSettings settings,
            final List<PlotMarker> markers
    ) {
        final Map<World, List<Marker>> markersByWorld = new HashMap<>();
        for (final PlotMarker marker : markers) {
            final List<Marker> worldMarkers = markersByWorld.computeIfAbsent(marker.world(), world -> new ArrayList<>());
            worldMarkers.add(toPolygon(marker));
            if (marker.icon() != null) {
                worldMarkers.add(toIcon(marker));
            }
        }
        for (final World world : Bukkit.getWorlds()) {
            squaremap.getWorldIfEnabled(BukkitAdapter.worldIdentifier(world))
                    .ifPresent(mapWorld -> updateLayer(
                            mapWorld,
                            key,
                            settings,
                            List.copyOf(markersByWorld.getOrDefault(world, List.of()))
                    ));
        }
    }

    private static void updateLayer(
            final MapWorld mapWorld,
            final Key key,
            final LayerSettings settings,
            final List<Marker> markers
    ) {
        // The registry is replaced when squaremap is reloaded, so the layer has to be looked up on every update
        final Registry<LayerProvider> layers = mapWorld.layerRegistry();
        if (layers.hasEntry(key)) {
            if (layers.get(key) instanceof SquaremapLayer layer) {
                layer.markers = markers;
                return;
            }
            // Left over from before the plugin was reloaded
            layers.unregister(key);
        }
        if (!markers.isEmpty()) {
            layers.register(key, new SquaremapLayer(settings, markers));
        }
    }

    private static Marker toPolygon(final PlotMarker marker) {
        final List<List<Point>> rings = PlotOutline.rings(marker.regions()).stream().map(SquaremapPlotMap::toPoints).toList();
        final AreaStyle style = marker.style();
        return Marker.polygon(rings.get(0), rings.subList(1, rings.size())).markerOptions(MarkerOptions.builder()
                .stroke(style.strokeWeight() > 0)
                .strokeColor(new Color(style.strokeRgb()))
                .strokeWeight(style.strokeWeight())
                .strokeOpacity(style.strokeOpacity())
                .fill(true)
                .fillColor(new Color(style.fillRgb()))
                .fillOpacity(style.fillOpacity())
                .fillRule(MarkerOptions.FillRule.EVENODD)
                .hoverTooltip(marker.hover())
                .clickTooltip(marker.popup()));
    }

    private static Marker toIcon(final PlotMarker marker) {
        final BlockVector2 center = PlotOutline.center(marker.regions());
        return Marker.icon(Point.of(center.x(), center.z()), Key.of(marker.icon().id()), PlotIcon.SIZE)
                .markerOptions(MarkerOptions.builder().hoverTooltip(marker.hover()).clickTooltip(marker.popup()));
    }

    private void registerIcon(final Registry<BufferedImage> registry, final PlotIcon icon) {
        final Key key = Key.of(icon.id());
        final boolean registered = registry.hasEntry(key);
        if (this.registeredIcons.add(icon.id()) && registered) {
            // Left over from before the plugin was reloaded, the image could have changed since then
            registry.unregister(key);
        } else if (registered) {
            return;
        }
        registry.register(key, icon.image());
    }

    private static List<Point> toPoints(final PlotOutline outline) {
        return IntStream.range(0, outline.x().length)
                .mapToObj(i -> Point.of(outline.x()[i], outline.z()[i]))
                .toList();
    }

    private static final class SquaremapLayer implements LayerProvider {

        private final LayerSettings settings;
        private volatile List<Marker> markers;

        private SquaremapLayer(final LayerSettings settings, final List<Marker> markers) {
            this.settings = settings;
            this.markers = markers;
        }

        @Override
        public String getLabel() {
            return this.settings.name();
        }

        @Override
        public boolean defaultHidden() {
            return this.settings.hideByDefault();
        }

        @Override
        public int layerPriority() {
            return this.settings.priority();
        }

        @Override
        public Collection<Marker> getMarkers() {
            return this.markers;
        }

    }

}
