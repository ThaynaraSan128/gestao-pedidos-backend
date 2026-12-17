package br.com.academia.gestaopedidos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record CategoriaRequest(
        @Schema(description = "Nome único da categoria", example = "Papelaria")
        @NotBlank @Size(max = 100) String nome,
        @Schema(description = "Descrição da categoria", example = "Materiais de escritório e estudo")
        @Size(max = 500) String descricao) {}
