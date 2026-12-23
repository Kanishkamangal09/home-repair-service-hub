package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body of PATCH /api/profiles/{id}. Every field is optional.
 * A field that is missing or sent as null is left unchanged.
 * A field that is sent must still be valid (for example, not blank).
 */
public record CustomerProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 100) String name,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Email @Size(max = 254) String email,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 500) String description,
        List<@NotBlank @Size(max = 50) String> tags
) {
}
