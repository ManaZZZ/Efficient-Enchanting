# Universal JAR validation

## 2.0.1

Release: `releases/efficient-enchanting-2.0.1-fabric-mc26-universal.jar` (190,050 bytes), SHA-256 `d9339ccc40dc846a44ee15e8fdf12821596b578104de2d9065a12074120ef91d`, built on 2026-12-21 with Java 25.

The only change since 2.0.0 is the license: MIT instead of CC0, in the metadata and in the bundled `LICENSE`. The bundle check, the 5 unit tests and all client tests described under 2.0.0 passed on this exact file on 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 and 26.4.1, confirmed by its hash in every game log.

## 2.0.0

Release: `releases/efficient-enchanting-2.0.0-fabric-mc26-universal.jar` (192,224 bytes), SHA-256 `a6f2f2c29b69d5ec3d67cef094021bcef6d46674212a820f85f74afd03938343`, built on 2026-12-20 with Java 25.

The bundle check, the unit tests and all client tests passed on this exact file, confirmed by its hash in every game log:

| Minecraft | Selected implementation | Unit tests | Client tests |
| --- | --- | --- | --- |
| 26.1 | 2.0.0+mc26.1 | 5 passed | Passed |
| 26.1.1 | 2.0.0+mc26.1 | 5 passed | Passed |
| 26.1.2 | 2.0.0+mc26.1 | 5 passed | Passed |
| 26.2 | 2.0.0+mc26.2 | 5 passed | Passed |
| 26.3 | 2.0.0+mc26.3 | 5 passed | Passed |
| 26.4 | 2.0.0+mc26.4 | 5 passed | Passed |
| 26.4.1 | 2.0.0+mc26.4 | 5 passed | Passed |

Each client run covered:

- **Bundle:** exactly one nested implementation loads, from the packaged classes.
- **Calculation:** 585 random plans with 1,818 steps cost and produce what the game's own anvil says.
- **A survival session, twice:** marking a sword and five books with mouse and key, then all steps on a real anvil, once with normal clicks and once with shift-clicks. Labels, progress, costs, spent levels and the finished sword on the server were checked.
- **Marking:** clicks on empty slots, unmarking, and clearing the plan when leaving the world.
- **HUD:** every state at three panel widths, and the inventory, world and anvil at 1280×720, 854×480 and 640×480 with GUI scale 2. Screenshots of 26.1, 26.2, 26.3 and 26.4 were compared by eye on test build 2.0.0.3, which differs only in one shortened title; those of 26.4.1 on this release and earlier test builds.

Not tested: dedicated servers, other mods, hover explanations, a mouse button as the marking key, and that a plan is the cheapest possible one (the search itself is unchanged since 1.0.7).
