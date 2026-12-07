# Potion Warning (Fabric, Minecraft 1.21.11)

Client-side mod. When a beneficial potion effect (Strength, Speed, Fire Resistance,
Invisibility, ...) is about to run out, a small line of text appears just under your
crosshair, e.g. `Strength II ends in 8s`. It turns red in the last few seconds.
Only needs to be installed on your client, so it works on any server.

Requires: Fabric Loader 0.18.1+, Fabric API.

## Settings

- `/potionwarn` opens the settings screen (or bind a key under Controls > Potion Warning)
- `/potionwarn toggle` turns warnings on/off
- `/potionwarn preview` shows a demo warning for a few seconds

Options: on/off, warn time, red time, text size, position, show level (II, III),
beacon effects, optional sound, and a per-effect on/off list.
Everything is also saved in `config/potionwarning.json`.

Beacon effects are ignored by default because beacons keep re-applying short effects,
which would make the warning flicker constantly.

## Building on GitHub

1. Create a new GitHub repo and upload everything in this folder
   (make sure the hidden `.github` folder is included).
2. Open the **Actions** tab. The "Build mod" workflow runs on every push
   (or press "Run workflow").
3. Open the finished run and download the **potion-warning-jar** artifact.
   Unzip it and put the `.jar` in your `mods` folder next to Fabric API.
