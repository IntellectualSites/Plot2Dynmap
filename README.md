# Plot2Map
[![Join us on Discord](https://img.shields.io/discord/268444645527126017.svg?label=&logo=discord&logoColor=ffffff&color=7389D8&labelColor=6A7EC2)](https://discord.gg/intellectualsites)
[![bStats Servers](https://img.shields.io/bstats/servers/6400)](https://bstats.org/plugin/bukkit/Plot2Dynmap/6400)

## What is Plot2Map?

Plot2Map is an official PlotSquared addon that adds a marker around every claimed plot on your Dynmap or squaremap web map. Clicking a marker shows the plot ID, alias, owner, trusted players, members, flags and more.

![Claimed plots outlined on the Dynmap web map](https://i.imgur.com/RbOwCuY.png)

## Downloads

Releases are available on [Modrinth](https://modrinth.com/plugin/plot2map).

## Requirements

- A Paper or Spigot server on 1.20.1, 1.20.2, 1.21.11, or 26.1.2 and newer, running Java 21 or newer
- [PlotSquared](https://www.spigotmc.org/resources/77506/) 7.x
- At least one of the supported web maps, in a version that supports your server version:
  - Dynmap. For Minecraft 26.1 and newer, use the [Dynmap Community Edition](https://github.com/webbukkit/dynmap/releases).
  - [squaremap](https://modrinth.com/plugin/squaremap), which requires Paper

Plot2Map only adds the markers, the map itself is rendered by Dynmap or squaremap. If both are installed, the markers are added to both. If you see plot markers on a black background, run `/dynmap fullrender <world>` or `/squaremap fullrender <world>` to render the existing terrain.

## Updating from Plot2Dynmap

Plot2Map is the new name of Plot2Dynmap. To update, delete the old `Plot2Dynmap` jar from your `plugins` folder before adding the new one. Plot2Map does not start while Plot2Dynmap is still installed.

Your existing `plugins/Plot2Dynmap/config.yml` is copied to `plugins/Plot2Map` on the first start. You can delete the old folder afterwards.

## Configuration

You can change the markers in `plugins/Plot2Map/config.yml`. Restart the server to apply your changes.

| Option | Description | Default |
|---|---|---|
| `update.period` | Time between marker updates in seconds, at least `15` | `300` |
| `layer.name` | Name of the marker layer on the web map | `PlotSquared` |
| `layer.hidebydefault` | Hide the layer until it is enabled on the web map | `false` |
| `layer.layerprio` | Position of the layer in the layer list | `0` |
| `layer.minzoom` | Minimum zoom level at which the markers are shown, `0` shows them at every level. Not supported by squaremap | `0` |
| `infowindow` | HTML of the popup. Supports `%id%`, `%creationdate%`, `%alias%`, `%owner%`, `%rating%`, `%trusted%`, `%members%`, `%denied%`, `%flags%`, `%biome%` and `%description%`. Plots with the `hide-info` flag only show their ID. | All plot details |
| `infoelement` | HTML of a single entry in the popup. Supports `%key%` and `%values%`. | Key and value in bold |
| `plotstyle` | Default marker style: `strokeColor`, `strokeOpacity`, `strokeWeight`, `fillColor` and `fillOpacity` | Purple outline |
| `custstyle` | Style overrides for single plots, by plot ID (`1,2`) or world and plot ID (`plotworld/1,2`). Merged plots use the ID shown in their popup. | Example entry |
| `ownerstyle` | Style overrides for all plots of an owner, by player name, or `-Server-` for server plots | Example entry |

`custstyle` and `ownerstyle` entries support the same options as `plotstyle`, plus `label` to change the name shown for the marker. On squaremap, the name is shown when hovering over the plot:

```yaml
custstyle:
  1,2:
    strokeColor: '#00FF00'
    label: 'Spawn'
ownerstyle:
  -Server-:
    strokeColor: '#FF0000'
```

New placeholders are not added to an existing `infowindow` when updating the plugin, add them yourself if you want to use them.

## Support

If you have any questions or need help with something, please join our Discord server:

[![Join us on Discord](https://discordapp.com/api/guilds/268444645527126017/widget.png?style=banner2)](https://discord.gg/intellectualsites)

## Contributing

Found a bug or want to suggest a feature? Open an issue on the [issue tracker](https://github.com/IntellectualSites/Plot2Map/issues). Pull requests are welcome.

Building Plot2Map requires Java 21. Run `./gradlew build`, the plugin is then located in `build/libs`.
