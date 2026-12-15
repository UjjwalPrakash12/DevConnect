package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.dto.developer.DeveloperSummaryDTO;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.model.Skill;

import java.time.LocalDateTime;
import java.util.List;

public class ProjectResponseDTO {

    private Long id;
    private String title;
    private String description;
    private ProjectStatus status;
    private DeveloperSummaryDTO owner;
    private List<String> skills;
    private List<ProjectMemberSummaryDTO> members;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ProjectResponseDTO from(Project project) {
        ProjectResponseDTO response = new ProjectResponseDTO();
        response.id = project.getProjectId();
        response.title = project.getTitle();
        response.description = project.getDescription();
        response.status = project.getStatus();
        response.owner = DeveloperSummaryDTO.from(project.getOwner());

        if (project.getSkills() != null) {
            response.skills = project.getSkills()
                    .stream()
                    .map(Skill::getName)
                    .sorted()
                    .toList();
        } else {
            response.skills = List.of();
        }

        if (project.getMembers() != null) {
            response.members = project.getMembers()
                    .stream()
                    .map(ProjectMemberSummaryDTO::from)
                    .toList();
        } else {
            response.members = List.of();
        }

        response.createdAt = project.getCreatedAt();
        response.updatedAt = project.getUpdatedAt();
        return response;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public DeveloperSummaryDTO getOwner() {
        return owner;
    }

    public List<String> getSkills() {
        return skills;
    }

    public List<ProjectMemberSummaryDTO> getMembers() {
        return members;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
