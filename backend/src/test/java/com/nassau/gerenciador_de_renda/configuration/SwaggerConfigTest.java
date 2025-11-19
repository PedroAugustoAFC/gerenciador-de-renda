package com.nassau.gerenciador_de_renda.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Testes do SwaggerConfig")
class SwaggerConfigTest {

    @Autowired
    private OpenAPI openAPI;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Deve criar bean OpenAPI")
    void openAPI_BeanExists() {
        assertNotNull(openAPI);
    }

    @Test
    @DisplayName("Deve ter informações da API configuradas")
    void openAPI_HasInfoConfigured() {
        assertNotNull(openAPI.getInfo());
        assertEquals("Gerenciador de Renda API", openAPI.getInfo().getTitle());
        assertEquals("1.0", openAPI.getInfo().getVersion());
        assertNotNull(openAPI.getInfo().getDescription());
        assertThat(openAPI.getInfo().getDescription())
                .contains("gerenciamento financeiro");
    }

    @Test
    @DisplayName("Deve ter título da API correto")
    void openAPI_HasCorrectTitle() {
        assertEquals("Gerenciador de Renda API", openAPI.getInfo().getTitle());
    }

    @Test
    @DisplayName("Deve ter versão da API configurada")
    void openAPI_HasVersion() {
        assertEquals("1.0", openAPI.getInfo().getVersion());
    }

    @Test
    @DisplayName("Deve ter descrição detalhada da API")
    void openAPI_HasDetailedDescription() {
        String description = openAPI.getInfo().getDescription();

        assertNotNull(description);
        assertThat(description).contains("gerenciamento financeiro");
        assertThat(description).contains("clientes");
        assertThat(description).contains("rendas");
        assertThat(description).contains("despesas");
        assertThat(description).contains("metas");
    }

    @Test
    @DisplayName("Deve ter security scheme JWT configurado")
    void openAPI_HasJwtSecurityScheme() {
        assertNotNull(openAPI.getComponents());
        assertNotNull(openAPI.getComponents().getSecuritySchemes());

        SecurityScheme securityScheme = openAPI.getComponents()
                .getSecuritySchemes()
                .get("JavaInUseSecurityScheme");

        assertNotNull(securityScheme);
        assertEquals("JavaInUseSecurityScheme", securityScheme.getName());
        assertEquals(SecurityScheme.Type.HTTP, securityScheme.getType());
        assertEquals("bearer", securityScheme.getScheme());
        assertEquals("JWT", securityScheme.getBearerFormat());
    }

    @Test
    @DisplayName("Deve ter security requirement configurado")
    void openAPI_HasSecurityRequirement() {
        assertNotNull(openAPI.getSecurity());
        assertFalse(openAPI.getSecurity().isEmpty());

        SecurityRequirement securityRequirement = openAPI.getSecurity().get(0);
        assertNotNull(securityRequirement);
        assertTrue(securityRequirement.containsKey("JavaInUseSecurityScheme"));
    }

    @Test
    @DisplayName("Deve configurar autenticação Bearer")
    void openAPI_ConfiguresBearerAuthentication() {
        SecurityScheme securityScheme = openAPI.getComponents()
                .getSecuritySchemes()
                .get("JavaInUseSecurityScheme");

        assertEquals(SecurityScheme.Type.HTTP, securityScheme.getType());
        assertEquals("bearer", securityScheme.getScheme());
    }

    @Test
    @DisplayName("Deve configurar formato JWT")
    void openAPI_ConfiguresJwtFormat() {
        SecurityScheme securityScheme = openAPI.getComponents()
                .getSecuritySchemes()
                .get("JavaInUseSecurityScheme");

        assertEquals("JWT", securityScheme.getBearerFormat());
    }

    @Test
    @DisplayName("Swagger UI deve estar acessível")
    void swaggerUI_IsAccessible() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("API docs deve estar acessível")
    void apiDocs_IsAccessible() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Deve ter componentes configurados")
    void openAPI_HasComponentsConfigured() {
        assertNotNull(openAPI.getComponents());
        assertNotNull(openAPI.getComponents().getSecuritySchemes());
        assertFalse(openAPI.getComponents().getSecuritySchemes().isEmpty());
    }

    @Test
    @DisplayName("Nome do security scheme deve ser consistente")
    void openAPI_SecuritySchemeNameIsConsistent() {
        // Verificar na configuração de security requirement
        SecurityRequirement securityRequirement = openAPI.getSecurity().get(0);
        assertTrue(securityRequirement.containsKey("JavaInUseSecurityScheme"));

        // Verificar na definição de security schemes
        assertTrue(openAPI.getComponents()
                .getSecuritySchemes()
                .containsKey("JavaInUseSecurityScheme"));
    }

    @Test
    @DisplayName("Deve ter apenas um security requirement")
    void openAPI_HasSingleSecurityRequirement() {
        assertEquals(1, openAPI.getSecurity().size());
    }

    @Test
    @DisplayName("Deve ter apenas um security scheme")
    void openAPI_HasSingleSecurityScheme() {
        assertEquals(1, openAPI.getComponents().getSecuritySchemes().size());
    }

    @Test
    @DisplayName("Security scheme deve ser HTTP Bearer")
    void openAPI_SecuritySchemeIsHttpBearer() {
        SecurityScheme securityScheme = openAPI.getComponents()
                .getSecuritySchemes()
                .get("JavaInUseSecurityScheme");

        assertEquals(SecurityScheme.Type.HTTP, securityScheme.getType());
        assertEquals("bearer", securityScheme.getScheme().toLowerCase());
    }

    @Test
    @DisplayName("Descrição deve mencionar recursos principais")
    void openAPI_DescriptionMentionsMainResources() {
        String description = openAPI.getInfo().getDescription().toLowerCase();

        assertThat(description).contains("clientes");
        assertThat(description).contains("rendas");
        assertThat(description).contains("despesas");
        assertThat(description).contains("metas");
    }

    @Test
    @DisplayName("Configuração deve ser válida para Swagger UI")
    void openAPI_ConfigurationIsValidForSwaggerUI() {
        // Verificar que todos os campos obrigatórios estão presentes
        assertNotNull(openAPI.getInfo());
        assertNotNull(openAPI.getInfo().getTitle());
        assertNotNull(openAPI.getInfo().getVersion());
        assertNotNull(openAPI.getComponents());
        assertNotNull(openAPI.getSecurity());
    }

    @Test
    @DisplayName("Deve permitir teste de endpoints autenticados via Swagger")
    void openAPI_AllowsTestingAuthenticatedEndpoints() {
        // Verificar que há security configuration que permite adicionar token
        SecurityScheme securityScheme = openAPI.getComponents()
                .getSecuritySchemes()
                .get("JavaInUseSecurityScheme");

        assertNotNull(securityScheme);
        assertEquals(SecurityScheme.Type.HTTP, securityScheme.getType());
        assertEquals("bearer", securityScheme.getScheme());

        // Isso permite que o Swagger UI mostre um botão "Authorize"
    }

    @Test
    @DisplayName("Versão deve seguir padrão semântico")
    void openAPI_VersionFollowsSemanticVersioning() {
        String version = openAPI.getInfo().getVersion();

        assertNotNull(version);
        assertThat(version).matches("\\d+\\.\\d+(\\.\\d+)?");
    }

    @Test
    @DisplayName("Título deve ser descritivo")
    void openAPI_TitleIsDescriptive() {
        String title = openAPI.getInfo().getTitle();

        assertNotNull(title);
        assertFalse(title.isEmpty());
        assertThat(title).contains("API");
    }

    @Test
    @DisplayName("Configuração não deve ter valores null críticos")
    void openAPI_HasNoNullCriticalValues() {
        assertNotNull(openAPI.getInfo());
        assertNotNull(openAPI.getInfo().getTitle());
        assertNotNull(openAPI.getInfo().getVersion());
        assertNotNull(openAPI.getInfo().getDescription());
        assertNotNull(openAPI.getComponents());
        assertNotNull(openAPI.getComponents().getSecuritySchemes());
        assertNotNull(openAPI.getSecurity());
    }

    @Test
    @DisplayName("Security requirement deve referenciar scheme existente")
    void openAPI_SecurityRequirementReferencesExistingScheme() {
        SecurityRequirement requirement = openAPI.getSecurity().get(0);
        String schemeName = requirement.keySet().iterator().next();

        assertTrue(openAPI.getComponents()
                .getSecuritySchemes()
                .containsKey(schemeName));
    }

    @Test
    @DisplayName("Swagger UI deve renderizar página HTML")
    void swaggerUI_RendersHtmlPage() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(result ->
                        assertThat(result.getResponse().getContentType())
                                .contains("text/html"));
    }

    @Test
    @DisplayName("API docs deve retornar JSON")
    void apiDocs_ReturnsJson() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(result ->
                        assertThat(result.getResponse().getContentType())
                                .contains("application/json"));
    }
}
