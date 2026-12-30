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

## Penang (1.8)
The Penang and its Small Penang defenders now use the supplied Blockbench pencil mesh. The main
pencil has articulated arms and legs, a swaying body, nine face expressions, and a rubber eraser
that appears during its harpoon pull and sways with the model. Wood and slime sounds are used for
its footsteps, attacks, damage, and other reactions.

Use the Penang Spawn Egg or `/summon butchermod:penang`. It drops a Small Penang when it dies.
Right-click the top of a block with a Small Penang (3 uses) to plant a miniature defender. It never
moves and hits hostile mobs within 3.5 blocks (4 damage, once a second).

Editable model sources are in `model_source/`. To regenerate the runtime mesh and nine face
textures after editing the Blockbench model or expression sheet, run
`python tools/generate_pencil_assets.py` (requires Pillow).
