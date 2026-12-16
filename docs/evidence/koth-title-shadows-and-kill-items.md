# KOTH title shadows and kill items

Keep named fonts and animation intact. Inherit the shadow supplied by chat and the overhead display. Show a bracketed Sword example in the menu and private preview. Resolve the lethal item on the death event after existing visibility and suppression checks. Leave unarmed or unattributed deaths unchanged.

On the f1bd88c checkout the preview assertion failed for km_crushed and the static title assertion detected a shadow override. Removed the transparent override from the shared font wrapper. The listener now uses item components for melee, arrows and thrown tridents, preserving the localized or renamed label without parsing it as legacy markup.

Maven package with Java 25 and the RoseChat cafa4c9 presence contract passed 394 tests with none skipped. KothTitleMotionTest checks static output and the full animation loop. KillItemTest covers named items, punctuation, empty hands and projectile sources. KothCosmeticServiceTest checks catalog previews and muted deaths.

The font assets and font switch were restored separately on SMP. The shadow and kill-item changes are local. Verify overhead readability in daylight and a real custom kill message on a test server before rollout.
