# Changelog

## 0.9.0

- Droppers now put things into furnace and barrel faces, and so do crafters on 1.21.1 and newer. What doesn't fit in a face stays in the dropper, and a crafter throws it out in front, just as with a real furnace or barrel.
- Comparators now read how full a furnace or barrel face is, right next to the block or with one block in between.
- Fixed: boats didn't slide on ice faces, and neither did experience. Players have to update for this too, not only the server.
- Fixed: with Lithium, a hopper that was there first didn't notice a furnace or barrel face that you stuck next to it later.
- Fixed on Forge for 26.1.2 and 26.4.1: now and then, a mob or player without a face still seemed to have one when they came into view.

## 0.8.0

- Hoppers now work with furnace and barrel faces, wherever on the block the face is. For a furnace, one on top puts in what you want to smelt, one beside it puts in fuel, and one below takes out what is done. Minecarts with hoppers empty them too.
- If a block has several of these faces, a hopper uses the one it touches. If there is none on that side, it uses all of them.
- Fixed: with some mods that protect land, such as YAWP, players could peel and stick faces on land that isn't theirs. Those mods now get to say no first.
- Fixed on 26.1.2 and 26.4.1: with TNT explosions turned off by a game rule, a TNT face was used up without a bang. Now it stays on the wall, just as the block stays where it is.

## 0.7.0

- On 26.1.2, the server and all players have to update together.
- It now runs on Minecraft 26.4.1, on Fabric, Forge and NeoForge. That is an LTS version too: every update comes out for it. It works with Sodium and Iris there.
- When you move a world to 26.4.1, all faces and what is inside them, blank blocks, peeled mobs and stolen faces are kept.
- Two more mob faces: parched, on 26.1.2 and 26.4.1, and frostbite, on 26.4.1. A parched's face fools all skeletons, and any skeleton's face now fools parched. A frostbite's face fools all zombies, and any zombie's face fools frostbites.
- Fixed: the recipe of the Peeler never showed up in the recipe book. Now it does once you have an iron ingot.
- Fixed: a jack o'lantern face could stay dark for a player who arrived just as it was put there.
- Fixed on 1.21.1: with Iris 1.8.0 or 1.8.1 and a shader pack, the game crashed when a face came into view.
- Fixed on 1.20.1: with a shader pack and Iris 1.6, faces that glow didn't look like the block they came from.
- Fixed on 1.20.1: a Peeler with the face of a spider, cave spider or enderman on it showed the face of another mob.

## 0.6.0

- The mod is now called Defaced. It used to be Skin Deep. Take the old file out when you put this one in. Your worlds keep all faces, blank blocks and items from it.
- It now runs on Minecraft 1.20.1, 1.21.1 and 26.1.2, on Fabric, Forge and NeoForge. These are its LTS versions: every update comes out for all of them.
- Works with Embeddium and Oculus on 1.20.1, and with Sodium 0.9 on 26.1.2.
- Everything in your world is kept when you update from an older version, and when the world moves to a newer Minecraft: faces and what is inside them, blank blocks, peeled mobs and stolen faces.
- Fixed: after leaving a world, the faces in it stayed in memory until you opened another one.
- The mod is now open source under the MIT license, and has a new look.

## 0.5.0

- Six more block faces: crafting table, barrel, jack o'lantern, redstone block, TNT and honey.
- Faces look right with shader packs through Iris.
- Fixed: in multiplayer, a face that was peeled while you were far away could still be there for you when you came back.

## 0.4.0

- Works with Sodium.

## 0.3.0

- The Blank: a mob with no face that wants yours.
- Fixed: blocks placed shortly before leaving an area could be lost.

## 0.2.0

- Mob faces: peel them, wear them, and the mob's own kind doesn't notice you.

## 0.1.0

- The Peeler, and the first five faces: furnace, glass, slime, ice and magma.
