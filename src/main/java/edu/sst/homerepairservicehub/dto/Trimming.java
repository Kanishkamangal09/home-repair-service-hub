package edu.sst.homerepairservicehub.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * Trims text in request DTOs before validation runs, so rules like "2 to 100 characters
 * after trimming" can be checked with plain @Size annotations.
 */
final class Trimming {

    private Trimming() {
    }

    static String trim(String value) {
        return value == null ? null : value.strip();
    }

    // Trims every tag. Null tags are kept so that @NotBlank can report them.
    static List<String> trimEach(List<String> values) {
        if (values == null) {
            return null;
        }
        List<String> trimmed = new ArrayList<>();
        for (String value : values) {
            trimmed.add(trim(value));
        }
        return trimmed;
    }
}
