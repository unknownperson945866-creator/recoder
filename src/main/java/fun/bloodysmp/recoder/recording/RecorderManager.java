package fun.bloodysmp.recoder.recording;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class RecorderManager {
    private static final DateTimeFormatter FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    private static WavTimelineRecorder recorder;

    private RecorderManager() {}

    public static synchronized void start() throws IOException {
        if (recorder != null && recorder.isRecording()) {
            throw new IllegalStateException("Recording is already active");
        }
        Path directory = FabricLoader.getInstance().getGameDir().resolve("voice-recordings");
        Files.createDirectories(directory);
        Path file = directory.resolve("voicechat-" + LocalDateTime.now().format(FORMAT) + ".wav");
        recorder = new WavTimelineRecorder(file);
        recorder.start();
    }

    public static synchronized String stop() throws IOException {
        if (recorder == null) {
            throw new IllegalStateException("No recording is active");
        }
        WavTimelineRecorder current = recorder;
        recorder = null;
        current.close();
        return FabricLoader.getInstance().getGameDir().relativize(current.output()).toString();
    }

    public static synchronized boolean isRecording() {
        return recorder != null && recorder.isRecording();
    }

    public static void captureMicrophone(short[] audio) {
        WavTimelineRecorder current = current();
        if (current != null) current.add(audio);
    }

    public static void captureReceivedVoice(short[] audio) {
        WavTimelineRecorder current = current();
        if (current != null) current.add(audio);
    }

    private static synchronized WavTimelineRecorder current() {
        return recorder != null && recorder.isRecording() ? recorder : null;
    }
}
