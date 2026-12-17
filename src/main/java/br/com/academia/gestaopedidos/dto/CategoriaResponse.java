package br.com.academia.gestaopedidos.dto;

import br.com.academia.gestaopedidos.entity.Categoria;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Dados de uma categoria de produtos.")
public record CategoriaResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Papelaria") String nome,
        @Schema(example = "Materiais de escritório e estudo") String descricao) {
    public static CategoriaResponse from(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNome(), categoria.getDescricao());
    }
}
