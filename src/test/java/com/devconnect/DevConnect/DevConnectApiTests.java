package com.devconnect.DevConnect;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.ProjectMemberRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DevConnectApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProjectMemberRepository projectMemberRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private SkillRepository skillRepository;

    private Long javaSkillId;
    private Long springSkillId;
    private Long reactSkillId;

    @BeforeEach
    void setUp() {
        projectMemberRepository.deleteAll();
        projectRepository.deleteAll();
        developerRepository.deleteAll();

        if (skillRepository.count() == 0) {
            skillRepository.saveAll(List.of(
                    new Skill("Java", "Backend"),
                    new Skill("Spring Boot", "Backend"),
                    new Skill("React", "Frontend")
            ));
        }
        javaSkillId = skillRepository.findByNameIgnoreCase("Java").orElseThrow().getSkillId();
        springSkillId = skillRepository.findByNameIgnoreCase("Spring Boot").orElseThrow().getSkillId();
        reactSkillId = skillRepository.findByNameIgnoreCase("React").orElseThrow().getSkillId();
    }

    @Test
    void developerCrudAndSkillSearchFlow() throws Exception {
        String createBody = """
                {
                  "name": "Aarav Mehta",
                  "email": "aarav@example.com",
                  "phoneNumber": "9876543210",
                  "bio": "Backend engineer",
                  "city": "Bengaluru",
                  "yearsOfExperience": 3.5,
                  "gitHubUrl": "https://github.com/aarav",
                  "linkedInUrl": "https://linkedin.com/in/aarav",
                  "skillIds": [%d, %d]
                }
                """.formatted(javaSkillId, springSkillId);

        MvcResult createResult = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Aarav Mehta"))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "Spring Boot")))
                .andExpect(jsonPath("$.ownedProjects").doesNotExist())
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long devId = created.get("id").asLong();
        String createdAt = created.get("createdAt").asText();

        // Duplicate email -> 409 Conflict
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isConflict());

        // Get by ID and list all
        mockMvc.perform(get("/api/v1/developers/{id}", devId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("aarav@example.com"));

        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Unknown ID -> 404
        mockMvc.perform(get("/api/v1/developers/99999"))
                .andExpect(status().isNotFound());

        // Partial update (PATCH) — untouched fields stay unchanged; explicit null stays unchanged
        String patchBody = """
                {
                  "bio": "Senior backend engineer",
                  "city": null
                }
                """;
        mockMvc.perform(patch("/api/v1/developers/{id}", devId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Senior backend engineer"))
                .andExpect(jsonPath("$.city").value("Bengaluru"))
                .andExpect(jsonPath("$.name").value("Aarav Mehta"))
                .andExpect(jsonPath("$.createdAt").value(createdAt));

        // Full update (PUT)
        String putBody = """
                {
                  "name": "Aarav M.",
                  "email": "aarav.m@example.com",
                  "phoneNumber": "9876543210",
                  "bio": "Fullstack engineer",
                  "city": "Pune",
                  "yearsOfExperience": 4.0,
                  "gitHubUrl": "https://github.com/aarav-m",
                  "linkedInUrl": null,
                  "skillIds": [%d]
                }
                """.formatted(reactSkillId);
        mockMvc.perform(put("/api/v1/developers/{id}", devId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Aarav M."))
                .andExpect(jsonPath("$.city").value("Pune"))
                .andExpect(jsonPath("$.linkedinUrl").value(nullValue()))
                .andExpect(jsonPath("$.skills", contains("React")))
                .andExpect(jsonPath("$.createdAt").value(createdAt));

        // Skill search matching & nonmatching
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "react"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Rust"))
                .andExpect(status().isNoContent());

        // Unknown skillId -> 404
        String badSkillBody = """
                {
                  "name": "Neha",
                  "email": "neha@example.com",
                  "phoneNumber": "9000000001",
                  "bio": "Dev",
                  "yearsOfExperience": 1.0,
                  "skillIds": [99999]
                }
                """;
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badSkillBody))
                .andExpect(status().isNotFound());
    }

    @Test
    void projectCrudSkillSearchAndProjectsByDeveloperFlow() throws Exception {
        long ownerId = createDeveloper("Owner Dev", "owner@example.com", "9111111111");
        long memberId = createDeveloper("Member Dev", "member@example.com", "9222222222");
        long idleDevId = createDeveloper("Idle Dev", "idle@example.com", "9333333333");

        // Developer with no projects -> 204 No Content
        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", idleDevId))
                .andExpect(status().isNoContent());

        // Duplicate member in members list -> 409 Conflict
        String duplicateMemberBody = """
                {
                  "title": "Duplicate Member Project",
                  "description": "Test duplicate member check",
                  "ownerId": %d,
                  "members": [
                    { "developerId": %d, "role": "CONTRIBUTOR" },
                    { "developerId": %d, "role": "ADMIN" }
                  ]
                }
                """.formatted(ownerId, memberId, memberId);
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateMemberBody))
                .andExpect(status().isConflict());

        String createProjectBody = """
                {
                  "title": "DevConnect Portal",
                  "description": "Developer collaboration platform",
                  "status": "IN_PROGRESS",
                  "ownerId": %d,
                  "skillIds": [%d, %d],
                  "members": [
                    { "developerId": %d, "role": "OWNER" },
                    { "developerId": %d, "role": "CONTRIBUTOR" }
                  ]
                }
                """.formatted(ownerId, javaSkillId, springSkillId, ownerId, memberId);

        MvcResult createResult = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("DevConnect Portal"))
                .andExpect(jsonPath("$.owner.id").value(ownerId))
                .andExpect(jsonPath("$.owner.ownedProjects").doesNotExist())
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "Spring Boot")))
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andReturn();

        long projectId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate project title for same owner -> 409
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectBody))
                .andExpect(status().isConflict());

        // Unknown owner -> 404
        String badOwnerBody = """
                {
                  "title": "Orphan Project",
                  "description": "No owner",
                  "ownerId": 99999
                }
                """;
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badOwnerBody))
                .andExpect(status().isNotFound());

        // Projects by developer ID (both owner and enrolled member, no duplicates)
        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/developers/{id}/projects", memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/developer/99999"))
                .andExpect(status().isNotFound());

        // Partial update (PATCH)
        String patchProjectBody = """
                {
                  "status": "COMPLETED"
                }
                """;
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchProjectBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.title").value("DevConnect Portal"))
                .andExpect(jsonPath("$.members", hasSize(2)));

        // Full update (PUT) replacing members and skills
        String putProjectBody = """
                {
                  "title": "DevConnect Portal v2",
                  "description": "Updated platform",
                  "status": "OPEN",
                  "ownerId": %d,
                  "skillIds": [%d],
                  "members": [
                    { "developerId": %d, "role": "ADMIN" }
                  ]
                }
                """.formatted(ownerId, reactSkillId, memberId);
        mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putProjectBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("DevConnect Portal v2"))
                .andExpect(jsonPath("$.skills", contains("React")))
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].role").value("ADMIN"));

        // Skill search matching & nonmatching
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "react"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Go"))
                .andExpect(status().isNoContent());
    }

    private long createDeveloper(String name, String email, String phone) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "Software developer",
                  "yearsOfExperience": 2.0
                }
                """.formatted(name, email, phone);
        MvcResult result = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
