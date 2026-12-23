# Duels collection

Five titles with matching effects, for the hardest of the thirteen Warzone Duels milestones. The other eight are advancements only. A player finishes the milestone, claims the title in `/rewards` under Advancements, and equips the title in `/tags` and its effects in `/cosmetics`. Owning the title unlocks its effects. Nothing here pays money or items.

| Title | Milestone | Effects |
| --- | --- | --- |
| Last Standing | Win a team duel alone against two or more | Last Banner kill animation, kill message |
| Apex | Defeat 50 different opponents | Death effect, join and quit messages |
| Unbroken | Win streak of 20 | Shatterpoint kill animation, kill message |
| Pit Champion | Win 150 duels | Champion's Crown kill animation |
| Eternal Champion | Win 300 duels | Ascension kill animation, kill, join and quit messages |

## Turning it on

1. Run a WarzoneDuels build that records the new counters (its REQ-044). With an older build the new milestones stay at zero, except those based on wins, streaks and low-health wins.
2. Set `advancements.warzone-duels-enabled: true` and `duels-collection.enabled: true`, then restart.
3. Add `resource-pack/assets/duels` to the server's resource pack first. Only then set `duels-collection.pack-fonts: true`. Until that is on, titles use moving colours. Players without the pack always read plain text.

The feature is off by default. If an administrator already uses one of the title IDs, neither the collection nor its claim cards load.

## Artwork

`python3 tools/duels/generate.py` redraws every title. The letters are original pixel art at one texture pixel per interface pixel, 14 pixels high, with 16 frames. There is no smoothing, blur or third-party font.
