package com.example.butchermod;

import com.example.butchermod.client.TicTacToeClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Server-authoritative network messages for Penang's forced Tic-Tac-Toe finale. */
public final class TicTacToeNetwork {
    private static final String PROTOCOL = "3";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ButcherMod.MODID, "tic_tac_toe"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static int nextId = 0;

    private TicTacToeNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(nextId++, MoveC2S.class, MoveC2S::encode, MoveC2S::decode, MoveC2S::handle);
        CHANNEL.registerMessage(nextId++, OpenS2C.class, OpenS2C::encode, OpenS2C::decode, OpenS2C::handle);
        CHANNEL.registerMessage(nextId++, StateS2C.class, StateS2C::encode, StateS2C::decode, StateS2C::handle);
        CHANNEL.registerMessage(nextId++, CloseS2C.class, CloseS2C::encode, CloseS2C::decode, CloseS2C::handle);
    }

    public static void sendMove(int entityId, int cell) {
        CHANNEL.sendToServer(new MoveC2S(entityId, cell));
    }

    public static void open(ServerPlayer player, PenangEntity penang) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new OpenS2C(penang.getId(), penang.getTicTacToeBoard(), penang.getTicTacToeTurnTicksRemaining()));
    }

    public static void update(ServerPlayer player, PenangEntity penang) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new StateS2C(penang.getId(), penang.getTicTacToeBoard(), penang.getTicTacToeResult(),
                        penang.getTicTacToeTurnTicksRemaining(), penang.isTicTacToePenangThinking()));
    }

    public static void close(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CloseS2C());
    }

    private static final class MoveC2S {
        private final int entityId;
        private final int cell;

        private MoveC2S(int entityId, int cell) {
            this.entityId = entityId;
            this.cell = cell;
        }

        static void encode(MoveC2S message, FriendlyByteBuf buffer) {
            buffer.writeVarInt(message.entityId);
            buffer.writeByte(message.cell);
        }

        static MoveC2S decode(FriendlyByteBuf buffer) {
            return new MoveC2S(buffer.readVarInt(), buffer.readByte());
        }

        static void handle(MoveC2S message, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null || player.serverLevel() == null) return;
                if (player.serverLevel().getEntity(message.entityId) instanceof PenangEntity penang) {
                    penang.handleTicTacToeMove(player, message.cell);
                }
            });
            context.setPacketHandled(true);
        }
    }

    private static final class OpenS2C {
        private final int entityId;
        private final String board;
        private final int turnTicks;

        private OpenS2C(int entityId, String board, int turnTicks) {
            this.entityId = entityId;
            this.board = board;
            this.turnTicks = turnTicks;
        }

        static void encode(OpenS2C message, FriendlyByteBuf buffer) {
            buffer.writeVarInt(message.entityId);
            buffer.writeUtf(message.board, 9);
            buffer.writeVarInt(message.turnTicks);
        }

        static OpenS2C decode(FriendlyByteBuf buffer) {
            return new OpenS2C(buffer.readVarInt(), buffer.readUtf(9), buffer.readVarInt());
        }

        static void handle(OpenS2C message, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> TicTacToeClient.open(message.entityId, message.board, message.turnTicks)));
            context.setPacketHandled(true);
        }
    }

    private static final class StateS2C {
        private final int entityId;
        private final String board;
        private final int result;
        private final int turnTicks;
        private final boolean penangThinking;

        private StateS2C(int entityId, String board, int result, int turnTicks, boolean penangThinking) {
            this.entityId = entityId;
            this.board = board;
            this.result = result;
            this.turnTicks = turnTicks;
            this.penangThinking = penangThinking;
        }

        static void encode(StateS2C message, FriendlyByteBuf buffer) {
            buffer.writeVarInt(message.entityId);
            buffer.writeUtf(message.board, 9);
            buffer.writeByte(message.result);
            buffer.writeVarInt(message.turnTicks);
            buffer.writeBoolean(message.penangThinking);
        }

        static StateS2C decode(FriendlyByteBuf buffer) {
            return new StateS2C(buffer.readVarInt(), buffer.readUtf(9), buffer.readByte(),
                    buffer.readVarInt(), buffer.readBoolean());
        }

        static void handle(StateS2C message, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> TicTacToeClient.update(message.entityId, message.board, message.result,
                            message.turnTicks, message.penangThinking)));
            context.setPacketHandled(true);
        }
    }

    private static final class CloseS2C {
        static void encode(CloseS2C message, FriendlyByteBuf buffer) {}
        static CloseS2C decode(FriendlyByteBuf buffer) { return new CloseS2C(); }

        static void handle(CloseS2C message, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> TicTacToeClient::close));
            context.setPacketHandled(true);
        }
    }
}
