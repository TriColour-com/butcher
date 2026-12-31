package com.example.butchermod.client;

import com.example.butchermod.ButcherSounds;
import com.example.butchermod.TicTacToeNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Forced, non-pausing Tic-Tac-Toe screen shown when Penang is dealt a lethal blow. */
public final class TicTacToeScreen extends Screen {
    private final int entityId;
    private String board;
    private int result;
    private int turnTicksRemaining;
    private boolean waitingForServer;
    private boolean penangThinking;
    private int lastDisplayedSecond;
    private int thinkingSoundDelayTicks = -1;
    private final float[] markScale = new float[9];

    private static final int PANEL_WIDTH = 360;
    private static final int PANEL_HEIGHT = 442;
    private static final int BOARD_SIZE = 240;
    private static final int CELL_SIZE = BOARD_SIZE / 3;

    public TicTacToeScreen(int entityId, String board, int result, int turnTicks, boolean penangThinking) {
        super(Component.literal("Крестики-нолики"));
        this.entityId = entityId;
        this.board = normalizeBoard(board);
        this.result = result;
        this.turnTicksRemaining = Math.max(0, turnTicks);
        this.penangThinking = penangThinking;
        this.lastDisplayedSecond = displayedSeconds();
        for (int i = 0; i < 9; i++) markScale[i] = this.board.charAt(i) == '.' ? 0.0F : 1.0F;
    }

    public int getEntityId() { return entityId; }

    public void updateBoard(String board, int result, int turnTicks, boolean penangThinking) {
        String nextBoard = normalizeBoard(board);
        String previousBoard = this.board;
        int previousResult = this.result;
        boolean wasPenangThinking = this.penangThinking;
        if (!nextBoard.equals(previousBoard) || result != previousResult || penangThinking != wasPenangThinking) {
            waitingForServer = false;
        }
        if (!wasPenangThinking && penangThinking && result == 0) {
            // Let the X mark and its click finish before Penang's thinking cue.
            thinkingSoundDelayTicks = 5;
        } else if (!penangThinking) {
            thinkingSoundDelayTicks = -1;
        }

        for (int i = 0; i < 9; i++) {
            char before = previousBoard.charAt(i);
            char after = nextBoard.charAt(i);
            if (before == '.' && after != '.') {
                markScale[i] = 0.12F;
                if (after == 'O') {
                    TicTacToeClient.play(ButcherSounds.TTT_PENANG_MOVE.get(), 0.94F + (i % 3) * 0.035F, 0.9F);
                }
            }
        }

        this.board = nextBoard;
        this.result = result;
        this.turnTicksRemaining = Math.max(0, turnTicks);
        this.penangThinking = penangThinking;
        this.lastDisplayedSecond = displayedSeconds();

        if (previousResult == 0 && result != 0) {
            TicTacToeClient.fadeMusic();
            switch (result) {
                case 1 -> TicTacToeClient.play(ButcherSounds.TTT_WIN.get(), 1.0F, 1.0F);
                case 2 -> TicTacToeClient.play(ButcherSounds.TTT_DRAW.get(), 1.0F, 0.95F);
                case 4 -> TicTacToeClient.play(ButcherSounds.TTT_TIMEOUT.get(), 1.0F, 1.0F);
                default -> TicTacToeClient.play(ButcherSounds.TTT_LOSS.get(), 0.92F, 1.0F);
            }
        }
    }

    private static String normalizeBoard(String value) {
        return value == null || value.length() != 9 ? "........." : value;
    }

    private int displayedSeconds() { return (turnTicksRemaining + 19) / 20; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean shouldCloseOnEsc() { return false; }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return true; // The server resolves the mandatory challenge; Escape/inventory cannot bypass it.
    }

    @Override
    public void tick() {
        super.tick();
        if (thinkingSoundDelayTicks > 0 && --thinkingSoundDelayTicks == 0) {
            TicTacToeClient.play(ButcherSounds.TTT_THINK.get(), 0.96F, 0.88F);
            thinkingSoundDelayTicks = -1;
        }
        for (int i = 0; i < 9; i++) {
            if (board.charAt(i) != '.') markScale[i] = Math.min(1.0F, markScale[i] + 0.19F);
        }
        if (result == 0 && !waitingForServer && !penangThinking && turnTicksRemaining > 0) {
            turnTicksRemaining--;
            int seconds = displayedSeconds();
            if (seconds < lastDisplayedSecond && seconds > 0 && seconds <= 2) {
                float pitch = seconds == 1 ? 1.25F : 1.0F;
                TicTacToeClient.play(ButcherSounds.TTT_TICK.get(), pitch, seconds == 1 ? 0.95F : 0.65F);
            }
            lastDisplayedSecond = seconds;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xC9000000);
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - PANEL_HEIGHT) / 2;
        graphics.fill(left - 3, top - 3, left + PANEL_WIDTH + 3, top + PANEL_HEIGHT + 3, 0xFF070A0E);
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xFF1B2530);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 5, 0xFFD99B45);

        graphics.drawCenteredString(font, Component.literal("ПОСЛЕДНИЙ ХОД PENANG"), width / 2, top + 17, 0xFFFFD58A);
        graphics.drawCenteredString(font, Component.literal("КРЕСТИКИ-НОЛИКИ"), width / 2, top + 37, 0xFFFFFFFF);

        // Two distinct player plates make the duel's sides and symbols unambiguous.
        int plateY = top + 55;
        int plateW = 150;
        int playerX = left + 18;
        int penangX = left + PANEL_WIDTH - 18 - plateW;
        graphics.fill(playerX, plateY, playerX + plateW, plateY + 28, 0xFF18384A);
        graphics.fill(penangX, plateY, penangX + plateW, plateY + 28, 0xFF49331D);
        graphics.fill(playerX, plateY, playerX + 3, plateY + 28, 0xFF62C9F5);
        graphics.fill(penangX + plateW - 3, plateY, penangX + plateW, plateY + 28, 0xFFE5A64D);
        graphics.drawCenteredString(font, Component.literal("ИГРОК   X"), playerX + plateW / 2, plateY + 10, 0xFF91DEFF);
        graphics.drawCenteredString(font, Component.literal("КАРАНДАШ   O"), penangX + plateW / 2, plateY + 10, 0xFFFFC976);
        graphics.drawCenteredString(font, Component.literal("VS"), width / 2, plateY + 10, 0xFFD8DDE3);

        String status = statusText();
        graphics.drawCenteredString(font, Component.literal(status), width / 2, top + 91,
                result == 1 ? 0xFF9BE6A4 : ((result == 3 || result == 4) ? 0xFFFF9B9B : 0xFFE7E2D8));

        if (result == 0 && !penangThinking) {
            int seconds = displayedSeconds();
            int timerColor = seconds <= 1 ? 0xFFFF7777 : (seconds == 2 ? 0xFFFFCF73 : 0xFF9BE6A4);
            graphics.drawCenteredString(font, Component.literal("ТВОЙ ХОД: " + seconds + " сек."), width / 2,
                    top + 106, timerColor);
            int barWidth = 168;
            int barLeft = width / 2 - barWidth / 2;
            graphics.fill(barLeft, top + 120, barLeft + barWidth, top + 125, 0xFF101820);
            int filled = barWidth * turnTicksRemaining / 60;
            if (filled > 0) graphics.fill(barLeft, top + 120, barLeft + filled, top + 125, timerColor);
        } else if (result == 0 && penangThinking) {
            graphics.drawCenteredString(font, Component.literal("PENANG ДУМАЕТ…"), width / 2,
                    top + 108, 0xFFFFC976);
        } else if (result == 4) {
            graphics.drawCenteredString(font, Component.literal("ВРЕМЯ НА ХОД ИСТЕКЛО"), width / 2,
                    top + 108, 0xFFFF7777);
        }

        int boardLeft = width / 2 - BOARD_SIZE / 2;
        int boardTop = top + 137;
        graphics.fill(boardLeft - 7, boardTop - 7, boardLeft + BOARD_SIZE + 7, boardTop + BOARD_SIZE + 7, 0xFF101820);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int index = row * 3 + col;
                int x = boardLeft + col * CELL_SIZE;
                int y = boardTop + row * CELL_SIZE;
                boolean hovered = mouseX >= x && mouseX < x + CELL_SIZE && mouseY >= y && mouseY < y + CELL_SIZE;
                boolean canPlay = result == 0 && !waitingForServer && turnTicksRemaining > 0 && board.charAt(index) == '.';
                int tile = hovered && canPlay ? 0xFF344A5B : 0xFF263440;
                graphics.fill(x + 2, y + 2, x + CELL_SIZE - 2, y + CELL_SIZE - 2, tile);
                char mark = board.charAt(index);
                if (mark != '.') {
                    float scale = Mth.clamp(markScale[index], 0.1F, 1.0F);
                    graphics.pose().pushPose();
                    graphics.pose().translate(x + CELL_SIZE / 2.0, y + CELL_SIZE / 2.0, 0);
                    graphics.pose().scale(scale, scale, 1.0F);
                    graphics.drawCenteredString(font, Component.literal(mark == 'X' ? "X" : "O"),
                            0, -font.lineHeight / 2, mark == 'X' ? 0xFF8DD8FF : 0xFFFFC56E);
                    graphics.pose().popPose();
                }
            }
        }

        // Crisp grid strokes, visually joining all nine cells into one board.
        int gridColor = 0xFF536474;
        for (int i = 1; i <= 2; i++) {
            int p = boardLeft + i * CELL_SIZE;
            int q = boardTop + i * CELL_SIZE;
            graphics.fill(p - 1, boardTop, p + 1, boardTop + BOARD_SIZE, gridColor);
            graphics.fill(boardLeft, q - 1, boardLeft + BOARD_SIZE, q + 1, gridColor);
        }

        graphics.drawCenteredString(font, Component.literal("X — ТЫ     •     O — PENANG"), width / 2,
                boardTop + BOARD_SIZE + 17, 0xFFD0D7DE);
        String footer = result == 0
                ? ((waitingForServer || penangThinking) ? "ХОД PENANG…" : "ВЫБЕРИ СВОБОДНУЮ КЛЕТКУ")
                : "РЕЗУЛЬТАТ ЗАФИКСИРОВАН";
        graphics.drawCenteredString(font, Component.literal(footer), width / 2,
                boardTop + BOARD_SIZE + 35, 0xFFB9C2CC);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private String statusText() {
        if (result == 1) return "ТЫ ВЫИГРАЛ! PENANG ПРОИГРАЛ.";
        if (result == 2) return "НИЧЬЯ! PENANG ПОЛУЧИТ +10 ЗДОРОВЬЯ.";
        if (result == 3) return "ТЫ ПРОИГРАЛ! PENANG ПОЛУЧИТ +10.";
        if (result == 4) return "ВРЕМЯ ВЫШЛО! ТЫ ПРОИГРАЛ.";
        return (waitingForServer || penangThinking) ? "КАРАНДАШ ДУМАЕТ…" : "СЫГРАЙ ПРОТИВ КАРАНДАША";
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || result != 0 || waitingForServer || penangThinking || turnTicksRemaining <= 0) return false;
        int boardLeft = width / 2 - BOARD_SIZE / 2;
        int boardTop = (height - PANEL_HEIGHT) / 2 + 137;
        if (mouseX < boardLeft || mouseY < boardTop || mouseX >= boardLeft + BOARD_SIZE
                || mouseY >= boardTop + BOARD_SIZE) return true;
        int col = Mth.clamp((int) ((mouseX - boardLeft) / CELL_SIZE), 0, 2);
        int row = Mth.clamp((int) ((mouseY - boardTop) / CELL_SIZE), 0, 2);
        int index = row * 3 + col;
        if (board.charAt(index) != '.') return true;
        waitingForServer = true;
        TicTacToeClient.play(ButcherSounds.TTT_PLAYER_MOVE.get(), 1.0F, 0.9F);
        TicTacToeNetwork.sendMove(entityId, index);
        return true;
    }

    @Override
    public void removed() {
        TicTacToeClient.stopMusic();
        super.removed();
    }
}
