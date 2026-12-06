package fun.bloodysmp.recoder.recording;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Writes the microphone and received-player PCM streams to one mono WAV file.
 *
 * Voice-chat callbacks only copy a frame into a bounded queue. The background
 * writer performs mixing and disk I/O, keeping file operations off the audio
 * callback threads.
 */
public final class TimelineWavRecorder implements AutoCloseable {
    private static final int SAMPLE_RATE = 48_000;
    private static final int FRAME_SAMPLES = 960;
    private static final long FRAME_NANOS = 20_000_000L;
    private static final long REORDER_FRAMES = 3L;
    private static final int QUEUE_CAPACITY = 512;

    private final Path output;
    private final RandomAccessFile file;
    private final LinkedBlockingQueue<AudioChunk> queue =
            new LinkedBlockingQueue<>(QUEUE_CAPACITY);
    private final long startedAt = System.nanoTime();

    private volatile boolean accepting = true;
    private volatile IOException writerFailure;
    private volatile long droppedChunks;
    private Thread writerThread;

    private long dataBytes;

    public TimelineWavRecorder(Path output) throws IOException {
        this.output = output;
        this.file = new RandomAccessFile(output.toFile(), "rw");
        this.file.setLength(0);
        writeHeader(0);
    }

    public synchronized void start() {
        if (writerThread != null) {
            throw new IllegalStateException("Recorder writer already started");
        }
        writerThread = new Thread(this::writerLoop, "Recoder-WAV-Writer");
        writerThread.setDaemon(true);
        writerThread.start();
    }

    public Path getOutput() {
        return output;
    }

    public boolean isOpen() {
        return accepting && writerFailure == null;
    }

    public long getDroppedChunks() {
        return droppedChunks;
    }

    /**
     * Called from Simple Voice Chat event threads. Never performs disk I/O.
     */
    public void addFrame(short[] samples) {
        if (!accepting || samples == null || samples.length == 0) {
            return;
        }

        AudioChunk chunk = new AudioChunk(System.nanoTime(), samples.clone());
        if (!queue.offer(chunk)) {
            droppedChunks++;
        }
    }

    private void writerLoop() {
        Map<Long, short[]> pending = new TreeMap<>();
        long nextFrame = 0;
        long maxFrame = -1;

        try {
            while (accepting || !queue.isEmpty()) {
                AudioChunk chunk = queue.poll(20, TimeUnit.MILLISECONDS);
                if (chunk != null) {
                    long firstFrame = Math.max(0L,
                            (chunk.timestampNanos - startedAt) / FRAME_NANOS);

                    for (int offset = 0; offset < chunk.samples.length; offset += FRAME_SAMPLES) {
                        long frameIndex = firstFrame + (offset / FRAME_SAMPLES);
                        if (frameIndex < nextFrame) {
                            continue; // Too late for the already-written timeline.
                        }

                        short[] destination = pending.computeIfAbsent(
                                frameIndex, ignored -> new short[FRAME_SAMPLES]);
                        int count = Math.min(FRAME_SAMPLES, chunk.samples.length - offset);

                        for (int i = 0; i < count; i++) {
                            int mixed = destination[i] + chunk.samples[offset + i];
                            destination[i] = (short) Math.max(
                                    Short.MIN_VALUE, Math.min(Short.MAX_VALUE, mixed));
                        }
                        maxFrame = Math.max(maxFrame, frameIndex);
                    }
                }

                long wallClockFrame = Math.max(0L,
                        (System.nanoTime() - startedAt) / FRAME_NANOS);
                long watermark = Math.max(maxFrame, wallClockFrame) - REORDER_FRAMES;
                nextFrame = flushBefore(pending, nextFrame, watermark);
            }

            nextFrame = flushBefore(pending, nextFrame, maxFrame + 1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            writerFailure = new IOException("WAV writer was interrupted", e);
        } catch (IOException e) {
            writerFailure = e;
        } catch (RuntimeException e) {
            writerFailure = new IOException("Unexpected WAV writer failure", e);
        }
    }

    private long flushBefore(Map<Long, short[]> pending, long nextFrame,
                             long exclusiveFrame) throws IOException {
        while (nextFrame < exclusiveFrame) {
            short[] frame = pending.remove(nextFrame);
            writePcm(frame == null ? new short[FRAME_SAMPLES] : frame);
            nextFrame++;
        }
        return nextFrame;
    }

    private void writePcm(short[] samples) throws IOException {
        for (short sample : samples) {
            file.write(sample & 0xFF);
            file.write((sample >>> 8) & 0xFF);
        }
        dataBytes += samples.length * 2L;
        if (dataBytes > 0xFFFFFFFFL - 36L) {
            throw new IOException("Recording exceeded the WAV 4 GiB size limit");
        }
    }

    private void writeHeader(long pcmBytes) throws IOException {
        file.seek(0);
        file.writeBytes("RIFF");
        writeIntLE((int) (36 + pcmBytes));
        file.writeBytes("WAVE");
        file.writeBytes("fmt ");
        writeIntLE(16);
        writeShortLE(1); // PCM
        writeShortLE(1); // Mono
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
        if (!accepting && writerThread == null) {
            return;
        }

        accepting = false;
        Thread thread = writerThread;
        if (thread != null) {
            try {
                thread.join(10_000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted while closing recording", e);
            }
            if (thread.isAlive()) {
                thread.interrupt();
                throw new IOException("WAV writer did not stop in time");
            }
        }

        try {
            if (writerFailure != null) {
                throw new IOException("Could not finish WAV recording", writerFailure);
            }
            writeHeader(dataBytes);
            file.getFD().sync();
        } finally {
            file.close();
            writerThread = null;
        }
    }

    private record AudioChunk(long timestampNanos, short[] samples) {
    }
}
