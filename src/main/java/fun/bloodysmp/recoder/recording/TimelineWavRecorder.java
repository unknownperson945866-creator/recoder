package fun.bloodysmp.recoder.recording;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/**
 * Mixes microphone and received voice PCM frames onto one monotonic timeline.
 * Simple Voice Chat supplies signed 16-bit PCM. Frames are buffered briefly so
 * mic and remote-player chunks arriving on different threads can land in the
 * same 20 ms output frame.
 */
public final class TimelineWavRecorder implements AutoCloseable {
    private static final int SAMPLE_RATE = 48_000;
    private static final int FRAME_SAMPLES = 960;
    private static final long FRAME_NANOS = 20_000_000L;
    private static final long REORDER_FRAMES = 3L;

    private final Path output;
    private final RandomAccessFile file;
    private final TreeMap<Long, short[]> pending = new TreeMap<>();
    private final long startedAt = System.nanoTime();
    private long nextFrame;
    private long maxFrame = -1;
    private long dataBytes;
    private boolean open = true;

    public TimelineWavRecorder(Path output) throws IOException {
        this.output = output;
        this.file = new RandomAccessFile(output.toFile(), "rw");
        this.file.setLength(0);
        writeHeader(0);
    }

    public synchronized void start() {
        // Constructor opens the file and writes a placeholder WAV header.
    }

    public Path getOutput() {
        return output;
    }

    public synchronized boolean isOpen() {
        return open;
    }

    public synchronized void addFrame(short[] samples) {
        if (!open || samples == null || samples.length == 0) return;

        long frame = Math.max(0L, (System.nanoTime() - startedAt) / FRAME_NANOS);
        for (int offset = 0; offset < samples.length; offset += FRAME_SAMPLES) {
            long frameIndex = frame + (offset / FRAME_SAMPLES);
            short[] destination = pending.computeIfAbsent(frameIndex, ignored -> new short[FRAME_SAMPLES]);
            int count = Math.min(FRAME_SAMPLES, samples.length - offset);
            for (int i = 0; i < count; i++) {
                int mixed = destination[i] + samples[offset + i];
                destination[i] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, mixed));
            }
            maxFrame = Math.max(maxFrame, frameIndex);
        }

        flushBefore(Math.max(0L, maxFrame - REORDER_FRAMES));
    }

    private void flushBefore(long exclusiveFrame) {
        try {
            while (nextFrame < exclusiveFrame) {
                short[] frame = pending.remove(nextFrame);
                writePcm(frame == null ? new short[FRAME_SAMPLES] : frame);
                nextFrame++;
            }
        } catch (IOException e) {
            open = false;
            throw new IllegalStateException("Could not write WAV audio", e);
        }
    }

    private void writePcm(short[] samples) throws IOException {
        for (short sample : samples) {
            file.write(sample & 0xFF);
            file.write((sample >>> 8) & 0xFF);
        }
        dataBytes += samples.length * 2L;
    }

    private void writeHeader(long pcmBytes) throws IOException {
        file.seek(0);
        file.writeBytes("RIFF");
        writeIntLE((int) (36 + pcmBytes));
        file.writeBytes("WAVE");
        file.writeBytes("fmt ");
        writeIntLE(16);
        writeShortLE(1);
        writeShortLE(1);
        writeIntLE(SAMPLE_RATE);
        writeIntLE(SAMPLE_RATE * 2);
        writeShortLE(2);
        writeShortLE(16);
        file.writeBytes("data");
        writeIntLE((int) pcmBytes);
    }

    private void writeIntLE(int value) throws IOException {
        file.write(value & 0xFF);
        file.write((value >>> 8) & 0xFF);
        file.write((value >>> 16) & 0xFF);
        file.write((value >>> 24) & 0xFF);
    }

    private void writeShortLE(int value) throws IOException {
        file.write(value & 0xFF);
        file.write((value >>> 8) & 0xFF);
    }

    @Override
    public synchronized void close() throws IOException {
        if (!open) return;
        flushBefore(maxFrame + 1);
        writeHeader(dataBytes);
        file.getFD().sync();
        file.close();
        open = false;
    }
}
