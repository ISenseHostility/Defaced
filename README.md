<div align="center">

<img src="branding/banner.gif" alt="Defaced. The skin of the title is peeled off with a Peeler, and the letters put on the faces of mobs. Peel it. Stick it. It works." width="100%">

**Peel the face off any block, stick it on another, and it still works.**

[![Minecraft 1.20.1 LTS](https://img.shields.io/badge/Minecraft-1.20.1_LTS-5b8c3a?style=for-the-badge&labelColor=241833)](#versions)
[![Minecraft 1.21.1 LTS](https://img.shields.io/badge/Minecraft-1.21.1_LTS-5b8c3a?style=for-the-badge&labelColor=241833)](#versions)
[![Minecraft 26.1.2 LTS](https://img.shields.io/badge/Minecraft-26.1.2_LTS-5b8c3a?style=for-the-badge&labelColor=241833)](#versions)
[![Minecraft 26.4.1 LTS](https://img.shields.io/badge/Minecraft-26.4.1_LTS-5b8c3a?style=for-the-badge&labelColor=241833)](#versions)

[![Fabric](https://img.shields.io/badge/Fabric-dbb69b?style=for-the-badge&logoColor=white)](#versions)
[![Forge](https://img.shields.io/badge/Forge-8a93a6?style=for-the-badge&logoColor=white)](#versions)
[![NeoForge](https://img.shields.io/badge/NeoForge-e68c37?style=for-the-badge&logoColor=white)](#versions)

[![Downloads on CurseForge](https://img.shields.io/curseforge/dt/1917348?logo=curseforge&label=CurseForge%20downloads&color=f16436&labelColor=241833)](https://www.curseforge.com/minecraft/mc-mods/defaced)
[![Build](https://github.com/ISenseHostility/Defaced/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/ISenseHostility/Defaced/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/github/license/ISenseHostility/Defaced?color=ec8f7f&labelColor=241833)](LICENSE)
[![Issues](https://img.shields.io/github/issues/ISenseHostility/Defaced?color=ec8f7f&labelColor=241833)](https://github.com/ISenseHostility/Defaced/issues)
[![Stars](https://img.shields.io/github/stars/ISenseHostility/Defaced?color=ec8f7f&labelColor=241833)](https://github.com/ISenseHostility/Defaced/stargazers)

[How it works](#how-it-works) · [Block faces](#block-faces) · [Mob faces](#mob-faces) · [The Blank](#the-blank) · [Versions](#versions) · [Questions](#questions) · [Building](#building)

</div>

<img src="branding/divider.gif" alt="" width="100%">

## How it works

<table>
<tr>
<td width="33%"><img src="branding/step-1-peel.gif" alt="A Peeler takes the front off a furnace, which goes blank" width="100%"></td>
<td width="33%"><img src="branding/step-2-stick.gif" alt="The furnace's front is slapped onto a dirt wall" width="100%"></td>
<td width="33%"><img src="branding/step-3-use.gif" alt="Raw iron goes into the dirt wall and an ingot comes out" width="100%"></td>
</tr>
<tr>
<td align="center"><b>1. Peel</b><br>Right-click a block with a Peeler. Its face comes off, and it goes blank.</td>
<td align="center"><b>2. Stick</b><br>Right-click any full block to put the face there.</td>
<td align="center"><b>3. Use</b><br>It works as before. This dirt wall is now a furnace.</td>
</tr>
</table>

Craft a <img src="branding/faces/peeler.png" alt="" width="20"> **Peeler** from two iron ingots and a stick, laid out diagonally from top right to bottom left.

| Do this | To |
|---|---|
| Right-click a block with an empty Peeler | Peel its face off |
| Right-click a block with a loaded Peeler | Stick the face on that side |
| Right-click a blank block with its own face | Turn it back into itself, contents included |
| Sneak and right-click the air with a loaded Peeler | Take the face off the blade as an item |

Faces go on full blocks, one on each side. Break the block and the face drops. Break a blank block and it is gone for good.

![Furnace, glass, slime, ice and magma faces in a dirt wall, above the blank blocks they came from](screenshots/peel-and-stick.png)

## Block faces

| | Face | What it does |
|:---:|---|---|
| <img src="branding/faces/furnace.gif" alt="" width="32"> | **Furnace** | Smelts in any wall. Right-click to open, or use [hoppers and droppers](#hoppers-and-redstone) |
| <img src="branding/faces/crafting_table.gif" alt="" width="32"> | **Crafting table** | Right-click to craft |
| <img src="branding/faces/barrel.gif" alt="" width="32"> | **Barrel** | Holds 27 stacks. Right-click to open, or use [hoppers and droppers](#hoppers-and-redstone) |
| <img src="branding/faces/jack_o_lantern.gif" alt="" width="32"> | **Jack o'lantern** | Lights up the side it is on, and only that side |
| <img src="branding/faces/redstone.gif" alt="" width="32"> | **Redstone block** | Powers whatever touches that side |
| <img src="branding/faces/tnt.gif" alt="" width="32"> | **TNT** | Light it, power it or shoot it with a burning arrow, and the block it is on goes up with it |
| <img src="branding/faces/glass.gif" alt="" width="32"> | **Glass** | A one-way window: see out through a wall that looks solid from the other side |
| <img src="branding/faces/slime.gif" alt="" width="32"> | **Slime** | On top of a floor, it bounces you and breaks your fall |
| <img src="branding/faces/ice.gif" alt="" width="32"> | **Ice** | On top of a floor, it is slippery, for boats too |
| <img src="branding/faces/magma.gif" alt="" width="32"> | **Magma** | On top of a floor, it burns whatever stands on it |
| <img src="branding/faces/honey.gif" alt="" width="32"> | **Honey** | On top of a floor, it is sticky: you walk slowly, barely jump and fall softer |

![Working faces on a wall: a crafting table, a barrel, a jack o'lantern, redstone and more](screenshots/working-faces.png)

### Hoppers and redstone

A hopper treats a block with a furnace or barrel face on it as that furnace or barrel, whichever side the face is on.

| Where the hopper is | Furnace face | Barrel face |
|---|---|---|
| On top of the block | Puts in what you want to smelt | Fills it |
| Beside it, pointing at it | Puts in fuel | Fills it |
| Below it | Takes out what is done | Empties it |

Droppers, and crafters on 1.21.1 and newer, put things in as well, from the same sides. A comparator next to the block tells how full the face is, as it does for a real furnace or barrel.

If a block has several of these faces, they all use the one they touch. If there is none on that side, hoppers, droppers and crafters use all of them, and a comparator reads the fullest.

## Mob faces

Mobs have faces too. Peel one off and the mob can't see anyone any more, so it never attacks. Wear the face and the mob's own kind doesn't notice you.

| | Face | Fools |
|:---:|---|---|
| <img src="branding/faces/creeper.gif" alt="" width="32"> | **Creeper** | Creepers, even ones already hissing |
| <img src="branding/faces/zombie.gif" alt="" width="32"> <img src="branding/faces/husk.gif" alt="" width="32"> <img src="branding/faces/drowned.gif" alt="" width="32"> <img src="branding/faces/frostbite.gif" alt="" width="32"> | **Zombie, husk, drowned, frostbite** | All of these, and zombie villagers. Only 26.4.1 has frostbites |
| <img src="branding/faces/skeleton.gif" alt="" width="32"> <img src="branding/faces/stray.gif" alt="" width="32"> <img src="branding/faces/parched.gif" alt="" width="32"> | **Skeleton, stray, bogged, parched** | All of these, and wither skeletons. There are no bogged on 1.20.1, and no parched before 26.1.2 |
| <img src="branding/faces/spider.gif" alt="" width="32"> | **Spider, cave spider** | Both |
| <img src="branding/faces/enderman.gif" alt="" width="32"> | **Enderman** | Endermen, even if you stare at them |

| Do this | To |
|---|---|
| Right-click a mob with an empty Peeler | Peel its face off |
| Right-click it with its own face | Give the face back. It can see again |
| Right-click the air with a mob face in your hand | Wear it |

Hit a mob while wearing its face and that one sees through it for about five seconds.

![Players wearing the faces of a creeper, a spider and an enderman](screenshots/wearing-faces.png)

## The Blank

<img src="branding/the-blank.gif" alt="A pale figure walks up to a player, takes their face, puts it on and runs off glowing" width="100%">

A pale figure with no face. It turns up wherever zombies do, about as often as endermen, and it wants yours.

- **If it touches you**, it takes your face, puts it on and runs. It glows for 20 seconds, and you can catch it by sprinting.
- **While your face is gone**, your own wolves and cats and every iron golem take you for a stranger and attack. Pets that sit stay sitting, but no pet follows you or takes orders.
- **To get it back**, kill the thief, or peel it with an empty Peeler. Then right-click with your face in hand and everyone calms down at once. Dying also gives you a new face.
- **Wear a mob face** and it takes that one instead. You can also hand it one with a right-click. A Blank that has a face keeps away from people.

A thief never despawns, and the face it drops never despawns or burns.

<details>
<summary><b>More pictures</b></summary>
<br>

| | |
|---|---|
| ![A furnace that smelts in a dirt wall](screenshots/furnace-in-a-dirt-wall.png) | ![A one-way window, seen from inside](screenshots/one-way-window.png) |
| ![Ten mobs without faces](screenshots/peeling-mobs.png) | ![The Blank, bare and wearing stolen faces](screenshots/the-blank.png) |
| ![A player without a face, and a wolf and golem that turned on them](screenshots/without-a-face.png) | ![Block faces with a shader pack](screenshots/with-shaders.png) |

</details>

## Versions

The versions marked LTS have long-term support: every update of Defaced comes out for all of them, on every loader.

| Minecraft | | Fabric | Forge | NeoForge | Java |
|---|---|:---:|:---:|:---:|:---:|
| **26.4.1** | ![LTS](https://img.shields.io/badge/LTS-5b8c3a) | ✅ | ✅ | ✅ | 25 |
| **26.1.2** | ![LTS](https://img.shields.io/badge/LTS-5b8c3a) | ✅ | ✅ | ✅ | 25 |
| **1.21.1** | ![LTS](https://img.shields.io/badge/LTS-5b8c3a) | ✅ | ✅ | ✅ | 21 |
| **1.20.1** | ![LTS](https://img.shields.io/badge/LTS-5b8c3a) | ✅ | ✅ | ✅ same file as Forge | 17 |

On Fabric you also need [Fabric API](https://modrinth.com/mod/fabric-api). In multiplayer, the server and every player need Defaced.

**Works with** these renderers, which need nothing extra:

| Minecraft | Fabric | Forge | NeoForge |
|---|---|---|---|
| **26.4.1** | Sodium 0.9.4, Iris | | Sodium 0.9.4, Iris |
| **26.1.2** | Sodium 0.9, Iris | | Sodium 0.9, Iris |
| **1.21.1** | Sodium 0.6 to 0.8, Iris | | Sodium 0.6 to 0.8, Iris |
| **1.20.1** | Sodium 0.5, Iris | Embeddium, Oculus | Embeddium, Oculus |

It is also tested with Lithium, and with Radium on Forge 1.20.1.

On 26.1.2, Iris 1.11.4 doesn't start with Sodium 0.9.4 yet. Use Sodium 0.9.2 with it.

## Questions

<details>
<summary><b>Can I use it in a modpack?</b></summary>
<br>Yes, anywhere. It is under the MIT license.
</details>
<details>
<summary><b>Can I add it to a world I already have, or update from an older version?</b></summary>
<br>Yes. Faces, blank blocks and stolen faces from every earlier version are kept, also when the world moves to a newer Minecraft, and also from when this mod was called Skin Deep. Do make a backup first, as you should with any mod.
</details>
<details>
<summary><b>Does it respect claimed land?</b></summary>
<br>Yes. If a mod that protects land doesn't let you use blocks somewhere, you can't peel or stick faces there either. This is tested with Open Parties and Claims, and with YAWP.
</details>
<details>
<summary><b>What happens if I take it out?</b></summary>
<br>The blocks that faces were on stay. The faces, anything inside them and all blank blocks go.
</details>
<details>
<summary><b>What doesn't work?</b></summary>
<br>

- Daylight doesn't come in through glass faces, though you can see out.
- Redstone dust doesn't visually turn towards a redstone face, but it does get its power.
- Mods that replace Minecraft's light engine may not show the light of faces.
- Only the blocks and mobs above can be peeled, so none from other mods.

</details>

Found something else? [Tell me about it](https://github.com/ISenseHostility/Defaced/issues), with your version of Minecraft, your loader and the log if you can.

## Building

You need Java 25 to run Gradle. It downloads the other versions of Java by itself.

```bash
./gradlew release
```

That puts the jars of all versions and loaders in `build/release`. For just one, use its name, as in `./gradlew :1.21.1-fabric:build`.

<details>
<summary><b>How the code is laid out</b></summary>
<br>

There is one source tree for everything, in `src/main`. Where versions or loaders differ, [Stonecutter](https://stonecutter.kikugie.dev/) comments mark it:

```java
//? if >=26 {
/*level.getLightCoords(pos);*/
//?} else {
level.getLightColor(pos);
//?}
```

What you see uncommented is the active version, 1.21.1 on Fabric. Switch with `./gradlew "Set active project to 26.1.2-neoforge"`, and go back with `./gradlew "Reset active project"` before you commit.

| Where | What |
|---|---|
| `src/main/java/defaced` | The mod. Everything about a loader is in `loader`, and everything about Sodium in `client/sodium` |
| `src/main/resources-*` | Files that only one version of Minecraft needs |
| `src/testmod` | A second mod that plays the first: tests on a server, and scripted demos in the real game. It never ends up in a release |
| `versions/*/gradle.properties` | Versions of what each target is built with |
| `tools/playtest.py` | Plays the scripts in `src/testmod` with the finished jars, in the real game |
| `tools/servertest.py` | Puts the finished jars on real servers, and has the game join them |
| `tools/make_models.py`, `tools/make_textures.py` | Write the mod's models and textures |
| `tools/make_branding.py` | Draws every animation on this page, pixel by pixel |

To add a block face, start in `FaceType`. Anything that works by being stood on, or that glows, needs only a line there, a texture in `FaceRenderer`, a line in `tools/make_models.py` and a name. Anything that opens is a `FaceContainer`.

To add a mob face, add a line to the end of `MobFace` and of the list in `tools/make_models.py`, run that script, and give the item a name. If only newer versions of the game have that mob, say so in both, and leave its files out of the older ones in `gradle/common.gradle`. The blank face is drawn on any mob whose model has a part called `head`.

</details>

<details>
<summary><b>Publishing to CurseForge</b></summary>
<br>

1. Under **Settings > Secrets and variables > Actions**, add a secret `CURSEFORGE_TOKEN` with an [API token](https://authors.curseforge.com/account/api-tokens), and a variable `CURSEFORGE_PROJECT_ID` with the number on the project's page.
2. Set `mod_version` in `gradle.properties`, and describe the version in `CHANGELOG.md`.
3. Under **Actions > Publish to CurseForge**, choose **Run workflow**. It starts as a dry run, which builds and checks everything but uploads nothing. Untick that to publish.

If an upload fails halfway, the summary says what to fill in under "Which ones" to go on from there. The page's description is in [`docs/curseforge.html`](docs/curseforge.html).

</details>

## License

[MIT](LICENSE) © ISenseHostility. Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
