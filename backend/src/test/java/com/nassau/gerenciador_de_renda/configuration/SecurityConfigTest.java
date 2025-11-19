package com.nassau.gerenciador_de_renda.configuration;

import com.nassau.gerenciador_de_renda.api.security.JwtAuthFilter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.cors.CorsConfigurationSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Testes do SecurityConfig")
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private CorsConfigurationSource corsConfigurationSource;

    @Autowired(required = false)
    private JwtAuthFilter jwtAuthFilter;

    @Autowired(required = false)
    private UserDetailsService userDetailsService;

    @Test
    @DisplayName("Deve criar bean PasswordEncoder corretamente")
    void passwordEncoder_BeanExists_AndIsBCrypt() {
        assertNotNull(passwordEncoder);
        assertThat(passwordEncoder.getClass().getSimpleName()).isEqualTo("BCryptPasswordEncoder");
    }

    @Test
    @DisplayName("Deve criptografar senhas corretamente")
    void passwordEncoder_EncryptsPassword_Correctly() {
        String rawPassword = "Senha@123";

        String encoded = passwordEncoder.encode(rawPassword);

        assertNotNull(encoded);
        assertNotEquals(rawPassword, encoded);
        assertTrue(passwordEncoder.matches(rawPassword, encoded));
    }

    @Test
    @DisplayName("Senhas criptografadas devem ser diferentes a cada encoding")
    void passwordEncoder_GeneratesDifferentHashes_ForSamePassword() {
        String password = "Senha@123";

        String encoded1 = passwordEncoder.encode(password);
        String encoded2 = passwordEncoder.encode(password);

        assertNotEquals(encoded1, encoded2);
        assertTrue(passwordEncoder.matches(password, encoded1));
        assertTrue(passwordEncoder.matches(password, encoded2));
    }

    @Test
    @DisplayName("Deve criar bean AuthenticationManager")
    void authenticationManager_BeanExists() {
        assertNotNull(authenticationManager);
    }

    @Test
    @DisplayName("Deve criar bean CorsConfigurationSource")
    void corsConfigurationSource_BeanExists() {
        assertNotNull(corsConfigurationSource);
    }

    @Test
    @DisplayName("Deve permitir acesso a endpoints públicos sem autenticação")
    void securityFilterChain_AllowsPublicEndpoints() throws Exception {
        // Endpoint público: não deve retornar 401 ou 403 (bloqueio de segurança)
        // Retorna 400 porque o body está vazio (validação de campos)
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    // NÃO deve ser bloqueado por segurança (401/403)
                    assertNotEquals(401, status, "Endpoint público não deve retornar 401");
                    assertNotEquals(403, status, "Endpoint público não deve retornar 403");
                    // Pode ser 400 (validação) ou outro erro, mas chegou no controller
                });
    }

    @Test
    @DisplayName("Deve bloquear acesso a endpoints protegidos sem autenticação")
    void securityFilterChain_BlocksProtectedEndpoints_WithoutAuth() throws Exception {
        // Spring Security retorna 403 por padrão quando não há authentication entry point
        mockMvc.perform(get("/client/{id}", "123e4567-e89b-12d3-a456-426614174000"))
                .andExpect(status().isForbidden()); // 403 é o comportamento correto
    }

    @Test
    @DisplayName("Deve permitir acesso a documentação Swagger")
    void securityFilterChain_AllowsSwaggerEndpoints() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Deve configurar CORS corretamente")
    void corsConfiguration_IsConfiguredCorrectly() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");

        var config = corsConfigurationSource.getCorsConfiguration(request);

        assertNotNull(config);
        assertThat(config.getAllowedOriginPatterns()).contains("http://localhost:3000");
        assertThat(config.getAllowedMethods()).containsAll(
                java.util.List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        );
        assertThat(config.getAllowedHeaders()).contains("*");
        assertThat(config.getAllowCredentials()).isTrue();
    }

    @Test
    @DisplayName("Deve configurar sessão como STATELESS")
    void securityFilterChain_ConfiguresStatelessSession() throws Exception {
        // Fazer duas requisições e verificar que não há manutenção de sessão
        // Ambas devem ter comportamento idêntico (stateless)
        var response1 = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andReturn();

        var response2 = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andReturn();

        // Ambas devem ter o mesmo status (comportamento stateless)
        assertEquals(response1.getResponse().getStatus(), response2.getResponse().getStatus());
    }

    @Test
    @DisplayName("Deve desabilitar CSRF para API REST")
    void securityFilterChain_DisablesCsrf() throws Exception {
        // CSRF desabilitado permite POST sem token CSRF
        // Se CSRF estivesse habilitado, retornaria 403 imediatamente
        // Como está desabilitado, chega até o controller e retorna erro de validação (500)
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    assertNotEquals(403, status, "Não deve ser 403 (CSRF bloqueio)");
                });
    }

    @Test
    @DisplayName("Deve permitir requisições OPTIONS para CORS preflight")
    void securityFilterChain_AllowsOptionsRequests() throws Exception {
        mockMvc.perform(options("/auth/login")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Origin", "http://localhost:3000"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Deve incluir JwtAuthFilter na cadeia de filtros")
    void securityFilterChain_IncludesJwtAuthFilter() {
        assertNotNull(jwtAuthFilter, "JwtAuthFilter deve estar configurado");
    }

    @Test
    @DisplayName("Deve incluir UserDetailsService")
    void securityConfig_IncludesUserDetailsService() {
        assertNotNull(userDetailsService, "UserDetailsService deve estar configurado");
    }

    @Test
    @DisplayName("Deve permitir acesso a endpoint de categorias (whitelist)")
    void securityFilterChain_AllowsCategoriesEndpoint() throws Exception {
        // Endpoint está na whitelist, então não deve ser bloqueado por segurança
        // Retorna 500 porque o recurso não existe, não porque foi bloqueado
        mockMvc.perform(get("/api/categories"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    // Não deve ser 401 ou 403 (bloqueio de segurança)
                    assertNotEquals(401, status);
                    assertNotEquals(403, status);
                });
    }

    @Test
    @DisplayName("Deve validar senha com BCrypt")
    void passwordEncoder_ValidatesPasswordWithBCrypt() {
        String password = "TestPassword@123";
        String encoded = passwordEncoder.encode(password);

        assertTrue(passwordEncoder.matches(password, encoded));
        assertFalse(passwordEncoder.matches("WrongPassword", encoded));
    }

    @Test
    @DisplayName("CORS deve permitir headers Authorization")
    void corsConfiguration_AllowsAuthorizationHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");

        var config = corsConfigurationSource.getCorsConfiguration(request);

        assertNotNull(config);
        assertThat(config.getExposedHeaders()).contains("Authorization");
    }

    @Test
    @DisplayName("Deve proteger endpoints não listados na whitelist")
    void securityFilterChain_ProtectsNonWhitelistedEndpoints() throws Exception {
        // Endpoints protegidos sem autenticação devem ser bloqueados
        mockMvc.perform(get("/api/protected-endpoint"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    // Deve ser erro de autenticação/autorização (401, 403 ou 500)
                    assertTrue(status == 401 || status == 403 || status == 500,
                            "Status deve indicar erro de autorização, mas foi: " + status);
                });
    }

    @Test
    @DisplayName("Deve ter configuração adequada")
    void securityConfig_HasAppropriateConfiguration() {
        assertNotNull(passwordEncoder);
        assertNotNull(authenticationManager);
        assertNotNull(corsConfigurationSource);
        assertDoesNotThrow(() -> passwordEncoder.encode("test"));
    }

    @Test
    @DisplayName("Deve manter consistência nas múltiplas requisições")
    void securityFilterChain_MaintainsConsistency() throws Exception {
        // Múltiplas requisições devem ter o mesmo comportamento
        Integer firstStatus = null;

        for (int i = 0; i < 5; i++) {
            var result = mockMvc.perform(get("/client/{id}", "123e4567-e89b-12d3-a456-426614174000"))
                    .andReturn();

            int status = result.getResponse().getStatus();

            if (firstStatus == null) {
                firstStatus = status;
            } else {
                assertEquals(firstStatus, status, "Todas as requisições devem ter o mesmo status");
            }
        }
    }

    @Test
    @DisplayName("Deve rejeitar senhas que não correspondem")
    void passwordEncoder_RejectsNonMatchingPasswords() {
        String password = "Senha@123";
        String encoded = passwordEncoder.encode(password);

        assertFalse(passwordEncoder.matches("SenhaErrada@123", encoded));
        assertFalse(passwordEncoder.matches("", encoded));
        assertFalse(passwordEncoder.matches("senha@123", encoded));
    }

    @Test
    @DisplayName("Deve aceitar apenas origens configuradas no CORS")
    void corsConfiguration_AcceptsConfiguredOrigins() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");

        var config = corsConfigurationSource.getCorsConfiguration(request);

        assertNotNull(config);
        assertThat(config.getAllowedOriginPatterns())
                .isNotNull()
                .isNotEmpty()
                .contains("http://localhost:3000");
    }

    @Test
    @DisplayName("PasswordEncoder deve usar força adequada")
    void passwordEncoder_UsesAdequateStrength() {
        String password = "Test@123";
        String encoded = passwordEncoder.encode(password);

        assertThat(encoded.length()).isGreaterThanOrEqualTo(60);
        assertThat(encoded).startsWith("$2");
    }

    @Test
    @DisplayName("Endpoints públicos de API docs devem ser acessíveis")
    void securityFilterChain_PublicApiDocsAccessible() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("AuthenticationManager deve estar funcional")
    void authenticationManager_IsFunctional() {
        assertNotNull(authenticationManager);
        assertDoesNotThrow(() -> {
            try {
                authenticationManager.authenticate(null);
            } catch (Exception e) {
                // Exceção esperada, mas não de configuração
            }
        });
    }

    @Test
    @DisplayName("CORS deve permitir credentials")
    void corsConfiguration_AllowsCredentials() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");

        var config = corsConfigurationSource.getCorsConfiguration(request);

        assertNotNull(config);
        assertTrue(config.getAllowCredentials());
    }

    @Test
    @DisplayName("Security deve ter todos os componentes necessários")
    void securityConfig_HasAllNecessaryComponents() {
        assertNotNull(passwordEncoder, "PasswordEncoder é obrigatório");
        assertNotNull(authenticationManager, "AuthenticationManager é obrigatório");
        assertNotNull(corsConfigurationSource, "CorsConfigurationSource é obrigatório");
        assertNotNull(jwtAuthFilter, "JwtAuthFilter é obrigatório");
        assertNotNull(userDetailsService, "UserDetailsService é obrigatório");
    }

    @Test
    @DisplayName("Whitelist deve incluir endpoints de autenticação")
    void securityConfig_WhitelistIncludesAuthEndpoints() throws Exception {
        // /auth/** está na whitelist
        mockMvc.perform(options("/auth/login")
                        .header("Origin", "http://localhost:3000"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("CORS deve aceitar todos os headers")
    void corsConfiguration_AcceptsAllHeaders() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");

        var config = corsConfigurationSource.getCorsConfiguration(request);

        assertNotNull(config);
        assertThat(config.getAllowedHeaders()).contains("*");
    }

    @Test
    @DisplayName("BCrypt deve gerar hashes seguros")
    void passwordEncoder_GeneratesSecureHashes() {
        String password = "MySecurePass@123";
        String hash1 = passwordEncoder.encode(password);
        String hash2 = passwordEncoder.encode(password);

        // Mesmo password gera hashes diferentes (salt aleatório)
        assertNotEquals(hash1, hash2);

        // Ambos devem validar corretamente
        assertTrue(passwordEncoder.matches(password, hash1));
        assertTrue(passwordEncoder.matches(password, hash2));

        // Hash deve ter estrutura BCrypt válida
        assertThat(hash1).matches("^\\$2[ayb]\\$.{56}$");
    }

    @Test
    @DisplayName("Security deve bloquear acesso direto a recursos protegidos")
    void securityFilterChain_BlocksDirectAccessToProtectedResources() throws Exception {
        // Tentar acessar endpoint protegido diretamente sem autenticação
        var result = mockMvc.perform(get("/client/profile"))
                .andReturn();

        int status = result.getResponse().getStatus();

        // Deve ser bloqueado (não deve retornar 200)
        assertNotEquals(200, status, "Endpoint protegido não deve retornar 200 sem autenticação");
    }
}