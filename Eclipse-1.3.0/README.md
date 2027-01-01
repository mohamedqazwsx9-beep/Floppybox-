# FloppyBox Eclipse 1.3.0

**Staged upgrade for Paper 1.21.11.** Nothing in this directory runs just because Falix pulls it into git-test. Keep the Git deployment directory at `git-test` with automatic deployment and removal of deleted files off. Do not point Git at the server root or plugins directory. Leave the locked Before-Git-Integration backup intact.

[Weapon gallery](Eclipse-Armory.png) · [Abilities and prices](Weapons.md) · [Test record](TESTS.md) · [Discord setup](FloppyStatus/README.md)

## Contents

- **INSTALL-plugins.zip** contains exactly plugins/FloppyVoid.jar and the CraftEngine fb_gems resource namespace. There are 24 original 3D weapons. Use `/gemshop` at spawn in Survival and click the amethyst shard or use `/gemarmory`.
- **FloppyStatus.jar** provides `/floppystatus` and an opt-in sender. The [external monitor](FloppyStatus/monitor) needs separate hosting and two private settings before it can edit the Discord status card.
- **VoidKit** and **FloppyStatus** contain the source, tests and build instructions. The source copy of the old cobweb script and crate generator is for reference only. Keep the installed versions. No database or world files are included.
- **TAB-changes.md** gives the layout changes. The [TAB patcher](VoidKit/test/tab.py) generates a candidate file locally. Keep production TAB configuration private.

## FalixNodes rollout

1. In the Git deployment panel confirm the target is `git-test`, branch `main`, and both automatic deployment and removal of deleted files remain disabled. Run the existing manual deployment. Check **git-test/Eclipse-1.3.0/** in Files. If a folder with that name already exists from a different release, compare SHA256SUMS before using anything in it.
2. Keep the live server running while reviewing the gallery and files. If testing on a clone, give it independent worlds, a separate Skript database and no production webhooks. Never let a test server share writable data with production.
3. For a maintenance rollout, stop Paper and take a fresh backup covering current purchases and progress. Keep the existing locked backup as well. Save the current JAR, TAB config and pack settings separately. Wait until Offline. Do not use Bukkit reload.
4. To avoid a blind merge, extract INSTALL-plugins.zip **inside the staged release folder**. Open the extracted plugins folder. Copy only CraftEngine/resources/fb_gems to the live plugins/CraftEngine/resources/ if that namespace is absent. If it already exists, back it up and compare custom edits first. Leave fb_void, fb_sidebar, Hilal, Floppy and all pet files in place. Keep your original CraftEngine config.
5. Check plugins/update for conflicting staged copies. Move the old FloppyVoid JAR to a backup directory outside plugins. Copy the extracted FloppyVoid.jar to plugins. Copy FloppyStatus.jar from the release alongside it. Keep a single active JAR per plugin. If an existing plugins/FloppyVoid/config.yml contains custom prices or cooldowns, keep them. The plugin reads missing entries from its bundled defaults. Merge only missing entries from VoidKit/config.yml to make them directly editable.
6. Apply [TAB-changes.md](TAB-changes.md) to a copy of the current config. Apply only the reviewed lines to the server. Keep Skript's wallet, PlaceholderAPI, TAB, the Statistic expansion, WorldGuard, PacketEvents, CraftEngine, the current crate definitions and the existing server scripts. No rank or data migration is required.
7. Follow [steps 4 and 5 of the plugin guide](VoidKit/INSTALL.md#4-start-and-publish-the-resource-pack) for pack generation, hosting and client checks. Use `voidkit check` and `floppystatus` in the console. Expect 24/24, Sidebar ready, Void gear 8/8, WorldGuard true and 3D attached. Verify an existing player's `/gems` against TAB without buying anything. Do not offer the new items until clients receive the combined pack.
8. To enable the Discord card, follow [FloppyStatus setup](FloppyStatus/README.md). The default local-only mode needs no credentials. Keep secrets outside Git and the server resource pack.

## Rollback

Before sales, stop Paper, move both new JARs outside plugins, restore the previous FloppyVoid JAR and TAB config and return to the former pack setup. Keep the worlds and wallet at the same point in time. After sales, preserve fb_gems so issued weapons still render and retain the transaction audit logs. Rolling the plugin back disables the new abilities. Reconcile any sale before restoring snapshots. Restoring only the wallet or only inventories can duplicate items or lose progress. Disabling FloppyStatus leaves its last Discord card in the channel.
