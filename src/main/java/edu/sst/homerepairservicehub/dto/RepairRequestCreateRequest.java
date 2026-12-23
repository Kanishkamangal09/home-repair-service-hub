package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body of POST /api/listings. customerId must be the ID of an existing customer profile.
 */
public record RepairRequestCreateRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 1000) String description,
        @NotNull List<@NotBlank @Size(max = 50) String> tags,
        @NotNull Long customerId
) {
}
