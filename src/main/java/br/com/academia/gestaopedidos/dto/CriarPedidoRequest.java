package br.com.academia.gestaopedidos.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record CriarPedidoRequest(
        @NotNull(message = "O identificador do cliente é obrigatório.") Long clienteId,
        @NotEmpty(message = "O pedido deve conter pelo menos um produto.")
        List<@NotNull @Valid ItemRequest> itens) {

    public record ItemRequest(
            @NotNull(message = "O identificador do produto é obrigatório.") Long produtoId,
            @NotNull(message = "A quantidade é obrigatória.")
            @Positive(message = "A quantidade deve ser maior que zero.") Integer quantidade) {}
}
