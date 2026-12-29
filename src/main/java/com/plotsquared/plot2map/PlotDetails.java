package com.plotsquared.plot2map;

import com.plotsquared.core.PlotSquared;
import com.plotsquared.core.configuration.Settings;
import com.plotsquared.core.database.DBFunc;
import com.plotsquared.core.plot.Plot;
import com.plotsquared.core.plot.flag.implementations.DescriptionFlag;
import com.plotsquared.core.plot.flag.implementations.HideInfoFlag;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The details of a plot as plain text. Details the plot doesn't have are empty.
 *
 * @param ownerId null for server plots
 */
record PlotDetails(String world, String id, String alias, String owner, UUID ownerId, String trusted, String members,
                   String denied, String flags, String rating, String biome, String created, String description,
                   boolean hidden) {

    /**
     * Owner name of server plots. The dashes prevent conflicts with player names.
     */
    static final String SERVER_OWNER = "-Server-";
    private static final String UNKNOWN_PLAYER = "Unknown";

    static PlotDetails of(final String world, final Plot plot, final String biome) {
        final boolean server = DBFunc.SERVER.equals(plot.getOwner());
        return new PlotDetails(
                world,
                plot.getId().toCommaSeparatedString(),
                plot.getAlias(),
                server ? SERVER_OWNER : getName(plot.getOwnerAbs(), 50),
                server ? null : plot.getOwnerAbs(),
                getNames(plot.getTrusted()),
                getNames(plot.getMembers()),
                getNames(plot.getDenied()),
                getFlags(plot),
                getRating(plot),
                formatBiome(biome),
                getCreationDate(plot),
                plot.getFlag(DescriptionFlag.class),
                plot.getFlag(HideInfoFlag.class)
        );
    }

    /**
     * Title of plots without a label or alias.
     */
    String defaultTitle() {
        return "Plot " + this.id;
    }

    boolean isServerPlot() {
        return this.ownerId == null;
    }

    private static String getName(final UUID player, final long timeout) {
        final String name = PlotSquared.get().getImpromptuUUIDPipeline().getSingle(player, timeout);
        return name == null ? UNKNOWN_PLAYER : name;
    }

    private static String getNames(final Collection<UUID> players) {
        return players.stream().map(player -> getName(player, 20)).collect(Collectors.joining(", "));
    }

    private static String getFlags(final Plot plot) {
        final Collection<?> hiddenFlags = getHiddenFlags();
        return plot.getFlags().stream()
                .filter(flag -> !(flag instanceof DescriptionFlag)) // Has its own placeholder
                .filter(flag -> hiddenFlags.stream()
                        .noneMatch(hidden -> flag.getName().equalsIgnoreCase(String.valueOf(hidden))))
                .map(flag -> String.format("%s = %s", flag.getName(), flag.getValue()))
                .collect(Collectors.joining(", "));
    }

    /**
     * The flags PlotSquared hides in the plot info. The setting doesn't exist in all supported PlotSquared versions, so it can't
     * be accessed directly.
     */
    private static Collection<?> getHiddenFlags() {
        try {
            return (Collection<?>) Settings.General.class.getField("HIDDEN_PLOT_INFO_FLAGS").get(null);
        } catch (final ReflectiveOperationException e) {
            return List.of();
        }
    }

    private static String getRating(final Plot plot) {
        final double rating = plot.getAverageRating();
        if (Double.isNaN(rating)) {
            return "";
        }
        return Settings.General.SCIENTIFIC
                ? Double.toString(rating)
                : BigDecimal.valueOf(rating).setScale(2, RoundingMode.HALF_UP).toString();
    }

    private static String getCreationDate(final Plot plot) {
        final SimpleDateFormat format = new SimpleDateFormat(Settings.Timeformat.DATE_FORMAT);
        format.setTimeZone(TimeZone.getTimeZone(Settings.Timeformat.TIME_ZONE));
        return format.format(plot.getTimestamp());
    }

    /**
     * Turns minecraft:dark_forest into Dark forest.
     */
    private static String formatBiome(final String biome) {
        final String name = biome.substring(biome.indexOf(':') + 1).replace('_', ' ');
        return name.isEmpty() ? name : name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
    }

}
