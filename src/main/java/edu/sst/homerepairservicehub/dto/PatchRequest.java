package edu.sst.homerepairservicehub.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.homerepairservicehub.validation.NoExplicitNulls;

import java.util.Set;
import java.util.TreeSet;

/**
 * Base class for PATCH bodies.
 *
 * <p>PATCH has to tell apart a field that was left out (keep the old value) from a field sent as
 * {@code null} (not allowed, because every field is required). Jackson only calls a setter for
 * fields that appear in the JSON, so each setter reports its value here, and a null value means the
 * client sent an explicit null. {@link NoExplicitNulls} turns those into validation errors.</p>
 */
@NoExplicitNulls
public abstract class PatchRequest {

    private final Set<String> fieldsSentAsNull = new TreeSet<>();

    protected void rememberIfNull(String field, Object value) {
        if (value == null) {
            fieldsSentAsNull.add(field);
        } else {
            fieldsSentAsNull.remove(field);
        }
    }

    @JsonIgnore
    public Set<String> getFieldsSentAsNull() {
        return fieldsSentAsNull;
    }
}
