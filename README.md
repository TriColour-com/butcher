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

## Testing
For the regular Butcher's original feeding mechanic: `/damage @e[type=butchermod:butcher,limit=1] 75`.
For Penang's flying bodyguards: summon `/summon butchermod:penang`, then run `/damage @e[type=butchermod:penang,limit=1] 75`. At 30% health (the default low-health threshold), up to three Small Penang guardians should appear and orbit him. Damage aimed at Penang is redirected to the living guardian with the lowest health. `/data get entity @e[type=butchermod:penang,limit=1] Health` shows Penang's health (max 100).

## Look (1.6)
Stitched ogre with glowing eyes, tusks, a leather apron, a chain hook in his right hand and a cleaver in his left.

## Butcher abilities
- Harpoon: pulls you in, once per 15 s.
- Slashing: within 3 blocks, 5 s, you are frozen in place, 4 hearts total, once per 18 s.
- Cleaver: ordinary melee strikes.
- Low health (30% or less): while a mob with under 10 hearts is within 48 blocks, he eats
  before he fights (hooking it or walking to it) and heals 20 hearts per meal (villagers are never eaten). If you are close
  he shoves you away and gives you Slowness II for 5 s. With no food he harpoons away.

Settings: `config/butchermod-common.toml`.

## Penang (1.9.1)
The large Penang faces and walks in the correct direction. Its face and hands are on the front of the shaft, and the eraser cap stays visible on top and sways during movement and pulling.

Small Penang defenders are flying companions instead of planted miniatures. Right-click with the Small Penang item to summon up to three companions. They circle the player, bob gently in the air, have no legs or eraser, and throw white chalk projectiles at nearby hostile mobs. While at least one player-owned defender is alive, incoming damage to the player is intercepted by a defender; the defender takes the hit instead. When all defenders are gone, the player takes damage normally again.

Use the Penang Spawn Egg or `/summon butchermod:penang`. The large Penang drops a Small Penang item when it dies. Each Small Penang item has three uses.

Editable model sources are in `model_source/`. To regenerate the runtime mesh and nine face textures after editing the Blockbench model or expression sheet, run `python tools/generate_pencil_assets.py` (requires Pillow).

## Build a JAR with one click
- Windows: install/select JDK 17, then run `build-jar.bat`.
- Linux/macOS: install/select JDK 17, then run `./build-jar.sh`.
Both scripts use Gradle 8.8 (download it if Gradle is not installed), run `clean build`, and print the generated JAR path. An internet connection is required on first build so Gradle can download ForgeGradle and Minecraft/Forge dependencies.


## Penang (1.9.2)
The large pencil renderer now keeps the source Blockbench left/right orientation and its native front (-Z) direction; the extra 180-degree mirror was removed. Its walk sway is subtler so the shaft stays upright, and the rubber-band hand anchor follows the actual right hand. Chalk projectiles now pass through players, all Small Penang defenders, the large Penang, and the Butcher; they only collide with hostile mobs, preventing friendly fire and preventing the owner-protection system from redirecting friendly chalk hits back into a defender.


## Penang (1.9.3)
The Blockbench-to-Minecraft Y-axis conversion reflects the mesh coordinate system. The renderer now reverses each polygon's winding and its normal after that reflection, so the authored face side (eyes and mouth) is treated as the outside/front surface instead of being culled or lit as an inside face. The main pencil's walk cycle now uses a subtle footfall bob, alternating knee bend, counter-swinging arms, and feet that counter-rotate to stay closer to level. The eraser and rubber loop follow the body/arm motion with a small delayed sway instead of independent jitter.


## Penang front-axis correction (1.9.4)
The face, both arm/hand chains, both leg/foot chains, chalk prop and rubber loop are aligned to one shared front plane. The appendage pivots are moved forward toward local -Z; the rubber loop is rotated from its side plane into the front-facing plane. Bone X/Z animation rotations are converted with the same Y-up to Y-down reflection as the source mesh, so limbs and accessories swing in the correct direction. The harpoon launch point now follows the updated front-side hand pivot.

## Penang alignment pass (1.9.4)
All articulated parts now share the same forward-facing depth plane as the face (local -Z): both arm/hand chains, both leg/foot chains, the chalk prop and the rubber-loop attachment. The rubber loop itself is rotated from a side plane into the front-facing plane. The model renderer applies the correct sign conversion for X/Z rotations after reflecting the Blockbench Y-up mesh into Minecraft Y-down coordinates, keeping walking and action poses consistent.

## Penang animation and sound pass (1.9.5)
The large pencil uses a restrained, alternating walk cycle and separate eased keyframes for the hook wind-up, rubber launch, reel, slash combo, cleaver strike, push and eating. Small flying defenders use a slower orbit bob and a synced chalk throw: they wind up, release the projectile from the left hand, follow through, then recover. The projectile is released during the visual throw rather than before it. Added original registered OGG sound effects for pencil ambience, footsteps, rubber launch, impact, damage, break, chalk throws/hits and defender summoning, with subtitles.

## Penang (1.9.7)
The large Penang never eats, captures, discards or heals from mobs. Its inherited feeding action is explicitly disabled. When its health reaches the configured low-health threshold (30% by default), it summons up to three flying Small Penang guardians around itself. The guardians orbit the large pencil, attack hostile mobs with chalk, and intercept incoming damage that would hit Penang. The living guardian with the lowest health receives the redirected hit. If the server only accepts part of the first summon, Penang retries after two seconds until all three guardians are present. The initial guardian wave is saved and only triggers once per Penang.

Small Penang guardians can be owned by either a player (from the Small Penang item) or the large Penang. Their chalk attack has a synchronized draw-back, release, follow-through and recovery. Guardians target only hostile mobs, never players or pencil allies. The release frame is synchronized with the projectile spawn.

This version includes registered OGG sounds for pencil ambience, footsteps, rubber launch, impacts, damage, breaking, chalk throws and hits, and guardian summoning. Sound event levels have been slightly raised. Build and install the new v1.9.6 JAR to receive the audio resources; older JARs do not include them.


## Penang bodyguard behaviour (1.9.7)
The no-eating rule applies specifically to the large Penang pencil. The regular Butcher keeps its original low-health feeding mechanic. Penang instead calls its flying-pencil bodyguards at the configured low-health threshold and transfers hits to them while at least one is alive.

## Penang (1.9.8) — AI stabilization
Penang no longer wanders randomly or enters the inherited feed/retreat goals. It
keeps its combat behavior and calls flying bodyguards at low health. Harpoon aiming
turns smoothly. The small guardians now orbit more calmly, face the real tangent
direction, ease around their owner, hold a visible target briefly instead of rapidly
switching, and only throw chalk after turning toward a visible hostile mob.
The regular Butcher keeps its original feeding and retreat behavior.


## Penang's final challenge (1.10.0)
When Penang would die for the first time, it may force the nearest responsible player into a custom Tic-Tac-Toe screen. The player is X and moves first; Penang is O. If the player wins, Penang dies. If the game is a draw, Penang heals 10 health. If the player loses, the player takes 4 damage and Penang heals 10 health. After a draw or loss, Penang never offers the game again. The challenge is server-authoritative, cannot be closed with Escape, and is saved as a one-time encounter.


## Penang's final challenge (1.10.1)
The final Tic-Tac-Toe challenge now uses tactical move selection: Penang takes a winning move, blocks an immediate player win, checks fork threats, and otherwise follows centre/corner/side priorities. Every player turn has a server-authoritative 3-second limit, shown as a countdown in the challenge window. If time expires, the player forfeits the round and receives the same penalty as a normal loss (4 damage; Penang heals 10). Timer updates are synchronized once per second and do not unlock the board while a move is being processed.


## Penang finale presentation (1.10.2)
The forced Tic-Tac-Toe finale now has a clear PLAYER X vs PENCIL O layout, animated marks, an original looping 24-second background score, and separate sound cues for opening, each side's move, Penang's thinking pause, countdown, and each final result. Player X and Penang O are sent in separate server updates with a 0.6-second reply beat; the player timer pauses during that beat and resumes after O is placed. The music fades in/out with the challenge, replaces the normal world track while the screen is open, and stops when the screen closes. Sound subtitles/localization are included.


## Penang finale audio and turn-flow polish (1.10.3)
The Tic-Tac-Toe screen now presents the sides distinctly (PLAYER X vs PENANG O) and sends X and O as separate server updates. After the player's X is confirmed, Penang waits 0.6 seconds before placing O; the player's 3-second timer remains paused during this response and resumes only after O. The thinking sound is delayed briefly so it does not overlap the player's mark sound. Added a custom 23.88-second seamless original loop with gentle fade-in/out and louder, separate sound cues for the player mark, Penang mark, thinking, countdown and results. The normal world music is stopped while the challenge is open and is not layered over the finale score.


## Build fixes (1.10.4)
The two pencil ambient-sound interval overrides now use the public visibility required by Minecraft 1.20.1. Restored the small defender mood index used by its renderer; face expressions follow the synchronized chalk attack phases and damage state.
