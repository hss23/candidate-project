package com.example.inventorymngt.entity;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The API speaks the labels from the spec while the database stores the constant name, so the
 * translation in both directions is worth pinning down.
 */
class CategoryTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @ParameterizedTest
    @CsvSource({
            "ELECTRONICS,Electronics",
            "CLOTHING,Clothing",
            "HOME_AND_GARDEN,Home & Garden",
            "SPORTS,Sports",
            "BOOKS,Books",
            "OTHER,Other",
    })
    @DisplayName("serialises to the spec label")
    void serialisesToLabel(Category category, String label) throws Exception {
        assertThat(objectMapper.writeValueAsString(category)).isEqualTo("\"" + label + "\"");
    }

    @Test
    @DisplayName("deserialises from the spec label, including the ampersand case")
    void deserialisesFromLabel() throws Exception {
        assertThat(objectMapper.readValue("\"Home & Garden\"", Category.class))
                .isEqualTo(Category.HOME_AND_GARDEN);
    }

    @Test
    @DisplayName("also accepts the constant name, so stored values round trip")
    void deserialisesFromConstantName() throws Exception {
        assertThat(objectMapper.readValue("\"HOME_AND_GARDEN\"", Category.class))
                .isEqualTo(Category.HOME_AND_GARDEN);
    }

    @Test
    @DisplayName("matching ignores case")
    void deserialisationIgnoresCase() throws Exception {
        assertThat(objectMapper.readValue("\"sports\"", Category.class)).isEqualTo(Category.SPORTS);
    }

    @Test
    @DisplayName("an unknown value is rejected with the list of valid categories")
    void rejectsUnknownValue() {
        assertThatThrownBy(() -> objectMapper.readValue("\"Nope\"", Category.class))
                .hasMessageContaining("Unknown category")
                .hasMessageContaining("Home & Garden");
    }

    @Test
    @DisplayName("exposes exactly the six categories from the spec")
    void hasExactlySixCategories() {
        assertThat(Category.values()).hasSize(6);
        assertThat(Category.labels())
                .isEqualTo("Electronics, Clothing, Home & Garden, Sports, Books, Other");
    }
}
