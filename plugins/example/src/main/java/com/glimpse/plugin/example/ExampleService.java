package com.glimpse.plugin.example;

import java.time.Instant;

/**
 * A trivial domain service the plugin contributes. In a real plugin this is
 * where the interesting backend logic lives.
 */
public class ExampleService {

    public Greeting greet() {
        return new Greeting("Hello from the example plugin!", Instant.now());
    }

    public record Greeting(String message, Instant timestamp) {
    }
}
