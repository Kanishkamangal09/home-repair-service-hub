package edu.sst.homerepairservicehub.dto;

import java.util.List;

/**
 * What the API returns for a repair request. customerId is the owning profile's ID.
 */
public record RepairRequestResponse(
        Long id,
        String title,
        String description,
        List<String> tags,
        Long customerId
) {
}
