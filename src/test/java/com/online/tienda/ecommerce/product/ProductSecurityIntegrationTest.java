package com.online.tienda.ecommerce.product;

import com.jayway.jsonpath.JsonPath;
import com.online.tienda.ecommerce.support.AbstractIntegrationTest;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ProductSecurityIntegrationTest extends AbstractIntegrationTest {

    //Herramienta de Spring que sirve para comunicarse directamente con la base de datos ejecutando SQL nativo sin necesidad de mapear entidades con JPA/Hibernate.
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Test
    void getProductsIsPublic() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void createProductRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProductJson("Public create blocked", "10.00")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createProductReturnsForbiddenForUserRole() throws Exception {
        String userToken = registerLoginAndGetAccessToken("user-products@example.com", "password123", "userproducts");

        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProductJson("User create blocked", "10.00")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateUpdateAndDeleteProduct() throws Exception {
        String adminToken = registerLoginAndGetAccessToken("admin-products@example.com", "password123", "adminproducts");
        promoteToAdmin("admin-products@example.com");

        MvcResult createResult = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProductJson("Gaming Mouse", "59.99")))
                .andExpect(status().isCreated())
                .andReturn();

        Long productId = jdbcTemplate.queryForObject("SELECT id FROM product WHERE name = ?", Long.class, "Gaming Mouse");

        mockMvc.perform(put("/api/products/{id}", productId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProductJson("Gaming Mouse Pro", "69.99")))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/products/{id}", productId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void updateProductReturnsBadRequestWhenBodyIsInvalid() throws Exception {
        String adminToken = registerLoginAndGetAccessToken("admin-invalid@example.com", "password123", "admininvalid");
        promoteToAdmin("admin-invalid@example.com");

        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validProductJson("Invalid Body Product", "20.00")))
                .andExpect(status().isCreated());

        Long productId = jdbcTemplate.queryForObject("SELECT id FROM product WHERE name = ?", Long.class, "Invalid Body Product");

        mockMvc.perform(put("/api/products/{id}", productId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "description": "Bad request",
                                  "price": -1,
                                  "stock": -5,
                                  "active": true,
                                  "categoryIds": []
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"));
    }

    @Test
    void loginReturnsBadRequestWhenJsonIsMalformed() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"bad@example.com\","))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void getProductsCapsPageSizeToMaximum() throws Exception {
        mockMvc.perform(get("/api/products")
                        .param("page", "0")
                        .param("size", "999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(lessThanOrEqualTo(50)));
    }

    @Test
    void getProductsReturnsBadRequestWhenSortFieldIsInvalid() throws Exception {
        mockMvc.perform(get("/api/products")
                        .param("sort", "password,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid sort field: password"));
    }

    private String registerLoginAndGetAccessToken(String email, String password, String username) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s",
                                  "username": "%s"
                                }
                                """.formatted(email, password, username)))
                .andExpect(status().isCreated());

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();

        return JsonPath.read(loginResult.getResponse().getContentAsString(), "$.token");
    }

    private void promoteToAdmin(String email) {
        jdbcTemplate.update(
                "INSERT INTO user_role (user_id, role_id) " +
                        "SELECT u.id, r.id FROM users u, role r " +
                        "WHERE u.email = ? AND r.roletype = 'ROLE_ADMIN' " +
                        "ON CONFLICT DO NOTHING",
                email);
        entityManager.flush();
        entityManager.clear();
    }

    private String validProductJson(String name, String price) {
        return """
                {
                  "name": "%s",
                  "description": "Test product",
                  "price": %s,
                  "stock": 10,
                  "active": true,
                  "categoryIds": []
                }
                """.formatted(name, price);
    }

}
