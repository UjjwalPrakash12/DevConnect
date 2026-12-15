package com.devconnect.DevConnect.dto.developer;

import com.devconnect.DevConnect.model.Developer;

public class DeveloperSummaryDTO {

    private Long id;
    private String name;
    private String email;
    private String githubUrl;

    public static DeveloperSummaryDTO from(Developer developer) {
        if (developer == null) {
            return null;
        }
        DeveloperSummaryDTO dto = new DeveloperSummaryDTO();
        dto.id = developer.getDeveloperId();
        dto.name = developer.getName();
        dto.email = developer.getEmail();
        dto.githubUrl = developer.getGithubInURL();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getGithubUrl() {
        return githubUrl;
    }
}
