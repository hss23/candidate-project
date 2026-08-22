package com.example.inventorymngt.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Arrays;
import java.util.stream.Collectors;

// The fixed set of product groupings from the functional spec.
//
// The API speaks the spec labels ("Home & Garden") while the database stores the constant name,
// so the two Jackson hooks below translate in each direction.
public enum Category {

    ELECTRONICS("Electronics"),
    CLOTHING("Clothing"),
    HOME_AND_GARDEN("Home & Garden"),
    SPORTS("Sports"),
    BOOKS("Books"),
    OTHER("Other");

    private final String label;

    Category(String label) {
        this.label = label;
    }

    @JsonValue
    public String getLabel() {
        return label;
    }

    @JsonCreator
    public static Category fromLabel(String value) {
        return Arrays.stream(values())
                .filter(category -> category.label.equalsIgnoreCase(value)
                        || category.name().equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown category '" + value + "'. Valid categories are: " + labels()));
    }

    public static String labels() {
        return Arrays.stream(values())
                .map(Category::getLabel)
                .collect(Collectors.joining(", "));
    }
}
