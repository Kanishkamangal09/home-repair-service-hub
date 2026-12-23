package edu.sst.homerepairservicehub.exception;

/**
 * Thrown when a customer profile ID (or a listing's owner ID) does not exist. Mapped to 404.
 */
public class CustomerProfileNotFoundException extends RuntimeException {

    public CustomerProfileNotFoundException(Long id) {
        super("Customer profile with id " + id + " not found");
    }
}
