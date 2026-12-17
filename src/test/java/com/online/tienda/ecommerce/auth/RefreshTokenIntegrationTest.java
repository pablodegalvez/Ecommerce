package com.online.tienda.ecommerce.auth;

import com.jayway.jsonpath.JsonPath;
import com.online.tienda.ecommerce.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class RefreshTokenIntegrationTest extends AbstractIntegrationTest {

    @Test
    void refreshReturnsNewTokensAndRotatesRefreshToken() throws Exception {
        registerUser("refresh@example.com", "password123", "refreshuser");
        String refreshToken = loginAndGetRefreshToken("refresh@example.com", "password123");

        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "%s"
                                }
                                """.formatted(refreshToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn(); //MvcResult es una "caja" con toda la información resultante de la ejecución. .andReturn() devuelve esta información

        String rotatedRefreshToken = JsonPath.read(refreshResult.getResponse().getContentAsString(), "$.refreshToken");
        org.assertj.core.api.Assertions.assertThat(rotatedRefreshToken).isNotEqualTo(refreshToken);

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "%s"
                                }
                                """.formatted(refreshToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid or expired refresh token"));
    }

    @Test
    void refreshRevokesTokenFamilyWhenRevokedTokenIsReused() throws Exception {
        registerUser("reuse@example.com", "password123", "reuseuser");
        String refreshTokenR1 = loginAndGetRefreshToken("reuse@example.com", "password123");

        String refreshTokenR2 = refreshAndGetRefreshToken(refreshTokenR1);
        refreshAndGetRefreshToken(refreshTokenR2);

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "%s"
                                }
                                """.formatted(refreshTokenR1)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid or expired refresh token"));

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "%s"
                                }
                                """.formatted(refreshTokenR2)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid or expired refresh token"));
    }

    @Test
    void logoutRevokesOnlyCurrentSession() throws Exception {
        registerUser("multisession@example.com", "password123", "multiuser");
        String sessionOneRefreshToken = loginAndGetRefreshToken("multisession@example.com", "password123");
        String sessionTwoRefreshToken = loginAndGetRefreshToken("multisession@example.com", "password123");

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "%s"
                                }
                                """.formatted(sessionOneRefreshToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Log out successful. Refresh token revoked."));

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "%s"
                                }
                                """.formatted(sessionOneRefreshToken)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "%s"
                                }
                                """.formatted(sessionTwoRefreshToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());
    }

    private void registerUser(String email, String password, String username) throws Exception {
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
    }

    private String loginAndGetRefreshToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();

        // Se extrae el cuerpo de la respuesta HTTP como un String plano y se obtiene el refreshToken.
        //JsonPath parsea ese texto JSON y obtienes solo lo que necesitas
        return JsonPath.read(result.getResponse().getContentAsString(), "$.refreshToken");
    }

    private String refreshAndGetRefreshToken(String refreshToken) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "%s"
                                }
                                """.formatted(refreshToken)))
                .andExpect(status().isOk())
                .andReturn();

        return JsonPath.read(result.getResponse().getContentAsString(), "$.refreshToken");
    }

}
