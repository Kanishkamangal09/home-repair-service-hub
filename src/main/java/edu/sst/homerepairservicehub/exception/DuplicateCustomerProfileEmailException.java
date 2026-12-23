package edu.sst.homerepairservicehub.exception;

/**
 * Thrown when a contact email already belongs to another profile. Mapped to 409.
 */
public class DuplicateCustomerProfileEmailException extends RuntimeException {

    public DuplicateCustomerProfileEmailException(String email) {
        super("Email " + email + " is already used by another profile");
    }
}
