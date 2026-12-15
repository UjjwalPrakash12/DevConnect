package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillRepository skillRepository) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(DeveloperResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperByID(Long developerId) {
        Developer developer = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));
        return DeveloperResponseDTO.from(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new IllegalArgumentException("Skill query parameter must not be blank");
        }
        return developerRepository.findDevelopersBySkill(skill.trim())
                .stream()
                .map(DeveloperResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO requestDTO) {
        String email = requestDTO.getEmail().trim();
        String phone = requestDTO.getPhoneNumber().trim();
        String gitHubUrl = normalizeOptional(requestDTO.getGitHubUrl());
        String linkedInUrl = normalizeOptional(requestDTO.getLinkedInUrl());

        checkDuplicatesForCreate(email, phone, gitHubUrl, linkedInUrl);

        Developer newDeveloper = new Developer();
        newDeveloper.setName(requestDTO.getName().trim());
        newDeveloper.setEmail(email);
        newDeveloper.setPhoneNumber(phone);
        newDeveloper.setBio(requestDTO.getBio().trim());
        newDeveloper.setCity(normalizeOptional(requestDTO.getCity()));
        newDeveloper.setYearsOfExperience(requestDTO.getYearsOfExperience());
        newDeveloper.setGithubInURL(gitHubUrl);
        newDeveloper.setLinkedInURL(linkedInUrl);
        newDeveloper.setSkills(resolveSkills(requestDTO.getSkillIds()));

        Developer savedDeveloper = developerRepository.save(newDeveloper);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO requestDTO) {
        Developer existing = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));

        String email = requestDTO.getEmail().trim();
        String phone = requestDTO.getPhoneNumber().trim();
        String gitHubUrl = normalizeOptional(requestDTO.getGitHubUrl());
        String linkedInUrl = normalizeOptional(requestDTO.getLinkedInUrl());

        checkDuplicatesForUpdate(developerId, email, phone, gitHubUrl, linkedInUrl);

        existing.setName(requestDTO.getName().trim());
        existing.setEmail(email);
        existing.setPhoneNumber(phone);
        existing.setBio(requestDTO.getBio().trim());
        existing.setCity(normalizeOptional(requestDTO.getCity()));
        existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        existing.setGithubInURL(gitHubUrl);
        existing.setLinkedInURL(linkedInUrl);
        existing.setSkills(resolveSkills(requestDTO.getSkillIds()));

        Developer savedDeveloper = developerRepository.save(existing);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO requestDTO) {
        Developer existing = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));

        String nextEmail = null;
        if (requestDTO.getEmail() != null) {
            if (requestDTO.getEmail().isBlank()) {
                throw new IllegalArgumentException("Email must not be blank");
            }
            nextEmail = requestDTO.getEmail().trim();
        }

        String nextPhone = null;
        if (requestDTO.getPhoneNumber() != null) {
            if (requestDTO.getPhoneNumber().isBlank()) {
                throw new IllegalArgumentException("Phone number must not be blank");
            }
            nextPhone = requestDTO.getPhoneNumber().trim();
        }

        String nextGitHubUrl = requestDTO.getGitHubUrl() != null
                ? normalizeOptional(requestDTO.getGitHubUrl())
                : null;
        String nextLinkedInUrl = requestDTO.getLinkedInUrl() != null
                ? normalizeOptional(requestDTO.getLinkedInUrl())
                : null;

        checkDuplicatesForUpdate(developerId, nextEmail, nextPhone, nextGitHubUrl, nextLinkedInUrl);

        if (requestDTO.getName() != null) {
            if (requestDTO.getName().isBlank()) {
                throw new IllegalArgumentException("Name must not be blank");
            }
            existing.setName(requestDTO.getName().trim());
        }
        if (nextEmail != null) {
            existing.setEmail(nextEmail);
        }
        if (nextPhone != null) {
            existing.setPhoneNumber(nextPhone);
        }
        if (requestDTO.getBio() != null) {
            if (requestDTO.getBio().isBlank()) {
                throw new IllegalArgumentException("Bio must not be blank");
            }
            existing.setBio(requestDTO.getBio().trim());
        }
        if (requestDTO.getCity() != null) {
            existing.setCity(normalizeOptional(requestDTO.getCity()));
        }
        if (requestDTO.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        }
        if (requestDTO.getGitHubUrl() != null) {
            existing.setGithubInURL(nextGitHubUrl);
        }
        if (requestDTO.getLinkedInUrl() != null) {
            existing.setLinkedInURL(nextLinkedInUrl);
        }
        if (requestDTO.getSkillIds() != null) {
            existing.setSkills(resolveSkills(requestDTO.getSkillIds()));
        }

        Developer savedDeveloper = developerRepository.save(existing);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    private void checkDuplicatesForCreate(String email, String phone, String gitHubUrl, String linkedInUrl) {
        if (developerRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Developer already exists with email: " + email);
        }
        if (developerRepository.existsByPhoneNumber(phone)) {
            throw new DuplicateResourceException("Developer already exists with phone number: " + phone);
        }
        if (gitHubUrl != null && developerRepository.existsByGithubInURLIgnoreCase(gitHubUrl)) {
            throw new DuplicateResourceException("Developer already exists with GitHub URL: " + gitHubUrl);
        }
        if (linkedInUrl != null && developerRepository.existsByLinkedInURLIgnoreCase(linkedInUrl)) {
            throw new DuplicateResourceException("Developer already exists with LinkedIn URL: " + linkedInUrl);
        }
    }

    private void checkDuplicatesForUpdate(Long developerId, String email, String phone, String gitHubUrl, String linkedInUrl) {
        if (email != null && developerRepository.existsByEmailIgnoreCaseAndDeveloperIdNot(email, developerId)) {
            throw new DuplicateResourceException("Another developer already exists with email: " + email);
        }
        if (phone != null && developerRepository.existsByPhoneNumberAndDeveloperIdNot(phone, developerId)) {
            throw new DuplicateResourceException("Another developer already exists with phone number: " + phone);
        }
        if (gitHubUrl != null && developerRepository.existsByGithubInURLIgnoreCaseAndDeveloperIdNot(gitHubUrl, developerId)) {
            throw new DuplicateResourceException("Another developer already exists with GitHub URL: " + gitHubUrl);
        }
        if (linkedInUrl != null && developerRepository.existsByLinkedInURLIgnoreCaseAndDeveloperIdNot(linkedInUrl, developerId)) {
            throw new DuplicateResourceException("Another developer already exists with LinkedIn URL: " + linkedInUrl);
        }
    }

    private List<Skill> resolveSkills(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> uniqueIds = new LinkedHashSet<>(skillIds);
        Map<Long, Skill> skillsById = skillRepository.findAllById(uniqueIds)
                .stream()
                .collect(Collectors.toMap(Skill::getSkillId, Function.identity()));

        List<Skill> resolved = new ArrayList<>();
        for (Long skillId : uniqueIds) {
            Skill skill = skillsById.get(skillId);
            if (skill == null) {
                throw new ResourceNotFoundException("Skill not found with id: " + skillId);
            }
            resolved.add(skill);
        }
        return resolved;
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
