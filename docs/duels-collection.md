# Duels collection

Thirteen titles with matching effects, one for each harder Warzone Duels milestone. A player finishes the milestone, claims the title in `/rewards` under Advancements, and equips the title in `/tags` and its effects in `/cosmetics`. Owning the title unlocks its effects. Nothing here pays money or items.

| Title | Milestone | Effects |
| --- | --- | --- |
| Quickdraw | Win a 1v1 within 30 seconds | Thunderclap kill animation, kill message |
| Untouched | Win a 1v1 without taking damage | Kill message, join message |
| Last Standing | Win a team duel alone against two or more | Last Banner kill animation, kill message |
| Known Threat | Defeat 10 different opponents | Kill message |
| Apex | Defeat 50 different opponents | Death effect, join and quit messages |
| Drifter | Win on 3 different maps | Trail, quit message |
| Wingman | Win 10 2v2 duels | Projectile trail, join message |
| War Band | Win 10 3v3 duels | Join and quit messages |
| Nine Lives | Win 9 1v1s with under two hearts | Death effect, kill message |
| Untamed | Win streak of 10 | Claw Marks kill animation, quit message |
| Unbroken | Win streak of 20 | Shatterpoint kill animation, kill message |
| Pit Champion | Win 150 duels | Champion's Crown kill animation, join message |
| Eternal Champion | Win 300 duels | Ascension kill animation, kill, join and quit messages |

## Turning it on

1. Run a WarzoneDuels build that records the new counters (its REQ-044). With an older build the new milestones stay at zero, except those based on wins, streaks and low-health wins.
2. Set `advancements.warzone-duels-enabled: true` and `duels-collection.enabled: true`, then restart.
3. Add `resource-pack/assets/duels` to the server's resource pack first. Only then set `duels-collection.pack-fonts: true`. Until that is on, titles use moving colours. Players without the pack always read plain text.

The feature is off by default. If an administrator already uses one of the title IDs, neither the collection nor its claim cards load.

## Artwork

`python3 tools/duels/generate.py` redraws every title. The letters are original pixel art at one texture pixel per interface pixel, 14 pixels high, with 16 frames. There is no smoothing, blur or third-party font.
