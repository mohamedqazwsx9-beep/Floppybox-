# Add the Gem balance

Run `python3 VoidKit/test/tab.py current.yml candidate.yml` with PyYAML installed and review the diff. This tool is repeatable on the known three-board layout. Or use the Falix file editor to apply just these lines in plugins/TAB/config.yml.

Under scoreboard → scoreboards, put the matching single list entry under Playtime in each board. Replace an existing Gems entry instead of adding a second one. Keep the original purple logo, separators and scoreboard switcher.

### floppy3d

```yaml
        - ' &f &#E9E1FFGems||&#51F7DB%floppybox_gems% '
```

The 3D board uses the existing CraftEngine pixel art. Keep the sword  for kills and skull  for deaths. Move the purple gem  to the wallet row by changing its old marker on the player row to `&#CD9CFF✦`. Leave  and the rest of the custom font unchanged. The plain boards have Unicode fallbacks when the resource pack is unavailable.

### floppy

```yaml
        - ' &#51F7DB◆ &#E9E1FFGems||&#51F7DB%floppybox_gems% '
```

### floppyClassic

```yaml
        - ' &#51F7DB◆ &#E9E1FFGems  &8»  &#51F7DB%floppybox_gems% '
```

In the existing placeholder-refresh-intervals section add this key once.

```yaml
  "%floppybox_gems%": 500
```

The placeholder reads the existing `fbg::wallet::<uuid>` variable. The main thread reads it directly. Asynchronous consumers use a ten-tick snapshot, updated immediately after an Armory purchase. Allow about one second at 20 TPS. A missing wallet reads 0 and malformed data disables purchases. Never use a second scoreboard currency.
