package com.ecommerce.product.e2e;
import com.ecommerce.product.adapter.out.persistence.CategoryJpaRepository;
import com.ecommerce.product.adapter.out.persistence.ProductJpaRepository;
import com.ecommerce.product.entity.CategoryEntity;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
public class ProductLifecycleE2ETest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductJpaRepository productJpaRepository;

    @Autowired
    private CategoryJpaRepository categoryJpaRepository;

    private Long categoryId;

    @BeforeEach
    void setUp() {
        CategoryEntity laptops = new CategoryEntity();
        laptops.setName("Laptopy");
        categoryId = categoryJpaRepository.save(laptops).getId();
    }

    @AfterEach
    void cleanUp() {
        productJpaRepository.deleteAll();
        categoryJpaRepository.deleteAll();
    }

    @Test
    void givenCategory_whenGoingThroughProductLifecycle_thenEachStepReturnsExpectedState() throws Exception {
        // given
        String createRequest = """
                {
                  "name": "Laptop Pro 14",
                  "grossPrice": 4999.99,
                  "vatRate": 0.23,
                  "configurable": false,
                  "categoryId": %d
                }
                """.formatted(categoryId);

        // when: utworzenie produktu
        ResultActions created = mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createRequest));

        // then
        created.andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.basePrice.gross").value(4999.99))
                .andExpect(jsonPath("$.basePrice.net").value(4065.03));
        long productId = idFrom(created);

        // when: odczyt produktu
        ResultActions fetched = mockMvc.perform(get("/api/products/{id}", productId));

        // then
        fetched.andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Laptop Pro 14"))
                .andExpect(jsonPath("$.category.name").value("Laptopy"));

        // when: aktualizacja nazwy i ceny
        String updateRequest = """
                {
                  "name": "Laptop Pro 16",
                  "grossPrice": 5999.99,
                  "categoryId": %d
                }
                """.formatted(categoryId);
        ResultActions updated = mockMvc.perform(put("/api/products/{id}", productId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateRequest));

        // then
        updated.andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Laptop Pro 16"))
                .andExpect(jsonPath("$.basePrice.net").value(4878.04));

        // when: aktywacja
        mockMvc.perform(post("/api/products/{id}/activate", productId))
                .andExpect(status().isNoContent());

        // then
        expectStatus(productId, "ACTIVE");

        // when: archiwizacja
        mockMvc.perform(post("/api/products/{id}/archive", productId))
                .andExpect(status().isNoContent());

        // then
        expectStatus(productId, "ARCHIVED");

        // when: próba aktywacji zarchiwizowanego produktu
        ResultActions activationOfArchived = mockMvc.perform(post("/api/products/{id}/activate", productId));

        // then
        activationOfArchived.andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Business rule violated"));
        expectStatus(productId, "ARCHIVED");

        // when: przywrócenie
        mockMvc.perform(post("/api/products/{id}/restore", productId))
                .andExpect(status().isNoContent());

        // then
        expectStatus(productId, "DRAFT");

        // when: lista produktów
        ResultActions list = mockMvc.perform(get("/api/products"));

        // then
        list.andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(productId))
                .andExpect(jsonPath("$.content[0].name").value("Laptop Pro 16"));
    }


    private void expectStatus(long productId, String expectedStatus) throws Exception {
        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(expectedStatus));
    }

    private static long idFrom(ResultActions response) throws Exception {
        String body = response.andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(body, "$.id");
        return id.longValue();
    }
}
