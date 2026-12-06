package fun.bloodysmp.recoder.recording;

import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class RecorderManager {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static WavTimelineRecorder active;
    private RecorderManager() {}

    public static synchronized void start() throws IOException {
        if (active != null && active.isRecording()) throw new IllegalStateException("Already recording");
        Path folder = FabricLoader.getInstance().getGameDir().resolve("voice-recordings");
        Files.createDirectories(folder);
        Path file = folder.resolve("recoder-" + LocalDateTime.now().format(STAMP) + ".wav");
        WavTimelineRecorder next = new WavTimelineRecorder(file);
        next.start();
        active = next;
    }

    public static synchronized String stop() throws IOException {
        if (active == null) throw new IllegalStateException("No active recording");
        WavTimelineRecorder stopping = active;
        active = null;
        stopping.close();
        return FabricLoader.getInstance().getGameDir().relativize(stopping.output()).toString();
    }

    public static synchronized boolean isRecording() {
        return active != null && active.isRecording();
    }

    public static void captureMicrophone(short[] pcm) { submit(pcm); }
    public static void captureReceivedVoice(short[] pcm) { submit(pcm); }

    private static void submit(short[] pcm) {
        WavTimelineRecorder current;
        synchronized (RecorderManager.class) { current = active; }
        if (current != null) current.add(pcm);
    }
}
