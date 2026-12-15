package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.ProjectMember;

import java.time.LocalDateTime;

public class ProjectMemberSummaryDTO {

    private Long developerId;
    private String developerName;
    private MemberRole role;
    private LocalDateTime joinedAt;

    public static ProjectMemberSummaryDTO from(ProjectMember member) {
        ProjectMemberSummaryDTO dto = new ProjectMemberSummaryDTO();
        if (member.getDeveloper() != null) {
            dto.developerId = member.getDeveloper().getDeveloperId();
            dto.developerName = member.getDeveloper().getName();
        }
        dto.role = member.getMemberRole();
        dto.joinedAt = member.getJoinedAt();
        return dto;
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public String getDeveloperName() {
        return developerName;
    }

    public MemberRole getRole() {
        return role;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }
}
