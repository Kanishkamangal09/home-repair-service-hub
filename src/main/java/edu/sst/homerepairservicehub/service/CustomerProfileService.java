package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePageResponse;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.DuplicateCustomerProfileEmailException;
import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class CustomerProfileService {

    private final CustomerProfileRepository profileRepository;

    public CustomerProfileService(CustomerProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
        checkEmailIsFree(request.email(), null);
        CustomerProfile profile = new CustomerProfile(
                request.name(), request.email(), request.description(), toTagSet(request.tags()));
        return toResponse(save(profile));
    }

    public CustomerProfilePageResponse findAll(int page, int size) {
        return toPageResponse(Paging.fetch(page, size, pageable -> profileRepository.findAll(pageable)));
    }

    public CustomerProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    // PUT: every editable field is overwritten. The ID never changes.
    @Transactional
    public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
        CustomerProfile profile = getProfile(id);
        checkEmailIsFree(request.email(), id);
        profile.setName(request.name());
        profile.setEmail(request.email());
        profile.setDescription(request.description());
        profile.setTags(toTagSet(request.tags()));
        return toResponse(save(profile));
    }

    // PATCH: only fields that were sent are changed. Everything else is kept.
    // (Explicit nulls were already rejected by validation, so null here means "not sent".)
    @Transactional
    public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
        CustomerProfile profile = getProfile(id);
        if (request.getEmail() != null) {
            checkEmailIsFree(request.getEmail(), id);
        }
        // All checks passed, now apply the changes.
        if (request.getName() != null) {
            profile.setName(request.getName());
        }
        if (request.getEmail() != null) {
            profile.setEmail(request.getEmail());
        }
        if (request.getDescription() != null) {
            profile.setDescription(request.getDescription());
        }
        if (request.getTags() != null) {
            profile.setTags(toTagSet(request.getTags()));
        }
        return toResponse(save(profile));
    }

    public CustomerProfilePageResponse searchByTag(String tag, int page, int size) {
        // The controller already checks the tag; this guards any other caller of the service.
        if (tag == null || tag.isBlank()) {
            throw new InvalidRequestException("tag", "must not be blank");
        }
        if (tag.strip().length() > 40) {
            throw new InvalidRequestException("tag", "must be at most 40 characters");
        }
        return toPageResponse(Paging.fetch(page, size,
                pageable -> profileRepository.findDistinctByTag(tag.strip(), pageable)));
    }

    // ---------- helpers ----------

    private CustomerProfile getProfile(Long id) {
        return profileRepository.findById(id).orElseThrow(() -> new CustomerProfileNotFoundException(id));
    }

    // 409 if another profile already uses this email (ignoring case).
    // currentId is the profile being updated, so a profile can keep its own email.
    private void checkEmailIsFree(String email, Long currentId) {
        profileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new DuplicateCustomerProfileEmailException(email);
                });
    }

    // saveAndFlush runs the INSERT/UPDATE now, so if two requests race past checkEmailIsFree
    // the database unique constraint still stops the second one, and we turn that into a 409.
    // The exception also rolls the transaction back, so nothing is stored.
    private CustomerProfile save(CustomerProfile profile) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateCustomerProfileEmailException(profile.getEmail());
        }
    }

    // Tags arrive already trimmed by the DTO. A Set drops duplicates.
    private Set<String> toTagSet(List<String> tags) {
        return new LinkedHashSet<>(tags);
    }

    // Maps a page of entities to the page DTO. With no matches at all, first and last are both true.
    private CustomerProfilePageResponse toPageResponse(Page<CustomerProfile> result) {
        boolean noMatches = result.getTotalElements() == 0;
        return new CustomerProfilePageResponse(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                noMatches || result.isFirst(),
                result.isLast());
    }

    private CustomerProfileResponse toResponse(CustomerProfile profile) {
        return new CustomerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getDescription(),
                profile.getTags().stream().sorted().toList());
    }
}
