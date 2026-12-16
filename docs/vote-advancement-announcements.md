# Voting and NameMC advancement announcements

Only new completions of the seven lifetime vote milestones and NameMC Trailmark
use the normal public advancement celebration. The renderer sends its usual
toast and chat announcement, and Discord delivery still depends on the renderer's
Discord configuration. This does not announce every vote, replay already-earned
advancements, claim rewards, or change voting or NameMC eligibility.

Fresh installs get `announce-completion: true` for the eight IDs. Operators
preserve custom definitions in the saved `plugins/EnthusiaTags/rewards.yml`;
the numbered upgrade backs up that file then, for saved versions below 9,
changes only boolean `false` to `true` at the following paths:

- `rewards.namemc_trailmark.announce-completion`
- `rewards.vote_1.announce-completion`
- `rewards.vote_25.announce-completion`
- `rewards.vote_50.announce-completion`
- `rewards.vote_100.announce-completion`
- `rewards.vote_250.announce-completion`
- `rewards.vote_500.announce-completion`
- `rewards.vote_1000.announce-completion`

Missing flags already mean public. Removed IDs are not restored. Once at v9,
setting one of these flags to boolean `false` again is a persistent opt-out.
Quiet prestige or custom rewards stay quiet. An old renderer that cannot show
private toasts suppresses their celebrations rather than broadcasting them.

Validate migrations on an isolated copy of the saved file and compare reward
definitions. For runtime acceptance, use a new vote threshold and a newly
verified NameMC like; verify each announces once, that already-earned progress
does not announce on entry/reload, and that a quiet prestige reward never
appears in chat or Discord. Test a renderer with the toast-only overload to
confirm the quiet reward still sends the recipient's personal toast.
