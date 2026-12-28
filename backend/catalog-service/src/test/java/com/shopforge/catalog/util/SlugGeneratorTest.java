package com.shopforge.catalog.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SlugGeneratorTest {

    private SlugGenerator slugGenerator;

    @BeforeEach
    void setUp() {
        slugGenerator = new SlugGenerator();
    }

    @Test
    void shouldGenerateSlugFromEnglishText() {
        String result = slugGenerator.generate("Samsung Phone");

        assertEquals("samsung-phone", result);
    }

    @Test
    void shouldTransliterateCyrillicText() {
        String result = slugGenerator.generate("Телефон Samsung");

        assertEquals("telefon-samsung", result);
    }

    @Test
    void shouldReplaceSpecialCharacters() {
        String result = slugGenerator.generate("Samsung & Apple!");

        assertEquals("samsung-apple", result);
    }

    @Test
    void shouldRemoveLeadingAndTrailingHyphens() {
        String result = slugGenerator.generate("  Samsung Phone  ");

        assertEquals("samsung-phone", result);
    }
}