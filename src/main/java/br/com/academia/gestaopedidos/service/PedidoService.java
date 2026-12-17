package br.com.academia.gestaopedidos.service;

import br.com.academia.gestaopedidos.dto.CriarPedidoRequest;
import br.com.academia.gestaopedidos.dto.PedidoResponse;
import br.com.academia.gestaopedidos.entity.Cliente;
import br.com.academia.gestaopedidos.entity.ItemPedido;
import br.com.academia.gestaopedidos.entity.Pedido;
import br.com.academia.gestaopedidos.entity.Produto;
import br.com.academia.gestaopedidos.entity.SituacaoPedido;
import br.com.academia.gestaopedidos.exception.ApiException;
import br.com.academia.gestaopedidos.repository.ClienteRepository;
import br.com.academia.gestaopedidos.repository.PedidoRepository;
import br.com.academia.gestaopedidos.repository.ProdutoRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoService {
    private final PedidoRepository pedidoRepository;
    private final ClienteRepository clienteRepository;
    private final ProdutoRepository produtoRepository;

    public PedidoService(PedidoRepository pedidoRepository, ClienteRepository clienteRepository,
                         ProdutoRepository produtoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.clienteRepository = clienteRepository;
        this.produtoRepository = produtoRepository;
    }

    @Transactional
    public PedidoResponse criar(CriarPedidoRequest request) {
        Cliente cliente = clienteRepository.findById(request.clienteId())
                .orElseThrow(() -> ApiException.notFound("Cliente"));

        Map<Long, Integer> quantidades = new TreeMap<>();
        try {
            request.itens().forEach(item -> quantidades.merge(
                    item.produtoId(), item.quantidade(), (a, b) -> Math.addExact(a, b)));
        } catch (ArithmeticException exception) {
            throw ApiException.badRequest("A quantidade total solicitada excede o limite permitido.");
        }

        List<Produto> produtos = produtoRepository.buscarParaAtualizarEstoque(quantidades.keySet());
        if (produtos.size() != quantidades.size()) {
            var existentes = produtos.stream().map(Produto::getId).collect(Collectors.toSet());
            Long ausente = quantidades.keySet().stream().filter(id -> !existentes.contains(id)).findFirst().orElse(null);
            throw ApiException.notFound("Produto " + ausente);
        }

        Map<Long, Produto> produtosPorId = produtos.stream()
                .collect(Collectors.toMap(Produto::getId, Function.identity()));
        Pedido pedido = new Pedido(cliente, Instant.now());
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Long, Integer> entrada : quantidades.entrySet()) {
            Produto produto = produtosPorId.get(entrada.getKey());
            int quantidade = entrada.getValue();
            if (produto.getQuantidadeEstoque() < quantidade) {
                throw ApiException.conflict("Estoque insuficiente para o produto " + produto.getNome() + ".");
            }
            BigDecimal precoVigente = produto.getPrecoUnitario();
            if (precoVigente == null || precoVigente.signum() <= 0) {
                throw ApiException.conflict("O produto " + produto.getNome() + " possui preço inválido.");
            }
            produto.baixarEstoque(quantidade);
            pedido.adicionarItem(new ItemPedido(produto, quantidade, precoVigente));
            total = total.add(precoVigente.multiply(BigDecimal.valueOf(quantidade)));
        }

        pedido.definirValorTotal(total);
        return PedidoResponse.from(pedidoRepository.save(pedido));
    }

    @Transactional(readOnly = true)
    public PedidoResponse buscar(Long id) {
        return PedidoResponse.from(pedidoRepository.buscarComItens(id)
                .orElseThrow(() -> ApiException.notFound("Pedido")));
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listar(Long clienteId, SituacaoPedido situacao) {
        List<Pedido> pedidos;
        if (clienteId != null && situacao != null) {
            pedidos = pedidoRepository.listarPorClienteESituacao(clienteId, situacao);
        } else if (clienteId != null) {
            pedidos = pedidoRepository.listarPorCliente(clienteId);
        } else if (situacao != null) {
            pedidos = pedidoRepository.listarPorSituacao(situacao);
        } else {
            pedidos = pedidoRepository.listarComItens();
        }
        return pedidos.stream().map(PedidoResponse::from).toList();
    }

    @Transactional
    public PedidoResponse finalizar(Long id) {
        Pedido pedido = pedidoRepository.buscarParaAtualizar(id)
                .orElseThrow(() -> ApiException.notFound("Pedido"));
        if (pedido.getSituacao() != SituacaoPedido.CRIADO) {
            throw ApiException.conflict("Somente pedidos com situação CRIADO podem ser finalizados.");
        }
        pedido.finalizar();
        return PedidoResponse.from(pedido);
    }

    @Transactional
    public PedidoResponse cancelar(Long id) {
        Pedido pedido = pedidoRepository.buscarParaAtualizar(id)
                .orElseThrow(() -> ApiException.notFound("Pedido"));
        if (pedido.getSituacao() != SituacaoPedido.CRIADO) {
            throw ApiException.conflict("Somente pedidos com situação CRIADO podem ser cancelados.");
        }

        Map<Long, Integer> quantidades = new TreeMap<>();
        pedido.getItens().forEach(item -> quantidades.merge(
                item.getProduto().getId(), item.getQuantidade(), (a, b) -> Math.addExact(a, b)));
        List<Produto> produtos = produtoRepository.buscarParaAtualizarEstoque(quantidades.keySet());
        if (produtos.size() != quantidades.size()) {
            throw ApiException.notFound("Produto vinculado ao pedido");
        }
        Map<Long, Produto> produtosPorId = produtos.stream()
                .collect(Collectors.toMap(Produto::getId, Function.identity()));
        quantidades.forEach((produtoId, quantidade) -> {
            Produto produto = produtosPorId.get(produtoId);
            if (produto.getQuantidadeEstoque() > Integer.MAX_VALUE - quantidade) {
                throw ApiException.conflict("A reposição excede a capacidade do estoque do produto "
                        + produto.getNome() + ".");
            }
            produto.reporEstoque(quantidade);
        });
        pedido.cancelar();
        return PedidoResponse.from(pedido);
    }
}
