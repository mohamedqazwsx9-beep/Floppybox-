# FloppyBox Void 1.3.0 and Eclipse Armory

Designed for Paper 1.21.11 on Java 21. Requires WorldGuard for the three PvP abilities and CraftEngine to serve the artwork. Clients must accept the server resource pack.

## Eclipse Armory

At spawn in Survival, use /gemshop and the amethyst shard or open /gemarmory. The original key, pet XP, sword and crown offers are unchanged. The six-row Armory holds 16 swords, four maces and four spears. Slots 39 through 41 show Dawnfoil, Flywheel and Nightwatch. Slot 49 returns to the original Gem Shop. Weapon identities live on individual non-stacking items. Players pay directly from the existing Skript wallet. The %floppybox_gems% expansion reads that same wallet. Asynchronous placeholder requests use an online balance snapshot refreshed every ten ticks.

Sneak and right-click to use an active skill. Others trigger on melee hits or kills as shown on the item. Prices, attack damage, ability impact where applicable, and cooldowns live in config.yml. For an existing installation, see INSTALL.md in the update ZIP. Keep your active crate list and existing scripts.

## Use

Run `/voidkit` as an operator with eight empty inventory slots. The permission is `floppyvoid.admin`, default op. Use `/voidkit PlayerName sword` for one item or `/voidkit PlayerName all` for all eight. Other names are mace, spear, pickaxe, helmet, chestplate, leggings, boots. The console uses the same commands without a slash. `/voidkit check` constructs all eight items, verifies enchantments and metadata, and reads the PvP state of two test points without handing out equipment.

All eight pieces include **Mending I** and **Unbreaking X**. Older Void pieces upgrade once when the holder joins or the piece enters their inventory. The upgrade keeps current damage, names, stronger enchantments and existing item data. Gear in storage updates when taken out.

| Equipment | Additional enchantments | Use in Survival or Adventure |
| --- | --- | --- |
| Void Crown, Mantle, Greaves, Treads | Protection X each | Worn pulse loops every 2.4 s. The pulse pauses in containers. |
| Void Reaver | Sharpness IX, Breach III | Aim and right-click within 7 blocks to pull a rival. 8 s cooldown. |
| Void Eclipse | Breach V, Density VIII | Attacks recharge within one server tick. Right-click within 8 s of exchanging damage with a nearby player. The 7×7×7 crying obsidian frame restricts movement for 6 s. Players on either side can hit through it. 25 s ability cooldown. |
| Void Lance | Sharpness VII, Lunge IV | Sneak and right-click to dash up to 20 blocks along your aim. 12 s cooldown. Normal spear controls remain available. |
| Void Splitter | Efficiency XL, Fortune X | Mine as usual. Custom mine scripts and regions retain their own drop rules. |

Attack speed does not bypass Minecraft damage immunity or change the mace's fall requirement. Vanilla enchantment caps and damage formulas still apply. The skill timers use server ticks at 20 TPS. The figures above describe the controls and maximum ranges. Collisions, movement, region protection and server performance can shorten the range.

Skills require the boxpvp world, a PvP-enabled region outside spawn and eligible players. Spear movement respects the No Escape pit. The cage requires both players to fit inside the five-block interior. Avoid bystanders and obstructions. Four obsidian posts and two open crying obsidian rims animate around the fighters. Melee and projectiles in either direction still follow normal reach, terrain, team and region rules. Real world blocks support the fighters. Wall contacts slide inward while players can still fall. The lock ends on expiry, death, disconnect, or a fall through the floor. No terrain changes are made. Items are identified by their persistent key and material. Existing shops, crates, permissions, player stats and inventories are untouched by installation.

### Combat regression test

Use only a disposable Paper 1.21.11 server on 127.0.0.1 port 25589 with a flat PvP area at Y=101 in boxpvp, WorldGuard, natural regeneration disabled, and no unrelated display entities nearby. Run `node test/cage-duel.cjs` with Mineflayer available at the path in `MINEFLAYER`. Give the three Survival players 100 health, full knockback resistance and no armor. Place BoxHitA with the Void mace at (18.7,101,4.5), BoxHitB with an iron sword at (21.5,101,4.5) and BoxHitC with an iron sword at (16.35,101,4.5).

Run `before` on 1.1.3 to reproduce the cancelled attacks or `after` on 1.3.0 to check all four directions, the boundary and cleanup. Wait for the 25-second cooldown before the next cast. Reset the players, give A and C bows and arrows, move C to (14.35,101,4.5), keep A's mace selected and run `arrows`. After combat expires, enter `quit`.

## 3D rendering

The eight item definitions select animated solid geometry in the GUI, in either hand, in frames and on the ground. Worn gear uses animated humanoid textures plus raised horns, shoulder plates, belt and boot guards. Only nearby players with a loaded resource pack see the extra pieces. The wearer receives only the crown and shoulder attachments, avoiding floating boots and belt when looking down. This also applies to the wearer’s own F5 view. PacketEvents 2.15.1 lets the client move them with the player in the same frame, including during jumps and creative flight. The server sends pose adjustments for turns, crouching and estimated steps. Each piece leaves the player's real passenger list and ability to teleport intact. If PacketEvents is unavailable, the animated base layers remain visible. Check the attachment status with `/voidkit check`. The extra pieces hide when the wearer swims, sleeps, glides, rides, carries passengers, goes invisible or uses Riptide. The underlying gear stays equipped.

The rotating video illustrates the geometry and texture colors of the inventory models. The game applies its own lighting, camera and player animations. When testing, check both hands, switch to third person with F5, then try crouching and charging the spear.

## Installation and rollback

Follow INSTALL.md. This upgrade adds only fb_gems under CraftEngine resources. Keep fb_void installed and leave the live crate rewards in place.

## Development

Run `bash test.sh` from this folder. Use JDK 21, Node with pngjs on the module path, Python 3 with PyYAML, Pillow and NumPy, DejaVu Sans fonts and zip. Provide the Eclipse JDT compiler JAR via ECJ. Put the following compile-only JARs in LIBS and set LIBS to the directory's absolute path.

- Paper API 1.21.11, PacketEvents Spigot 2.15.1, JOML, Adventure API and Key, Examination API, and BungeeCord chat from the matching Paper libraries
- Skript 2.17.2 and PlaceholderAPI 2.11.6, or specify both separately using SKRIPT and PAPI

The build emits dist/FloppyVoid.jar, dist/fb_gems and dist/Eclipse-Armory.png. The other outputs rebuild the original gear and starter crate for testing. Do not copy the starter crate onto a configured server.

Use `python3 test/tab.py existing.yml candidate.yml` to update a matching three-board TAB configuration without touching the original. The script rejects unexpected layouts. Use `python3 test/merge_pack.py combined.zip candidate.zip` to run a local test merge and verify all unrelated entries. CraftEngine remains the primary builder for the installed pack. The manual armory driver accepts a pipe-separated list of commands, zero-based slot clicks or status checks. Use only a separate local test server with test balances and no real player data.

## Void Crate at spawn

The chest is at **0 105 -9** in boxpvp, facing south at the former Floppy spot. Left-click to preview and right-click with a physical Void Key to open. The crate and key both use the ID `void`. Give a key as an operator with `/cratekey give GettingCents void 1`, substituting the intended player's name. The in-game preview command is `/crate preview void`. The console requires an online player argument for that preview. The starter archive contains eight equally weighted Void pieces. The live crate also includes three server-specific reward entries. Preserve the live reward list on upgrades.

The original Floppy crate file is archived with a `.yml.disabled` suffix. Leave it disabled while Void occupies that position. The move leaves key definitions and player inventories intact. Floppy Keys cannot open the Void Crate.

`python3 crate.py` builds `dist/VoidCrate.zip` using PyYAML after the model build. It targets ExcellentCrates 7.4.0 and requires the original Void pack with the prism texture and the FloppyVoid plugin. Changes to `Gear.java` should also be reflected in the prize data and tested with `python3 test/check_crate.py`. The native ExcellentCrates items store the same piece tags, enchantments, equipment assets, and mace attributes. The rotating preview in `dist/Void-Crate.mp4` is a model rendering. Minecraft uses its own lighting and applies the animated texture while the player moves the key.

For a fresh deployment on this map, first check that the former Floppy spot is clear and unlinked. Merge the 14 archive entries into `plugins/`, reload CraftEngine with `ce reload` and `ce reload pack`, place the chest and display with the commands below, then use `ecrates reload`. FloppyBox already has both in place. The first preserves occupied blocks. The second skips duplicate displays. The native Ender Chest supplies the purple particles.

```text
minecraft:execute in minecraft:boxpvp positioned 0.5 105 -8.5 unless block ~ ~-1 ~ minecraft:air if block ~ ~ ~ minecraft:air if block ~ ~1 ~ minecraft:air if block ~ ~2 ~ minecraft:air if block ~ ~3 ~ minecraft:air unless entity @e[type=minecraft:villager,distance=..2.2] unless entity @a[distance=..1.3] run setblock ~ ~ ~ minecraft:ender_chest[facing=south] keep
minecraft:execute in minecraft:boxpvp positioned 0.5 106.42 -8.5 if block ~ ~-1 ~ minecraft:ender_chest if block ~ ~ ~ minecraft:air unless entity @e[type=minecraft:item_display,tag=fb_void_singularity] run summon minecraft:item_display ~ ~ ~ {Tags:["fb_void_singularity"],Invulnerable:1b,billboard:"vertical",item_display:"none",view_range:0.65f,brightness:{sky:15,block:15},transformation:{translation:[0f,0f,0f],scale:[1.18f,1.18f,1.18f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]},item:{id:"minecraft:ender_eye",count:1,components:{"minecraft:item_model":"fb_void:singularity"}}}
```

Moving the crate requires updating both the block link and the independently tagged item display. To retire it, archive the three Void entries under ExcellentCrates objects (crate/void.yml, key/void.yml, reward/void/), reload ExcellentCrates, and remove only the tagged display and the new chest after confirming the location. Keep models for any previously distributed keys or rewards.


## Temporary cobwebs

`scripts/floppy_webs.sk` runs separately under Skript 2.17.2. Replace the single matching file under `plugins/Skript/scripts/`, run `/sk reload floppy_webs`, and run `webcheck` from the server console to test the coordinates without placing any blocks. The in-game `/webcheck` reports the player's mode, permission and location checks.

Players in Survival with `floppybox.webs` use a cobweb in their main hand. Click any face of a block or an existing web to place into adjacent air. Each temporary web costs one item and expires after 30 seconds. A sword or shears can cut tracked webs. The player and destination must both be in boxpvp and outside the inclusive spawn bounds (-12,101,-12) through (12,130,12). Keep those bounds in sync if the WorldGuard spawn region changes. General building protection is unchanged.
