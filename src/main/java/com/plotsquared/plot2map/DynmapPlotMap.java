package com.plotsquared.plot2map;

import org.bukkit.plugin.Plugin;
import org.dynmap.DynmapAPI;
import org.dynmap.markers.AreaMarker;
import org.dynmap.markers.MarkerAPI;
import org.dynmap.markers.MarkerSet;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A lot of this code is reused from the examples provided by 'mikeprimm' - creator of dynmap
 */
final class DynmapPlotMap implements PlotMap {

    private final Map<PlotLayer, DynmapLayer> layers = new EnumMap<>(PlotLayer.class);

    /**
     * @throws IllegalStateException if dynmap failed to provide its marker API
     */
    static PlotMap create(final Plugin dynmap, final Map<PlotLayer, LayerSettings> settings) {
        final MarkerAPI markerApi = ((DynmapAPI) dynmap).getMarkerAPI();
        if (markerApi == null) {
            throw new IllegalStateException("The marker API is not available");
        }
        final DynmapPlotMap map = new DynmapPlotMap();
        settings.forEach((layer, layerSettings) -> map.layers.put(
                layer,
                new DynmapLayer(createMarkerSet(markerApi, layer.dynmapId(), layerSettings))
        ));
        return map;
    }

    private static MarkerSet createMarkerSet(final MarkerAPI markerApi, final String id, final LayerSettings settings) {
        MarkerSet markerSet = markerApi.getMarkerSet(id);
        if (markerSet == null) {
            markerSet = markerApi.createMarkerSet(id, settings.name(), null, false);
        } else {
            markerSet.setMarkerSetLabel(settings.name());
        }
        if (markerSet == null) {
            throw new IllegalStateException("The marker set could not be created");
        }
        if (settings.minZoom() > 0) {
            markerSet.setMinZoom(settings.minZoom());
        }
        markerSet.setLayerPriority(settings.priority());
        markerSet.setHideByDefault(settings.hideByDefault());
        return markerSet;
    }

    @Override
    public void update(final List<PlotMarker> markers) {
        this.layers.forEach((layer, dynmapLayer) ->
                dynmapLayer.update(markers.stream().filter(marker -> marker.layer() == layer).toList()));
    }

    private static void applyStyle(final AreaMarker areaMarker, final AreaStyle style) {
        int strokeColor = style.strokeRgb();
        int fillColor = style.fillRgb();
        double strokeOpacity = style.strokeOpacity();
        double fillOpacity = style.fillOpacity();
        // If 0-opacity or stroke weight, set the color to red with 0 percentage alpha channel to still be drawn and interactable
        if (strokeOpacity == 0) {
            strokeColor = 0xFF000000;
            strokeOpacity = 1;
        }
        if (fillOpacity == 0) {
            fillColor = 0xFF000000;
            fillOpacity = 1;
        }
        areaMarker.setLineStyle(style.strokeWeight(), strokeOpacity, strokeColor);
        areaMarker.setFillStyle(fillOpacity, fillColor);
    }

    private static final class DynmapLayer {

        private final MarkerSet markerSet;
        private final Map<String, String> labels = new HashMap<>();
        private Map<String, AreaMarker> areaMarkers = new HashMap<>();

        private DynmapLayer(final MarkerSet markerSet) {
            this.markerSet = markerSet;
        }

        private void update(final List<PlotMarker> markers) {
            final Map<String, AreaMarker> newMarkers = new HashMap<>();
            for (final PlotMarker marker : markers) {
                updateMarker(marker, newMarkers);
            }

            /* Now, review old map - anything left is gone */
            for (final AreaMarker oldMarker : this.areaMarkers.values()) {
                this.labels.remove(oldMarker.getMarkerID());
                oldMarker.deleteMarker();
            }

            /* And replace with new map */
            this.areaMarkers = newMarkers;
        }

        private void updateMarker(final PlotMarker marker, final Map<String, AreaMarker> newMarkers) {
            final String worldName = marker.world().getName();
            int i = 0;
            for (final PlotOutline outline : PlotOutline.of(marker.regions())) {
                final double[] x = outline.x();
                final double[] z = outline.z();

                final String markerId = worldName + "_" + marker.plotId() + (i == 0 ? "" : "-" + i);
                AreaMarker areaMarker = this.areaMarkers.remove(markerId); /* Existing area? */
                if (areaMarker == null) {
                    areaMarker = this.markerSet.createAreaMarker(markerId, marker.plotId(), false, worldName, x, z, false);
                    if (areaMarker == null) {
                        return;
                    }
                } else {
                    areaMarker.setCornerLocations(x, z); /* Replace corner locations */
                }

                applyStyle(areaMarker, marker.style());
                if (!marker.title().equals(this.labels.put(markerId, marker.title()))) {
                    areaMarker.setLabel(marker.title());
                }
                areaMarker.setDescription(marker.popup()); /* Set popup */

                newMarkers.put(markerId, areaMarker);
                i++;
            }
        }

    }

}
