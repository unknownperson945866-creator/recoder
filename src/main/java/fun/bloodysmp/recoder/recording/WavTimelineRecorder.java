package fun.bloodysmp.recoder.recording;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

final class WavTimelineRecorder implements AutoCloseable {
    private static final int RATE = 48_000;
    private static final int FRAME_SAMPLES = 960;
    private static final long FRAME_NANOS = 20_000_000L;
    private final Path output;
    private final RandomAccessFile file;
    private final LinkedBlockingQueue<Chunk> queue = new LinkedBlockingQueue<>(512);
    private final long epoch = System.nanoTime();
    private volatile boolean accepting = true;
    private volatile IOException failure;
    private Thread worker;
    private long dataBytes;

    WavTimelineRecorder(Path output) throws IOException {
        this.output = output;
        file = new RandomAccessFile(output.toFile(), "rw");
        file.setLength(0);
        writeHeader(0);
    }

    Path output() { return output; }

    synchronized void start() {
        if (worker != null) throw new IllegalStateException("Worker already started");
        worker = new Thread(this::writeLoop, "Recoder-WAV-Writer");
        worker.setDaemon(true);
        worker.start();
    }

    boolean isRecording() { return accepting && failure == null; }

    void add(short[] pcm) {
        if (!accepting || pcm == null || pcm.length == 0) return;
        queue.offer(new Chunk(System.nanoTime(), pcm.clone()));
    }

    private void writeLoop() {
        Map<Long, short[]> frames = new TreeMap<>();
        long next = 0;
        long newest = -1;
        try {
            while (accepting || !queue.isEmpty()) {
                Chunk chunk = queue.poll(30, TimeUnit.MILLISECONDS);
                if (chunk != null) {
                    long first = Math.max(0, (chunk.time - epoch) / FRAME_NANOS);
                    for (int offset = 0; offset < chunk.pcm.length; offset += FRAME_SAMPLES) {
                        long index = first + offset / FRAME_SAMPLES;
                        if (index < next) continue;
                        short[] frame = frames.computeIfAbsent(index, ignored -> new short[FRAME_SAMPLES]);
                        int count = Math.min(FRAME_SAMPLES, chunk.pcm.length - offset);
                        for (int i = 0; i < count; i++) {
                            int sum = frame[i] + chunk.pcm[offset + i];
                            frame[i] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, sum));
                        }
                        newest = Math.max(newest, index);
                    }
                }
                // Keep a short look-behind window so mic and received audio can mix.
                while (next < newest - 3) {
                    writeFrame(frames.remove(next));
                    next++;
                }
            }
            while (next <= newest) {
                writeFrame(frames.remove(next));
                next++;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            failure = new IOException("Writer interrupted", e);
        } catch (IOException | RuntimeException e) {
            failure = e instanceof IOException io ? io : new IOException("Writer failed", e);
        }
    }

    private void writeFrame(short[] samples) throws IOException {
        if (samples == null) samples = new short[FRAME_SAMPLES];
        for (short sample : samples) {
            file.write(sample & 0xff);
            file.write((sample >>> 8) & 0xff);
        }
        dataBytes += (long) samples.length * 2;
        if (dataBytes > 0xFFFFFFFFL - 36) throw new IOException("WAV 4 GiB limit reached");
    }

    private void writeHeader(long bytes) throws IOException {
        file.seek(0);
        file.writeBytes("RIFF"); writeInt((int) (36 + bytes));
        file.writeBytes("WAVEfmt "); writeInt(16);
        writeShort(1); writeShort(1); writeInt(RATE); writeInt(RATE * 2);
        writeShort(2); writeShort(16);
        file.writeBytes("data"); writeInt((int) bytes);
    }

    private void writeInt(int n) throws IOException {
        file.write(n & 255); file.write((n >>> 8) & 255);
        file.write((n >>> 16) & 255); file.write((n >>> 24) & 255);
    }
    private void writeShort(int n) throws IOException {
        file.write(n & 255); file.write((n >>> 8) & 255);
    }

    @Override
    public synchronized void close() throws IOException {
        accepting = false;
        if (worker != null) {
            try { worker.join(10_000); }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted stopping recorder", e);
            }
            if (worker.isAlive()) {
                worker.interrupt();
                throw new IOException("Writer did not stop");
            }
        }
        try {
            if (failure != null) throw new IOException("WAV finalization failed", failure);
            writeHeader(dataBytes);
            file.getFD().sync();
        } finally {
            file.close();
            worker = null;
        }
    }

    private record Chunk(long time, short[] pcm) {}
}
