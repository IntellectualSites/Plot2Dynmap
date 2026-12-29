package com.plotsquared.plot2map;

import com.plotsquared.core.player.PlotPlayer;
import com.plotsquared.core.plot.Plot;
import com.sk89q.worldedit.math.BlockVector2;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sends players a link to a plot on the web map. The BungeeCord chat API is used, as Spigot doesn't support Adventure.
 */
final class PlotMapCommand implements CommandExecutor {

    private final List<PlotMap> maps;

    PlotMapCommand(final List<PlotMap> maps) {
        this.maps = maps;
    }

    @Override
    public boolean onCommand(final CommandSender sender, final Command command, final String label, final String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this command.");
            return true;
        }
        if (args.length > 1) {
            return false;
        }
        final PlotPlayer<?> plotPlayer = PlotPlayer.from(player);
        final Plot plot = args.length == 0 ? plotPlayer.getLocation().getPlot() : getPlot(plotPlayer, args[0]);
        if (plot == null) {
            player.sendMessage(ChatColor.RED + (args.length == 0 ? "You are not standing on a plot." : "This plot does not exist."));
            return true;
        }
        final World world = Bukkit.getWorld(plot.getWorldName());
        final Map<String, String> links = world == null ? Map.of() : getLinks(world, PlotOutline.center(plot.getRegions()));
        if (links.isEmpty()) {
            player.sendMessage(ChatColor.RED + "There is no link to the web map for this plot.");
            return true;
        }
        player.spigot().sendMessage(createMessage(plot.getBasePlot(false).getId().toCommaSeparatedString(), links));
        return true;
    }

    private static Plot getPlot(final PlotPlayer<?> player, final String plot) {
        try {
            return Plot.getPlotFromString(player, plot, false);
        } catch (final IllegalArgumentException e) {
            // Not a valid plot ID
            return null;
        }
    }

    private Map<String, String> getLinks(final World world, final BlockVector2 position) {
        final Map<String, String> links = new LinkedHashMap<>();
        for (final PlotMap map : this.maps) {
            final String link = map.link(world, position);
            if (link != null) {
                links.put(map.name(), link);
            }
        }
        return links;
    }

    static BaseComponent[] createMessage(final String plotId, final Map<String, String> links) {
        final ComponentBuilder message = new ComponentBuilder("View plot " + plotId + " on the map:").color(ChatColor.GRAY);
        links.forEach((name, link) -> message
                .append(" ", ComponentBuilder.FormatRetention.NONE)
                .append("[" + name + "]")
                .color(ChatColor.GOLD)
                .event(new ClickEvent(ClickEvent.Action.OPEN_URL, link))
                .event(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text(link))));
        return message.create();
    }

}
