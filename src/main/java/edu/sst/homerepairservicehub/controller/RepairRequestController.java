package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPageResponse;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.service.RepairRequestService;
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
@RequestMapping("/api/listings")
public class RepairRequestController {

    private final RepairRequestService requestService;

    public RepairRequestController(RepairRequestService requestService) {
        this.requestService = requestService;
    }

    // Trim every query parameter (e.g. ?tag=%20plumbing%20) before it is validated.
    // false = keep an all-space value as "" so @NotBlank reports it instead of "missing".
    @InitBinder
    public void trimQueryParameters(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(false));
    }

    // 201 Created, with a Location header pointing at the new listing.
    @PostMapping
    public ResponseEntity<RepairRequestResponse> create(@Valid @RequestBody RepairRequestCreateRequest request) {
        RepairRequestResponse created = requestService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    // GET /api/listings?page=0&size=10
    @GetMapping
    public RepairRequestPageResponse findAll(@RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return requestService.findAll(page, size);
    }

    @GetMapping("/{id}")
    public RepairRequestResponse findById(@PathVariable @Positive Long id) {
        return requestService.findById(id);
    }

    @PutMapping("/{id}")
    public RepairRequestResponse replace(@PathVariable @Positive Long id,
                                         @Valid @RequestBody RepairRequestReplaceRequest request) {
        return requestService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public RepairRequestResponse patch(@PathVariable @Positive Long id,
                                       @Valid @RequestBody RepairRequestPatchRequest request) {
        return requestService.patch(id, request);
    }

    // GET /api/listings/search?tag=plumbing&page=0&size=10
    @GetMapping("/search")
    public RepairRequestPageResponse searchByTag(@RequestParam @NotBlank @Size(max = 40) String tag,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return requestService.searchByTag(tag, page, size);
    }

    // GET /api/listings/by-owner/1?page=0&size=10
    @GetMapping("/by-owner/{ownerId}")
    public RepairRequestPageResponse findByOwnerId(@PathVariable @Positive Long ownerId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return requestService.findByOwnerId(ownerId, page, size);
    }
}
