# Efficient Enchanting

A client-side Fabric mod for Minecraft **26.1.x, 26.2, 26.3 and 26.4.x** that
calculates the cheapest legal order for applying enchanted books to an item with
an anvil.

Put the single `efficient-enchanting-<version>-fabric-mc26-universal.jar` into
`mods` and remove older versions of the mod. It needs Java 25, Fabric Loader
0.19.5 or newer (0.20.0 or newer on 26.4.x) and Fabric API for your Minecraft
version. Fabric selects the matching implementation inside the JAR.

## Use

1. Open any inventory or container that shows the item and books.
2. Hold the **Mark planner item** key (Left Control by default) and left-click
   the target item. It is marked `T` in green.
3. Hold the same key and left-click each enchanted book. They are marked `B1`,
   `B2`, and so on, each with a distinct color in selection order.
4. Follow the rows under **Anvil steps**. `T + B1 = T` means: put the item
   marked `T` in the anvil's left slot and the book `B1` in the right one. The
   number at the end is the cost in levels. A book you make on the way is called
   `#2` after its step, and its slot gets the same purple label.

Use the same key and click on a marked slot to unmark it. Marking another target
replaces the previous one. The key can be changed under **Options > Controls >
Key Binds > Efficient Enchanting**. You can mark up to 12 books.

The panels appear once something is marked. They stay on the HUD after you close
the inventory, and marked items are outlined again in other containers, such as
the anvil. Marking an item in another container starts a new plan. A green bar
shows the current step, and the plan moves on whenever you take a planned result
from the anvil. After the last step, everything is cleared.

**Target** shows the current step, the levels all steps cost together, and the
most expensive single step. The calculation includes prior work and existing
enchantments, avoids steps of 40 levels or more, and warns when an enchantment
can't go on the target. Hover shortened text or an icon in a panel title for
details.

The mod does not move items or send custom packets, and is not required on the
server.

## Build and test

```text
gradlew.bat build testAllClients
```

This makes one numbered JAR in `build/libs` and tests it in the running game on
all seven versions. Releases are built with `-PreleaseBuild` and kept in
`releases/`. See [DEVELOPMENT.md](DEVELOPMENT.md), [UI_DESIGN.md](UI_DESIGN.md),
[VALIDATION.md](VALIDATION.md) and [CHANGELOG.md](CHANGELOG.md).

## License

[MIT](LICENSE). You may use, change and share this mod, including in modpacks, as long as the license text stays with it.
