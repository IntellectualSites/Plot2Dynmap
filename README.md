# Plot2Map
[![Join us on Discord](https://img.shields.io/discord/268444645527126017.svg?label=&logo=discord&logoColor=ffffff&color=7389D8&labelColor=6A7EC2)](https://discord.gg/intellectualsites)
[![bStats Servers](https://img.shields.io/bstats/servers/6400)](https://bstats.org/plugin/bukkit/Plot2Dynmap/6400)

## What is Plot2Map?

Plot2Map is an official PlotSquared addon that adds a marker around every claimed plot on your Dynmap or squaremap web map. Clicking a plot shows its ID, alias, owner, trusted players, members, flags and more. On squaremap, a short summary is shown when hovering over it.

![Claimed plots outlined on squaremap, with the summary shown when hovering over a plot](.github/images/plots.png)

![The details of a plot, shown when clicking it](.github/images/popup.png)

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

The settings and styles of `plugins/Plot2Dynmap/config.yml` are taken over on the first start. The popup has a new format, so changes to `infowindow` and `infoelement` are not taken over. You can delete the old folder afterwards.

## Commands

| Command | Description | Permission |
|---|---|---|
| `/plotmap [plot]` | Shows a link that opens the plot you are standing on, or the given plot, on the web map. Requires `links` in the config. | `plot2map.command.plotmap`, granted by default |

## Configuration

You can change the markers in `plugins/Plot2Map/config.yml`. Restart the server to apply your changes.

| Option | Description | Default |
|---|---|---|
| `update.period` | Time between marker updates in seconds, at least `15` | `300` |
| `update.onchange` | Also update the markers a few seconds after a plot is claimed, merged, deleted or changed in another way. New aliases are shown with the next periodic update | `true` |
| `layers.players`, `layers.server` | Player and server plots can be toggled separately on the web map | |
| `layers.<layer>.name` | Name of the layer on the web map | `Plots`, `Server plots` |
| `layers.<layer>.hidebydefault` | Hide the layer until it is enabled on the web map | `false` |
| `layers.<layer>.layerprio` | Position of the layer in the layer list | `0`, `1` |
| `layers.<layer>.minzoom` | Minimum zoom level at which the markers are shown, `0` shows them at every level. Not supported by squaremap | `0` |
| `links.squaremap`, `links.dynmap` | Public address of the web map, used by `/plotmap` | Empty |
| `popup.html` | HTML shown when clicking a plot | Title and details |
| `popup.details` | The entries `%details%` is replaced with. Entries without a value are left out | All |
| `popup.detail` | HTML of a single entry, supports `%key%` and `%value%` | |
| `hover.html` | HTML shown when hovering over a plot, leave it empty to disable it. Not supported by Dynmap | Title, ID and owner |
| `popup.hidden`, `hover.hidden` | Shown instead for plots with the `hide-info` flag | Title |
| `heads.enabled` | Show the head of the plot owner. The browsers of everyone viewing the map load the images from the website in `heads.url` | `false` |
| `plotstyle` | Default marker style: `strokeColor`, `strokeOpacity`, `strokeWeight`, `fillColor`, `fillOpacity` and `icon` | Purple outline |
| `custstyle` | Style overrides for single plots, by plot ID (`1,2`) or world and plot ID (`plotworld/1,2`). Merged plots use the ID shown in their popup. | Empty |
| `ownerstyle` | Style overrides for all plots of an owner, by player name, or `-Server-` for server plots | Star icon for server plots |

`popup` and `hover` support the placeholders `%title%` (the label or alias of the plot, or `Plot 1,2` if it has none), `%subtitle%` (`Plot 1,2`, empty if that is already the title), `%id%`, `%alias%`, `%world%`, `%owner%`, `%trusted%`, `%members%`, `%denied%`, `%flags%`, `%rating%`, `%biome%`, `%created%`, `%description%` and `%head%`.

`custstyle` and `ownerstyle` entries support the same options as `plotstyle`, plus `label` to change the title of the plot. Icons are images in `plugins/Plot2Map/icons`, `star.png` is included:

```yaml
custstyle:
  1,2:
    strokeColor: '#00FF00'
    label: 'Spawn'
    icon: 'star.png'
ownerstyle:
  -Server-:
    strokeColor: '#FF0000'
```

## Support

If you have any questions or need help with something, please join our Discord server:

[![Join us on Discord](https://discordapp.com/api/guilds/268444645527126017/widget.png?style=banner2)](https://discord.gg/intellectualsites)

## Contributing

Found a bug or want to suggest a feature? Open an issue on the [issue tracker](https://github.com/IntellectualSites/Plot2Map/issues). Pull requests are welcome.

Building Plot2Map requires Java 21. Run `./gradlew build`, the plugin is then located in `build/libs`.
