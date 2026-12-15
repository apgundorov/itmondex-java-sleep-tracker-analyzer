package sleep;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static sleep.SleepAnalysis.*;

public final class SleepTrackerApp {
    private static final List<SleepAnalysis<?>> ANALYSES =
            List.of(COUNT, MIN, MAX, AVERAGE, BAD, SLEEPLESS, TYPE);

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Укажите один аргумент — путь к файлу сна.");
            System.exit(2);
        }
        try {
            List<SleepingSession> sessions = SleepLog.read(Path.of(args[0]));
            if (sessions.isEmpty()) {
                System.out.println("В файле нет записей о сне.");
                return;
            }
            ANALYSES.forEach(analysis -> {
                Object result = analysis.apply(sessions);
                String format = result instanceof Double ? "%s: %.2f%n" : "%s: %s%n";
                System.out.printf(format, analysis.description(), result);
            });
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Ошибка чтения журнала сна — " + e.getMessage());
            System.exit(1);
        }
    }
}
