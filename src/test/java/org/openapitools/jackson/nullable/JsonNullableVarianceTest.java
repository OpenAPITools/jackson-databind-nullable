package org.openapitools.jackson.nullable;

import org.junit.jupiter.api.Test;

import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JsonNullableVarianceTest {

    @Test
    void filterAcceptsPredicateOfSupertype() {
        Predicate<Number> positive = number -> number.intValue() > 0;
        JsonNullable<Integer> value = JsonNullable.of(1);
        assertEquals(value, value.filter(positive));
        assertEquals(JsonNullable.undefined(), JsonNullable.of(-1).filter(positive));
    }

    @Test
    void mapAcceptsSupertypeInputAndSubtypeResult() {
        Function<Number, String> format = number -> number.toString();
        JsonNullable<CharSequence> result = JsonNullable.of(42).map(format);
        assertEquals(JsonNullable.of("42"), result);
    }
}
