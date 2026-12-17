package ru.dobryaki.dymsher;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.security.SecureRandom;
import java.util.*;

/**
 * SR-DS-09 · D-03, step 5 of the planned check. Unit test of the booking code generator: the
 * database lookup for an existing code is replaced by a stub, nothing else in Rentals runs.
 */
@DisplayName("SR-DS-09 · генератор кода брони")
class BookingCodeTest {
    static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";

    /** Answers "this code is taken" for the first {@code taken} lookups. */
    static final class StubStore extends Store {
        final int taken;
        int lookups;

        StubStore(int taken) {
            super(null);
            this.taken = taken;
        }

        @Override
        List<Map<String, Object>> list(String sql, Object... args) {
            assertTrue(sql.contains("booking_code") && sql.contains("status='BOOKED'"), sql);
            lookups++;
            return lookups <= taken ? List.of(Map.of("exists", 1)) : List.of();
        }
    }

    static String generate(Rentals rentals, long point) throws Exception {
        Method code = Rentals.class.getDeclaredMethod("code", long.class);
        code.setAccessible(true);
        return (String) code.invoke(rentals, point);
    }

    @Test
    @DisplayName("10 000 кодов: 6 символов алфавита без 0/1/I/O, равномерно, без повторов")
    void codesUseTheAlphabetUniformly() throws Exception {
        var rentals = new Rentals(new StubStore(0));
        var seen = new HashSet<String>();
        int[][] counts = new int[6][32];
        for (int i = 0; i < 10_000; i++) {
            String code = generate(rentals, 1);
            assertTrue(code.matches("[" + ALPHABET + "]{6}"), code);
            seen.add(code);
            for (int p = 0; p < 6; p++) counts[p][ALPHABET.indexOf(code.charAt(p))]++;
        }
        // 2^30 combinations: a repeat among 10 000 codes has probability below 5 %.
        assertTrue(seen.size() >= 9_998, "repeats: " + (10_000 - seen.size()));
        for (int p = 0; p < 6; p++)
            for (int s = 0; s < 32; s++)
                // Expected 312.5 per cell, standard deviation about 17.4; ±7σ.
                assertTrue(counts[p][s] > 190 && counts[p][s] < 435, "position " + p + " symbol " + ALPHABET.charAt(s) + ": " + counts[p][s]);
    }

    @Test
    @DisplayName("при совпадении с действующим кодом генерируется новый")
    void regeneratesOnCollision() throws Exception {
        var store = new StubStore(3);
        String code = generate(new Rentals(store), 42);
        assertEquals(4, store.lookups);
        assertEquals(6, code.length());
    }

    @Test
    @DisplayName("источник случайности — SecureRandom, код не зависит от точки")
    void usesSecureRandom() throws Exception {
        assertEquals(SecureRandom.class, Rentals.class.getDeclaredField("rng").getType());
        var rentals = new Rentals(new StubStore(0));
        assertNotEquals(generate(rentals, 7), generate(rentals, 7));
    }
}
