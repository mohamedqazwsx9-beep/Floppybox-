# Release checks

## Passed on an isolated server

Paper 1.21.11 build 133, Java 25 server with Java 21 plugin bytecode, Skript 2.17.2, WorldGuard 7.0.17, PacketEvents 2.15.1, PlaceholderAPI 2.11.6, TAB 6.3.0 and GrimAC 2.3.75. The clients used loopback and disposable accounts. No production players or balances were used.

- Built both JARs. The server enabled both and reported Void gear 8/8, Gem Armory 24/24, Sidebar ready, 3D attachments and WorldGuard ready. An older 21-weapon config remained in place, testing default inheritance.
- The player bought each of the 24 weapons once for a total of 101 test Gems. The wallet went from 180 to 79. In a separate final run, the original /gemshop opened the Armory at slot 33. A Nightwatch purchase changed 180 to 176. The sidebar, TAB parse and PlaceholderAPI all returned 176.
- An incoming iron sword hit dropped from 6 HP to 3 HP with Dawnfoil. Flywheel granted Speed II for 40 ticks. The final Nightwatch active granted Glowing for 80 ticks. A second immediate activation produced no second hit. The existing 21 powers were also exercised during the preceding local integration run, including WorldGuard-denied combat. The entire previous PvP matrix was not repeated for this release.
- The test clients landed melee attacks inside the cage and through the frame in both directions. Arrows hit from inside and outside. Walking into a wall kept the fighter inside. The twelve displays disappeared on timeout, death and combat disconnect. A clean server stop while a cage was active left zero tagged displays after restart. Comparing the saved world before and after the test found all 343 terrain states unchanged.
- The client with full armor received only two extra attachments. Both observers received five. 60,000 pose checks passed. The actual graphical view needs client confirmation.
- The FloppyStatus command reported 3/20 players, TPS, uptime and version. Two live reports and a clean stop from the plugin were accepted over loopback HTTPS by the Worker handler. A separate simulated clock and mocked Discord tested missed heartbeats after 75 seconds, replays, malformed input, wrong channel, deleted messages, rate limiting, editing and recovery.

## Build and resource checks

- 2,525 cage positions and 315,625 pairwise overlap decisions, including negative coordinates, plus motion and shell checks.
- Verified all 24 unique meshes, 2,170 cuboids, animated textures and seven display transforms per item. Checked the original eight gear models, 32 armor layer files, key, crate and rewards.
- An offline merge preserved 760 existing ZIP entries byte for byte and added 96 weapon assets. All 103 original Void assets matched. Both sidebar fonts kept all nine glyphs. Applying the TAB patch twice gave identical output. Production credentials and the original combined pack are excluded.

## Before opening to players

Graphical Minecraft rendering, production TPS under load, the live CraftEngine publish step, real Discord delivery and the exact installed PlaceholderAPI build still need a staging check. The local test setup lacked the Statistic expansion and some rank dependencies. Some headless movement inputs triggered Grim warnings. The isolated test environment also logged unrelated external update and Mojang lookup failures. Keep anti-cheat enabled. Check the artwork in first person, F5, both hands, armor movement and the server's live resource pack stack. Prices and damage are initial tuning values. Review duel outcomes before changing the live economy.
