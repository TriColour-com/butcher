package com.example.butchermod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Original sound effects for the Penang pencil family. */
public final class ButcherSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ButcherMod.MODID);

    public static final RegistryObject<SoundEvent> PENCIL_AMBIENT = register("pencil_ambient");
    public static final RegistryObject<SoundEvent> PENCIL_STEP = register("pencil_step");
    public static final RegistryObject<SoundEvent> PENCIL_RUBBER_THROW = register("pencil_rubber_throw");
    public static final RegistryObject<SoundEvent> PENCIL_IMPACT = register("pencil_impact");
    public static final RegistryObject<SoundEvent> PENCIL_HURT = register("pencil_hurt");
    public static final RegistryObject<SoundEvent> PENCIL_BREAK = register("pencil_break");
    public static final RegistryObject<SoundEvent> PENCIL_CHALK_THROW = register("pencil_chalk_throw");
    public static final RegistryObject<SoundEvent> PENCIL_CHALK_HIT = register("pencil_chalk_hit");
    public static final RegistryObject<SoundEvent> PENCIL_SUMMON = register("pencil_summon");

    // Tic-Tac-Toe finale: UI effects and an original looping score.
    public static final RegistryObject<SoundEvent> TTT_START = register("ttt_start");
    public static final RegistryObject<SoundEvent> TTT_PLAYER_MOVE = register("ttt_player_move");
    public static final RegistryObject<SoundEvent> TTT_THINK = register("ttt_think");
    public static final RegistryObject<SoundEvent> TTT_PENANG_MOVE = register("ttt_penang_move");
    public static final RegistryObject<SoundEvent> TTT_TICK = register("ttt_tick");
    public static final RegistryObject<SoundEvent> TTT_WIN = register("ttt_win");
    public static final RegistryObject<SoundEvent> TTT_DRAW = register("ttt_draw");
    public static final RegistryObject<SoundEvent> TTT_LOSS = register("ttt_loss");
    public static final RegistryObject<SoundEvent> TTT_TIMEOUT = register("ttt_timeout");
    public static final RegistryObject<SoundEvent> TTT_MUSIC = register("ttt_music");

    private ButcherSounds() {
    }

    private static RegistryObject<SoundEvent> register(String name) {
        ResourceLocation id = new ResourceLocation(ButcherMod.MODID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }
}
