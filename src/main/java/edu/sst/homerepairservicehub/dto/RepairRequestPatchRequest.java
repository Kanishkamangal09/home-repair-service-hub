package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body of PATCH /api/listings/{id}. Every field is optional.
 * A field that is missing or sent as null is left unchanged.
 * A field that is sent must still be valid (for example, not blank).
 */
public record RepairRequestPatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 150) String title,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 1000) String description,
        List<@NotBlank @Size(max = 50) String> tags
) {
}
