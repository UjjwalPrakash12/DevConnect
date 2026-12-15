package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;
import jakarta.validation.constraints.NotNull;

public class ProjectMemberRequestDTO {

    @NotNull(message = "Developer ID is required")
    private Long developerId;

    private MemberRole role;

    public ProjectMemberRequestDTO() {
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public void setDeveloperId(Long developerId) {
        this.developerId = developerId;
    }

    public MemberRole getRole() {
        return role;
    }

    public void setRole(MemberRole role) {
        this.role = role;
    }
}
