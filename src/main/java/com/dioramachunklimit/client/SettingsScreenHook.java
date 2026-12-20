package com.dioramachunklimit.client;

import com.dioramachunklimit.ChunkLimitConfig;
import dev.diorama.Settings;
import dev.diorama.SettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;

public final class SettingsScreenHook {
    private SettingsScreenHook() {
    }

    public static void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (!(screen instanceof SettingsScreen)) {
            return;
        }
        int buttonWidth = 124;
        int buttonHeight = 20;
        int x = Math.max(4, screen.width - buttonWidth - 6);
        Settings.Corner corner = Settings.get().minimapCorner;
        boolean previewAtTop = corner == Settings.Corner.TOP_RIGHT || corner == Settings.Corner.TOP_LEFT;
        // Place opposite the minimap preview so it never overlaps Diorama's preview or settings list.
        int y = previewAtTop ? screen.height - 26 : 4;

        Component label = ChunkLimitConfig.isLimitActive()
                ? Component.translatable("diorama_chunk_limit.diorama_button.active",
                ChunkLimitConfig.chunkGridSize(), ChunkLimitConfig.chunkGridSize())
                : Component.translatable("diorama_chunk_limit.diorama_button.off");

        Button button = Button.builder(label, b -> Minecraft.getInstance().setScreen(new ChunkLimitConfigScreen(screen)))
                .bounds(x, y, buttonWidth, buttonHeight)
                .tooltip(Tooltip.create(Component.translatable("diorama_chunk_limit.diorama_button.tooltip")))
                .build();
        event.addListener(button);
    }
}
