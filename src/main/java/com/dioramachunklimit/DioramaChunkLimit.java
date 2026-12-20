package com.dioramachunklimit;

import com.dioramachunklimit.client.ChunkLimitCommand;
import com.dioramachunklimit.client.ChunkLimitConfigScreen;
import com.dioramachunklimit.client.SettingsScreenHook;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(value = DioramaChunkLimit.MOD_ID, dist = Dist.CLIENT)
public final class DioramaChunkLimit {
    public static final String MOD_ID = "diorama_chunk_limit";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public DioramaChunkLimit(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ChunkLimitConfig.SPEC);
        container.registerExtensionPoint(
                IConfigScreenFactory.class,
                (modContainer, parent) -> new ChunkLimitConfigScreen(parent)
        );

        modBus.addListener(ModConfigEvent.Loading.class, event -> {
            if (event.getConfig().getSpec() == ChunkLimitConfig.SPEC) {
                ChunkLimitConfig.markChanged();
            }
        });
        modBus.addListener(ModConfigEvent.Reloading.class, event -> {
            if (event.getConfig().getSpec() == ChunkLimitConfig.SPEC) {
                ChunkLimitConfig.markChanged();
            }
        });

        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.isRunning()) {
                DiscoveredChunks.tick(mc);
            }
        });
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> DiscoveredChunks.onJoinOrLeave());
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> DiscoveredChunks.onJoinOrLeave());
        NeoForge.EVENT_BUS.addListener(GameShuttingDownEvent.class, event -> DiscoveredChunks.onShutdown());
        NeoForge.EVENT_BUS.addListener(RegisterClientCommandsEvent.class, ChunkLimitCommand::register);
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class, SettingsScreenHook::onScreenInit);
    }
}
