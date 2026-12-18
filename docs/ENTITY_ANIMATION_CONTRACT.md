# Entity animation ownership: damage is not locomotion

Permanent regression rule, established by the Sunbird, Void Worm and Shoebill hit bugs.

## Root cause

Minecraft 1.7.10 writes `limbSwingAmount = 1.5F` in **two** places:

1. `EntityLivingBase.attackEntityFrom` on the server, even before some rejected-hit checks.
2. `EntityLivingBase.handleHealthUpdate(2)` on the client, alongside the legitimate hurt effect.

Vanilla travel normally advances `prevLimbSwingAmount`, smooths/decays `limbSwingAmount`,
and accumulates `limbSwing`. Modern custom movers often replace that travel method; some
client branches intentionally do no physics because tracker interpolation already moved
the entity. Forgetting animation upkeep leaves the injected value stuck indefinitely.

The renderer interpolates the previous/current limb amounts every frame. If they remain
at 0 and 1.5, every tick repeats the same ramp, followed by a snap at the tick boundary.
Models may feed this into a body bob, pivot translation, running pose or limb rotation.
The Shoebill's running-pose blend is one example. Position and yaw can be perfectly smooth
while the model appears to vibrate forever. This is not necessarily an AI or packet bug.

The previous per-entity fixes protected Sunbird, Void Worm, Endergrade, Cave Centipede,
Hammerhead Shark and Colossoteus, but let each new mob reintroduce the same failure.

## Shared protection

`MobLocomotion.damageLimbAmount` preserves the existing locomotion amount for all classes
in `industries.angelic.mobrewind.common.entity` and `industries.angelic.mobrewindseamonsters.common.entity`,
including subclasses of those classes.
A cached `ClassValue` ancestry check requires neither Forge registration nor eagerly
loading individual mob classes from an early mixin. Vanilla entities, players and unrelated
mods retain the incoming vanilla value. Keep new port entities in this namespace; the
registration audit test intentionally catches additions outside it.

Two field-write `WrapOperation` hooks use that policy:

- Common `MixinEntityLivingBase`: server `attackEntityFrom`.
- Client-only `MixinLivingDamageGait`: `handleHealthUpdate`, which is stripped on a dedicated server.

Both delegate to the original write with the appropriate value. They do **not** cancel the
damage handler, hurt packet, callbacks, hurt/death timers, red flash, sound, physical
knockback or normal movement animation. Existing per-mob limb snapshot/restore handlers
were removed in favor of this shared contract; unrelated custom status codes remain.

## Rules for every custom mover

- Give client position one owner. Do not replay server velocity after tracker interpolation.
- Still maintain animation on every applicable client branch. For ordinary horizontal
  gait, `MobLocomotion.updateHorizontalGait` updates previous/current/phase once per tick.
  Shoebill now calls it on its tracker-only client path and custom water/flight server paths.
- Do not call both vanilla gait and a custom gait update for the same tick; do not replace
  specialized swimming, hopping, attachment or riding animations with a blanket gait rule.
- Models must not mutate an entity's previous/current locomotion fields while rendering.
- Do not add another per-species hurt-limb workaround. Fix the shared contract if another
  damage path bypasses it. Keep custom status particles and animations distinct from status 2.
- Recoil is an external impulse, not a new desired heading. A separate historical Sunbird
  failure came from deriving yaw from knocked-back velocity; use stable controller intent.

## Gait gains

Alex's Mobs sets some mobs' leg speed in its own `calculateEntityAnimation`. Port only the live ones: 1.20.1 calls
`calculateEntityAnimation(boolean)`, so a leftover 1.19 `calculateEntityAnimation(LivingEntity, boolean)` (the rain
frog's gain of 128, the caiman's 8) never runs there, and those mobs use vanilla's 4. A mob with a live override
implements `ModernGait`: vanilla's gait step at the end of `moveEntityWithHeading` is taken again on its measure.
Its client copy runs that step too, so the legs drawn match. `MobRewindGaitGameTests` checks a few gains.

## Slow walkers on the client

1.7.10's tracker sends a move only after an eighth of a block, and a turn only past 5.6 degrees. A slow mob tracked
every tick then reaches the client in bursts and its legs hitch; a long neck jerks round in steps, since the client
also snaps a head to each yaw it gets. Behavioral sends the moves and turns of the non-vanilla mobs it drives in fine
steps, as modern versions do, and with Salamander installed their heads ease over three ticks. Compare client and
server with the harness's `mobgait` and `mobhead` verbs.

## Rigid parts and blocks

A mob whose parts stand out rigidly from its body, as the laviathan's neck does, declares a `BodyShape` on its
behaviour (`Behavior.Builder#body`). Behavioral then keeps those parts out of blocks as it turns the body, moves it and
turns the head; the laviathan asks it for the nearest clear head height. Keep the body's drawn yaw with its heading,
since the shape is posed by the heading. `MobRewindLaviathanGameTests.neckStaysOutOfBlocks` checks it.

## Required regression tests

Use both a real server hit and the real client status handler; server-only tests cannot
prove client pose stability. Test grounded, flying/swimming and post-landing states.

1. Seed different previous/current gait values, deliver a hit, and verify they are preserved
   while damage, knockback, hurt timing and sounds still occur normally.
2. For an idle mob, sample final model transforms late in one tick and early in the next,
   continuing at least 300 ticks after the hurt window. There must be no repeating damage
   sawtooth. Do not mistake intentional idle/flapping animation for instability.
3. Move the client entity through interpolation: gait must advance, then decay after stopping.
4. Exercise the full registered living-entity census, external subclasses of our mobs, and
   vanilla/other-mod controls. New mobs must inherit protection automatically.
5. Verify dedicated-server startup; never register the client-only injection there.

JUnit coverage: `MobLocomotionTest`, `DamageGaitHookTest`. Native client/server/model
evidence lives under `run/qa-evidence/hurt_gait_2026_09_12/`; see its results and fixture.
The shared guard prevents this specific legacy damage contamination across all our mobs;
it does not substitute for diagnosing unrelated collision, steering or interpolation bugs.
