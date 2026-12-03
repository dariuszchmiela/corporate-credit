package pl.dchmiela.corporatecredit.creditapplication;

import java.util.Arrays;
import java.util.Optional;

public enum SortField {
    CREATED_AT("createdAt"),
    AMOUNT("amount");

    private final String property;

    SortField(String property) {
        this.property = property;
    }

    public String property() {
        return property;
    }

    public static Optional<SortField> fromProperty(String property) {
        return Arrays.stream(values())
                .filter(field -> field.property.equals(property))
                .findFirst();
    }
}
