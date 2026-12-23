package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body of PUT /api/listings/{id}. Every editable field is required.
 * The owner is not editable: a request always stays with the customer who created it.
 */
public record RepairRequestReplaceRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 1000) String description,
        @NotNull List<@NotBlank @Size(max = 50) String> tags
) {
}
