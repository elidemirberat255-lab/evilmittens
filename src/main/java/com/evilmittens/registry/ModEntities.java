package com.evilmittens.registry;

import com.evilmittens.EvilMittensMod;
import com.evilmittens.entity.EvilMittensEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, EvilMittensMod.MODID);

    public static final RegistryObject<EntityType<EvilMittensEntity>> EVIL_MITTENS =
            ENTITIES.register("evil_mittens", () ->
                    EntityType.Builder.of(EvilMittensEntity::new, MobCategory.MONSTER)
                            .sized(0.75F, 2.0F)
                            .build(new ResourceLocation(EvilMittensMod.MODID, "evil_mittens").toString()));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(EVIL_MITTENS.get(), EvilMittensEntity.createAttributes().build());
    }
}
