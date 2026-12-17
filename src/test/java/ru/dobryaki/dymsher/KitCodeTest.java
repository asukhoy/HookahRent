package ru.dobryaki.dymsher;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import ru.dobryaki.dymsher.shared.api.ApiException;

/** SR-DS-23 · T-13. Unit test of the Damm check without Spring and without a database. */
@DisplayName("SR-DS-23 · контрольная цифра кода набора")
class KitCodeTest {

    static boolean accepted(String code) {
        try {
            KitCode.validate(code);
            return true;
        } catch (ApiException e) {
            assertEquals(400, e.status().value());
            return false;
        }
    }

    @Test
    @DisplayName("эталонная таблица теста — латинский квадрат с нулевой диагональю")
    void oracleTableIsAQuasigroup() {
        for (int i = 0; i < 10; i++) {
            var row = new java.util.HashSet<Integer>();
            var column = new java.util.HashSet<Integer>();
            for (int j = 0; j < 10; j++) {
                row.add(ApiTestBase.DAMM[i][j]);
                column.add(ApiTestBase.DAMM[j][i]);
            }
            assertEquals(10, row.size(), "row " + i);
            assertEquals(10, column.size(), "column " + i);
            assertEquals(0, ApiTestBase.DAMM[i][i]);
        }
    }

    @Test
    @DisplayName("из десяти вариантов последней цифры принимается ровно один")
    void exactlyOneCheckDigitPerBody() {
        for (int body = 0; body < 1000; body++) {
            String valid = ApiTestBase.kitCode(body);
            int accepted = 0;
            for (int digit = 0; digit < 10; digit++)
                if (accepted(valid.substring(0, 7) + digit)) accepted++;
            assertEquals(1, accepted, valid);
            assertTrue(accepted(valid), valid);
        }
        assertTrue(accepted("KIT-0013"));
        assertFalse(accepted("KIT-0014"));
    }

    @Test
    @DisplayName("любая ошибка в одной цифре и любая перестановка соседних цифр обнаруживаются")
    void singleErrorsAndTranspositionsAreRejected() {
        int rejected = 0;
        for (int body = 0; body < 1000; body++) {
            char[] valid = ApiTestBase.kitCode(body).toCharArray();
            for (int i = 4; i < 8; i++) {
                for (char d = '0'; d <= '9'; d++) {
                    if (d == valid[i]) continue;
                    char[] typo = valid.clone();
                    typo[i] = d;
                    assertFalse(accepted(new String(typo)), new String(typo));
                    rejected++;
                }
                if (i < 7 && valid[i] != valid[i + 1]) {
                    char[] swapped = valid.clone();
                    swapped[i] = valid[i + 1];
                    swapped[i + 1] = valid[i];
                    assertFalse(accepted(new String(swapped)), new String(swapped));
                    rejected++;
                }
            }
        }
        assertTrue(rejected > 36000);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"KIT-001", "KIT-00133", "kit-0013", "KIT_0013", "KIT-0O13", " KIT-0013", "KIT-0013 ", "KIT-٠٠١٣", "KIT-+013"})
    @DisplayName("неверный формат отклоняется до вычисления")
    void malformedCodesAreRejected(String code) {
        assertFalse(accepted(code));
    }
}
