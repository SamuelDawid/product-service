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
public class VatRateTest {
    private static final VatRate VAT_23 = VatRate.of("0.23");

    @Test
    void givenRate_whenCreateVatRate_thenScalesToFourDecimalPlaces() {
        // when
        VatRate rate = new VatRate(new BigDecimal("0.23"));

        // then
        assertThat(rate.value()).isEqualTo(new BigDecimal("0.2300"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "1"})
    void givenBoundaryRate_whenCreateVatRate_thenIsAccepted(BigDecimal input) {
        // when
        Throwable thrown = catchThrowable(() -> new VatRate(input));

        // then
        assertThat(thrown).isNull();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"-0.01", "1.01", "23"})
    void givenRateOutsideZeroToOne_whenCreateVatRate_thenThrowsInvalidValue(BigDecimal input) {
        // when
        Throwable thrown = catchThrowable(() -> new VatRate(input));

        // then
        assertThat(thrown).isInstanceOf(InvalidValueException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "100.00, 123.00",
            "81.30,  100.00",
            "0.00,   0.00"
    })
    void givenNetPrice_whenGrossOf_thenAddsVatAndRounds(BigDecimal net, BigDecimal expectedGross) {
        // when
        Price gross = VAT_23.grossOf(new Price(net));

        // then
        assertThat(gross.value()).isEqualByComparingTo(expectedGross);
    }

    @ParameterizedTest
    @CsvSource({
            "100.00,  81.30",
            "4999.99, 4065.03",
            "123.00,  100.00"
    })
    void givenGrossPrice_whenNetOf_thenDividesByOnePlusRateAndRounds(BigDecimal gross, BigDecimal expectedNet) {
        // when
        Price net = VAT_23.netOf(new Price(gross));

        // then
        assertThat(net.value()).isEqualByComparingTo(expectedNet);
    }
}
