import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.AsynchronousFileChannel;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.concurrent.Future;

public class Main {
    private static void syncCopy(Path from, Path to) throws IOException {

        try (FileChannel source = FileChannel.open(from, StandardOpenOption.READ);
             FileChannel target = FileChannel.open(
                     to,
                     StandardOpenOption.CREATE,
                     StandardOpenOption.WRITE,
                     StandardOpenOption.TRUNCATE_EXISTING)) {

            ByteBuffer buffer = ByteBuffer.allocateDirect(4096);

            while (source.read(buffer) > 0) {
                buffer.flip();
                target.write(buffer);
                buffer.clear();
            }
        }
    }

    private static void asyncCopy(Path from, Path to) throws Exception {

        try (AsynchronousFileChannel source =
                     AsynchronousFileChannel.open(from, StandardOpenOption.READ);
             AsynchronousFileChannel target =
                     AsynchronousFileChannel.open(
                             to,
                             StandardOpenOption.CREATE,
                             StandardOpenOption.WRITE,
                             StandardOpenOption.TRUNCATE_EXISTING)) {

            ByteBuffer buffer = ByteBuffer.allocateDirect(4096);
            long position = 0;

            while (true) {
                Future<Integer> readResult = source.read(buffer, position);
                int readBytes = readResult.get();

                if (readBytes <= 0) break;

                buffer.flip();
                Future<Integer> writeResult = target.write(buffer, position);
                writeResult.get();

                buffer.clear();
                position += readBytes;
            }
        }
    }

    public static void main(String[] args) {

        Path fileA = Paths.get("dataA.txt");
        Path fileB = Paths.get("dataB.txt");

        if (!Files.exists(fileA) || !Files.exists(fileB)) {
            System.out.println("Создайте файлы dataA.txt и dataB.txt в папке проекта.");
            return;
        }

        try {
            long start = System.nanoTime();
            syncCopy(fileA, Paths.get("dataA_sync.txt"));
            syncCopy(fileB, Paths.get("dataB_sync.txt"));
            System.out.println("Синхронное копирование: " +
                    (System.nanoTime() - start) / 1_000_000 + " мс");

            start = System.nanoTime();
            asyncCopy(fileA, Paths.get("dataA_async.txt"));
            asyncCopy(fileB, Paths.get("dataB_async.txt"));
            System.out.println("Асинхронное копирование: " +
                    (System.nanoTime() - start) / 1_000_000 + " мс");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
