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
- Harpoon: pulls you in, once per 15 s.
- Slashing: within 3 blocks, 5 s, you are frozen in place, 4 hearts total, once per 18 s.
- Cleaver: ordinary melee strikes.
- Low health (30% or less): shoves you away, hooks a mob with under 10 hearts and eats it
  (heals 10 hearts). With no mob in range he harpoons away from you. Harpoon once per 10 s.

Settings: `config/butchermod-common.toml`.
