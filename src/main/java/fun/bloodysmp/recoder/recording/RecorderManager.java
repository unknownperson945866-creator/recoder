package fun.bloodysmp.recoder.recording;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class RecorderManager {
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    private static TimelineWavRecorder recorder;

    private RecorderManager() {}

    public static synchronized void start() throws IOException {
        if (recorder != null && recorder.isOpen()) {
            throw new IllegalStateException("Recording is already active");
        }
        Path folder = FabricLoader.getInstance().getGameDir().resolve("voice-recordings");
        Files.createDirectories(folder);
        Path output = folder.resolve("voicechat-" + LocalDateTime.now().format(FILE_TIME) + ".wav");
        recorder = new TimelineWavRecorder(output);
        recorder.start();
    }

    public static synchronized String stop() throws IOException {
        if (recorder == null || !recorder.isOpen()) {
            throw new IllegalStateException("No recording is active");
        }
        Path output = recorder.getOutput();
        recorder.close();
        recorder = null;
        return FabricLoader.getInstance().getGameDir().relativize(output).toString();
    }

    public static synchronized boolean isRecording() {
        return recorder != null && recorder.isOpen();
    }

    public static void captureMicrophone(short[] audio) {
        TimelineWavRecorder current = current();
        if (current != null) current.addFrame(audio);
    }

    public static void captureReceivedVoice(short[] audio) {
        TimelineWavRecorder current = current();
        if (current != null) current.addFrame(audio);
    }

    private static synchronized TimelineWavRecorder current() {
        return recorder != null && recorder.isOpen() ? recorder : null;
    }
}
