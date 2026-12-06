package fun.bloodysmp.recoder;

import com.mojang.brigadier.arguments.StringArgumentType;
import fun.bloodysmp.recoder.recording.RecorderManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;

public final class RecorderClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("recorder")
                .then(ClientCommandManager.literal("start").executes(context -> {
                    try {
                        RecorderManager.start();
                        context.getSource().sendFeedback(Component.literal("§c● REC §7Recording mic + player voice to WAV."));
                        return 1;
                    } catch (Exception e) {
                        context.getSource().sendFeedback(Component.literal("§cRecorder could not start: " + e.getMessage()));
                        return 0;
                    }
                }))
                .then(ClientCommandManager.literal("stop").executes(context -> {
                    try {
                        String saved = RecorderManager.stop();
                        context.getSource().sendFeedback(Component.literal("§aRecording saved: §f" + saved));
                        return 1;
                    } catch (Exception e) {
                        context.getSource().sendFeedback(Component.literal("§cRecorder could not stop: " + e.getMessage()));
                        return 0;
                    }
                }))
                .then(ClientCommandManager.literal("status").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(
                        RecorderManager.isRecording() ? "§c● REC §7Recording is active." : "§7Recorder is idle."
                    ));
                    return 1;
                }))
            )
        );

        HudRenderCallback.EVENT.register((graphics, tickCounter) -> {
            if (RecorderManager.isRecording()) {
                graphics.drawString(Minecraft.getInstance().font, Component.literal("● REC"), 8, 8, 0xFFFF3333, true);
            }
        });
    }
}
