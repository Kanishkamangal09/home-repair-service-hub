package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePageResponse;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.service.CustomerProfileService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/profiles")
public class CustomerProfileController {

    private final CustomerProfileService profileService;

    public CustomerProfileController(CustomerProfileService profileService) {
        this.profileService = profileService;
    }

    // Trim every query parameter (e.g. ?tag=%20plumbing%20) before it is validated.
    // false = keep an all-space value as "" so @NotBlank reports it instead of "missing".
    @InitBinder
    public void trimQueryParameters(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(false));
    }

    // 201 Created, with a Location header pointing at the new profile.
    @PostMapping
    public ResponseEntity<CustomerProfileResponse> create(@Valid @RequestBody CustomerProfileCreateRequest request) {
        CustomerProfileResponse created = profileService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    // GET /api/profiles?page=0&size=10
    @GetMapping
    public CustomerProfilePageResponse findAll(@RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return profileService.findAll(page, size);
    }

    @GetMapping("/{id}")
    public CustomerProfileResponse findById(@PathVariable @Positive Long id) {
        return profileService.findById(id);
    }

    @PutMapping("/{id}")
    public CustomerProfileResponse replace(@PathVariable @Positive Long id,
                                           @Valid @RequestBody CustomerProfileReplaceRequest request) {
        return profileService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public CustomerProfileResponse patch(@PathVariable @Positive Long id,
                                         @Valid @RequestBody CustomerProfilePatchRequest request) {
        return profileService.patch(id, request);
    }

    // GET /api/profiles/search?tag=north-district&page=0&size=10
    @GetMapping("/search")
    public CustomerProfilePageResponse searchByTag(@RequestParam @NotBlank @Size(max = 40) String tag,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return profileService.searchByTag(tag, page, size);
    }
}
