package com.rupali.hirehub.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end flow through the real Spring context, security filter chain and an H2 database:
 * recruiter posts a job -> candidate finds it -> applies -> recruiter shortlists.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HireHubFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullHiringFlow_withRoleChecks() throws Exception {
        String recruiterToken = register("Asha Recruiter", "asha@acme.com", "RECRUITER");
        String candidateToken = register("Rupali Ghadge", "rupali@example.com", "CANDIDATE");

        // Candidate cannot post jobs
        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + candidateToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobJson()))
                .andExpect(status().isForbidden());

        // No token -> 401
        mockMvc.perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content(jobJson()))
                .andExpect(status().isUnauthorized());

        // Recruiter posts a job
        MvcResult created = mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        long jobId = readJson(created).get("id").asLong();

        // Anyone can search open jobs
        mockMvc.perform(get("/api/jobs").param("keyword", "java").param("location", "pune"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Java Backend Developer"));

        // Candidate applies; a second application is a conflict
        MvcResult applied = mockMvc.perform(post("/api/jobs/" + jobId + "/applications")
                        .header("Authorization", "Bearer " + candidateToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"coverLetter\":\"I have built REST APIs with Spring Boot.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andReturn();
        long applicationId = readJson(applied).get("id").asLong();

        mockMvc.perform(post("/api/jobs/" + jobId + "/applications")
                        .header("Authorization", "Bearer " + candidateToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict());

        // Recruiter sees the application and shortlists the candidate
        mockMvc.perform(get("/api/jobs/" + jobId + "/applications")
                        .header("Authorization", "Bearer " + recruiterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].candidateEmail").value("rupali@example.com"));

        mockMvc.perform(patch("/api/applications/" + applicationId + "/status")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHORTLISTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"));

        // Candidate sees the new status
        mockMvc.perform(get("/api/applications/me").header("Authorization", "Bearer " + candidateToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("SHORTLISTED"));
    }

    @Test
    void register_withInvalidData_returnsFieldErrors() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"not-an-email\",\"password\":\"123\",\"role\":\"CANDIDATE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void login_withWrongPassword_returns401() throws Exception {
        register("Test User", "test.user@example.com", "CANDIDATE");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test.user@example.com\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    private String register(String name, String email, String role) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "name", name, "email", email, "password", "secret123", "role", role));
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(result).get("token").asText();
    }

    private String jobJson() throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "title", "Java Backend Developer",
                "description", "Build and maintain Spring Boot microservices",
                "company", "Acme Tech",
                "location", "Pune",
                "minSalary", 400000,
                "maxSalary", 700000,
                "jobType", "FULL_TIME"));
    }

    private JsonNode readJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
