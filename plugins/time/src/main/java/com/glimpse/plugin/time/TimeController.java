package com.glimpse.plugin.time;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints contributed by the time plugin. The plugin's frontend
 * (bundled in the same JAR) calls {@code /api/time/now} to sync its clock.
 */
@RestController
@RequestMapping("/api/time")
public class TimeController {

    private final TimeService service;

    public TimeController(TimeService service) {
        this.service = service;
    }

    @GetMapping("/now")
    public TimeService.ServerTime now() {
        return service.now();
    }
}
