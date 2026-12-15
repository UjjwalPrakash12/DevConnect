package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillLookupHelper skillLookupHelper;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillLookupHelper skillLookupHelper) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillLookupHelper = skillLookupHelper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));
        return ProjectResponseDTO.from(project);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new IllegalArgumentException("Skill query parameter must not be blank");
        }
        return projectRepository.findProjectsBySkill(skill.trim())
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer not found with id: " + developerId);
        }
        return projectRepository.findProjectsByDeveloperId(developerId)
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO requestDTO) {
        String title = requestDTO.getTitle().trim();
        Developer owner = developerRepository.findById(requestDTO.getOwnerId())
                .orElseThrow(() -> new ResourceNotFoundException("Owner developer not found with id: " + requestDTO.getOwnerId()));

        if (projectRepository.existsByTitleIgnoreCaseAndOwnerDeveloperId(title, owner.getDeveloperId())) {
            throw new DuplicateResourceException("Developer already owns a project titled: " + title);
        }

        Project project = new Project();
        project.setTitle(title);
        project.setDescription(requestDTO.getDescription().trim());
        project.setStatus(requestDTO.getStatus() != null ? requestDTO.getStatus() : ProjectStatus.OPEN);
        project.setOwner(owner);
        project.setSkills(skillLookupHelper.resolveSkills(requestDTO.getSkillIds()));
        project.setMembers(buildMembers(project, requestDTO.getMembers()));

        Project savedProject = projectRepository.save(project);
        return ProjectResponseDTO.from(savedProject);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO requestDTO) {
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));

        String title = requestDTO.getTitle().trim();
        Developer owner = developerRepository.findById(requestDTO.getOwnerId())
                .orElseThrow(() -> new ResourceNotFoundException("Owner developer not found with id: " + requestDTO.getOwnerId()));

        if (projectRepository.existsByTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                title, owner.getDeveloperId(), projectId)) {
            throw new DuplicateResourceException("Developer already owns another project titled: " + title);
        }

        existing.setTitle(title);
        existing.setDescription(requestDTO.getDescription().trim());
        existing.setStatus(requestDTO.getStatus());
        existing.setOwner(owner);
        existing.setSkills(skillLookupHelper.resolveSkills(requestDTO.getSkillIds()));

        // Flush orphan removals before inserting replacement members so unique constraint (project_id, developer_id) is respected
        existing.getMembers().clear();
        projectRepository.saveAndFlush(existing);
        existing.getMembers().addAll(buildMembers(existing, requestDTO.getMembers()));
        existing.setUpdatedAt(LocalDateTime.now());

        Project savedProject = projectRepository.save(existing);
        return ProjectResponseDTO.from(savedProject);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO requestDTO) {
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));

        String nextTitle = existing.getTitle();
        if (requestDTO.getTitle() != null) {
            if (requestDTO.getTitle().isBlank()) {
                throw new IllegalArgumentException("Title must not be blank");
            }
            nextTitle = requestDTO.getTitle().trim();
        }

        Developer nextOwner = existing.getOwner();
        if (requestDTO.getOwnerId() != null) {
            nextOwner = developerRepository.findById(requestDTO.getOwnerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Owner developer not found with id: " + requestDTO.getOwnerId()));
        }

        if (projectRepository.existsByTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                nextTitle, nextOwner.getDeveloperId(), projectId)) {
            throw new DuplicateResourceException("Developer already owns another project titled: " + nextTitle);
        }

        existing.setTitle(nextTitle);
        existing.setOwner(nextOwner);

        if (requestDTO.getDescription() != null) {
            if (requestDTO.getDescription().isBlank()) {
                throw new IllegalArgumentException("Description must not be blank");
            }
            existing.setDescription(requestDTO.getDescription().trim());
        }
        if (requestDTO.getStatus() != null) {
            existing.setStatus(requestDTO.getStatus());
        }
        if (requestDTO.getSkillIds() != null) {
            existing.setSkills(skillLookupHelper.resolveSkills(requestDTO.getSkillIds()));
        }
        if (requestDTO.getMembers() != null) {
            existing.getMembers().clear();
            projectRepository.saveAndFlush(existing);
            existing.getMembers().addAll(buildMembers(existing, requestDTO.getMembers()));
        }
        existing.setUpdatedAt(LocalDateTime.now());

        Project savedProject = projectRepository.save(existing);
        return ProjectResponseDTO.from(savedProject);
    }

    private List<ProjectMember> buildMembers(Project project, List<ProjectMemberRequestDTO> memberRequests) {
        List<ProjectMember> result = new ArrayList<>();
        if (memberRequests == null || memberRequests.isEmpty()) {
            return result;
        }

        Set<Long> seenDeveloperIds = new HashSet<>();
        for (ProjectMemberRequestDTO memberRequest : memberRequests) {
            if (memberRequest.getDeveloperId() == null) {
                throw new IllegalArgumentException("Member developerId must not be null");
            }
            Long devId = memberRequest.getDeveloperId();
            if (!seenDeveloperIds.add(devId)) {
                throw new DuplicateResourceException("Duplicate developer in project members: " + devId);
            }

            Developer developer = developerRepository.findById(devId)
                    .orElseThrow(() -> new ResourceNotFoundException("Member developer not found with id: " + devId));

            ProjectMember member = new ProjectMember();
            member.setProject(project);
            member.setDeveloper(developer);
            member.setMemberRole(memberRequest.getRole() != null ? memberRequest.getRole() : MemberRole.CONTRIBUTOR);
            result.add(member);
        }
        return result;
    }
}
