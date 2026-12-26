package de.enes.webshop;

import java.util.UUID;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;

/**
 * Types that are only used by reflection and that neither Spring's AOT processing nor the metadata
 * of the libraries register for the native image (V2). No effect on the JVM (V1).
 */
@Configuration(proxyBeanMethods = false)
@ImportRuntimeHints(NativeHints.Registrar.class)
class NativeHints {

    static class Registrar implements RuntimeHintsRegistrar {

        @Override
        public void registerHints(final RuntimeHints hints, final ClassLoader classLoader) {
            // Hibernate creates an array of the id type to load several entities at once
            hints.reflection().registerType(UUID[].class);
        }
    }
}
