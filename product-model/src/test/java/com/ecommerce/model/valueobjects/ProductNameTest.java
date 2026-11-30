package com.ecommerce.model.valueobjects;
import com.ecommerce.model.exception.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
public class ProductNameTest {
    @Test
    void givenName_whenCreateProductName_thenKeepsValue() {
        // when
        ProductName name = new ProductName("Laptop Pro 14");

        // then
        assertThat(name.value()).isEqualTo("Laptop Pro 14");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void givenBlankName_whenCreateProductName_thenThrowsInvalidValue(String input) {
        // when
        Throwable thrown = catchThrowable(() -> new ProductName(input));

        // then
        assertThat(thrown).isInstanceOf(InvalidValueException.class);
    }
}
