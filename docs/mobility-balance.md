# Mobility balance (first tuning pass)

All velocity values are horizontal blocks per tick unless otherwise stated.

| Setting | Old default | New default |
| --- | ---: | ---: |
| Dash impulse | 1.40 | 0.90 |
| Dash cooldown (ticks) | 60 | 80 |
| Slide jump | 1.25 | 0.65 |
| Slide peak bonus | 0.60 | 0.32 |
| Wall run | 0.55 | 0.42 |
| Wall jump forward / side | 0.60 / 0.50 | 0.46 / 0.32 |
| Bunny hop multiplier | 1.25 | 1.08 |
| Bunny hop max speed | 0.95 | 0.55 |
| Air strafe acceleration | 0.015 | 0.009 |
| Double jump horizontal multiplier | 1.10 | 1.00 |
| Flow max sprint bonus | 36% | 22% |
| Flow build per tick | 0.012 | 0.009 |
| Fall roll impulse ceiling | 2.20 | 0.60 |

New [speed_limits] keys in liquidmobility-common.toml: maxParkourHorizontalSpeed = 0.65, maxDashHorizontalSpeed = 0.90, maxAirStrafeHorizontalSpeed = 0.45. These apply to mod-produced horizontal impulses and acceleration, not a blanket clamp on vanilla movement or other mods. Air steering and bunny hopping cannot accelerate existing momentum beyond their limit but do not abruptly brake an already faster external impulse. Vertical motion is not globally capped. Wall and double jumps cannot consume the same jump press in one tick. Forge COMMON configs are local, not automatically synced: use matching values on client and server. This is not an anti-cheat speed validator.

**Existing installations:** Forge retains existing values when defaults change. Back up the common TOML, update the listed keys manually (or regenerate the file if custom settings are not needed); new limits are added by Forge. Do not delete custom configuration without a backup.

Gameplay tuning checklist: compare sprint/Flow, repeated bunny hops, diagonal vs cardinal air strafing, slide jump + dash, wall jump + double jump, repeated vaults, and rolls from different heights. Confirm that long obstacle courses remain traversable and that knockback, speed effects, ice, and other mods are not globally clamped. Measure both sustained travel speed and impulse peaks. Defaults are a starting point, not playtested final balance.
