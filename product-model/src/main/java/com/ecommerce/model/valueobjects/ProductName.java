package com.ecommerce.model.valueobjects;

import com.ecommerce.model.exception.InvalidValueException;

public record ProductName(String value) {
    public ProductName {
        if (value == null || value.isBlank()) {
            throw new InvalidValueException("Product name can not be null or blank");
        }
    }
}
