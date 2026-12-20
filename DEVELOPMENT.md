# Universal project development

Open the root folder as one Gradle project in IntelliJ IDEA. It needs Java 25 (`gradle/gradle-daemon-jvm.properties` selects an installed JDK 25) and, the first time, an Internet connection. The setup, numbering and release folder are the same as in Villager Trading Predictor.

## Where things go

| What | Where |
| --- | --- |
| Every ordinary build | `build/libs/efficient-enchanting-<mod_version>.<build_number>-fabric-mc26-universal.jar` |
| Every release | `releases/efficient-enchanting-<mod_version>-fabric-mc26-universal.jar`, only with `-PreleaseBuild` |
| Screenshots and logs of the game tests | `<module>/build/run/clientGameTest` |

- `src/main`: marking, calculation, HUD, text and assets, shared by every version.
- `src/compat/mc261`, `mc262`, `mc263`, `mc264`: `ClientCompat`, the client API of each release line.
- `src/compat/gui-legacy`, `gui-264`: the HUD element base and the container render hook. Up to 26.3, render methods receive the mouse and slots are drawn relative to the container. Since 26.4 the mouse comes from `GuiGraphicsExtractor` and slots are widgets in screen coordinates.
- `src/test`: unit tests. `src/gametest`: tests in the running game.

A change in `src/main` reaches every version with the next build. Keep calls that differ between versions in `src/compat`.

## Build and run

```text
gradlew.bat build
gradlew.bat testAllClients
gradlew.bat :mc264:runClient
```

**After every change**, run `gradlew.bat build testAllClients`. `build` compiles all versions, runs the unit tests, makes one numbered JAR and checks its contents. `testAllClients` starts that same JAR on 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 and 26.4.1, one after the other. Use both in one command, or the second packages another number. The game windows need the desktop: leave mouse and keyboard alone meanwhile. GitHub runs only `build` after every push: the game windows stall on its servers.

**For a release**, raise `mod_version` in `gradle.properties` above every version in `releases/`, add it to `CHANGELOG.md` and run `gradlew.bat build testAllClients -PreleaseBuild`. Publish the file from `releases/` under its own name. Existing JARs are never overwritten, and `clean` leaves `releases/` alone.

## How one JAR supports every version

The outer mod `efficient-enchanting-universal` contains four implementations with the mod ID `efficient-enchanting` and different Minecraft ranges. Fabric Loader picks the matching one and loads only its code and mixins. `mc261` to `mc264` build the implementations; `test2610`, `test2611` and `test2640` only provide older games to test in.

## Add another Minecraft version

1. Add the Minecraft and Fabric API versions to the target map in `build.gradle`, and the module to `settings.gradle`.
2. Reuse the existing adapters; put new differences under `src/compat`.
3. Add the module to `implementationProjects`, the outer Minecraft ranges and the order of the client tests.
4. Run `gradlew.bat build testAllClients`.

## Text

All wording is in `src/main/resources/assets/efficient-enchanting/lang/en_us.json`. Code gets it with `EeText.tr("key", arguments)`, without the prefix `efficient-enchanting.`. `TranslationTest` fails for missing, unused and malformed entries.
