# Installing a test build

Open the **Build** workflow run for the latest commit on `polish/network-security`. After a successful run, download the `liquidmobility-test-<commit>` artifact from the Artifacts section (GitHub sign-in may be required). Extract the ZIP and copy the mod JAR to the `mods` folder of a separate Minecraft 1.16.5 Forge 36.2.42 instance using Java 8. Remove previous versions of the mod from that instance. For a multiplayer test, install the same JAR and matching COMMON config on both client and server; protocol 3 is incompatible with earlier protocol 2 builds.

Back up any existing configuration. See [balance changes](mobility-balance.md) for new defaults that need manual migration on existing installs and [multiplayer regression checklist](multiplayer-test-plan.md) for scenarios. Start in a new test world. These are development artifacts, not stable releases. CI compiles and runs unit tests but does not launch Minecraft.

CI artifacts expire after 14 days; a new Build workflow run can generate a fresh artifact.
