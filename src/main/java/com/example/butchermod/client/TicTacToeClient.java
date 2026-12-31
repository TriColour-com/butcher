package com.example.butchermod.client;

import com.example.butchermod.ButcherSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;

/** Client-only bridge used by the common networking code and Tic-Tac-Toe UI. */
public final class TicTacToeClient {
    private static TicTacToeMusicSound music;

    private TicTacToeClient() {}

    public static void open(int entityId, String board, int turnTicks) {
        Minecraft minecraft = Minecraft.getInstance();
        stopMusic();
        // Avoid the world's normal biome track competing with the finale score.
        minecraft.getMusicManager().stopPlaying();
        minecraft.setScreen(new TicTacToeScreen(entityId, board, 0, turnTicks, false));
        music = new TicTacToeMusicSound();
        minecraft.getSoundManager().play(music);
        play(ButcherSounds.TTT_START.get(), 1.0F, 0.9F);
    }

    public static void update(int entityId, String board, int result, int turnTicks, boolean penangThinking) {
        if (Minecraft.getInstance().screen instanceof TicTacToeScreen screen
                && screen.getEntityId() == entityId) {
            screen.updateBoard(board, result, turnTicks, penangThinking);
        }
    }

    public static void close() {
        Minecraft minecraft = Minecraft.getInstance();
        stopMusic();
        if (minecraft.screen instanceof TicTacToeScreen) minecraft.setScreen(null);
    }

    public static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getSoundManager() != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
        }
    }

    public static void fadeMusic() {
        if (music != null) music.fadeOut();
    }

    public static void stopMusic() {
        if (music != null) {
            Minecraft.getInstance().getSoundManager().stop(music);
            music.stopNow();
            music = null;
        }
    }
}
