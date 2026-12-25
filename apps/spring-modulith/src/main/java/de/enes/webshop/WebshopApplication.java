package de.enes.webshop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Modular monolith variant of the webshop. Each direct sub-package is an application module
 * (see {@link LayeredModuleDetection}).
 */
@SpringBootApplication
@EnableAsync // event listeners between modules (@ApplicationModuleListener) run asynchronously
public class WebshopApplication {

    public static void main(String[] args) {
        SpringApplication.run(WebshopApplication.class, args);
    }
}
