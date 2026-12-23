package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.service.RepairRequestService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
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
import java.util.List;

@RestController
@RequestMapping("/api/listings")
public class RepairRequestController {

    private final RepairRequestService requestService;

    public RepairRequestController(RepairRequestService requestService) {
        this.requestService = requestService;
    }

    // 201 Created, with a Location header pointing at the new listing.
    @PostMapping
    public ResponseEntity<RepairRequestResponse> create(@Valid @RequestBody RepairRequestCreateRequest request) {
        RepairRequestResponse created = requestService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public List<RepairRequestResponse> findAll() {
        return requestService.findAll();
    }

    @GetMapping("/{id}")
    public RepairRequestResponse findById(@PathVariable Long id) {
        return requestService.findById(id);
    }

    @PutMapping("/{id}")
    public RepairRequestResponse replace(@PathVariable Long id,
                                         @Valid @RequestBody RepairRequestReplaceRequest request) {
        return requestService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public RepairRequestResponse patch(@PathVariable Long id,
                                       @Valid @RequestBody RepairRequestPatchRequest request) {
        return requestService.patch(id, request);
    }

    // GET /api/listings/search?tag=plumbing
    @GetMapping("/search")
    public List<RepairRequestResponse> searchByTag(@RequestParam String tag) {
        return requestService.searchByTag(tag);
    }

    // GET /api/listings/by-owner/1
    @GetMapping("/by-owner/{ownerId}")
    public List<RepairRequestResponse> findByOwnerId(@PathVariable Long ownerId) {
        return requestService.findByOwnerId(ownerId);
    }
}
