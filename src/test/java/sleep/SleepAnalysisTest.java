package sleep;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static sleep.SleepAnalysis.*;
import static sleep.SleepingSession.Quality.GOOD;

class SleepAnalysisTest {
    private static final LocalDateTime BASE = LocalDateTime.of(2025, 12, 31, 0, 0);

    private static SleepingSession session(int start, int end) {
        return new SleepingSession(BASE.plusHours(start), BASE.plusHours(end), GOOD);
    }

    private final List<SleepingSession> sample = List.of(session(14, 15),
            new SleepingSession(BASE.plusHours(23), BASE.plusHours(31).plusMinutes(1), SleepingSession.Quality.BAD));

    @Test void countsSessions() { assertEquals(2, COUNT.apply(sample)); }
    @Test void countsEmptyList() { assertEquals(0, COUNT.apply(List.of())); }
    @Test void shortestIncludesNap() { assertEquals(60L, MIN.apply(sample)); }
    @Test void shortestSingle() { assertEquals(180L, MIN.apply(List.of(session(2, 5)))); }
    @Test void longestAcrossYear() { assertEquals(481L, MAX.apply(sample)); }
    @Test void longestSingle() { assertEquals(120L, MAX.apply(List.of(session(2, 4)))); }
    @Test void fractionalMean() { assertEquals(270.5, AVERAGE.apply(sample)); }
    @Test void singleMean() { assertEquals(60.0, AVERAGE.apply(List.of(session(2, 3)))); }
    @Test void badSleep() { assertEquals(1L, SleepAnalysis.BAD.apply(sample)); }
    @Test void noBadSleep() { assertEquals(0L, SleepAnalysis.BAD.apply(List.of(session(2, 3)))); }

    @ParameterizedTest
    @CsvSource({"23,32,0", "19,29,0", "1,10,0", "2,5,0", "17,23,1", "7,11,1",
            "6,7,1", "22,24,1", "0,6,0", "12,31,0", "11,31,1", "23,56,0"})
    void nightBoundaries(int start, int end, long expected) {
        assertEquals(expected, SLEEPLESS.apply(List.of(session(start, end))));
    }

    @Test void includesMissingDatesAcrossMonths() {
        assertEquals(31L, SLEEPLESS.apply(List.of(session(23, 31), session(23 + 32 * 24, 31 + 32 * 24))));
    }

    @Test void combinesFragmentsBeforeClassification() {
        List<SleepingSession> sessions = List.of(session(21, 25), session(27, 34));
        assertEquals(Chronotype.PIGEON, TYPE.apply(sessions));
    }

    @Test void splitNightCountsOnce() {
        List<SleepingSession> sessions = List.of(session(21, 25), session(27, 30), session(72, 82));
        assertEquals(1L, SLEEPLESS.apply(sessions));
        assertEquals(Chronotype.PIGEON, TYPE.apply(sessions));
    }

    @ParameterizedTest
    @CsvSource({"1,10,OWL", "21,30,LARK", "22,30,PIGEON", "21,31,PIGEON",
            "23,34,PIGEON", "0,9,PIGEON", "2,5,PIGEON", "14,16,PIGEON"})
    void classifiesNight(int start, int end, Chronotype expected) {
        assertEquals(expected, TYPE.apply(List.of(session(start, end))));
    }

    @Test void ignoresNapsAndMissingNights() {
        assertEquals(Chronotype.OWL, TYPE.apply(List.of(session(1, 10), session(14, 15),
                session(38, 40), session(73, 82), session(93, 102))));
    }

    @Test void readsLog(@TempDir Path dir) throws IOException {
        Path file = Files.writeString(dir.resolve("log"), "\n31.12.25 23:00;01.01.26 07:01;BAD \n");
        assertEquals(List.of(sample.get(1)), SleepLog.read(file));
    }

    @ParameterizedTest
    @ValueSource(strings = {"31.02.25 00:00;01.03.25 06:00;GOOD", "x;y",
            "01.03.25 01:00;01.03.25 00:00;BAD", "01.03.25 01:00;01.03.25 02:00;UNKNOWN"})
    void reportsLineNumber(String invalid, @TempDir Path dir) throws IOException {
        Path file = Files.writeString(dir.resolve("log"), "\n" + invalid);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> SleepLog.read(file));
        assertTrue(error.getMessage().contains("Строка 2"));
    }
}
