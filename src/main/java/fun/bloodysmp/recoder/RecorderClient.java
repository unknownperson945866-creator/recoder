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
                        context.getSource().sendFeedback(Component.literal("§c● REC §7Recording started."));
                        return 1;
                    } catch (Exception e) {
                        context.getSource().sendFeedback(Component.literal("§cRecoder: " + message(e)));
                        return 0;
                    }
                }))
                .then(ClientCommandManager.literal("stop").executes(context -> {
                    try {
                        String path = RecorderManager.stop();
                        context.getSource().sendFeedback(Component.literal("§aSaved: §f" + path));
                        return 1;
                    } catch (Exception e) {
                        context.getSource().sendFeedback(Component.literal("§cRecoder: " + message(e)));
                        return 0;
                    }
                }))
                .then(ClientCommandManager.literal("status").executes(context -> {
                    context.getSource().sendFeedback(Component.literal(
                        RecorderManager.isRecording() ? "§c● REC §7Recording active." : "§7Recorder idle."
                    ));
                    return 1;
                }))
            )
        );
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            if (RecorderManager.isRecording()) {
                drawContext.drawString(Minecraft.getInstance().font,
                    Component.literal("● REC"), 8, 8, 0xFFFF3333, true);
            }
        });
    }

    private static String message(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }
}
