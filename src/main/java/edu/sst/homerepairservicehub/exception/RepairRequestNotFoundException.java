package edu.sst.homerepairservicehub.exception;

/**
 * Thrown when a repair request ID does not exist. Mapped to 404.
 */
public class RepairRequestNotFoundException extends RuntimeException {

    public RepairRequestNotFoundException(Long id) {
        super("Repair request with id " + id + " not found");
    }
}
