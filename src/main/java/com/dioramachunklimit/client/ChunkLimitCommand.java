package com.dioramachunklimit.client;

import com.dioramachunklimit.ChunkLimitConfig;
import com.dioramachunklimit.DiscoveredChunks;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

public final class ChunkLimitCommand {
    private ChunkLimitCommand() {
    }

    public static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(build("dioramachunklimit"));
        event.getDispatcher().register(build("dcl"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> build(String root) {
        return Commands.literal(root)
                .executes(ctx -> {
                    sendStatus(ctx.getSource());
                    return 1;
                })
                .then(Commands.literal("status").executes(ctx -> {
                    sendStatus(ctx.getSource());
                    return 1;
                }))
                .then(Commands.literal("config").executes(ctx -> {
                    Minecraft mc = Minecraft.getInstance();
                    mc.tell(() -> mc.setScreen(new ChunkLimitConfigScreen(mc.screen)));
                    return 1;
                }))
                .then(Commands.literal("toggle").executes(ctx -> {
                    boolean next = !ChunkLimitConfig.isLimitActive();
                    ChunkLimitConfig.setEnabled(next);
                    ctx.getSource().sendSuccess(
                            () -> Component.translatable("diorama_chunk_limit.command.toggled",
                                    next ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF),
                            false
                    );
                    return 1;
                }))
                .then(Commands.literal("enable").executes(ctx -> {
                    ChunkLimitConfig.setEnabled(true);
                    ctx.getSource().sendSuccess(
                            () -> Component.translatable("diorama_chunk_limit.command.toggled", CommonComponents.OPTION_ON),
                            false
                    );
                    return 1;
                }))
                .then(Commands.literal("disable").executes(ctx -> {
                    ChunkLimitConfig.setEnabled(false);
                    ctx.getSource().sendSuccess(
                            () -> Component.translatable("diorama_chunk_limit.command.toggled", CommonComponents.OPTION_OFF),
                            false
                    );
                    return 1;
                }))
                .then(Commands.literal("size")
                        .then(Commands.argument("chunks", IntegerArgumentType.integer(
                                ChunkLimitConfig.MIN_GRID_SIZE, ChunkLimitConfig.MAX_GRID_SIZE))
                                .executes(ctx -> {
                                    int size = IntegerArgumentType.getInteger(ctx, "chunks");
                                    ChunkLimitConfig.setChunkGridSize(size);
                                    ctx.getSource().sendSuccess(
                                            () -> Component.translatable("diorama_chunk_limit.command.size_set", size, size),
                                            false
                                    );
                                    return 1;
                                })))
                .then(Commands.literal("mode")
                        .then(Commands.literal("explored").executes(ctx -> {
                            ChunkLimitConfig.setDisplayMode(ChunkLimitConfig.DisplayMode.EXPLORED);
                            ctx.getSource().sendSuccess(
                                    () -> Component.translatable("diorama_chunk_limit.command.mode_set",
                                            Component.translatable("diorama_chunk_limit.mode.explored")),
                                    false
                            );
                            return 1;
                        }))
                        .then(Commands.literal("around_player").executes(ctx -> {
                            ChunkLimitConfig.setDisplayMode(ChunkLimitConfig.DisplayMode.AROUND_PLAYER);
                            ctx.getSource().sendSuccess(
                                    () -> Component.translatable("diorama_chunk_limit.command.mode_set",
                                            Component.translatable("diorama_chunk_limit.mode.around_player")),
                                    false
                            );
                            return 1;
                        })))
                .then(Commands.literal("shape")
                        .then(Commands.literal("square").executes(ctx -> {
                            ChunkLimitConfig.setRangeShape(ChunkLimitConfig.RangeShape.SQUARE);
                            ctx.getSource().sendSuccess(
                                    () -> Component.translatable("diorama_chunk_limit.command.shape_set",
                                            Component.translatable("diorama_chunk_limit.shape.square")),
                                    false
                            );
                            return 1;
                        }))
                        .then(Commands.literal("circle").executes(ctx -> {
                            ChunkLimitConfig.setRangeShape(ChunkLimitConfig.RangeShape.CIRCLE);
                            ctx.getSource().sendSuccess(
                                    () -> Component.translatable("diorama_chunk_limit.command.shape_set",
                                            Component.translatable("diorama_chunk_limit.shape.circle")),
                                    false
                            );
                            return 1;
                        })))
                .then(Commands.literal("clear").executes(ctx -> {
                    int cleared = DiscoveredChunks.clearCurrentDimension();
                    ctx.getSource().sendSuccess(
                            () -> Component.translatable("diorama_chunk_limit.command.cleared", cleared),
                            false
                    );
                    return 1;
                }));
    }

    private static void sendStatus(CommandSourceStack source) {
        int size = ChunkLimitConfig.chunkGridSize();
        Component enabled = ChunkLimitConfig.isLimitActive() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
        Component mode = Component.translatable(
                ChunkLimitConfig.displayMode() == ChunkLimitConfig.DisplayMode.EXPLORED
                        ? "diorama_chunk_limit.mode.explored"
                        : "diorama_chunk_limit.mode.around_player"
        );
        Component shape = Component.translatable(
                ChunkLimitConfig.rangeShape() == ChunkLimitConfig.RangeShape.SQUARE
                        ? "diorama_chunk_limit.shape.square"
                        : "diorama_chunk_limit.shape.circle"
        );
        source.sendSuccess(
                () -> Component.translatable("diorama_chunk_limit.command.status", enabled, size, size, mode, shape),
                false
        );
    }
}
