package br.com.academia.gestaopedidos.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record ClienteRequest(
        @Schema(description = "Nome completo do cliente", example = "Maria Silva")
        @NotBlank @Size(max = 150) String nomeCompleto,
        @Schema(description = "CPF com ou sem pontuação; armazenado sem pontuação", example = "52998224725")
        @NotBlank @Size(max = 14) String cpf,
        @Schema(description = "E-mail único", example = "maria.silva@example.com")
        @NotBlank @Email @Size(max = 254) String email,
        @Schema(description = "Telefone para contato", example = "11987654321")
        @NotBlank @Size(max = 20) String telefone) {}
