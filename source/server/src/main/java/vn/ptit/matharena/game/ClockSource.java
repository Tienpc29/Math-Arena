package vn.ptit.matharena.game;

import java.time.Instant;
import org.springframework.stereotype.Component;

/** Wall time is for display/history. nanoTime is only for elapsed time and deadlines. */
@Component
public class ClockSource {
    public long nanoTime() { return System.nanoTime(); }
    public Instant instant() { return Instant.now(); }
}
