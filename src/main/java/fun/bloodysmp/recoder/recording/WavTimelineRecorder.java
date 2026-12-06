package fun.bloodysmp.recoder.recording;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Timeline WAV writer. Audio callbacks enqueue copied PCM frames; a worker
 * combines frames with matching 20 ms timestamps and performs all file I/O.
 */
final class WavTimelineRecorder implements AutoCloseable {
    private static final int RATE = 48_000;
    private static final int SAMPLES_PER_FRAME = 960;
    private static final long FRAME_NS = 20_000_000L;

    private final Path output;
    private final RandomAccessFile file;
    private final LinkedBlockingQueue<Chunk> queue = new LinkedBlockingQueue<>(512);
    private final long startedAt = System.nanoTime();

    private volatile boolean accepting = true;
    private volatile IOException failure;
    private Thread writer;
    private long dataBytes;

    WavTimelineRecorder(Path output) throws IOException {
        this.output = output;
        file = new RandomAccessFile(output.toFile(), "rw");
        file.setLength(0);
        writeHeader(0);
    }

    Path output() {
        return output;
    }

    synchronized void start() {
        if (writer != null) throw new IllegalStateException("Writer already started");
        writer = new Thread(this::writeLoop, "Recoder-WAV");
        writer.setDaemon(true);
        writer.start();
    }

    boolean isRecording() {
        return accepting && failure == null;
    }

    void add(short[] audio) {
        if (!accepting || audio == null || audio.length == 0) return;
        if (!queue.offer(new Chunk(System.nanoTime(), audio.clone()))) {
            // Do not block the voice-chat audio callback if storage is too slow.
        }
    }

    private void writeLoop() {
        Map<Long, short[]> frames = new TreeMap<>();
        long nextFrame = 0;
        long newestFrame = -1;

        try {
            while (accepting || !queue.isEmpty()) {
                Chunk chunk = queue.poll(25, TimeUnit.MILLISECONDS);
                if (chunk != null) {
                    long base = Math.max(0L, (chunk.timeNanos - startedAt) / FRAME_NS);
                    for (int offset = 0; offset < chunk.samples.length; offset += SAMPLES_PER_FRAME) {
                        long index = base + offset / SAMPLES_PER_FRAME;
                        if (index < nextFrame) continue;
                        short[] target = frames.computeIfAbsent(index,
                            ignored -> new short[SAMPLES_PER_FRAME]);
                        int count = Math.min(SAMPLES_PER_FRAME, chunk.samples.length - offset);
                        for (int i = 0; i < count; i++) {
                            int mixed = target[i] + chunk.samples[offset + i];
                            target[i] = (short) Math.max(Short.MIN_VALUE,
                                Math.min(Short.MAX_VALUE, mixed));
                        }
                        newestFrame = Math.max(newestFrame, index);
                    }
                }

                long safeThrough = Math.max(newestFrame,
                    (System.nanoTime() - startedAt) / FRAME_NS) - 3;
                while (nextFrame < safeThrough) {
                    writeFrame(frames.remove(nextFrame));
                    nextFrame++;
                }
            }

            while (nextFrame <= newestFrame) {
                writeFrame(frames.remove(nextFrame));
                nextFrame++;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            failure = new IOException("WAV writer interrupted", e);
        } catch (IOException e) {
            failure = e;
        } catch (RuntimeException e) {
            failure = new IOException("WAV writer failed", e);
        }
    }

    private void writeFrame(short[] samples) throws IOException {
        if (samples == null) samples = new short[SAMPLES_PER_FRAME];
        for (short sample : samples) {
            file.write(sample & 0xff);
            file.write((sample >>> 8) & 0xff);
        }
        dataBytes += samples.length * 2L;
        if (dataBytes > 0xFFFFFFFFL - 36L) {
            throw new IOException("WAV file reached the 4 GiB format limit");
        }
    }

    private void writeHeader(long bytes) throws IOException {
        file.seek(0);
        file.writeBytes("RIFF");
        writeInt((int) (36 + bytes));
        file.writeBytes("WAVEfmt ");
        writeInt(16);
        writeShort(1);
        writeShort(1);
        writeInt(RATE);
        writeInt(RATE * 2);
        writeShort(2);
        writeShort(16);
        file.writeBytes("data");
        writeInt((int) bytes);
    }

    private void writeInt(int value) throws IOException {
        file.write(value & 255);
        file.write((value >>> 8) & 255);
        file.write((value >>> 16) & 255);
        file.write((value >>> 24) & 255);
    }

    private void writeShort(int value) throws IOException {
        file.write(value & 255);
        file.write((value >>> 8) & 255);
    }

    @Override
    public synchronized void close() throws IOException {
        accepting = false;
        if (writer != null) {
            try {
                writer.join(10_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted while stopping recorder", e);
            }
            if (writer.isAlive()) {
                writer.interrupt();
                throw new IOException("WAV writer did not stop");
            }
        }

        try {
            if (failure != null) throw new IOException("Recording could not be finalized", failure);
            writeHeader(dataBytes);
            file.getFD().sync();
        } finally {
            file.close();
            writer = null;
        }
    }

    private record Chunk(long timeNanos, short[] samples) {}
}
