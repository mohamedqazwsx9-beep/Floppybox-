# FloppyBox Eclipse Armory 1.3.0
## FalixNodes installation for Paper 1.21.11

This is an upgrade for the existing FloppyBox server. Keep Java 21 or the newer supported Java already on your panel. The only replacement plugin is FloppyVoid. The shop uses the existing floppy_gems.sk wallet and combat.sk timer. Keep WorldGuard, WorldEdit, PacketEvents, Skript, PlaceholderAPI, TAB, CraftEngine and the original fb_void pack installed.

### 1. Stop and back up

1. Extract the main update ZIP on your device. In FalixNodes select FloppyBox, open Console and stop the server. Wait for Offline.
2. Take a backup. Include worlds and playerdata, plugins/Skript with its variable storage, plugins/FloppyVoid, the old FloppyVoid JAR, plugins/TAB, plugins/CraftEngine and your active pack URL and hash. If Skript variables are in a database, back that up separately.
3. In Files, move the old FloppyVoid JAR outside plugins into a backup directory. Check plugins/update for a staged older copy too. Only one FloppyVoid JAR should load. Keep the existing .sk files, crates and player inventories.

### 2. Upload the update

In Files, go to the server root, where server.properties and plugins appear together. Upload **INSTALL-plugins.zip** there. Select the ZIP and use Unarchive or Extract. Merge the files into the existing plugins directory. If the panel creates a new folder, move the two entries to their exact paths.

- plugins/FloppyVoid.jar
- plugins/CraftEngine/resources/fb_gems/pack.yml and the accompanying resourcepack directory

The new namespace contains 96 assets. The previous fb_void folder stays where it is. Avoid plugins/plugins and fb_gems/fb_gems. Do not upload source archives, client ZIPs, or the starter VoidCrate.zip as server plugins. The plugin generates plugins/FloppyVoid/config.yml on the first run. If that path already contains custom settings, first merge the weapons section from weapons-reference.yml into your saved config while stopped.

### 3. Add Gems to TAB

Open plugins/TAB/config.yml in the file editor. If using a computer, run `python3 test/tab.py existing.yml candidate.yml` in the VoidKit source with PyYAML installed and review the result. The following manual steps give the same layout. Keep any more recent edits on Falix. In scoreboard → scoreboards, find each board's lines list. Place the appropriate line directly below Playtime, replacing any existing Gems line.

For floppy3d use the original gem sprite. Change the player marker from `&f` to `&#CD9CFF✦` to distinguish the two lines. Keep the existing 3D logo, sword  and skull .

```yaml
        - ' &f &#E9E1FFGems||&#51F7DB%floppybox_gems% '
```

For floppy use

```yaml
        - ' &#51F7DB◆ &#E9E1FFGems||&#51F7DB%floppybox_gems% '
```

For floppyClassic use

```yaml
        - ' &#51F7DB◆ &#E9E1FFGems  &8»  &#51F7DB%floppybox_gems% '
```

Under the existing top-level placeholder-refresh-intervals section add this indented setting once. If your default already equals 500, the explicit line is optional.

```yaml
  "%floppybox_gems%": 500
```

Keep each sidebar at 15 lines or fewer. Save the file. The placeholder is registered internally by FloppyVoid. No eCloud download is needed.

### 4. Start and publish the resource pack

1. Click Start. Wait for Paper to finish loading. Look for “Gem Armory verified 24/24. Sidebar ready” and “WorldGuard link ready”. Check for errors from Skript or FloppyVoid.
2. In the Falix console run each command separately, waiting for each to finish.

```text
ce reload
ce reload pack
tab reload
voidkit check
```

3. Use your existing CraftEngine delivery setup to publish its **newly generated combined pack**. Check the generation log for the output ZIP. Open that ZIP and check for assets/fb_gems/items/shadowfang.json alongside assets/fb_void, fb_sidebar, hilal and floppy. Keep the existing pet pack separate.
4. If CraftEngine hosts and serves the pack automatically, wait for the successful publish message. If you manually host the main ZIP, upload the combined ZIP through the same provider. Replace the old main pack URL and SHA-1 in the same sender that currently distributes it. If that sender is server.properties, stop the server, update resource-pack and resource-pack-sha1 and start again. Avoid adding another pack sender. The optional Eclipse-Art-Only.zip is for local client previews, and contains only the new artwork.
5. Disconnect, enable server resource packs and reconnect. If you use chat instead of the console, add a slash before each command.

### 5. Verify before opening sales

- With a player online, substitute the actual name for PlayerName in both commands below. Each should print the same whole number as /gems. The sidebar can take about one second to catch up.

```text
papi parse PlayerName %floppybox_gems%
tab parse PlayerName %floppybox_gems%
```

- As a regular Survival player out of combat at spawn, open /gemshop. Click the amethyst shard to the right of the clock. /gemarmory opens the same catalog. Inspect all three weapon categories. Use red dye to go back without paying. The green button spends real Gems and places the weapon in an empty slot.
- Confirm the original Gem Shop buttons and /gems still work. If the root shop layout differs from the saved Skript, use /gemarmory. The plugin leaves occupied slots untouched.
- Check first person while looking down in a full Void suit. Have a second player check the belt and boots during a sprint and a jump. The wearer sees the base armor in F5, with only the extra crown and shoulder attachments. A first-person body mod can still draw the player's own body.
- On clear, flat PvP ground, trade a hit with another player. Right-click a Void Eclipse mace within 8 seconds. Check the purple frame, normal melee and arrows through it, and removal after 6 seconds. Try it at spawn and verify that it fails. Leave the 5×5 interior clear of holes and the surrounding 7×7 footprint clear of bystanders.
- Check the custom weapon effects with a friend, including pull distance, knockback, walls, the No Escape pit and disabled PvP regions. Confirm normal movement and anti-cheat behavior on real clients.

### Settings and rollback

Edit plugins/FloppyVoid/config.yml while stopped. Restart after editing. Prices are whole Gems from 1 to 10000. Cooldowns use whole seconds from 2 to 300. Damage is base melee HP from 2 to 20, applied when issuing new items. Impact is raw ability damage from 0.25 to 10 HP for attacks that deal separate damage. Armor, damage immunity and other plugins can reduce it. Abilities have a shared 1.8-second lock and a separate per-player cooldown. Existing items retain their original base attributes and printed lore. Runtime cooldowns and impact values use the active config.

For rollback, stop the server, restore the previous FloppyVoid JAR and previous TAB config and start again. Retain the new artwork if any weapons were sold so they stay visible. Their abilities require this JAR. Keep the current Skript variables and playerdata together. Never restore only one side of past purchases. The purchase log records the UUID, weapon, serial and before/after Gems. Use it for reconciliation after an abrupt power loss. For a full pre-sale rollback, also restore the earlier pack configuration and active pack, then rebuild and publish through CraftEngine.
