package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body of PATCH /api/profiles/{id}.
 * <ul>
 *   <li>A field that is left out keeps its current value; {} changes nothing.</li>
 *   <li>A field that is sent must follow the same rules as in create.</li>
 *   <li>Sending a field as null is rejected with 400 (see {@link PatchRequest}).</li>
 *   <li>"tags": [] clears the tags.</li>
 * </ul>
 * Text is trimmed before validation. A null field passes the annotations below; null is handled by the base class.
 */
public class CustomerProfilePatchRequest extends PatchRequest {

    @Pattern(regexp = "(?s).+", message = "must not be blank")
    @Size(min = 2, max = 100)
    private String name;

    @Pattern(regexp = "(?s).+", message = "must not be blank")
    @Email
    @Size(max = 254)
    private String email;

    @Pattern(regexp = "(?s).+", message = "must not be blank")
    @Size(min = 5, max = 1000)
    private String description;

    @Size(max = 10)
    private List<@NotBlank @Size(max = 40) String> tags;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = Trimming.trim(name);
        rememberIfNull("name", name);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = Trimming.trim(email);
        rememberIfNull("email", email);
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = Trimming.trim(description);
        rememberIfNull("description", description);
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = Trimming.trimEach(tags);
        rememberIfNull("tags", tags);
    }
}
