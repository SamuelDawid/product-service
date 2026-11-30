package com.ecommerce.model.valueobjects;

import com.ecommerce.model.exception.InvalidValueException;

public record ProductId(Long value) {
    public ProductId {
        if (value == null || value <= 0) {
            throw new InvalidValueException("Product id must be positive");
        }
    }
}
