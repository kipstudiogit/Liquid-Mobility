# Multiplayer regression checklist

Run a dedicated Forge 1.16.5 server with the same Liquid Mobility build on both clients and the server (network protocol 3). Repeat the core abilities in an integrated single-player world.

| Scenario | Expected result |
| --- | --- |
| Sprint, then slide into a nearby living entity in the same tick | Start reaches the server before the kick request; the server still validates contact and cooldown. |
| Slide or dash until the timer expires | Other players stop displaying the ability pose; no stale animation. |
| Wall-run on both sides and climb a front wall | Correct directional timer, contact validated each server tick. |
| Leave a wall, turn quickly, or jump within the grace window | No stuck wall animation or false loss of legitimate wall jumps. |
| Drop from a ledge and use Coyote Jump | Only within the configured server window; no extra coyote jump after respawn in the air. |
| Fast Drop from the apex, during ascent, and while descending | Compare intended activation and fall protection with server acceptance; document timing discrepancies. |
| Land a qualifying Fast Drop | Ground Pound is authorized only by the server landing window; damage and cooldown apply once. |
| Dash or jump immediately after Slide Kick / Ground Pound | Delayed action confirmations must not rewind the local ability state. |
| Open inventory during slide, wall-run, or Fast Drop | Active state clears once on a live multiplayer server; normal input resumes on closing. |
| Pause integrated single-player | Pausing does not send cancellation packets solely due to pause. |
| Enter water, lava, ladder, or elytra flight | Transient state clears and no stale wall/slide pose persists. |
| Die, respawn, change dimension, disconnect and reconnect | No stale client context or previous-world animation; dimension transition preserves server cooldowns. |
| Another player joins tracking range during an ability | Their remote pose converges to current server state. |
| Repeat with 100–200 ms simulated latency | Identify valid actions rejected by timing checks and any incorrect owner or observer state. |

CI covers Java compilation and pure state tests. It does not launch a Minecraft world or verify physical movement, packet ordering under latency, dedicated-server runtime, or animation quality. The current implementation retains client-predicted movement; it is not a fully server-authoritative movement simulation.

## Balance and Route Vision
- Follow [the mobility tuning checklist](mobility-balance.md), with both fresh and existing configurations.
- Toggle Route Vision, rotate in place, move across chunk boundaries, change scan range, break/place nearby blocks, and reconnect or change dimension. Confirm stale highlights disappear and the configured range is respected.
- Compare client tick/frame times in the same crowded area before and after the change, at ranges 12 and 24. No FPS gain has been measured yet.

## Visual regression
- Compare camera/hand/landing animations at 15, 30, 60 and 144 FPS, including pause/unpause, spectator, third person, death and dimension change.
- Check off-hand-only rendering, yaw crossing +/-180 degrees, repeated landings, complete double-jump flips and rolls, and wall-cling release.
- Check FOV and speed lines at normal sprint, Flow and Dash; new maxFovOffset default is 20 degrees (existing configs retain their chosen value).
- Test compatibility with canceled player renders and other camera/model mods; no in-game visual validation has been performed.

## Ability transition regression
- Press Jump during a slide, including when the vanilla jump has already moved the player off the ground. Slide Jump must take priority over an automatic kick; the jump packet must precede the slide stop.
- Press Dash during Slide or Wall Run; contact state clears and automatic movement does not replace the dash while its animation timer is active. A deliberate air jump may interrupt Dash without resetting its cooldown. Simultaneous Jump + Dash gives Jump priority.
- Stay adjacent to one wall past the run timer; the client must not auto-renew the run until contact changes. Test reattachment and quick-turn grace separately.
- Wait on the ground beyond the bunny-hop window before jumping; the old landing must not grant a boost. Attempt repeated vaults at a ledge; six-tick cooldown applies on both sides.
- Confirm that Dash does not erase fall distance, and that water/ladder transitions clear dash animation.
