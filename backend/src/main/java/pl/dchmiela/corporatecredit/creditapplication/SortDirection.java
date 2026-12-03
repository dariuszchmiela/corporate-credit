package pl.dchmiela.corporatecredit.creditapplication;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public enum SortDirection {
    ASC,
    DESC;

    public static Optional<SortDirection> fromValue(String value) {
        return Arrays.stream(values())
                .filter(direction -> direction.name().equals(value.toUpperCase(Locale.ROOT)))
                .findFirst();
    }
}
