package de.enes.webshop;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

/**
 * Time since the operating system started this process (JVM or native image).
 *
 * <p>On Linux, {@link ProcessHandle.Info#startInstant()} is wrong by up to one second, because it adds
 * the start of the process to a boot time in whole seconds. That is more than a native image needs
 * to start, so the value is read from {@code /proc} here (precision 10 ms). The class is the same in both variants.
 */
final class ProcessAge {

    private static final Path UPTIME = Path.of("/proc/uptime");
    private static final Path STAT = Path.of("/proc/self/stat");
    /** Clock ticks of {@code /proc/self/stat}: 100 per second on x86-64 and ARM64. */
    private static final long MILLIS_PER_TICK = 10;
    /** Position of "starttime" (field 22) after the process name, which may itself contain spaces. */
    private static final int START_TIME = 19;

    private ProcessAge() {
    }

    static Duration now() {
        if (!Files.isReadable(UPTIME) || !Files.isReadable(STAT)) {    // e.g. macOS
            return Duration.between(ProcessHandle.current().info().startInstant().orElseThrow(), Instant.now());
        }
        try {
            double uptimeSeconds = Double.parseDouble(Files.readString(UPTIME).split(" ")[0]);
            String stat = Files.readString(STAT);
            long startTicks = Long.parseLong(stat.substring(stat.lastIndexOf(')') + 2).split(" ")[START_TIME]);
            return Duration.ofMillis(Math.round(uptimeSeconds * 1000) - startTicks * MILLIS_PER_TICK);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
