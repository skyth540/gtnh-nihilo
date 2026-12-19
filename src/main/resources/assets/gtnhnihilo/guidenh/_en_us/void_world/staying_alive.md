---
navigation:
  title: Falling Into the Void
  parent: /void_world/void_world_index.md
  icon: minecraft:feather
  position: 80
bindings:
  - {type: "betterquesting", id: "h4rbsFGFXI2DNNiYnsXewA=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAHMg=="}
  - {type: "betterquesting", id: "AAAAAAAAAAAAAAAAAAAELA=="}
---

# Falling Into the Void

## On Peaceful

On Peaceful, falling below Y -8 in a void world brings you back with everything you carried. You land on, in order:

1. the last solid block you stood on in that dimension,
2. your bed, in the Overworld,
3. the landing platform, on a planet or moon,
4. the dimension's spawn point, with a cobblestone block put under you if needed.

If you were starving you get half a bar of food back.

## On other difficulties

You die. Everything you dropped goes into a grave at the dimension's spawn point (the landing platform on a planet). Walk back and open it. If you already have a grave there, your things go into that one instead of a new one.

Server owners can turn the rescue on for every difficulty with `voidRescuePeacefulOnly=false` in `config/gtnhnihilo.cfg`.

## Respawning

After any respawn in a void world your food is set to half a bar, whatever the difficulty.

## Arriving in a new dimension

When you go through a portal and there is nothing under you, a **5x5 cobblestone platform** appears at your feet. On a planet or moon you are put on its [landing platform](landing_platforms.md) instead. The End keeps its own obsidian platform.
