package com.example.butchermod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** A pencil that fights like the Butcher: rubber band instead of a hook, chalk instead of a cleaver. */
public class PenangEntity extends ButcherEntity {
    private boolean defenderWaveTriggered;
    private int defenderSpawnRetryTicks;

    // The one-time last-chance Tic-Tac-Toe encounter.
    private boolean ticTacToeUsed;
    private boolean ticTacToeActive;
    @javax.annotation.Nullable private UUID ticTacToePlayer;
    private final char[] ticTacToeBoard = new char[]{'.', '.', '.', '.', '.', '.', '.', '.', '.'};
    private int ticTacToeResult; // 0=playing, 1=player win, 2=draw, 3=player loss, 4=player timed out
    private int ticTacToeResolveTicks = -1;
    private int ticTacToeTurnTicksRemaining;
    private boolean ticTacToePenangThinking;
    private int ticTacToePenangReplyTicks;
    private static final int TIC_TAC_TOE_TURN_LIMIT_TICKS = 60; // 3 seconds at 20 TPS
    private static final int TIC_TAC_TOE_PENANG_THINK_TICKS = 12; // visible pause between X and O
    private static final int TIC_TAC_TOE_RESULT_DELAY = 50;

    public PenangEntity(EntityType<? extends PenangEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    public Vec3 handPosition(Vec3 feet, float yaw) {
        // The right hand now shares the same front (-Z) plane as the face.
        // Its Blockbench pivot is (+9, *, -4.1) pixels from the root.
        // LivingEntityRenderer contributes the standard 180-degree body turn.
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        double handX = 9.0 / 16.0;
        double handZ = -4.1 / 16.0;
        return feet.add(-cos * handX + sin * handZ, 1.02,
                -sin * handX - cos * handZ);
    }


    /** Penang never eats prey; at low health it summons its own flying bodyguards. */
    @Override
    protected boolean canEatMobs() {
        return false;
    }

    /** Hard-disable the inherited meal action as a safeguard against any future AI path. */
    @Override
    public void startMeal(Mob mob) {
        // Deliberately empty: Penang must never capture, consume or heal from another mob.
    }

    @Override
    protected boolean usesLowHealthRetreat() {
        return false;
    }

    /** Penang stays focused on combat instead of wandering when no target is nearby. */
    @Override
    protected boolean usesRetreatGoal() {
        return false;
    }

    @Override
    protected boolean usesFeedGoal() {
        return false;
    }

    @Override
    protected boolean usesRandomStrollGoal() {
        return false;
    }

    @Override
    protected boolean canUseHarpoonAtLowHealth() {
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (ticTacToeActive || level().isClientSide || defenderWaveTriggered || !isLow()) return;

        if (defenderSpawnRetryTicks > 0) defenderSpawnRetryTicks--;
        int current = SmallPenangEntity.countOwned(level(), this);
        if (current >= SmallPenangEntity.MAX_COMPANIONS) {
            defenderWaveTriggered = true;
            return;
        }

        // Fill all three orbit slots. If the server temporarily rejects an entity spawn,
        // retry after a short delay instead of permanently marking a partial wave complete.
        if (defenderSpawnRetryTicks == 0) {
            SmallPenangEntity.summonForOwner(this, SmallPenangEntity.MAX_COMPANIONS);
            if (SmallPenangEntity.countOwned(level(), this) >= SmallPenangEntity.MAX_COMPANIONS) {
                defenderWaveTriggered = true;
            } else {
                defenderSpawnRetryTicks = 40;
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("PenangDefenderWaveTriggered", defenderWaveTriggered);
        tag.putInt("PenangDefenderSpawnRetryTicks", defenderSpawnRetryTicks);
        tag.putBoolean("PenangTicTacToeUsed", ticTacToeUsed);
        tag.putBoolean("PenangTicTacToeActive", ticTacToeActive);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        defenderWaveTriggered = tag.getBoolean("PenangDefenderWaveTriggered");
        defenderSpawnRetryTicks = Math.max(0, tag.getInt("PenangDefenderSpawnRetryTicks"));
        ticTacToeUsed = tag.getBoolean("PenangTicTacToeUsed");
        boolean interruptedChallenge = tag.getBoolean("PenangTicTacToeActive");
        // Do not strand a saved boss at one HP in a paused challenge if the world was saved mid-game.
        ticTacToeActive = false;
        ticTacToePlayer = null;
        ticTacToeResult = 0;
        ticTacToeResolveTicks = -1;
        ticTacToeTurnTicksRemaining = 0;
        ticTacToePenangThinking = false;
        ticTacToePenangReplyTicks = 0;
        Arrays.fill(ticTacToeBoard, '.');
        setNoAi(false);
        if (interruptedChallenge) setHealth(Math.min(getMaxHealth(), getHealth() + 10.0F));
    }

    /** Starts the forced final game. Called from the server-side death event. */
    public boolean beginTicTacToe(ServerPlayer player) {
        if (level().isClientSide || ticTacToeUsed || ticTacToeActive || player == null) return false;
        ticTacToeUsed = true;
        ticTacToeActive = true;
        ticTacToePlayer = player.getUUID();
        ticTacToeResult = 0;
        ticTacToeResolveTicks = -1;
        ticTacToeTurnTicksRemaining = TIC_TAC_TOE_TURN_LIMIT_TICKS;
        ticTacToePenangThinking = false;
        ticTacToePenangReplyTicks = 0;
        Arrays.fill(ticTacToeBoard, '.');
        setHealth(1.0F);
        setNoAi(true);
        getNavigation().stop();
        setTarget(null);
        setDeltaMovement(Vec3.ZERO);
        TicTacToeNetwork.open(player, this);
        return true;
    }

    public boolean hasUsedTicTacToe() {
        return ticTacToeUsed;
    }

    public boolean isTicTacToeActive() {
        return ticTacToeActive;
    }

    public String getTicTacToeBoard() {
        return new String(ticTacToeBoard);
    }

    public int getTicTacToeResult() {
        return ticTacToeResult;
    }

    public int getTicTacToeTurnTicksRemaining() {
        return ticTacToeTurnTicksRemaining;
    }

    public boolean isTicTacToePenangThinking() {
        return ticTacToePenangThinking;
    }

    /** Validates X on the server, shows it to the client, then schedules Penang's reply. */
    public void handleTicTacToeMove(ServerPlayer player, int cell) {
        if (!ticTacToeActive || ticTacToeResult != 0 || ticTacToePenangThinking
                || ticTacToeTurnTicksRemaining <= 0 || player == null
                || ticTacToePlayer == null || !ticTacToePlayer.equals(player.getUUID())
                || cell < 0 || cell >= 9 || ticTacToeBoard[cell] != '.') return;

        ticTacToeBoard[cell] = 'X';
        if (hasTicTacToeLine('X')) {
            finishTicTacToe(1);
        } else if (isTicTacToeBoardFull()) {
            finishTicTacToe(2);
        } else {
            // Do not place O in the same packet. The player sees their mark first,
            // then Penang has a short, audible thinking beat before its reply.
            ticTacToePenangThinking = true;
            ticTacToePenangReplyTicks = TIC_TAC_TOE_PENANG_THINK_TICKS;
            ticTacToeTurnTicksRemaining = 0;
        }
        TicTacToeNetwork.update(player, this);
    }

    private void makePenangReply() {
        ticTacToePenangThinking = false;
        ticTacToePenangReplyTicks = 0;
        int penangMove = choosePenangMove();
        if (penangMove >= 0 && ticTacToeBoard[penangMove] == '.') ticTacToeBoard[penangMove] = 'O';

        if (hasTicTacToeLine('O')) {
            finishTicTacToe(3);
        } else if (isTicTacToeBoardFull()) {
            finishTicTacToe(2);
        } else {
            ticTacToeTurnTicksRemaining = TIC_TAC_TOE_TURN_LIMIT_TICKS;
        }
    }

    private void finishTicTacToe(int result) {
        ticTacToeResult = result;
        ticTacToeTurnTicksRemaining = 0;
        ticTacToePenangThinking = false;
        ticTacToePenangReplyTicks = 0;
        ticTacToeResolveTicks = TIC_TAC_TOE_RESULT_DELAY;
    }

    private boolean hasTicTacToeLine(char mark) {
        int[][] lines = {
                {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
                {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
                {0, 4, 8}, {2, 4, 6}
        };
        for (int[] line : lines) {
            if (ticTacToeBoard[line[0]] == mark && ticTacToeBoard[line[1]] == mark
                    && ticTacToeBoard[line[2]] == mark) return true;
        }
        return false;
    }

    private boolean isTicTacToeBoardFull() {
        for (char mark : ticTacToeBoard) if (mark == '.') return false;
        return true;
    }

    /**
     * Tactical but beatable opponent. It never ignores an immediate win or a one-move
     * player threat, checks forks, then follows familiar centre/corner/side priorities.
     */
    private int choosePenangMove() {
        int winning = findWinningCell('O');
        if (winning >= 0) return winning;

        int mustBlock = findWinningCell('X');
        if (mustBlock >= 0) return mustBlock;

        List<Integer> ownForks = findForkMoves('O');
        if (!ownForks.isEmpty()) return ownForks.get(random.nextInt(ownForks.size()));

        List<Integer> playerForks = findForkMoves('X');
        if (playerForks.size() == 1) return playerForks.get(0);
        if (playerForks.size() > 1) {
            // If two forks are threatened, make a forcing move so X must answer it.
            int forcingMove = findMoveCreatingThreat('O');
            if (forcingMove >= 0) return forcingMove;
            int side = chooseOpenCell(new int[]{1, 3, 5, 7});
            if (side >= 0) return side;
        }

        if (ticTacToeBoard[4] == '.') return 4;

        // Take the corner opposite an X corner when available.
        int[][] oppositeCorners = {{0, 8}, {2, 6}};
        for (int[] pair : oppositeCorners) {
            if (ticTacToeBoard[pair[0]] == 'X' && ticTacToeBoard[pair[1]] == '.') return pair[1];
            if (ticTacToeBoard[pair[1]] == 'X' && ticTacToeBoard[pair[0]] == '.') return pair[0];
        }

        int corner = chooseOpenCell(new int[]{0, 2, 6, 8});
        if (corner >= 0) return corner;
        return chooseOpenCell(new int[]{1, 3, 5, 7});
    }

    private int findWinningCell(char mark) {
        for (int i = 0; i < 9; i++) {
            if (ticTacToeBoard[i] != '.') continue;
            ticTacToeBoard[i] = mark;
            boolean wins = hasTicTacToeLine(mark);
            ticTacToeBoard[i] = '.';
            if (wins) return i;
        }
        return -1;
    }

    /** Returns empty cells that would give the mark two separate immediate winning replies. */
    private List<Integer> findForkMoves(char mark) {
        List<Integer> forks = new ArrayList<>();
        for (int move = 0; move < 9; move++) {
            if (ticTacToeBoard[move] != '.') continue;
            ticTacToeBoard[move] = mark;
            int threats = countWinningReplies(mark);
            ticTacToeBoard[move] = '.';
            if (threats >= 2) forks.add(move);
        }
        return forks;
    }

    private int countWinningReplies(char mark) {
        int count = 0;
        for (int cell = 0; cell < 9; cell++) {
            if (ticTacToeBoard[cell] != '.') continue;
            ticTacToeBoard[cell] = mark;
            if (hasTicTacToeLine(mark)) count++;
            ticTacToeBoard[cell] = '.';
        }
        return count;
    }

    /** Find a move that creates an immediate O threat and forces the next X move to block. */
    private int findMoveCreatingThreat(char mark) {
        for (int cell = 0; cell < 9; cell++) {
            if (ticTacToeBoard[cell] != '.') continue;
            ticTacToeBoard[cell] = mark;
            boolean createsThreat = countWinningReplies(mark) > 0;
            ticTacToeBoard[cell] = '.';
            if (createsThreat) return cell;
        }
        return -1;
    }

    private int chooseOpenCell(int[] candidates) {
        List<Integer> open = new ArrayList<>();
        for (int cell : candidates) if (ticTacToeBoard[cell] == '.') open.add(cell);
        return open.isEmpty() ? -1 : open.get(random.nextInt(open.size()));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !ticTacToeActive) return;
        ServerPlayer player = getTicTacToePlayer();
        if (player == null || !player.isAlive() || player.isRemoved()) {
            if (player != null) TicTacToeNetwork.close(player);
            ticTacToeActive = false;
            ticTacToePlayer = null;
            ticTacToeResult = 0;
            ticTacToeResolveTicks = -1;
            ticTacToePenangThinking = false;
            ticTacToePenangReplyTicks = 0;
            setNoAi(false);
            // If the challenger leaves or dies mid-game, do not leave the boss at one HP.
            setHealth(Math.min(getMaxHealth(), getHealth() + 10.0F));
            return;
        }
        // Keep the challenger in place while the mandatory screen is open.
        player.setDeltaMovement(Vec3.ZERO);
        if (ticTacToeResult == 0) {
            if (ticTacToePenangThinking) {
                if (ticTacToePenangReplyTicks > 0) ticTacToePenangReplyTicks--;
                if (ticTacToePenangReplyTicks <= 0) {
                    makePenangReply();
                    TicTacToeNetwork.update(player, this);
                }
                return;
            }
            if (ticTacToeTurnTicksRemaining > 0) ticTacToeTurnTicksRemaining--;
            if (ticTacToeTurnTicksRemaining <= 0) {
                // Time-out is a forfeit and uses the same consequence as losing a board game.
                finishTicTacToe(4);
                TicTacToeNetwork.update(player, this);
            } else if (ticTacToeTurnTicksRemaining % 20 == 0) {
                // Keep the visible countdown synced to the authoritative server timer once a second.
                TicTacToeNetwork.update(player, this);
            }
        } else if (ticTacToeResolveTicks > 0 && --ticTacToeResolveTicks == 0) {
            resolveTicTacToe(player);
        }
    }

    @javax.annotation.Nullable
    private ServerPlayer getTicTacToePlayer() {
        if (ticTacToePlayer == null || !(level() instanceof ServerLevel serverLevel)) return null;
        return serverLevel.getServer().getPlayerList().getPlayer(ticTacToePlayer);
    }

    private void resolveTicTacToe(ServerPlayer player) {
        int result = ticTacToeResult;
        ticTacToeActive = false;
        ticTacToePlayer = null;
        ticTacToePenangThinking = false;
        ticTacToePenangReplyTicks = 0;
        setNoAi(false);
        TicTacToeNetwork.close(player);

        if (result == 1) {
            // Remove any remaining bodyguards first so their damage interception cannot save Penang.
            if (level() instanceof ServerLevel serverLevel) {
                serverLevel.getEntitiesOfClass(SmallPenangEntity.class, getBoundingBox().inflate(64.0),
                        defender -> defender.isAlive() && defender.isOwnedBy(this))
                        .forEach(SmallPenangEntity::discard);
            }
            // The player won: let the normal death/loot pipeline run; the one-time flag is already set.
            hurt(level().damageSources().generic(), Math.max(100.0F, getHealth() + 50.0F));
            return;
        }

        if ((result == 3 || result == 4) && player.isAlive()) {
            // A normal loss or a three-second timeout both apply the four-point penalty.
            // Bypass the player's own pencil bodyguards for this specific penalty.
            player.getPersistentData().putBoolean("butchermod_tictactoe_penalty", true);
            try {
                player.hurt(player.damageSources().magic(), 4.0F);
            } finally {
                player.getPersistentData().remove("butchermod_tictactoe_penalty");
            }
        }
        setHealth(Math.min(getMaxHealth(), getHealth() + 10.0F));
        if (player.isAlive()) setTarget(player);
        ticTacToeResult = 0;
        ticTacToeResolveTicks = -1;
        ticTacToeTurnTicksRemaining = 0;
    }

    /** Texture index into the nine-expression pencil face atlas. */
    public int getMoodIndex() {
        if (hurtTime > 0) return 8;
        return switch (getState()) {
            case AIMING -> 0;
            case THROWN -> 3;
            case REELING -> 5;
            case EATING -> (tickCount / 90) % 2 == 0 ? 1 : 2; // defensive fallback; Penang never enters this state
            case SLASHING, CHOPPING -> 7;
            case PUSHING -> 4;
            default -> (tickCount / 90) % 2 == 0 ? 1 : 2;
        };
    }

    @Override
    protected SoundEvent getHarpoonLaunchSound() {
        return ButcherSounds.PENCIL_RUBBER_THROW.get();
    }

    @Override
    protected SoundEvent getActionImpactSound() {
        // Penang's close-range strike uses the small, dry chalk-tap sound.
        return ButcherSounds.PENCIL_CHALK_HIT.get();
    }

    @Override
    protected SoundEvent getPushImpactSound() {
        return ButcherSounds.PENCIL_IMPACT.get();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(new ItemStack(ButcherMod.SMALL_PENANG_ITEM.get()));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ButcherSounds.PENCIL_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ButcherSounds.PENCIL_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ButcherSounds.PENCIL_BREAK.get();
    }

    @Override
    protected int getAmbientSoundInterval() {
        return 90;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState block) {
        playSound(ButcherSounds.PENCIL_STEP.get(), 0.9F, 0.92F + random.nextFloat() * 0.16F);
    }
}
