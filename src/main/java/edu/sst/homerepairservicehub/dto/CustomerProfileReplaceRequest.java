package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body of PUT /api/profiles/{id}. PUT sends the full editable state, so the rules are the same as for create.
 * Text is trimmed before validation, so the lengths below are lengths after trimming.
 */
public record CustomerProfileReplaceRequest(
        @NotBlank @Size(min = 2, max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 5, max = 1000) String description,
        @NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String> tags
) {
    public CustomerProfileReplaceRequest {
        name = Trimming.trim(name);
        email = Trimming.trim(email);
        description = Trimming.trim(description);
        tags = Trimming.trimEach(tags);
    }
}
