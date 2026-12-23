package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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

    public List<CustomerProfileResponse> findAll() {
        return profileRepository.findAll().stream().map(this::toResponse).toList();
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

    // PATCH: only fields that were sent (not null) are changed. Everything else is kept.
    @Transactional
    public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
        CustomerProfile profile = getProfile(id);
        if (request.email() != null) {
            checkEmailIsFree(request.email(), id);
            profile.setEmail(request.email());
        }
        if (request.name() != null) {
            profile.setName(request.name());
        }
        if (request.description() != null) {
            profile.setDescription(request.description());
        }
        if (request.tags() != null) {
            profile.setTags(toTagSet(request.tags()));
        }
        return toResponse(save(profile));
    }

    public List<CustomerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return profileRepository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    // ---------- helpers ----------

    private CustomerProfile getProfile(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer profile " + id + " not found"));
    }

    // 409 if another profile already uses this email (ignoring case).
    // currentId is the profile being updated, so a profile can keep its own email.
    private void checkEmailIsFree(String email, Long currentId) {
        profileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw emailConflict(email);
                });
    }

    // saveAndFlush runs the INSERT/UPDATE now, so if two requests race past checkEmailIsFree
    // the database unique constraint still stops the second one, and we turn that into a 409.
    private CustomerProfile save(CustomerProfile profile) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException e) {
            throw emailConflict(profile.getEmail());
        }
    }

    private ResponseStatusException emailConflict(String email) {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Email " + email + " is already used by another profile");
    }

    private Set<String> toTagSet(List<String> tags) {
        Set<String> result = new LinkedHashSet<>();
        for (String tag : tags) {
            result.add(tag.trim());
        }
        return result;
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
