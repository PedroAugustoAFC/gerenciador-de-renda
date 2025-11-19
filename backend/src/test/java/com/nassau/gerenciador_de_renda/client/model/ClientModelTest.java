package com.nassau.gerenciador_de_renda.client.model;

import com.nassau.gerenciador_de_renda.api.client.model.Client;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ClientModelTest {

    private static Validator validator;
    private Client client;

    @BeforeAll
    static void setUpValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @BeforeEach
    void setUp() {
        client = new Client();
        client.setName("João Silva");
        client.setEmail("joao@email.com");
        client.setPassword("Senha@123");
    }

    @Test
    @DisplayName("Deve validar cliente com dados válidos")
    void validate_WithValidData_NoViolations() {
        Set<ConstraintViolation<Client>> violations = validator.validate(client);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Deve invalidar nome com menos de 3 caracteres")
    void validate_WithShortName_HasViolation() {
        client.setName("Jo");

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("name") &&
                        v.getMessage().contains("minimo 3")
        );
    }

    @Test
    @DisplayName("Deve invalidar nome com mais de 60 caracteres")
    void validate_WithLongName_HasViolation() {
        client.setName("A".repeat(61));

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("name")
        );
    }

    @Test
    @DisplayName("Deve invalidar nome com números")
    void validate_WithNumbersInName_HasViolation() {
        client.setName("João Silva123");

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("name") &&
                        v.getMessage().contains("apenas letras")
        );
    }

    @Test
    @DisplayName("Deve validar nome com acentos")
    void validate_WithAccentedName_NoViolations() {
        client.setName("José María García");

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Deve validar nome com hífens")
    void validate_WithHyphenInName_NoViolations() {
        client.setName("Ana-Maria");

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Deve invalidar nome vazio")
    void validate_WithEmptyName_HasViolation() {
        client.setName("");

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("name")
        );
    }

    @Test
    @DisplayName("Deve invalidar nome null")
    void validate_WithNullName_HasViolation() {
        client.setName(null);

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("name")
        );
    }

    @Test
    @DisplayName("Deve invalidar email inválido")
    void validate_WithInvalidEmail_HasViolation() {
        client.setEmail("email-invalido");

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("email") &&
                        v.getMessage().contains("invalido")
        );
    }

    @Test
    @DisplayName("Deve invalidar email vazio")
    void validate_WithEmptyEmail_HasViolation() {
        client.setEmail("");

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("email")
        );
    }

    @Test
    @DisplayName("Deve invalidar email null")
    void validate_WithNullEmail_HasViolation() {
        client.setEmail(null);

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("email")
        );
    }

    @Test
    @DisplayName("Deve validar diferentes formatos de email válidos")
    void validate_WithVariousValidEmails_NoViolations() {
        String[] validEmails = {
                "user@example.com",
                "user.name@example.com",
                "user+tag@example.co.uk",
                "user_name@example.com"
        };

        for (String email : validEmails) {
            client.setEmail(email);
            Set<ConstraintViolation<Client>> violations = validator.validate(client);
            assertThat(violations).isEmpty();
        }
    }

    @Test
    @DisplayName("Deve invalidar senha com menos de 8 caracteres")
    void validate_WithShortPassword_HasViolation() {
        client.setPassword("Sen@1");

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("password") &&
                        v.getMessage().contains("minimo 8")
        );
    }

    @Test
    @DisplayName("Deve invalidar senha sem letra")
    void validate_WithPasswordWithoutLetter_HasViolation() {
        client.setPassword("12345678@");

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("password") &&
                        v.getMessage().contains("letra")
        );
    }

    @Test
    @DisplayName("Deve invalidar senha sem número")
    void validate_WithPasswordWithoutNumber_HasViolation() {
        client.setPassword("SenhaForte@");

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("password") &&
                        v.getMessage().contains("número")
        );
    }

    @Test
    @DisplayName("Deve invalidar senha sem símbolo")
    void validate_WithPasswordWithoutSymbol_HasViolation() {
        client.setPassword("Senha1234");

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("password") &&
                        v.getMessage().contains("símbolo")
        );
    }

    @Test
    @DisplayName("Deve validar senha forte")
    void validate_WithStrongPassword_NoViolations() {
        String[] strongPasswords = {
                "Senha@123",
                "P@ssw0rd!",
                "MyP@ss123",
                "Secur3#Pass"
        };

        for (String password : strongPasswords) {
            client.setPassword(password);
            Set<ConstraintViolation<Client>> violations = validator.validate(client);
            assertThat(violations).isEmpty();
        }
    }

    @Test
    @DisplayName("Deve invalidar senha vazia")
    void validate_WithEmptyPassword_HasViolation() {
        client.setPassword("");

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("password")
        );
    }

    @Test
    @DisplayName("Deve invalidar senha null")
    void validate_WithNullPassword_HasViolation() {
        client.setPassword(null);

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("password")
        );
    }

    @Test
    @DisplayName("Deve testar getters e setters")
    void testGettersAndSetters() {
        Client newClient = new Client();

        newClient.setName("Maria Santos");
        assertThat(newClient.getName()).isEqualTo("Maria Santos");

        newClient.setEmail("maria@email.com");
        assertThat(newClient.getEmail()).isEqualTo("maria@email.com");

        newClient.setPassword("Maria@123");
        assertThat(newClient.getPassword()).isEqualTo("Maria@123");
    }

    @Test
    @DisplayName("Deve validar múltiplas violações simultaneamente")
    void validate_WithMultipleViolations_HasAllViolations() {
        client.setName("Jo");
        client.setEmail("email-invalido");
        client.setPassword("123");

        Set<ConstraintViolation<Client>> violations = validator.validate(client);

        assertThat(violations).hasSizeGreaterThanOrEqualTo(3);
    }
}
