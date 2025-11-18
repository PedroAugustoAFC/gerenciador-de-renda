package com.nassau.gerenciador_de_renda.client.dto;

import com.nassau.gerenciador_de_renda.api.client.dto.ClientUpdateDTO;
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

class ClientUpdateDTOTest {

    private static Validator validator;
    private ClientUpdateDTO updateDTO;

    @BeforeAll
    static void setUpValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @BeforeEach
    void setUp() {
        updateDTO = new ClientUpdateDTO();
    }

    @Test
    @DisplayName("Deve validar DTO vazio (todos os campos opcionais)")
    void validate_WithEmptyDTO_NoViolations() {
        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Deve validar nome válido")
    void validate_WithValidName_NoViolations() {
        updateDTO.setName("João Silva");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Deve invalidar nome com menos de 3 caracteres")
    void validate_WithShortName_HasViolation() {
        updateDTO.setName("Jo");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("name") &&
                        v.getMessage().contains("minimo 3")
        );
    }

    @Test
    @DisplayName("Deve invalidar nome com mais de 60 caracteres")
    void validate_WithLongName_HasViolation() {
        updateDTO.setName("A".repeat(61));

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isNotEmpty();
    }

    @Test
    @DisplayName("Deve invalidar nome com números")
    void validate_WithNumbersInName_HasViolation() {
        updateDTO.setName("João123");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("name") &&
                        v.getMessage().contains("apenas letras")
        );
    }

    @Test
    @DisplayName("Deve validar nome com acentos e hífens")
    void validate_WithAccentsAndHyphens_NoViolations() {
        updateDTO.setName("José María-García");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Deve validar email válido")
    void validate_WithValidEmail_NoViolations() {
        updateDTO.setEmail("joao@email.com");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Deve invalidar email inválido")
    void validate_WithInvalidEmail_HasViolation() {
        updateDTO.setEmail("email-invalido");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("email") &&
                        v.getMessage().contains("invalido")
        );
    }

    @Test
    @DisplayName("Deve validar diversos formatos de email")
    void validate_WithVariousValidEmails_NoViolations() {
        String[] validEmails = {
                "user@example.com",
                "user.name@example.com",
                "user+tag@example.co.uk",
                "user_name@example.com"
        };

        for (String email : validEmails) {
            updateDTO.setEmail(email);
            Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);
            assertThat(violations).isEmpty();
        }
    }

    @Test
    @DisplayName("Deve validar senha forte")
    void validate_WithStrongPassword_NoViolations() {
        updateDTO.setPassword("Senha@123");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Deve invalidar senha com menos de 8 caracteres")
    void validate_WithShortPassword_HasViolation() {
        updateDTO.setPassword("Sen@1");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("password") &&
                        v.getMessage().contains("minimo 8")
        );
    }

    @Test
    @DisplayName("Deve invalidar senha sem letra")
    void validate_WithPasswordWithoutLetter_HasViolation() {
        updateDTO.setPassword("12345678@");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("password") &&
                        v.getMessage().contains("letra")
        );
    }

    @Test
    @DisplayName("Deve invalidar senha sem número")
    void validate_WithPasswordWithoutNumber_HasViolation() {
        updateDTO.setPassword("SenhaForte@");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("password") &&
                        v.getMessage().contains("número")
        );
    }

    @Test
    @DisplayName("Deve invalidar senha sem símbolo")
    void validate_WithPasswordWithoutSymbol_HasViolation() {
        updateDTO.setPassword("Senha1234");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
                v.getPropertyPath().toString().equals("password") &&
                        v.getMessage().contains("símbolo")
        );
    }

    @Test
    @DisplayName("Deve validar múltiplas senhas fortes")
    void validate_WithVariousStrongPasswords_NoViolations() {
        String[] strongPasswords = {
                "Senha@123",
                "P@ssw0rd!",
                "MyP@ss123",
                "Secur3#Pass"
        };

        for (String password : strongPasswords) {
            updateDTO.setPassword(password);
            Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);
            assertThat(violations).isEmpty();
        }
    }

    @Test
    @DisplayName("Deve testar getters e setters")
    void testGettersAndSetters() {
        updateDTO.setName("Maria Santos");
        assertThat(updateDTO.getName()).isEqualTo("Maria Santos");

        updateDTO.setEmail("maria@email.com");
        assertThat(updateDTO.getEmail()).isEqualTo("maria@email.com");

        updateDTO.setPassword("Maria@123");
        assertThat(updateDTO.getPassword()).isEqualTo("Maria@123");
    }

    @Test
    @DisplayName("Deve validar atualização apenas do nome")
    void validate_WithOnlyName_NoViolations() {
        updateDTO.setName("João Silva");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isEmpty();
        assertThat(updateDTO.getEmail()).isNull();
        assertThat(updateDTO.getPassword()).isNull();
    }

    @Test
    @DisplayName("Deve validar atualização apenas do email")
    void validate_WithOnlyEmail_NoViolations() {
        updateDTO.setEmail("joao@email.com");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isEmpty();
        assertThat(updateDTO.getName()).isNull();
        assertThat(updateDTO.getPassword()).isNull();
    }

    @Test
    @DisplayName("Deve validar atualização apenas da senha")
    void validate_WithOnlyPassword_NoViolations() {
        updateDTO.setPassword("Senha@123");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isEmpty();
        assertThat(updateDTO.getName()).isNull();
        assertThat(updateDTO.getEmail()).isNull();
    }

    @Test
    @DisplayName("Deve validar atualização de todos os campos")
    void validate_WithAllFields_NoViolations() {
        updateDTO.setName("João Silva");
        updateDTO.setEmail("joao@email.com");
        updateDTO.setPassword("Senha@123");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Deve identificar múltiplas violações")
    void validate_WithMultipleInvalidFields_HasMultipleViolations() {
        updateDTO.setName("Jo");
        updateDTO.setEmail("email-invalido");
        updateDTO.setPassword("123");

        Set<ConstraintViolation<ClientUpdateDTO>> violations = validator.validate(updateDTO);

        assertThat(violations).hasSizeGreaterThanOrEqualTo(3);
    }

    @Test
    @DisplayName("Deve comparar DTOs iguais")
    void equals_WithSameData_ReturnsTrue() {
        ClientUpdateDTO dto1 = new ClientUpdateDTO();
        dto1.setName("João Silva");
        dto1.setEmail("joao@email.com");

        ClientUpdateDTO dto2 = new ClientUpdateDTO();
        dto2.setName("João Silva");
        dto2.setEmail("joao@email.com");

        assertThat(dto1).isEqualTo(dto2);
    }

    @Test
    @DisplayName("Deve manter consistência de hashCode")
    void hashCode_WithSameData_ReturnsSameHashCode() {
        ClientUpdateDTO dto1 = new ClientUpdateDTO();
        dto1.setName("João Silva");

        ClientUpdateDTO dto2 = new ClientUpdateDTO();
        dto2.setName("João Silva");

        assertThat(dto1.hashCode()).isEqualTo(dto2.hashCode());
    }
}

