# Skin Deep

Peel the face off any block, stick it on another, and it still works.

Prototype for **Minecraft 1.21.1 (Fabric)**. Needs [Fabric API](https://modrinth.com/mod/fabric-api). Works with and without [Sodium](https://modrinth.com/mod/sodium), versions 0.6.0 to 0.8.x, and with shader packs through [Iris](https://modrinth.com/mod/iris). In multiplayer, the server and every player need the mod.

**Update to 0.5.0.** Versions 0.1.0 and 0.2.0 could lose blocks placed shortly before leaving an area. Up to 0.4.0, a face
that was peeled while you were far away could still be there for you when you came back.

## How to play

Craft a **Peeler** from two iron ingots and a stick, laid out diagonally (iron, iron, stick from top right to bottom left).

| Do this | To |
|---|---|
| Right-click a block with an empty Peeler | Peel its face off. The block goes blank and stops working |
| Right-click a block with a loaded Peeler | Stick the face on that side |
| Right-click a blank block with its own face | Turn it back into itself, contents included |
| Sneak + right-click the air with a loaded Peeler | Take the face off the blade as an item |

| Face | What it does |
|---|---|
| Furnace (peel the front) | Smelts in any wall. Right-click to open |
| Crafting table (any side) | Right-click to craft |
| Barrel (peel the lid) | Holds 27 stacks. Right-click to open |
| Jack o'lantern (peel the front) | Lights up the side it is on, and only that side |
| Redstone block | Powers whatever touches that side |
| TNT | Light it, power it or shoot it with a burning arrow, and the block it is on goes up with it |
| Glass | See out through a wall that looks solid from the other side |
| Slime | Bounces, and breaks falls. Goes on top of a floor |
| Ice | Slippery. Goes on top of a floor |
| Magma | Burns whatever stands on it. Goes on top of a floor |
| Honey | Sticky: you walk slowly, barely jump and fall softer. Goes on top of a floor |

Faces stick to full blocks only, one per side. Break the block and the face drops. Break a blank block and it is gone for good.

### Mobs

| Do this | To |
|---|---|
| Right-click a mob with an empty Peeler | Peel its face off. It can't see anyone any more, so it never attacks |
| Right-click it with its own face | Give the face back. It can see again |
| Right-click the air with a mob face in your hand | Wear it. That mob's kind doesn't notice you |

Ten mobs can be peeled. Each face fools its whole family:

| Face | Fools |
|---|---|
| Creeper | Creepers, even ones already hissing |
| Zombie, husk, drowned | Those three and zombie villagers |
| Skeleton, stray, bogged | Those three and wither skeletons |
| Spider, cave spider | Both |
| Enderman | Endermen, even if you stare at them |

Hit a mob while wearing its face and that one sees through it for about five seconds. Mob faces don't stick to blocks,
and block faces don't stick to mobs.

### The Blank

A pale figure with no face. It turns up wherever zombies do, about as often as endermen, and wants yours.

- **If it touches you**, it takes your face, puts it on and runs. It glows for 20 seconds. You can catch it by sprinting.
- **While your face is gone**, your own wolves and cats and every iron golem take you for a stranger and attack. Sitting pets
  stay sitting. Pets won't follow you or take orders. A blank face shows next to your hotbar.
- **To get it back**, kill the thief or peel it with an empty Peeler, then right-click with your face in hand. Everyone calms
  down at once. Dying also gives you a new face.
- **Wear a mob face** and it takes that one instead, leaving yours alone. You can also hand it one with a right-click.
  A Blank that has a face keeps away from people.

A thief never despawns, and the face it drops never despawns or burns.

## Working on it

- `./gradlew build` makes the jar in `build/libs`
- `./gradlew runClient` starts the game with the mod
- `./gradlew runGametest` runs the server tests
- `./gradlew runBlocksDemo`, `runWorkshopDemo`, `runMobsDemo`, `runBlankDemo`, `runSavingDemo`, `runDrawingDemo` and `runShadersDemo` play scripted demos in the real client and save screenshots under `build/demo`. Add `-Psodium` to play them with Sodium installed
- `./gradlew runHostDemo` and, in another terminal right after it, `./gradlew runGuestDemo` play a scripted game for two

To add a face, start in `FaceType`. Anything that works by being stood on, or that glows, needs only a line there, a texture
in `FaceRenderer`, a line in `tools/make_models.py` and a name. Anything that opens is a `FaceContainer`.

To add a mob face, add a line to `MobFace` and to `tools/make_models.py`, run that script, and give the item a name. The
blank face is drawn on any mob whose model has a part called `head`.
