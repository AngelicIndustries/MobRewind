# Mob Rewind

Miscellaneous mob backports for Minecraft 1.7.10.

<!--
[![hub](images/badges/github.png)](https://github.com/JackOfNoneTrades/MobRewind/releases)
[![curse](images/badges/curse.png)](https://www.curseforge.com/minecraft/mc-mods/mob-rewind)
[![modrinth](images/badges/modrinth.png)](https://modrinth.com/mod/mob-rewind)
[![67](images/badges/67.png)](https://67.fentanylsolutions.org/mod/mob-rewind)
[![maven](images/badges/maven.png)](https://maven.fentanylsolutions.org/#/releases/org/fentanylsolutions/mobrewind/MobRewind)
-->

![forge](images/badges/forge.png)
[![cord](images/badges/cord.png)](https://discord.gg/xAWCqGrguG)

## Dependencies

* [FentLib](https://github.com/JackOfNoneTrades/FentLib) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/fentlib) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/fentlib) [![67](images/icons/67.png)](https://67.fentanylsolutions.org/mod/fentlib) [![git](images/icons/git.png)](https://github.com/JackOfNoneTrades/FentLib)
* [GTNHLib](https://github.com/GTNewHorizons/GTNHLib) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/gtnhlib) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/gtnhlib) [![git](images/icons/git.png)](https://github.com/GTNewHorizons/GTNHLib/releases)
* [Salamander](https://github.com/JackOfNoneTrades/Salamander) [![git](images/icons/git.png)](https://github.com/JackOfNoneTrades/Salamander)
* [UniMixins](https://github.com/LegacyModdingMC/UniMixins) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/unimixins) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/unimixins/versions) [![git](images/icons/git.png)](https://github.com/LegacyModdingMC/UniMixins/releases)

## Building

`./gradlew build`

## Optional Colossoteus integration

The adult Colossoteus uses assets from a separately obtained Thalassophobia jar. Put that original jar in
`<game directory>/third-party/mods/`, **not** Minecraft's ordinary `mods/` directory. Mob Rewind creates this folder
on startup. The modern mod is read as a ZIP of assets; its classes are never loaded.

Assets are imported before the first resource load into
`third-party/assets/thalassophobia/<SHA-256 of original jar>/assets/thalassophobia/`. Original geometry, animation,
texture, sound and language files stay intact; generated legacy language files and item-atlas aliases adapt them
for 1.7.10. Adding the jar while the client is running also works: press **F3+T** to rescan and reload resources.
Install the input on both client and server. Dedicated servers scan at startup.

The development tasks `runClient`, `runServer` and their Java-version variants (including `runClient25` and
`runServer25`) automatically stage the original through Modrinth Maven. The pinned coordinate is
`maven.modrinth:thalasophobia:diQ6f0tp`: the Forge 1.20.1 variant labelled **1.0.0** on Modrinth, whose file is
`Thalassophobia-forge-1.20.1-1.7.2.jar`. The unique version ID distinguishes it from the other Minecraft variants
also labelled 1.0.0. This asset-only dependency is not on the compile/runtime classpath, in published dependencies,
or bundled in the release jar. Ordinary `build` does not need to download it.

Missing inputs disable the optional spawn egg/creative items and natural spawning. Existing saved adults and
fossils remain recoverable and show vanilla placeholders until their resources return. Different original jars
for the same namespace are rejected as ambiguous; keep only one version. Modified/incomplete caches are preserved
under `.invalid-...` and rebuilt. Extracted files remain subject to the original asset license; the local cache
is not intended for redistribution.

Included: adult swimming, bites, underwater sonar, roars, loot and a placeable fossil. Sonar expires outside water,
matching the reference. Baby Colossoteus, scripted jumping variants, the bestiary and the original mod's other
creatures are not included. Natural spawning and fragile-block damage have Colossoteus configuration switches;
block damage also respects `mobGriefing`, block destruction hooks and tile-entity protection.

The port adds a short, telegraphed shore bite: it approaches in water, physically breaches nose-up with its lower
body still submerged, then backs down into the water. Damage requires the head to emerge; it cannot bite bank
players while fully submerged. Nearby bank players are vulnerable; cliffs and solid walls do not grant extra reach.
Three damaging projectile hits within eight seconds interrupt combat and trigger a dive/retreat away from the
shooter (at least 48 blocks of separation, or another 24 blocks for already-distant shooters, where terrain allows).
Further damaging hits immediately extend the escape; a safe hold considers the entire animated body and water
cover, not just the head collider. After twelve seconds without another hit it pursues the shooter again, or
re-engages immediately when its opponent enters water within the 256-block remembered-pursuit range. Sonar requires forward aim and recharges if
the target dodges behind it. These are deliberate additions, not claims of exact upstream AI parity.

Turning is limited to 1.5 degrees per tick (six seconds for a half-turn). If the trunk/tail sweep would cross a
bank, it swims forward or backs into open water along its body axis before turning; it never strafes sideways.
Swimming depth accounts for the visible trunk and tail, with a shallower allowance for close feeding. Exact
server angles and a continuous animation clock avoid stepped multiplayer turns and limb poses. Eight animated damage
volumes cover the mouth, body, tail and fins; arrows no longer need to strike the small movement collider.
F3+B shows these additional hitboxes in cyan. Their pose comes from the imported geometry/animation on both sides.

For a manual test, use `/summon mobrewind.colossoteus ~ ~ ~ {PersistenceRequired:1b}` in deep water, or its spawn egg
(usable on liquids). Add `NoAI:1b` for a stationary visual check. Naming the subject `ColossTrace` (or adding
`CustomName:"ColossTrace"` to its summon NBT) enables detailed server and client diagnostics. Alternatively, set
`debug.colossoteusTraceUuid` in `config/mobrewind/mobrewind.cfg` to an existing subject's server UUID and relaunch;
this preserves its name and saved combat state. Only the exact name or configured UUID logs. Clear the UUID and
remove the diagnostic name to stop. The old `TraceColossoteus` flag alone does not enable logging.

## Credits

* Alex and the [Alex's Mobs](https://github.com/AlexModGuy/AlexsMobs) contributors; incorporated code and assets are LGPL-3.0-only
* The [GTNewHorizons](https://github.com/GTNewHorizons) community and build tooling

Mob Rewind is an unofficial project and is not affiliated with or endorsed by the creators of its source mods.

## License

Mob Rewind's original code is licensed under `GPL-3.0-only`. Ported code and assets retain their original license.

## Buy me creatine

* [ko-fi.com](https://ko-fi.com/jackisasubtlejoke)
* Monero: `893tQ56jWt7czBsqAGPq8J5BDnYVCg2tvKpvwTcMY1LS79iDabopdxoUzNLEZtRTH4ewAcKLJ4DM4V41fvrJGHgeKArxwmJ`

<br>

![license](images/license_small.png)
