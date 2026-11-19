package com.ecommerce.model.valueobjects;
import com.ecommerce.model.exception.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

public class ProductIdTest {
    @Test
    void givenPositiveId_whenCreateProductId_thenKeepsValue() {
        // when
        ProductId id = new ProductId(1L);

        // then
        assertThat(id.value()).isEqualTo(1L);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void givenNullOrNonPositiveId_whenCreateProductId_thenThrowsInvalidValue(Long input) {
        // when
        Throwable thrown = catchThrowable(() -> new ProductId(input));

        // then
        assertThat(thrown).isInstanceOf(InvalidValueException.class);
    }
}
