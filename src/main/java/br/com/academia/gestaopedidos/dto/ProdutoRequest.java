package br.com.academia.gestaopedidos.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

public record ProdutoRequest(
        @Schema(description = "Nome do produto", example = "Caderno universitário")
        @NotBlank @Size(max = 150) String nome,
        @Schema(description = "Descrição do produto", example = "Caderno de 10 matérias")
        @NotBlank String descricao,
        @Schema(description = "Preço unitário, maior que zero", example = "19.90", minimum = "0.01")
        @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal precoUnitario,
        @Schema(description = "Quantidade disponível em estoque", example = "25", minimum = "0")
        @NotNull @PositiveOrZero Integer quantidadeEstoque,
        @Schema(description = "ID de uma categoria existente", example = "1")
        @NotNull Long categoriaId) {}
