package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body of POST /api/listings. Every field is required; customerId must be an existing profile.
 * Text is trimmed before validation, so the lengths below are lengths after trimming.
 */
public record RepairRequestCreateRequest(
        @NotBlank @Size(min = 2, max = 100) String title,
        @NotBlank @Size(min = 5, max = 1000) String description,
        @NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String> tags,
        @NotNull @Positive Long customerId
) {
    public RepairRequestCreateRequest {
        title = Trimming.trim(title);
        description = Trimming.trim(description);
        tags = Trimming.trimEach(tags);
    }
}
