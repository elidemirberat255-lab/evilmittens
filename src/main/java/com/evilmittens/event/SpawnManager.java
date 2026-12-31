package com.evilmittens.event;

import com.evilmittens.EvilMittensMod;
import com.evilmittens.entity.EvilMittensEntity;
import com.evilmittens.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = EvilMittensMod.MODID)
public class SpawnManager {
    private static int tickCounter = 0;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (++tickCounter % 100 != 0) return;

        for (ServerLevel level : event.getServer().getAllLevels()) {
            List<ServerPlayer> players = level.players();
            if (players.isEmpty()) continue;

            for (ServerPlayer player : players) {
                if (!isForestBiome(level, player)) continue;
                if (hasBossForPlayer(level, player.getUUID())) continue;

                EvilMittensEntity boss = ModEntities.EVIL_MITTENS.get().create(level);
                if (boss == null) continue;

                double angle = level.random.nextDouble() * Math.PI * 2;
                double dist = 16.0 + level.random.nextDouble() * 8.0;
                double x = player.getX() + Math.cos(angle) * dist;
                double z = player.getZ() + Math.sin(angle) * dist;
                double y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) x, (int) z);

                boss.setTargetPlayerUUID(player.getUUID());
                boss.moveTo(x, y, z, level.random.nextFloat() * 360F, 0F);
                level.addFreshEntity(boss);
            }
        }
    }

    private static boolean hasBossForPlayer(ServerLevel level, UUID uuid) {
        AABB box = new AABB(-256, -64, -256, 256, 320, 256);
        return level.getEntitiesOfClass(EvilMittensEntity.class, box,
                e -> e.isAlive() && uuid.equals(e.getTargetPlayerUUID())).size() >= 1;
    }

    private static boolean isForestBiome(ServerLevel level, ServerPlayer player) {
        var holder = level.getBiome(player.blockPosition());
        String path = holder.unwrapKey().map(k -> k.location().getPath()).orElse("");
        return path.contains("forest") || path.contains("taiga") || path.contains("grove");
    }
}
