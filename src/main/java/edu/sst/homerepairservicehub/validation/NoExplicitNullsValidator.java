package edu.sst.homerepairservicehub.validation;

import edu.sst.homerepairservicehub.dto.PatchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class NoExplicitNullsValidator implements ConstraintValidator<NoExplicitNulls, PatchRequest> {

    @Override
    public boolean isValid(PatchRequest request, ConstraintValidatorContext context) {
        if (request == null || request.getFieldsSentAsNull().isEmpty()) {
            return true;
        }
        // Report one error per null field instead of one error for the whole object.
        context.disableDefaultConstraintViolation();
        for (String field : request.getFieldsSentAsNull()) {
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode(field)
                    .addConstraintViolation();
        }
        return false;
    }
}
