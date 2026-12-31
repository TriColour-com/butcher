# The Butcher (Forge 1.20.1, Java 17)

## Get the jar online (no install)
1. Create a new repository on github.com.
2. "Add file" > "Upload files": drag in everything from this folder, including `.github`. Commit.
3. Open the Actions tab, wait for "build" to finish, open it and download `butcher-jar`.
4. Unzip it and put the jar in your `mods` folder (Forge 1.20.1).

## Or build on your PC (Java 17)
Install JDK 17, make sure `JAVA_HOME` points to that JDK, then run `build-jar.bat` on Windows or `./build-jar.sh` on Linux/macOS. The scripts download Gradle 8.8 when needed and build this project directly. The jar appears in `build/libs/`.

## Play
Use the Butcher Spawn Egg (Spawn Eggs tab) or `/summon butchermod:butcher`.
Switch to Survival: the Butcher ignores Creative players. He does not spawn naturally.

## Testing the healing
`/damage @e[type=butchermod:butcher,limit=1] 75` puts him at low health near some animals.
`/data get entity @e[type=butchermod:butcher,limit=1] Health` shows his health (max 100).

## Look (1.6)
Stitched ogre with glowing eyes, tusks, a leather apron, a chain hook in his right hand and a cleaver in his left.

## Abilities
- Harpoon: pulls you in, once per 15 s.
- Slashing: within 3 blocks, 5 s, you are frozen in place, 4 hearts total, once per 18 s.
- Cleaver: ordinary melee strikes.
- Low health (30% or less): while a mob with under 10 hearts is within 48 blocks, he eats
  before he fights (hooking it or walking to it) and heals 20 hearts per meal (villagers are never eaten). If you are close
  he shoves you away and gives you Slowness II for 5 s. With no food he harpoons away.

Settings: `config/butchermod-common.toml`.

## Penang (1.9.1)
The large Penang now faces and walks in the correct direction. Its face and hands are on the front of the shaft, and the eraser cap stays visible on top and sways during movement and pulling.

Small Penang defenders are now flying companions instead of planted miniatures. Right-click with the Small Penang item to summon up to three companions. They circle the player, bob and spin in the air, have no legs or eraser, and throw white chalk projectiles at nearby hostile mobs. While at least one owned defender is alive, incoming damage to the player is intercepted by a defender; the defender takes the hit instead. When all defenders are gone, the player takes damage normally again.

Use the Penang Spawn Egg or `/summon butchermod:penang`. The large Penang drops a Small Penang item when it dies. Each Small Penang item has three uses.

Editable model sources are in `model_source/`. To regenerate the runtime mesh and nine face textures after editing the Blockbench model or expression sheet, run `python tools/generate_pencil_assets.py` (requires Pillow).

## Build a JAR with one click
- Windows: install/select JDK 17, then run `build-jar.bat`.
- Linux/macOS: install/select JDK 17, then run `./build-jar.sh`.
Both scripts use Gradle 8.8 (download it if Gradle is not installed), run `clean build`, and print the generated JAR path. An internet connection is required on first build so Gradle can download ForgeGradle and Minecraft/Forge dependencies.
