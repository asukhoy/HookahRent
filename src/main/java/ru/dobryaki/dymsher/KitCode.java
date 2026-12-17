package ru.dobryaki.dymsher;

/** Damm checksum catches single-digit mistakes and adjacent transpositions. */
final class KitCode {
    private static final String[] TABLE = {
        "0317598642",
        "7092154863",
        "4206871359",
        "1750983426",
        "6123045978",
        "3674209581",
        "5869720134",
        "8945362017",
        "9438617205",
        "2581436790"
    };

    static void validate(String value) {
        Store.check(value != null && value.matches("KIT-[0-9]{4}"));
        int state = 0;
        for (int i = 4; i < 8; i++) state = TABLE[state].charAt(value.charAt(i) - '0') - '0';
        Store.check(state == 0);
    }
}
