package fun.bloodysmp.recoder.recording;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class RecorderManager {
    private static final DateTimeFormatter FILE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private static TimelineWavRecorder recorder;

    private RecorderManager() {
    }

    public static synchronized void start() throws IOException {
        if (recorder != null) {
            if (recorder.isOpen()) {
                throw new IllegalStateException("Recording is already active");
            }
            // Close and release a previous recorder if its writer failed.
            recorder.close();
            recorder = null;
        }

        Path folder = FabricLoader.getInstance().getGameDir().resolve("voice-recordings");
        Files.createDirectories(folder);
        Path output = folder.resolve(
                "voicechat-" + LocalDateTime.now().format(FILE_TIME) + ".wav");

        TimelineWavRecorder next = new TimelineWavRecorder(output);
        try {
            next.start();
            recorder = next;
        } catch (RuntimeException e) {
            try {
                next.close();
            } catch (IOException closeError) {
                e.addSuppressed(closeError);
            }
            throw e;
        }
    }

    public static synchronized String stop() throws IOException {
        TimelineWavRecorder current = recorder;
        if (current == null) {
            throw new IllegalStateException("No recording is active");
        }

        recorder = null;
        Path output = current.getOutput();
        current.close();
        return FabricLoader.getInstance().getGameDir().relativize(output).toString();
    }

    public static synchronized boolean isRecording() {
        return recorder != null && recorder.isOpen();
    }

    public static synchronized long getDroppedChunks() {
        return recorder == null ? 0L : recorder.getDroppedChunks();
    }

    public static void captureMicrophone(short[] audio) {
        TimelineWavRecorder current = activeRecorder();
        if (current != null) {
            current.addFrame(audio);
        }
    }

    public static void captureReceivedVoice(short[] audio) {
        TimelineWavRecorder current = activeRecorder();
        if (current != null) {
            current.addFrame(audio);
        }
    }

    private static synchronized TimelineWavRecorder activeRecorder() {
        return recorder != null && recorder.isOpen() ? recorder : null;
    }
}
