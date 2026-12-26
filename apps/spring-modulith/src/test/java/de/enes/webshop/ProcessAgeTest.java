package de.enes.webshop;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.management.ManagementFactory;
import org.junit.jupiter.api.Test;

class ProcessAgeTest {

    @Test
    void isSlightlyLongerThanTheUptimeOfTheJvm() {
        long jvmUptime = ManagementFactory.getRuntimeMXBean().getUptime();

        long age = ProcessAge.now().toMillis();

        // the process starts shortly before the JVM counts its uptime; 20 ms for rounding
        assertThat(age).isBetween(jvmUptime - 20, jvmUptime + 1000);
    }
}
