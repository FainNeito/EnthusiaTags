# KOTH equipped titles

For refreshing MiniMessage rows, use the existing `%enthusiatags_selected_animated_mm%` placeholder.
For posted chat lines use `%enthusiatags_selected_mm%`; chat intentionally keeps its original colors.
No Bukkit timer, packet emitter or global refresh setting is added. The receiver needs to request
the animated value again to see movement; for a smooth preview, refresh the equipped row every two
ticks (100 ms at 20 TPS). Check the effective consumer configuration and cost before any rollout.

Only the three ordinary KOTH titles ease over a 12-second period. One shared table supplies 120
gradient samples and returns smoothly across the loop boundary. The highlight covers only 12 percent
of the gradient's phase; glyphs, wording and position never change. Voter animation timing is unchanged.
If the optional named fonts are enabled, the title alone opts out of the offset chat shadow.
The existing plain-font default, entitlement checks, suppression and vanish handling remain in force.
