# Custom Watcher sounds (TODO)

Place **OGG Vorbis** files in this folder:

`src/main/resources/assets/watchermod/sounds/`

| File | Purpose |
|------|---------|
| `chuckle.ogg` | Quiet distorted laugh |
| `breath.ogg` | Heavy breathing behind player |
| `heartbeat.ogg` | Low horror heartbeat loop |
| `static_noise.ogg` | Radio / void static |
| `glitch.ogg` | Short digital glitch |
| `jumpscare_scream.ogg` | Loud short scare sting |
| `hunt_music.ogg` | 30s hunt ambient loop (or one-shot) |
| `charge_rush.ogg` | Wind + impact for charge |

Until files exist, the mod falls back to vanilla Warden / cave / enderman sounds via `SoundUtil`.

## Eyes texture

Copy or paint `textures/entity/watcher_eyes.png` (emissive red eyes on black).
If missing, duplicate `watcher.png` as a temporary placeholder.

## Blockbench custom model (optional)

See `pl.jastk.watcher.client.BlockbenchModelBridge` and export to:

- `assets/watchermod/geo/watcher.geo.json`
- `assets/watchermod/animations/watcher.animation.json`
