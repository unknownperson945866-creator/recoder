package fun.bloodysmp.recoder;

import fun.bloodysmp.recoder.recording.RecorderManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class RecorderClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("recorder")
                        .then(ClientCommandManager.literal("start").executes(context -> {
                            try {
                                RecorderManager.start();
                                context.getSource().sendFeedback(Component.literal(
                                        "§c● REC §7Mic + received voice recording started."));
                                return 1;
                            } catch (Exception e) {
                                context.getSource().sendFeedback(Component.literal(
                                        "§cRecoder: " + safeMessage(e)));
                                return 0;
                            }
                        }))
                        .then(ClientCommandManager.literal("stop").executes(context -> {
                            try {
                                String saved = RecorderManager.stop();
                                context.getSource().sendFeedback(Component.literal(
                                        "§aRecoder saved: §f" + saved));
                                return 1;
                            } catch (Exception e) {
                                context.getSource().sendFeedback(Component.literal(
                                        "§cRecoder: " + safeMessage(e)));
                                return 0;
                            }
                        }))
                        .then(ClientCommandManager.literal("status").executes(context -> {
                            if (RecorderManager.isRecording()) {
                                context.getSource().sendFeedback(Component.literal(
                                        "§c● REC §7Active. Dropped audio chunks: §f"
                                                + RecorderManager.getDroppedChunks()));
                            } else {
                                context.getSource().sendFeedback(Component.literal(
                                        "§7Recoder is idle."));
                            }
                            return 1;
                        }))
                )
        );

        // This indicator remains visible for the entire recording session.
        HudRenderCallback.EVENT.register((graphics, tickCounter) -> {
            if (RecorderManager.isRecording()) {
                graphics.drawString(
                        Minecraft.getInstance().font,
                        Component.literal("● REC"),
                        8,
                        8,
                        0xFFFF3333,
                        true
                );
            }
        });
    }

    private static String safeMessage(Exception exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank()
                ? exception.getClass().getSimpleName()
                : message;
    }
}
