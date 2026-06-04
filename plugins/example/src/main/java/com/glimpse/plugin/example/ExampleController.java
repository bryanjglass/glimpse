package com.glimpse.plugin.example;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints contributed by the example plugin. The plugin's frontend
 * module (bundled in the very same JAR) calls {@code /api/example/ping}.
 */
@RestController
@RequestMapping("/api/example")
public class ExampleController {

    private final ExampleService service;

    public ExampleController(ExampleService service) {
        this.service = service;
    }

    @GetMapping("/ping")
    public ExampleService.Greeting ping() {
        return service.greet();
    }
}
