package de.enes.webshop;

import org.springframework.modulith.core.ApplicationModuleDetectionStrategy;
import org.springframework.modulith.core.ApplicationModuleInformation;
import org.springframework.modulith.core.JavaPackage;
import org.springframework.modulith.core.NamedInterfaces;
import java.util.stream.Stream;

/**
 * How Spring Modulith finds the modules and their public API.
 *
 * <p>Every direct sub-package of {@code de.enes.webshop} is a module. Other modules may use its base
 * package and the layers {@code model} and {@code service} of the framework-free domain modules.
 * Everything else ({@code port}, {@code persistence}, {@code web}, …) is internal to the module.
 *
 * <p>The domain modules must not depend on Spring, so they cannot declare these named interfaces
 * with {@code @NamedInterface} themselves; this strategy does it for them. Activated via
 * {@code spring.modulith.detection-strategy} in {@code application.yaml}.
 */
public class LayeredModuleDetection implements ApplicationModuleDetectionStrategy {

    /** The layers of a domain module that other modules may use. */
    static final String[] PUBLIC_LAYERS = {"model", "service"};

    @Override
    public Stream<JavaPackage> getModuleBasePackages(final JavaPackage basePackage) {
        return ApplicationModuleDetectionStrategy.directSubPackage().getModuleBasePackages(basePackage);
    }

    @Override
    public NamedInterfaces detectNamedInterfaces(final JavaPackage basePackage,
                                                 final ApplicationModuleInformation information) {
        return NamedInterfaces.of(basePackage, information)
                .and(NamedInterfaces.builder(basePackage).matching(PUBLIC_LAYERS).build());
    }
}
