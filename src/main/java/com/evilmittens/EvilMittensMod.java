
package com.evilmittens;

import com.evilmittens.client.ClientEvents;
import com.evilmittens.network.ModNetwork;
import com.evilmittens.registry.ModEntities;
import com.evilmittens.registry.ModSounds;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(EvilMittensMod.MODID)
public class EvilMittensMod {
    public static final String MODID = "evilmittens";

    public EvilMittensMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModEntities.ENTITIES.register(modBus);
        ModSounds.SOUNDS.register(modBus);

        modBus.addListener(ModEntities::registerAttributes);
        modBus.addListener(this::commonSetup);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            modBus.addListener(ClientEvents::registerRenderers);
            MinecraftForge.EVENT_BUS.register(new ClientEvents.ForgeEvents());
        }
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }
}
