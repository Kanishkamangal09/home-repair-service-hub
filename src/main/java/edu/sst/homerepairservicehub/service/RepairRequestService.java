package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import edu.sst.homerepairservicehub.exception.RepairRequestNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        CustomerProfile owner = getOwner(request.customerId());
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

    // PUT: every editable field is overwritten, including the owner. The ID never changes.
    @Transactional
    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        RepairRequest repairRequest = getRequest(id);
        CustomerProfile owner = getOwner(request.customerId());
        repairRequest.setOwner(owner);
        repairRequest.setTitle(request.title());
        repairRequest.setDescription(request.description());
        repairRequest.setTags(toTagSet(request.tags()));
        return toResponse(requestRepository.save(repairRequest));
    }

    // PATCH: only fields that were sent are changed. Everything else is kept.
    // (Explicit nulls were already rejected by validation, so null here means "not sent".)
    @Transactional
    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        RepairRequest repairRequest = getRequest(id);
        if (request.getCustomerId() != null) {
            repairRequest.setOwner(getOwner(request.getCustomerId()));
        }
        if (request.getTitle() != null) {
            repairRequest.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            repairRequest.setDescription(request.getDescription());
        }
        if (request.getTags() != null) {
            repairRequest.setTags(toTagSet(request.getTags()));
        }
        return toResponse(requestRepository.save(repairRequest));
    }

    public List<RepairRequestResponse> searchByTag(String tag) {
        // The controller already checks the tag; this guards any other caller of the service.
        if (tag == null || tag.isBlank()) {
            throw new InvalidRequestException("tag", "must not be blank");
        }
        if (tag.strip().length() > 40) {
            throw new InvalidRequestException("tag", "must be at most 40 characters");
        }
        return requestRepository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
        // An unknown owner is a 404, while a known owner with no requests is an empty list.
        if (!profileRepository.existsById(ownerId)) {
            throw new CustomerProfileNotFoundException(ownerId);
        }
        return requestRepository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    // ---------- helpers ----------

    private RepairRequest getRequest(Long id) {
        return requestRepository.findById(id).orElseThrow(() -> new RepairRequestNotFoundException(id));
    }

    private CustomerProfile getOwner(Long customerId) {
        return profileRepository.findById(customerId)
                .orElseThrow(() -> new CustomerProfileNotFoundException(customerId));
    }

    // Tags arrive already trimmed by the DTO. A Set drops duplicates.
    private Set<String> toTagSet(List<String> tags) {
        return new LinkedHashSet<>(tags);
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
