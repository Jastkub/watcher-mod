# Watcher Mod

Forge 1.20.1 horror mod prototype.

## What is included

- A `Watcher` hostile mob.
- Automatic single-Watcher spawning around 60 blocks from a survival/adventure player.
- The Watcher slowly follows the nearest survival/adventure player.
- It can breathe underwater and its navigation can float through water.
- A custom simple renderer/model and spawn egg.
- Horror ambience, heartbeat, shrieker/warden sounds, slowness within 30 blocks, light darkness/nausea effects, action-bar warning messages, stare-triggered vanish, rush/launch haunt, nightmare events, small world structures, and a readable close-range screen flicker.

## How to run

1. Open this folder in IntelliJ IDEA or VS Code.
2. Import it as a Gradle project.
3. Run:

```powershell
./gradlew genIntellijRuns
./gradlew runClient
```

If you do not have a Gradle wrapper yet, install Gradle locally or copy the wrapper from the Forge 1.20.1 MDK.

## Next ideas

- Random stalking events: extinguish torches, fake footsteps, distant scream, screen shake.
- Spawn rules: only at night, only after several in-game days, only when the player is alone.
- A proper animated model made in Blockbench.
- Despawn/vanish behavior when stared at for too long.
