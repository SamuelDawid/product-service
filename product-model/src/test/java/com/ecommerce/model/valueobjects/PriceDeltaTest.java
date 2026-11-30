package com.ecommerce.model.valueobjects;
import com.ecommerce.model.exception.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

public class PriceDeltaTest {
    private static final VatRate VAT_23 = VatRate.of("0.23");

    @ParameterizedTest
    @CsvSource({
            "20.00,  16.26",
            "-20.00, -16.26",
            "0.00,   0.00"
    })
    void givenGrossDelta_whenFromGross_thenCalculatesNetWithSameSign(BigDecimal gross, BigDecimal expectedNet) {
        // when
        PriceDelta delta = PriceDelta.fromGross(gross, VAT_23);

        // then
        assertThat(delta.net()).isEqualByComparingTo(expectedNet);
        assertThat(delta.gross()).isEqualByComparingTo(gross);
    }

    @ParameterizedTest
    @CsvSource({
            "10.00,  -10.00",
            "20.00,  10.00",
            "-20.00, -10.00"
    })
    void givenInconsistentNetAndGross_whenCreate_thenThrowsInvalidValue(BigDecimal net, BigDecimal gross) {
        // when
        Throwable thrown = catchThrowable(() -> new PriceDelta(net, gross));

        // then
        assertThat(thrown).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void givenValuesWithMoreDecimals_whenCreate_thenRoundsToTwoDecimalPlaces() {
        // when
        PriceDelta delta = new PriceDelta(new BigDecimal("10.5"), new BigDecimal("12.915"));

        // then
        assertThat(delta.net()).isEqualTo(new BigDecimal("10.50"));
        assertThat(delta.gross()).isEqualTo(new BigDecimal("12.92"));
    }

    @Test
    void givenMissingGross_whenCreate_thenThrowsInvalidValue() {
        // when
        Throwable thrown = catchThrowable(() -> new PriceDelta(BigDecimal.ONE, null));

        // then
        assertThat(thrown).isInstanceOf(InvalidValueException.class);
    }
}
