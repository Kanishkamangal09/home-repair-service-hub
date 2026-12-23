package edu.sst.homerepairservicehub.dto;

import java.util.List;

/**
 * What the API returns for a customer profile.
 */
public record CustomerProfileResponse(
        Long id,
        String name,
        String email,
        String description,
        List<String> tags
) {
}
