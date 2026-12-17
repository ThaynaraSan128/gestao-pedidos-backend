package br.com.academia.gestaopedidos.dto;

import br.com.academia.gestaopedidos.entity.Pedido;
import br.com.academia.gestaopedidos.entity.SituacaoPedido;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PedidoResponse(Long id, Long clienteId, Instant dataCriacao,
                             SituacaoPedido situacao, BigDecimal valorTotal,
                             List<ItemResponse> itens) {
    public record ItemResponse(Long produtoId, String nomeProduto, Integer quantidade,
                               BigDecimal precoUnitario, BigDecimal subtotal) {}

    public static PedidoResponse from(Pedido pedido) {
        List<ItemResponse> itens = pedido.getItens().stream()
                .map(item -> new ItemResponse(
                        item.getProduto().getId(), item.getProduto().getNome(), item.getQuantidade(),
                        item.getPrecoUnitario(),
                        item.getPrecoUnitario().multiply(BigDecimal.valueOf(item.getQuantidade()))))
                .toList();
        return new PedidoResponse(pedido.getId(), pedido.getCliente().getId(), pedido.getDataCriacao(),
                pedido.getSituacao(), pedido.getValorTotal(), itens);
    }
}
