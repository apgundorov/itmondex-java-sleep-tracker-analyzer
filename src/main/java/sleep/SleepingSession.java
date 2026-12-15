package sleep;

import java.time.Duration;
import java.time.LocalDateTime;

record SleepingSession(LocalDateTime start, LocalDateTime end, Quality quality) {
    enum Quality { GOOD, NORMAL, BAD }

    SleepingSession {
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("Пробуждение должно быть позже засыпания");
        }
    }

    long minutes() {
        return Duration.between(start, end).toMinutes();
    }
}
