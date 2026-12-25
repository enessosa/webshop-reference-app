package de.enes.webshop.product.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import de.enes.webshop.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Tests the product API end to end: HTTP → product service → PostgreSQL.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Sql("/test-data.sql")
class ProductApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void listsProductsPageByPage() throws Exception {
        mvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(4))
                .andExpect(jsonPath("$.items[0].id").value(1))
                .andExpect(jsonPath("$.items[0].price.amount").value(10.00))
                .andExpect(jsonPath("$.items[0].price.currency").value("EUR"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.totalItems").value(4));
        mvc.perform(get("/products").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void searchesNameAndDescription() throws Exception {
        mvc.perform(get("/products/search").param("q", "PORCELAIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id").value(org.hamcrest.Matchers.contains(1, 3)));
    }

    @Test
    void returnsProductDetail() throws Exception {
        mvc.perform(get("/products/{id}", 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Tea pot"))
                .andExpect(jsonPath("$.price.amount").value(5.50));
    }

    @Test
    void unknownProductIsNotFound() throws Exception {
        mvc.perform(get("/products/{id}", 999)).andExpect(status().isNotFound());
    }

    @Test
    void invalidInputIsBadRequest() throws Exception {
        mvc.perform(get("/products").param("page", "-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/products/search").param("q", " ")).andExpect(status().isBadRequest());
        mvc.perform(get("/products/search")).andExpect(status().isBadRequest());
    }
}
