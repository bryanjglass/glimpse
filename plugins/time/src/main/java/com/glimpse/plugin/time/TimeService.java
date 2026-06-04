package com.glimpse.plugin.time;

import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Supplies the server's current time. Shows a second, independent plugin
 * contributing its own backend.
 */
public class TimeService {

    public ServerTime now() {
        ZonedDateTime now = ZonedDateTime.now();
        return new ServerTime(
                now.toInstant().toString(),
                ZoneId.systemDefault().getId(),
                now.toInstant().toEpochMilli());
    }

    public record ServerTime(String iso, String zone, long epochMillis) {
    }
}
