package com.ts.demo.modules.item;

import com.ts.demo.modules.item.dto.ItemRequest;
import com.ts.demo.modules.item.repository.ItemRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ItemControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ItemRepository itemRepository;

    @BeforeEach
    void setUp() {
        itemRepository.deleteAll();
    }

    @Test
    void fullCrudLifecycle_shouldSucceed() throws Exception {
        ItemRequest createRequest = ItemRequest.builder()
                .name("Mechanical Keyboard")
                .description("Tactile switches")
                .category("Electronics")
                .price(new BigDecimal("99.99"))
                .quantity(15)
                .build();

        // 1. Create
        MvcResult createResult = mockMvc.perform(post("/api/v1/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Mechanical Keyboard"))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long id = createdJson.get("data").get("id").asLong();

        // 2. Duplicate name -> 409 Conflict
        mockMvc.perform(post("/api/v1/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));

        // 3. Get by ID
        mockMvc.perform(get("/api/v1/items/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id))
                .andExpect(jsonPath("$.data.category").value("Electronics"));

        // 4. List with search & pagination
        mockMvc.perform(get("/api/v1/items")
                        .param("search", "keyboard")
                        .param("category", "electronics")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(id));

        // 5. Update
        ItemRequest updateRequest = ItemRequest.builder()
                .name("Mechanical Keyboard Pro")
                .description("Hot-swappable switches")
                .category("Electronics")
                .price(new BigDecimal("129.99"))
                .quantity(10)
                .build();

        mockMvc.perform(put("/api/v1/items/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Mechanical Keyboard Pro"))
                .andExpect(jsonPath("$.data.quantity").value(10));

        // 6. Soft Delete
        mockMvc.perform(delete("/api/v1/items/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // 7. Get after delete -> 404 Not Found
        mockMvc.perform(get("/api/v1/items/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void createWithInvalidPayload_shouldReturn400WithFieldErrors() throws Exception {
        ItemRequest invalidRequest = ItemRequest.builder()
                .name("")
                .price(new BigDecimal("-5.00"))
                .quantity(-1)
                .build();

        mockMvc.perform(post("/api/v1/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.name").exists())
                .andExpect(jsonPath("$.data.price").exists())
                .andExpect(jsonPath("$.data.quantity").exists());
    }
}
