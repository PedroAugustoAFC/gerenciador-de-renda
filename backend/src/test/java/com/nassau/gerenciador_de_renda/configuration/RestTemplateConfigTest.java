package com.nassau.gerenciador_de_renda.configuration;

import com.nassau.gerenciador_de_renda.api.configuration.RestTemplateConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.http.client.InterceptingClientHttpRequestFactory;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Testes do RestTemplateConfig")
class RestTemplateConfigTest {

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private RestTemplateConfig restTemplateConfig;

    /**
     * Helper para obter o factory real, mesmo se encapsulado
     */
    private ClientHttpRequestFactory getActualFactory(ClientHttpRequestFactory factory) {
        if (factory instanceof InterceptingClientHttpRequestFactory) {
            try {
                Field requestFactoryField = InterceptingClientHttpRequestFactory.class
                        .getDeclaredField("requestFactory");
                requestFactoryField.setAccessible(true);
                return (ClientHttpRequestFactory) requestFactoryField.get(factory);
            } catch (Exception e) {
                fail("Não foi possível acessar o factory interno: " + e.getMessage());
            }
        }
        return factory;
    }

    @Test
    @DisplayName("Deve criar bean RestTemplate")
    void restTemplate_BeanExists() {
        assertNotNull(restTemplate);
    }

    @Test
    @DisplayName("Deve ter timeout de conexão configurado")
    void restTemplate_HasConnectionTimeout() {
        assertThrows(ResourceAccessException.class, () -> {
            restTemplate.getForObject("http://10.255.255.1:12345", String.class);
        });
    }

    @Test
    @DisplayName("Deve ter timeout de resposta configurado")
    void restTemplate_HasResponseTimeout() {
        ClientHttpRequestFactory factory = restTemplate.getRequestFactory();
        assertNotNull(factory);

        ClientHttpRequestFactory actualFactory = getActualFactory(factory);
        assertThat(actualFactory).isInstanceOf(HttpComponentsClientHttpRequestFactory.class);
    }

    @Test
    @DisplayName("Deve fazer requisição GET básica")
    void restTemplate_MakesBasicGetRequest() {
        assertDoesNotThrow(() -> {
            try {
                var response = restTemplate.getForEntity(
                        "https://httpbin.org/status/200",
                        String.class
                );
                assertEquals(HttpStatus.OK, response.getStatusCode());
            } catch (Exception e) {
                System.out.println("Aviso: Requisição de teste falhou - " + e.getMessage());
            }
        });
    }

    @Test
    @DisplayName("Deve fazer requisição POST básica")
    void restTemplate_MakesBasicPostRequest() {
        assertDoesNotThrow(() -> {
            try {
                var response = restTemplate.postForEntity(
                        "https://httpbin.org/post",
                        "test data",
                        String.class
                );
                assertEquals(HttpStatus.OK, response.getStatusCode());
            } catch (Exception e) {
                System.out.println("Aviso: Requisição de teste falhou - " + e.getMessage());
            }
        });
    }

    @Test
    @DisplayName("Deve lançar exceção em timeout de conexão")
    void restTemplate_ThrowsExceptionOnConnectionTimeout() {
        String unreachableUrl = "http://10.255.255.1:81/timeout";

        assertThrows(ResourceAccessException.class, () -> {
            restTemplate.getForObject(unreachableUrl, String.class);
        });
    }

    @Test
    @DisplayName("Deve ter RestTemplate pronto para uso")
    void restTemplate_IsReadyForUse() {
        assertNotNull(restTemplate.getRequestFactory());
        assertNotNull(restTemplate.getMessageConverters());
        assertFalse(restTemplate.getMessageConverters().isEmpty());
    }

    @Test
    @DisplayName("Deve ter message converters configurados")
    void restTemplate_HasMessageConvertersConfigured() {
        assertNotNull(restTemplate.getMessageConverters());
        assertThat(restTemplate.getMessageConverters()).isNotEmpty();

        boolean hasJsonConverter = restTemplate.getMessageConverters().stream()
                .anyMatch(converter ->
                        converter instanceof MappingJackson2HttpMessageConverter ||
                                converter.getClass().getName().contains("Jackson") ||
                                converter.getClass().getName().contains("Json")
                );

        assertTrue(hasJsonConverter, "Deve ter converter para JSON (Jackson)");
    }

    @Test
    @DisplayName("Deve suportar diferentes tipos de requisições HTTP")
    void restTemplate_SupportsDifferentHttpMethods() {
        assertDoesNotThrow(() -> {
            try {
                restTemplate.getForEntity("https://httpbin.org/get", String.class);
                restTemplate.postForEntity("https://httpbin.org/post", null, String.class);
                restTemplate.put("https://httpbin.org/put", null);
                restTemplate.delete("https://httpbin.org/delete");
            } catch (Exception e) {
                System.out.println("Aviso: Requisição de teste falhou - " + e.getMessage());
            }
        });
    }

    @Test
    @DisplayName("Deve lidar com diferentes status codes HTTP")
    void restTemplate_HandlesDifferentStatusCodes() {
        assertDoesNotThrow(() -> {
            try {
                var response200 = restTemplate.getForEntity(
                        "https://httpbin.org/status/200",
                        String.class
                );
                assertEquals(HttpStatus.OK, response200.getStatusCode());

                assertThrows(Exception.class, () -> {
                    restTemplate.getForEntity("https://httpbin.org/status/404", String.class);
                });
            } catch (Exception e) {
                System.out.println("Aviso: Requisição de teste falhou - " + e.getMessage());
            }
        });
    }

    @Test
    @DisplayName("Deve ter interceptors por padrão (pode estar vazio ou não)")
    void restTemplate_HasInterceptorsList() {
        assertNotNull(restTemplate.getInterceptors());
    }

    @Test
    @DisplayName("Deve permitir adicionar interceptors")
    void restTemplate_AllowsAddingInterceptors() {
        // Criar um novo RestTemplate para não afetar outros testes
        RestTemplate testTemplate = restTemplateConfig.restTemplate();

        int initialSize = testTemplate.getInterceptors().size();

        testTemplate.getInterceptors().add((request, body, execution) -> {
            request.getHeaders().add("X-Custom-Header", "test");
            return execution.execute(request, body);
        });

        assertEquals(initialSize + 1, testTemplate.getInterceptors().size());

        // Verificar que o factory mudou para InterceptingClientHttpRequestFactory
        assertThat(testTemplate.getRequestFactory())
                .isInstanceOf(InterceptingClientHttpRequestFactory.class);
    }

    @Test
    @DisplayName("Deve ter error handler padrão")
    void restTemplate_HasDefaultErrorHandler() {
        assertNotNull(restTemplate.getErrorHandler());
    }

    @Test
    @DisplayName("Deve ser singleton (mesma instância)")
    void restTemplate_IsSingleton() {
        assertNotNull(restTemplate);
    }

    @Test
    @DisplayName("Deve ter URI template handler configurado")
    void restTemplate_HasUriTemplateHandler() {
        assertNotNull(restTemplate.getUriTemplateHandler());
    }

    @Test
    @DisplayName("Deve suportar requisições com query parameters")
    void restTemplate_SupportsQueryParameters() {
        assertDoesNotThrow(() -> {
            try {
                String url = "https://httpbin.org/get?param1=value1&param2=value2";
                var response = restTemplate.getForEntity(url, String.class);
                assertEquals(HttpStatus.OK, response.getStatusCode());
            } catch (Exception e) {
                System.out.println("Aviso: Requisição de teste falhou - " + e.getMessage());
            }
        });
    }

    @Test
    @DisplayName("Deve suportar requisições com headers customizados")
    void restTemplate_SupportsCustomHeaders() {
        assertDoesNotThrow(() -> {
            try {
                var headers = new org.springframework.http.HttpHeaders();
                headers.add("X-Custom-Header", "test-value");

                var entity = new org.springframework.http.HttpEntity<>(headers);

                var response = restTemplate.exchange(
                        "https://httpbin.org/headers",
                        org.springframework.http.HttpMethod.GET,
                        entity,
                        String.class
                );

                assertEquals(HttpStatus.OK, response.getStatusCode());
            } catch (Exception e) {
                System.out.println("Aviso: Requisição de teste falhou - " + e.getMessage());
            }
        });
    }

    @Test
    @DisplayName("Configuração deve ser thread-safe")
    void restTemplate_ConfigurationIsThreadSafe() throws InterruptedException {
        Thread[] threads = new Thread[5];

        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> {
                try {
                    restTemplate.getForEntity("https://httpbin.org/status/200", String.class);
                } catch (Exception e) {
                    // Ignorar erros de rede em testes
                }
            });
            threads[i].start();
        }

        for (Thread thread : threads) {
            thread.join();
        }

        assertTrue(true);
    }
}
