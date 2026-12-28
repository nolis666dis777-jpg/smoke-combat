# Smoke Arts (NeoForge 1.21.1)

Smoke powers inspired by Heavy Smoker (Hero Killer) and Morel (Hunter x Hunter).

**Status:** source code only. It has not been compiled or played.

## Get the jar
On your computer (needs JDK 21 and Gradle 8.14): run `gradle build` in this folder.
Or push this folder, including `.github`, to a GitHub repo, open Actions, and download `smokearts-jar`.
The jar goes in your `mods` folder, with NeoForge 21.1.200 or newer 21.1.x installed.

## Get your powers
Craft a **Black Lung** (shapeless: rotten flesh + black dye + netherite ingot) and hold right-click to consume it.
Powers are permanent and kept after death. Nothing works without them.

## Play
- Right-click the Smoke Pipe: use the technique.
- Sneak + right-click: next technique.
- Smoke does not refill on its own. A cigarette adds 35, a cigar 60.
- Holding the pipe (either hand) refills 2 per second.
- Cigarette recipe (4): paper + dried kelp.
- Creative mode has no smoke cost. Items are in the Combat tab.

| Technique | Cost | Effect |
|---|---|---|
| Smoke Fist | 10 | 12-block hit with knockback |
| Smoke Screen | 20 | Blinds things nearby; hides you, your gear and name tag |
| Smoke Wall | 25 | 5x3 solid wall for 10 seconds |
| Smoke Ride | 15 | Launches you where you look, slow fall |
| Smoky Jail | 35 | Cages your target for 8 seconds |
| Smoke Clones | 100 (full bar) | 4 copies of you for 30 seconds |
| Black Smoke: Kunai | 15 | Cuts everything in a narrow cone |
| Black Smoke: Sense | 10 | Outlines living things within 20 blocks |
| Smoke Clock | 100 (full bar) | 3 clones for 20 seconds; harms foes near the clock. Stay within 16 blocks |

## Key powers (no item needed, rebind in Controls)
| Key | Power |
|---|---|
| Hold R | Grab a creature. Scroll to push or pull, click to throw |
| Hold C | Charge a smoke burst, release to fire |
| Hold X | Lift nearby enemies, release to slam |
| G | Toggle smoke flight (double-tap jump if you land) |
| V | Use the selected technique |
| B | Next technique |

Passive: with 20+ smoke, hits do 30% less damage and cost 4 smoke.

## Skill levels
Spending smoke earns experience: one level per 150 smoke, up to 10. Each level adds 8% damage.
Operators can use `/smokearts level <1-10>`.

| Level | Unlocks |
|---|---|
| 1 | Fist, Screen, Kunai, Grab |
| 2 | Wall, Ride, Burst |
| 3 | Sense, Slam |
| 4 | Flight |
| 5 | Smoky Jail |
| 6 | Smoke Clones |
| 8 | Smoke Clock |

## Command Ring
Right-click a foe (up to 32 blocks): attack it. Right-click elsewhere: cycle Mimic, Stay, Follow.
Sneak + right-click: dismiss. Recipe: charcoal top middle, gold at both middle sides and bottom middle.

## Recipes
- Pipe: campfire top right, iron ingots in the middle and bottom left.
- Cigar (8): charcoal across the middle row, paper in the rows above and below.
