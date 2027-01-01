Many mods make it easier to break blocks, but not many focus on placing them. Even the most experienced players still often place blocks one by one. This mod makes building easier by providing tools like mirrors, arrays, build modes and a block randomizer.

* Place and break multiple blocks at once
* Mirror blocks in realtime
* Walk around a shape before you place it
* Place random blocks using the Randomizer Tool
* Undo and redo
* Fully supported in survival mode

_This description is for version 4 of the mod, for Minecraft 1.21 and up, with a beta for 1.20.1. Other Minecraft versions use version 3, which works differently._

[CurseForge](https://www.curseforge.com/minecraft/mc-mods/effortless-building) | [Modrinth](https://modrinth.com/mod/effortless-building)

## Build Modes
<iframe width="638" height="358" src="https://www.youtube.com/embed/LmYSV4z1UbE?si=YOx8QcqLMOKWQXNl" title="YouTube video player" frameborder="0" allow="clipboard-write; encrypted-media; picture-in-picture; web-share" referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>

Hold ALT to open the radial menu and select a build mode. With a block in hand, right-click to pick the starting position. Aim somewhere else, then right-click again to build the shape.

Build modes can be used to place blocks, break blocks, and interact with certain blocks. When holding a tool, right-clicking will interact with all the blocks in the shape. For example, stripping logs with an axe, pathing with a shovel, tilling with a hoe, and placing liquids with a bucket.

Available build modes:
* Disabled
* Single
* Line
* Wall
* Floor
* Cube
* Diagonal Line
* Diagonal Wall
* Slope Floor
* Circle
* Cylinder
* Cone
* Sphere

On the right side of the radial menu you can find additional options for each build mode. For example, shapes can be hollow, and circles, cylinders and cones can be vertical. On the left side you can find buttons for undo/redo, replace options, opening the modifier settings and config screens.

<details><summary>More videos</summary>
<iframe width="638" height="358" src="https://www.youtube.com/embed/TLwh-SA8gOQ?si=Z5eJaXFKhwah0kd1" title="YouTube video player" frameborder="0" allow="clipboard-write; encrypted-media; picture-in-picture; web-share" referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>
<iframe width="638" height="358" src="https://www.youtube.com/embed/H1D38C_nL_Y?si=YXwpB_Gx4krnoIOV" title="YouTube video player" frameborder="0" allow="clipboard-write; encrypted-media; picture-in-picture; web-share" referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>
</details>

## Anchor Preview
Not sure if a shape looks right? Start a shape, then press NUMPAD ENTER or the anchor button in the radial menu. The preview stays in place, so you can walk around it before placing.

* Move it with the arrow keys, PAGE UP and PAGE DOWN.
* You can still change the options, modifiers and the block in your hand.
* Right-click to place it, or press NUMPAD ENTER again to let go.

## Build Modifiers
<iframe src="https://www.youtube.com/embed/kZjJhdPeVZI" height="358" width="638"></iframe>

Modifiers can place additional blocks for each block you placed. You can enable any number of modifiers in the modifier settings. Open the modifier settings with the button in the radial menu, or use the keybind (default NUMPAD+).

* Mirror. Place a mirror at a position of a certain size. Each block placed on one side gets mirrored to the other side.
* Array. Copies the block you placed in a certain direction a certain number of times. Useful for repeated builds like tunnels and walls.
* Radial Mirror. Divides an area in slices around a central point. Each slice copies your block placements.

![Modifier Settings](https://media.forgecdn.net/attachments/1718/585/2026-06-05_15-47-27_gemiddeld-png.png)

## Randomizer Tool

This item allows you to place random blocks. Configure the tool by shift-rightclicking when in hand. 

* Use it in combination with build modes and build modifiers.
* While placing a shape, you can open the randomizer tool and change its settings. You can preview those settings in realtime!
* Setting the ratio of an empty slot will cause air gaps to appear in your shape.
* Every build gets a new random mix, and the preview shows exactly what you will get.

![Randomizer Tool recipe](https://media.forgecdn.net/attachments/1821/822/randomizer-tool-recipe-png.png)

Crafting recipe: 3 iron ingots, 1 redstone dust, 1 any flower.

## Replace Options
Use the button to the left of the radial menu to cycle through replace options.

* **Replace Only Air**: You can only place blocks where there was air. Replaceables such as short grass and ferns can still be replaced.
* **Replace Blocks And Air**: You can replace blocks and air.
* **Replace Only Blocks**: You can only replace blocks, not air.
* **Filter By Offhand**: You can only replace blocks that match the block in your offhand.

## Undo and Redo
Press CTRL+Z to undo and CTRL+Y to redo placing blocks. You can change the keys in Minecraft's key binds menu, and turn off the need for CTRL in the Visual Settings.

## Survival-friendly
Playing this mod in survival mode is fully supported. All actions consume the right number of blocks from your inventory. It is fully configurable, so you can find settings that feel balanced for you. 

Here's a small sample of what you can configure:
* Whether survival players can use the mod at all. If not, it still works in creative
* How far away you can place blocks
* The maximum number of blocks placed at once
* The maximum size of the mirror and array
* Whether you can break and replace multiple blocks at once, including which blocks require tools, how much durability they use, etc. By default, you can break and replace blocks that you placed in the same play session.

The functional settings can be found in the radial menu. On a server, you can only edit functional settings if you are an admin.

![Functional Settings](https://media.forgecdn.net/attachments/1718/579/2026-06-05_15-46-00-png.png)

## Mod Support
* **Applied Energistics 2** (not on Fabric): carry a linked wireless terminal and blocks are taken from your ME network while building. A terminal in a Curios slot works too.
* **Open Parties and Claims**: you can only build and break where the claims allow it. Other protection mods are respected where possible.
* **Mod Menu** (Fabric only): opens the visual settings.

## FAQ
_"Can I add this mod to my modpack?"_  
Yes, certainly!

_"Can I change the default functional settings for new worlds?"_  
Yes, add `config/effortlessbuilding-server-defaults.json`. It has the same format as `effortlessbuilding/server_config.json` in a world folder.

_"Does this work on servers?"_  
Yes. Install the same version of the mod on the server and on every client. It won't work on a server that doesn't have the mod. Admins can change the limits for survival and creative in the functional settings.

_"Is this mod available for bedrock edition?"_  
Yes, ExterLeo made [a version that works in Bedrock Edition](https://www.curseforge.com/minecraft-bedrock/addons/effortless-building).

_"Is this a client-side only mod?"_  
No, it needs to be installed on both server and client. The server part places the blocks in bulk. If there was no server part, the client would need to send all the blocks individually, which will overload most servers.

_"Why can I only break or replace blocks that I placed this session?"_  
That is the default in survival. Turn off Break Only Placed Blocks in the functional settings to break and replace other blocks too. On a server, only admins can change this.

_"Why can't I break or replace chests and other blocks with items in them?"_  
They are protected by default. Turn off Protect Tile Entities in the visual settings.

_"How do I go back to normal building?"_  
Select Disable in the radial menu.

_"The radial menu doesn't open, or ALT is already used by something else. What can I do?"_  
You can choose another key in Minecraft's key binds menu.

_"How do I increase my reach?"_  
Change Reach in the functional settings. Version 4 doesn't have the reach upgrades from version 3.

_"Where is the Randomizer Bag?"_  
In version 4 it is replaced by the Randomizer Tool. Updating from version 3 on 1.20.1? Right-click your old bags to take your blocks out.

_"My game lags when I build something big. What can I do?"_  
Lower Max Block Previews in the visual settings. You will still see the outline of the whole shape.

_"Will there be a Forge version for 1.21 and up?"_  
No, for 1.21 and up version 4 is only for NeoForge and Fabric. Only the 1.20.1 version also works on Forge.

_"Am I allowed to make my own version of this mod?"_  
Yes, as long as you comply with the LGPL-3.0 license (usually this means: link to this page, license your modification under LGPL-3.0, make the code visible and state significant changes).

## Mod Spotlights
<details><summary>Mod Spotlights</summary>
<iframe width="638" height="358" src="https://www.youtube.com/embed/q_jeay6xRqc?si=aMp2hZ6APEwMzgUf" title="YouTube video player" frameborder="0" allow="clipboard-write; encrypted-media; picture-in-picture; web-share" referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>

<iframe width="638" height="358" src="https://www.youtube.com/embed/NUuWzrFNrUo?si=6nS1g2AcA6YJuUBB" title="YouTube video player" frameborder="0" allow="clipboard-write; encrypted-media; picture-in-picture; web-share" referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>

<iframe width="638" height="358" src="https://www.youtube.com/embed/WTE0MbvQbTk?si=v3yx9qG_h1bHtSnu" title="YouTube video player" frameborder="0" allow="clipboard-write; encrypted-media; picture-in-picture; web-share" referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>
</details>

## Credits
Many thanks to Grimmauld for porting to 1.16, Dashos for fixing 'fake player' related crashes and manapart for porting to 1.19!

Radial Menu inspired by [Chisels & Bits](https://www.curseforge.com/minecraft/mc-mods/chisels-bits) by [AlgorithmX2](https://www.curseforge.com/members/algorithmx2/projects)

Build Modes inspired by [Linear](https://www.curseforge.com/minecraft/mc-mods/linear) by [Tschipp](https://www.curseforge.com/members/tschipp/projects)
