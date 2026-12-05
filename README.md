# Pearl Preview

A client-side Fabric mod for Minecraft Java Edition **26.3**. Hold an ender pearl in either hand to see its flight path, what it will hit, and the block you will land on.

![Pearl Preview highlighting the landing block](docs/pearl-preview-landing.png)

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 or newer for Minecraft 26.3 (Java 25).
2. Put Pearl Preview and [Fabric API](https://modrinth.com/mod/fabric-api) 0.167.0+26.3 or newer into the `mods` folder.
3. [Mod Menu](https://modrinth.com/mod/modmenu) is optional.

## Controls

| Key | Action |
| --- | --- |
| `J` | Open settings |
| `H` | Turn the preview on or off |
| `G` | Show the preview while held (when "Hold to show" is enabled) |

Keys can be changed in the controls menu. Settings are saved to `config/pearl_preview.json`.

## Limitations

- Vanilla throws have a small random spread, so long throws can end up a block off.
- Lag, moving targets and server-side changes can affect the real throw.
- Some servers don't allow trajectory previews. Check the rules before using it.

## Building

With JDK 25:

```
./gradlew build
```

The jar is written to `build/libs/`.

## По-русски

Клиентский мод для Fabric и Minecraft 26.3. Возьмите эндер-жемчуг в руку, и мод покажет траекторию полёта, место удара и блок, на котором вы окажетесь. `J` открывает настройки, `H` включает и выключает прогноз, `G` показывает его при удержании.

## License

[GPL-3.0](LICENSE)
