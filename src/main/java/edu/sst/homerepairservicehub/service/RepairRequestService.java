package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class RepairRequestService {

    private final RepairRequestRepository requestRepository;
    private final CustomerProfileRepository profileRepository;

    public RepairRequestService(RepairRequestRepository requestRepository,
                                CustomerProfileRepository profileRepository) {
        this.requestRepository = requestRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public RepairRequestResponse create(RepairRequestCreateRequest request) {
        // Every request must belong to a profile that exists.
        CustomerProfile owner = profileRepository.findById(request.customerId())
                .orElseThrow(() -> ownerNotFound(request.customerId()));
        RepairRequest repairRequest = new RepairRequest(
                request.title(), request.description(), toTagSet(request.tags()), owner);
        return toResponse(requestRepository.save(repairRequest));
    }

    public List<RepairRequestResponse> findAll() {
        return requestRepository.findAll().stream().map(this::toResponse).toList();
    }

    public RepairRequestResponse findById(Long id) {
        return toResponse(getRequest(id));
    }

    // PUT: every editable field is overwritten. The ID and the owner never change.
    @Transactional
    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        RepairRequest repairRequest = getRequest(id);
        repairRequest.setTitle(request.title());
        repairRequest.setDescription(request.description());
        repairRequest.setTags(toTagSet(request.tags()));
        return toResponse(requestRepository.save(repairRequest));
    }

    // PATCH: only fields that were sent (not null) are changed. Everything else is kept.
    @Transactional
    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        RepairRequest repairRequest = getRequest(id);
        if (request.title() != null) {
            repairRequest.setTitle(request.title());
        }
        if (request.description() != null) {
            repairRequest.setDescription(request.description());
        }
        if (request.tags() != null) {
            repairRequest.setTags(toTagSet(request.tags()));
        }
        return toResponse(requestRepository.save(repairRequest));
    }

    public List<RepairRequestResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return requestRepository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
        // An unknown owner is a 404, while a known owner with no requests is an empty list.
        if (!profileRepository.existsById(ownerId)) {
            throw ownerNotFound(ownerId);
        }
        return requestRepository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    // ---------- helpers ----------

    private RepairRequest getRequest(Long id) {
        return requestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Repair request " + id + " not found"));
    }

    private ResponseStatusException ownerNotFound(Long ownerId) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer profile " + ownerId + " not found");
    }

    private Set<String> toTagSet(List<String> tags) {
        Set<String> result = new LinkedHashSet<>();
        for (String tag : tags) {
            result.add(tag.trim());
        }
        return result;
    }

    private RepairRequestResponse toResponse(RepairRequest repairRequest) {
        return new RepairRequestResponse(
                repairRequest.getId(),
                repairRequest.getTitle(),
                repairRequest.getDescription(),
                repairRequest.getTags().stream().sorted().toList(),
                repairRequest.getOwner().getId());
    }
}
