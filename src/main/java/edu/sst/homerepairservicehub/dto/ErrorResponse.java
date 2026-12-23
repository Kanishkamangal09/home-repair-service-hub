package edu.sst.homerepairservicehub.dto;

import java.util.Map;

/**
 * Body of every error response.
 *
 * @param status  HTTP status code, e.g. 404
 * @param message short description of what went wrong
 * @param path    the request path, e.g. /api/profiles/99
 * @param errors  field or parameter name to message; empty for errors that are not about a field
 */
public record ErrorResponse(
        int status,
        String message,
        String path,
        Map<String, String> errors
) {
}
