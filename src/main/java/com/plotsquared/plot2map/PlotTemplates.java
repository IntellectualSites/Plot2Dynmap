package com.plotsquared.plot2map;

import org.apache.commons.lang3.StringEscapeUtils;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Fills the HTML templates of the config with the details of a plot.
 */
final class PlotTemplates {

    private static final Pattern PLACEHOLDER = Pattern.compile("%([a-z]+)%");
    private static final Map<String, String> DETAIL_NAMES = Map.of(
            "created", "Creation date"
    );

    private final String popup;
    private final String hiddenPopup;
    private final List<String> details;
    private final String detail;
    private final String hover;
    private final String hiddenHover;
    private final String headUrl;

    PlotTemplates(final FileConfiguration config) {
        this.popup = config.getString("popup.html");
        this.hiddenPopup = config.getString("popup.hidden");
        this.details = config.getStringList("popup.details");
        this.detail = config.getString("popup.detail");
        this.hover = config.getString("hover.html");
        this.hiddenHover = config.getString("hover.hidden");
        this.headUrl = config.getBoolean("heads.enabled") ? config.getString("heads.url") : null;
    }

    /**
     * Looking up biomes is expensive, so it should be skipped if they are not displayed.
     */
    boolean usesBiome() {
        return this.details.contains("biome") || this.popup.contains("%biome%") || this.hover.contains("%biome%");
    }

    String popup(final PlotDetails plot, final String title) {
        return fill(plot.hidden() ? this.hiddenPopup : this.popup, placeholders(plot, title));
    }

    /**
     * @return null if there is nothing to show
     */
    String hover(final PlotDetails plot, final String title) {
        final String html = fill(plot.hidden() ? this.hiddenHover : this.hover, placeholders(plot, title));
        return html.isBlank() ? null : html;
    }

    private Map<String, String> placeholders(final PlotDetails plot, final String title) {
        final Map<String, String> values = new HashMap<>();
        values.put("title", title);
        // Without a label or alias, the title already contains the ID
        values.put("subtitle", title.equals(plot.defaultTitle()) ? "" : plot.defaultTitle());
        values.put("id", plot.id());
        values.put("world", plot.world());
        if (!plot.hidden()) {
            values.put("alias", plot.alias());
            values.put("owner", plot.isServerPlot() ? "Server" : plot.owner());
            values.put("trusted", plot.trusted());
            values.put("members", plot.members());
            values.put("denied", plot.denied());
            values.put("flags", plot.flags());
            values.put("rating", plot.rating());
            values.put("biome", plot.biome());
            values.put("created", plot.created());
            values.put("description", plot.description());
        }
        values.replaceAll((key, value) -> StringEscapeUtils.escapeHtml4(value));
        if (!plot.hidden()) {
            // These are already HTML and must not be escaped
            values.put("details", details(values));
            values.put("head", head(plot));
        }
        return values;
    }

    private String details(final Map<String, String> values) {
        return this.details.stream()
                .filter(key -> !values.getOrDefault(key, "").isBlank())
                .map(key -> fill(this.detail, Map.of("key", detailName(key), "value", values.get(key))))
                .collect(Collectors.joining());
    }

    private static String detailName(final String key) {
        return DETAIL_NAMES.getOrDefault(key, key.substring(0, 1).toUpperCase(Locale.ROOT) + key.substring(1));
    }

    private String head(final PlotDetails plot) {
        if (this.headUrl == null || plot.isServerPlot()) {
            return "";
        }
        final String url = this.headUrl.replace("%uuid%", plot.ownerId().toString()).replace("%name%", plot.owner());
        return "<img src=\"" + StringEscapeUtils.escapeHtml4(url)
                + "\" alt=\"\" width=\"24\" height=\"24\" style=\"vertical-align:middle;margin-right:8px\">";
    }

    /**
     * Replaces all placeholders at once, so placeholders in the values, for example in an alias, are not replaced.
     */
    private static String fill(final String template, final Map<String, String> values) {
        return PLACEHOLDER.matcher(template)
                .replaceAll(match -> Matcher.quoteReplacement(values.getOrDefault(match.group(1), "")));
    }

}
