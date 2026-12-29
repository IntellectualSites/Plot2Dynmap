package com.plotsquared.plot2map;

import org.bukkit.configuration.file.FileConfiguration;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * The public address of a web map.
 */
record MapLink(String url) {

    /**
     * @return null if no address is configured
     * @throws IllegalArgumentException if the address is invalid, as clients can't handle links to it
     */
    static MapLink of(final FileConfiguration config, final String map) {
        final String url = config.getString("links." + map, "").trim();
        if (url.isEmpty()) {
            return null;
        }
        final URI uri = URI.create(url);
        final String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!(scheme.equals("http") || scheme.equals("https")) || uri.getHost() == null) {
            throw new IllegalArgumentException("It has to start with http:// or https://");
        }
        return new MapLink(url.endsWith("/") ? url : url + "/");
    }

    String to(final String worldParameter, final String world, final int x, final int z) {
        return this.url + "?" + worldParameter + "=" + URLEncoder.encode(world, StandardCharsets.UTF_8) + "&x=" + x + "&z=" + z;
    }

}
