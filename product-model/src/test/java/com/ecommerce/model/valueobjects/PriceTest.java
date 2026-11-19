package com.ecommerce.model.valueobjects;

import com.ecommerce.model.exception.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class PriceTest {
    @ParameterizedTest
    @CsvSource({
            "10.5,   10.50",
            "10.005, 10.01",
            "10.004, 10.00",
            "0,      0.00"
    })
    void givenValue_whenCreatePrice_thenRoundsToTwoDecimalPlaces(BigDecimal input, BigDecimal expected) {
        // when
        Price price = new Price(input);

        // then
        assertThat(price.value()).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"-0.01", "-100"})
    void givenNullOrNegativeValue_whenCreatePrice_thenThrowsInvalidValue(BigDecimal input) {
        // when
        Throwable thrown = catchThrowable(() -> new Price(input));

        // then
        assertThat(thrown).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void givenSameAmountWithDifferentScale_whenCompare_thenPricesAreEqual() {
        // given
        Price withoutDecimals = new Price(new BigDecimal("10"));
        Price withDecimals = new Price(new BigDecimal("10.00"));

        // when
        boolean equal = withoutDecimals.equals(withDecimals);

        // then
        assertThat(equal).isTrue();
    }
}