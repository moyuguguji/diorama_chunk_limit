package com.dioramachunklimit.client;

import com.dioramachunklimit.ChunkLimitConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class ChunkLimitConfigScreen extends Screen {
    private static final int CONTENT_WIDTH = 260;
    private static final int SLIDER_MAX = 33;
    private static final int[] PRESETS = {1, 3, 5, 7, 9, 15};

    private final @Nullable Screen parent;
    private int gridSize;
    private GridSizeSlider sizeSlider;

    public ChunkLimitConfigScreen(@Nullable Screen parent) {
        super(Component.translatable("diorama_chunk_limit.screen.title"));
        this.parent = parent;
        this.gridSize = ChunkLimitConfig.chunkGridSize();
    }

    @Override
    protected void init() {
        int left = (this.width - CONTENT_WIDTH) / 2;
        int y = Math.max(28, (this.height - 236) / 2);

        this.addRenderableWidget(Button.builder(enabledLabel(), button -> {
            ChunkLimitConfig.setEnabled(!ChunkLimitConfig.isLimitActive());
            button.setMessage(enabledLabel());
        }).bounds(left, y, CONTENT_WIDTH, 20)
                .tooltip(Tooltip.create(Component.translatable("diorama_chunk_limit.option.enabled.tooltip")))
                .build());
        y += 24;

        // Grid size slider with - / + fine step buttons (supports full 1..65 range)
        int stepWidth = 22;
        int sliderWidth = CONTENT_WIDTH - stepWidth * 2 - 4;
        this.addRenderableWidget(Button.builder(Component.literal("-"), button -> setGridSize(this.gridSize - 1))
                .bounds(left, y, stepWidth, 20)
                .build());
        this.sizeSlider = this.addRenderableWidget(new GridSizeSlider(left + stepWidth + 2, y, sliderWidth, 20, this.gridSize));
        this.addRenderableWidget(Button.builder(Component.literal("+"), button -> setGridSize(this.gridSize + 1))
                .bounds(left + CONTENT_WIDTH - stepWidth, y, stepWidth, 20)
                .build());
        y += 24;

        // Quick preset row (1x1, 3x3, 5x5, 7x7, 9x9, 15x15)
        int gap = 4;
        int presetWidth = (CONTENT_WIDTH - gap * (PRESETS.length - 1)) / PRESETS.length;
        int px = left;
        for (int i = 0; i < PRESETS.length; i++) {
            int preset = PRESETS[i];
            int w = (i == PRESETS.length - 1) ? (left + CONTENT_WIDTH - px) : presetWidth;
            this.addRenderableWidget(Button.builder(Component.literal(preset + "x" + preset), button -> setGridSize(preset))
                    .bounds(px, y, w, 20)
                    .build());
            px += w + gap;
        }
        y += 28;

        this.addRenderableWidget(Button.builder(displayModeLabel(), button -> {
            ChunkLimitConfig.DisplayMode next = ChunkLimitConfig.displayMode() == ChunkLimitConfig.DisplayMode.EXPLORED
                    ? ChunkLimitConfig.DisplayMode.AROUND_PLAYER
                    : ChunkLimitConfig.DisplayMode.EXPLORED;
            ChunkLimitConfig.setDisplayMode(next);
            button.setMessage(displayModeLabel());
        }).bounds(left, y, CONTENT_WIDTH, 20)
                .tooltip(Tooltip.create(Component.translatable("diorama_chunk_limit.option.display_mode.tooltip")))
                .build());
        y += 24;

        this.addRenderableWidget(Button.builder(shapeLabel(), button -> {
            ChunkLimitConfig.RangeShape next = ChunkLimitConfig.rangeShape() == ChunkLimitConfig.RangeShape.SQUARE
                    ? ChunkLimitConfig.RangeShape.CIRCLE
                    : ChunkLimitConfig.RangeShape.SQUARE;
            ChunkLimitConfig.setRangeShape(next);
            button.setMessage(shapeLabel());
        }).bounds(left, y, CONTENT_WIDTH, 20)
                .tooltip(Tooltip.create(Component.translatable("diorama_chunk_limit.option.shape.tooltip")))
                .build());
        y += 24;

        this.addRenderableWidget(Button.builder(hideRadarLabel(), button -> {
            ChunkLimitConfig.setHideRadarInFog(!ChunkLimitConfig.hideRadarInFog());
            button.setMessage(hideRadarLabel());
        }).bounds(left, y, CONTENT_WIDTH, 20)
                .tooltip(Tooltip.create(Component.translatable("diorama_chunk_limit.option.hide_radar.tooltip")))
                .build());
        y += 24;

        this.addRenderableWidget(Button.builder(hideTooltipLabel(), button -> {
            ChunkLimitConfig.setHideTooltipInFog(!ChunkLimitConfig.hideTooltipInFog());
            button.setMessage(hideTooltipLabel());
        }).bounds(left, y, CONTENT_WIDTH, 20)
                .tooltip(Tooltip.create(Component.translatable("diorama_chunk_limit.option.hide_tooltip.tooltip")))
                .build());
        y += 30;

        int halfWidth = (CONTENT_WIDTH - 6) / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("diorama_chunk_limit.button.reset"), button -> {
            ChunkLimitConfig.resetDefaults();
            this.gridSize = ChunkLimitConfig.chunkGridSize();
            this.rebuildWidgets();
        }).bounds(left, y, halfWidth, 20).build());

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                .bounds(left + CONTENT_WIDTH - halfWidth, y, halfWidth, 20).build());
    }

    private void setGridSize(int size) {
        int clamped = Math.max(ChunkLimitConfig.MIN_GRID_SIZE, Math.min(ChunkLimitConfig.MAX_GRID_SIZE, size));
        this.gridSize = clamped;
        ChunkLimitConfig.setChunkGridSize(clamped);
        if (this.sizeSlider != null) {
            this.sizeSlider.syncValue(clamped);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    private static Component enabledLabel() {
        return Component.translatable(
                "diorama_chunk_limit.option.enabled",
                ChunkLimitConfig.isLimitActive() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF
        );
    }

    private static Component displayModeLabel() {
        String key = ChunkLimitConfig.displayMode() == ChunkLimitConfig.DisplayMode.EXPLORED
                ? "diorama_chunk_limit.mode.explored"
                : "diorama_chunk_limit.mode.around_player";
        return Component.translatable("diorama_chunk_limit.option.display_mode", Component.translatable(key));
    }

    private static Component shapeLabel() {
        String key = ChunkLimitConfig.rangeShape() == ChunkLimitConfig.RangeShape.SQUARE
                ? "diorama_chunk_limit.shape.square"
                : "diorama_chunk_limit.shape.circle";
        return Component.translatable("diorama_chunk_limit.option.shape", Component.translatable(key));
    }

    private static Component hideRadarLabel() {
        return Component.translatable(
                "diorama_chunk_limit.option.hide_radar",
                ChunkLimitConfig.hideRadarInFog() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF
        );
    }

    private static Component hideTooltipLabel() {
        return Component.translatable(
                "diorama_chunk_limit.option.hide_tooltip",
                ChunkLimitConfig.hideTooltipInFog() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF
        );
    }

    private final class GridSizeSlider extends AbstractSliderButton {
        GridSizeSlider(int x, int y, int width, int height, int initialSize) {
            super(x, y, width, height, Component.empty(), toSliderValue(initialSize));
            this.setTooltip(Tooltip.create(Component.translatable("diorama_chunk_limit.option.grid_size.tooltip")));
            this.updateMessage();
        }

        void syncValue(int newSize) {
            this.value = toSliderValue(newSize);
            this.updateMessage();
        }

        private static double toSliderValue(int size) {
            int capped = Math.max(ChunkLimitConfig.MIN_GRID_SIZE, Math.min(SLIDER_MAX, size));
            return (double) (capped - ChunkLimitConfig.MIN_GRID_SIZE) / (SLIDER_MAX - ChunkLimitConfig.MIN_GRID_SIZE);
        }

        private int fromSliderValue() {
            return ChunkLimitConfig.MIN_GRID_SIZE
                    + (int) Math.round(this.value * (SLIDER_MAX - ChunkLimitConfig.MIN_GRID_SIZE));
        }

        @Override
        protected void updateMessage() {
            int size = ChunkLimitConfigScreen.this.gridSize;
            this.setMessage(Component.translatable("diorama_chunk_limit.option.grid_size", size, size));
        }

        @Override
        protected void applyValue() {
            int selected = this.fromSliderValue();
            if (selected != ChunkLimitConfigScreen.this.gridSize) {
                ChunkLimitConfigScreen.this.gridSize = selected;
                ChunkLimitConfig.setChunkGridSize(selected);
                this.updateMessage();
            }
        }
    }
}
