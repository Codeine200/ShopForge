package com.shopforge.catalog.util;

import com.ibm.icu.text.Transliterator;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class SlugGenerator {

    private static final Transliterator TRANSLITERATOR =
            Transliterator.getInstance("Any-Latin; Latin-ASCII");

    public String generate(String value) {
        String transliterated = TRANSLITERATOR.transliterate(value);

        return transliterated
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }
}