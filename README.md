# The Butcher (Forge 1.20.1, Java 17)

## Get the jar online (no install)
1. Create a new repository on github.com.
2. "Add file" > "Upload files": drag in everything from this folder, including `.github`. Commit.
3. Open the Actions tab, wait for "build" to finish, open it and download `butcher-jar`.
4. Unzip it and put the jar in your `mods` folder (Forge 1.20.1).

## Or build on your PC (Java 17)
Download the Forge 1.20.1 MDK, delete its `src` folder, copy this project over it, run `gradlew build`.
The jar appears in `build/libs/`.

## Play
Use the Butcher Spawn Egg (Spawn Eggs tab) or `/summon butchermod:butcher`.
Switch to Survival: the Butcher ignores Creative players. He does not spawn naturally.

## Abilities
- Harpoon: thrown from 5-24 blocks, pulls you in, once per 60 s. Dodge it or break line of sight.
- Slashing: within 3 blocks, 5 s, you cannot walk or jump, 4 hearts total (ignores armor), once per 20 s.
- Cleaver: ordinary melee strikes.

Settings: `config/butchermod-common.toml`.
