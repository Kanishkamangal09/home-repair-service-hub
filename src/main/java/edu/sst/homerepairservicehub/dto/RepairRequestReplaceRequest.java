package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body of PUT /api/listings/{id}. PUT sends the full editable state (including the owner), so the rules are the same as for create.
 * Text is trimmed before validation, so the lengths below are lengths after trimming.
 */
public record RepairRequestReplaceRequest(
        @NotBlank @Size(min = 2, max = 100) String title,
        @NotBlank @Size(min = 5, max = 1000) String description,
        @NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String> tags,
        @NotNull @Positive Long customerId
) {
    public RepairRequestReplaceRequest {
        title = Trimming.trim(title);
        description = Trimming.trim(description);
        tags = Trimming.trimEach(tags);
    }
}
