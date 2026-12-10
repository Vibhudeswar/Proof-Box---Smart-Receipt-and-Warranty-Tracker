package com.proofbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.proofbox.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfSystemProperty(named = "runIntegrationTests", matches = "true")
class ProofBoxIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private NotificationService notificationService;

    private String registerAndGetToken(String name, String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "name", name,
            "email", email,
            "password", password
        ));
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void fullWorkflowAndUserIsolation() throws Exception {
        String tokenA = registerAndGetToken("Alice", "alice@example.com", "secret123");
        String tokenB = registerAndGetToken("Bob", "bob@example.com", "secret456");

        // Login check
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", "alice@example.com",
                    "password", "secret123"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.email").value("alice@example.com"));

        // Create product expiring in 15 days -> should trigger 15-day reminder
        LocalDate purchaseDate = LocalDate.now().minusMonths(12).plusDays(15);
        String productPayload = objectMapper.writeValueAsString(Map.of(
            "productName", "ThinkPad X1 Carbon",
            "category", "Electronics",
            "brand", "Lenovo",
            "purchaseDate", purchaseDate.toString(),
            "warrantyMonths", 12,
            "purchasePrice", 1499.99
        ));

        MvcResult createResult = mockMvc.perform(post("/api/products")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(productPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.productName").value("ThinkPad X1 Carbon"))
            .andExpect(jsonPath("$.warrantyStatus").value("EXPIRING_SOON"))
            .andReturn();

        long productId = objectMapper.readTree(createResult.getResponse().getContentAsString())
            .get("id").asLong();

        // Upload valid PDF receipt
        byte[] pdfBytes = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile pdfFile = new MockMultipartFile(
            "file",
            "invoice.pdf",
            "application/pdf",
            pdfBytes
        );

        MvcResult uploadResult = mockMvc.perform(multipart("/api/products/{id}/receipts", productId)
                .file(pdfFile)
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.fileName").value("invoice.pdf"))
            .andReturn();

        long receiptId = objectMapper.readTree(uploadResult.getResponse().getContentAsString())
            .get("id").asLong();

        // Reject invalid file type
        MockMultipartFile badFile = new MockMultipartFile(
            "file",
            "script.txt",
            "text/plain",
            "hello".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/products/{id}/receipts", productId)
                .file(badFile)
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isBadRequest());

        // Download receipt as owner
        mockMvc.perform(get("/api/receipts/{id}/download", receiptId)
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition", containsString("attachment")));

        // Add service history record
        String servicePayload = objectMapper.writeValueAsString(Map.of(
            "serviceDate", LocalDate.now().minusDays(3).toString(),
            "description", "Replaced cooling fan",
            "serviceCost", 85.50
        ));
        mockMvc.perform(post("/api/products/{id}/service-history", productId)
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(servicePayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.description").value("Replaced cooling fan"));

        // Verify duplicate notifications are prevented even if scheduler runs again
        notificationService.generateDailyExpiryReminders();
        mockMvc.perform(get("/api/notifications")
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].reminderDays").value(15));

        // Verify dashboard aggregation
        mockMvc.perform(get("/api/dashboard")
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalProducts").value(1))
            .andExpect(jsonPath("$.expiringSoonWarranties").value(1))
            .andExpect(jsonPath("$.totalServiceCost").value(85.50));

        // Cross-user isolation: Bob cannot access Alice's product or receipt
        mockMvc.perform(get("/api/products/{id}", productId)
                .header("Authorization", "Bearer " + tokenB))
            .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/receipts/{id}/download", receiptId)
                .header("Authorization", "Bearer " + tokenB))
            .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/products/{id}", productId)
                .header("Authorization", "Bearer " + tokenB))
            .andExpect(status().isNotFound());
    }
}
