package br.com.academia.gestaopedidos.dto;

import br.com.academia.gestaopedidos.entity.Produto;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Dados de um produto e sua categoria.")
public record ProdutoResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Caderno universitário") String nome,
        @Schema(example = "Caderno de 10 matérias") String descricao,
        @Schema(example = "19.90") BigDecimal precoUnitario,
        @Schema(example = "25") Integer quantidadeEstoque,
        @Schema(example = "1") Long categoriaId,
        @Schema(example = "Papelaria") String categoriaNome) {
    public static ProdutoResponse from(Produto produto) {
        return new ProdutoResponse(produto.getId(), produto.getNome(), produto.getDescricao(),
                produto.getPrecoUnitario(), produto.getQuantidadeEstoque(), produto.getCategoria().getId(),
                produto.getCategoria().getNome());
    }
}
