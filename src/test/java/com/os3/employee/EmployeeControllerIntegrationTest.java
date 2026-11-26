package com.os3.employee;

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
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EmployeeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void departmentsAndDashboardAreSeededByMigration() throws Exception {
        mockMvc.perform(get("/api/departments"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(6)))
            .andExpect(jsonPath("$[0].departmentName", not(emptyOrNullString())));

        mockMvc.perform(get("/api/dashboard"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalEmployees", is(12)))
            .andExpect(jsonPath("$.activeEmployees", is(10)))
            .andExpect(jsonPath("$.inactiveEmployees", is(2)))
            .andExpect(jsonPath("$.totalDepartments", is(6)));
    }

    @Test
    void createUpdateToggleAndDeleteEmployeeLifecycle() throws Exception {
        long engineeringId = getDepartmentId("Engineering");

        String createJson = """
            {
              "name": "Ganesh Mate",
              "email": "Ganesh.Mate@Example.com",
              "jobTitle": "Software Engineer",
              "departmentId": %d,
              "joiningDate": "2025-07-01",
              "activeStatus": true
            }
            """.formatted(engineeringId);

        MvcResult created = mockMvc.perform(post("/api/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name", is("Ganesh Mate")))
            .andExpect(jsonPath("$.email", is("ganesh.mate@example.com")))
            .andExpect(jsonPath("$.departmentName", is("Engineering")))
            .andExpect(jsonPath("$.activeStatus", is(true)))
            .andReturn();

        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/employees/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email", is("ganesh.mate@example.com")));

        String updateJson = """
            {
              "name": "Ganesh R. Mate",
              "email": "ganesh.mate@example.com",
              "jobTitle": "Senior Java Developer",
              "departmentId": %d,
              "joiningDate": "2025-07-01",
              "activeStatus": true
            }
            """.formatted(engineeringId);

        mockMvc.perform(put("/api/employees/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateJson))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name", is("Ganesh R. Mate")))
            .andExpect(jsonPath("$.jobTitle", is("Senior Java Developer")));

        mockMvc.perform(patch("/api/employees/{id}/status", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"activeStatus\": false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.activeStatus", is(false)));

        mockMvc.perform(delete("/api/employees/{id}", id))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/employees/{id}", id))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message", is("Employee not found")));
    }

    @Test
    void validationErrorsAndDuplicateEmailReturnStructuredErrors() throws Exception {
        long hrId = getDepartmentId("Human Resources");

        String invalidPayload = """
            {
              "name": "",
              "email": "not-an-email",
              "jobTitle": "",
              "departmentId": null,
              "joiningDate": "2099-01-01"
            }
            """;

        mockMvc.perform(post("/api/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidPayload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.name", notNullValue()))
            .andExpect(jsonPath("$.fieldErrors.email", is("Enter a valid email address")))
            .andExpect(jsonPath("$.fieldErrors.jobTitle", notNullValue()))
            .andExpect(jsonPath("$.fieldErrors.departmentId", is("Please select a department")))
            .andExpect(jsonPath("$.fieldErrors.joiningDate", is("Joining date cannot be in the future")));

        String duplicateEmailPayload = """
            {
              "name": "Duplicate User",
              "email": "AARAV.SHARMA@EXAMPLE.COM",
              "jobTitle": "Developer",
              "departmentId": %d,
              "joiningDate": "2024-06-10",
              "activeStatus": true
            }
            """.formatted(hrId);

        mockMvc.perform(post("/api/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(duplicateEmailPayload))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message", is("An employee with this email already exists")));
    }

    @Test
    void searchFilterSortPaginationAndCsvExportWork() throws Exception {
        long engineeringId = getDepartmentId("Engineering");

        mockMvc.perform(get("/api/employees")
                .param("q", "aarav")
                .param("departmentId", String.valueOf(engineeringId))
                .param("active", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements", is(1)))
            .andExpect(jsonPath("$.content[0].name", is("Aarav Sharma")));

        mockMvc.perform(get("/api/employees")
                .param("page", "0")
                .param("size", "5")
                .param("sortBy", "joiningDate")
                .param("direction", "desc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(5)))
            .andExpect(jsonPath("$.totalPages", is(3)));

        mockMvc.perform(get("/api/employees/export")
                .param("active", "false"))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition", containsString("employees.csv")))
            .andExpect(content().string(containsString("ID,Name,Email,Job Title,Department,Joining Date,Status")))
            .andExpect(content().string(containsString("Neha Kulkarni")));
    }

    private long getDepartmentId(String name) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/departments")).andReturn();
        JsonNode nodes = objectMapper.readTree(result.getResponse().getContentAsString());
        for (JsonNode node : nodes) {
            if (name.equals(node.get("departmentName").asText())) {
                return node.get("id").asLong();
            }
        }
        throw new IllegalStateException("Department not found: " + name);
    }
}
