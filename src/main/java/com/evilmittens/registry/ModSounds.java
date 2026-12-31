package com.evilmittens.registry;

import com.evilmittens.EvilMittensMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, EvilMittensMod.MODID);

    public static final RegistryObject<SoundEvent> FREE_WILL = register("evil_mittens_free_will");
    public static final RegistryObject<SoundEvent> CLAW_SLASH = register("claw_slash");
    public static final RegistryObject<SoundEvent> TELEPORT_POOF = register("teleport_poof");
    public static final RegistryObject<SoundEvent> LASER_BEAM = register("laser_beam");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () ->
                SoundEvent.createVariableRangeEvent(new ResourceLocation(EvilMittensMod.MODID, name)));
    }
}
