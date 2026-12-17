package br.com.academia.gestaopedidos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PedidoServiceTest {
    @Mock private PedidoRepository pedidoRepository;
    @Mock private ClienteRepository clienteRepository;
    @Mock private ProdutoRepository produtoRepository;

    @InjectMocks private PedidoService service;

    private Cliente cliente;
    private Produto produto;

    @BeforeEach
    void setUp() {
        cliente = org.mockito.Mockito.mock(Cliente.class);
        when(cliente.getId()).thenReturn(7L);
        produto = org.mockito.Mockito.mock(Produto.class);
        when(produto.getId()).thenReturn(20L);
        when(produto.getNome()).thenReturn("Teclado");
        when(produto.getPrecoUnitario()).thenReturn(new BigDecimal("12.50"));
        when(clienteRepository.findById(7L)).thenReturn(Optional.of(cliente));
    }

    @Test
    void criaPedidoCalculaTotalAgrupaItensEBaixaEstoque() {
        when(produto.getQuantidadeEstoque()).thenReturn(10);
        when(produtoRepository.buscarParaAtualizarEstoque(anyCollection())).thenReturn(List.of(produto));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(invocation -> invocation.getArgument(0));
        CriarPedidoRequest request = new CriarPedidoRequest(7L, List.of(
                new CriarPedidoRequest.ItemRequest(20L, 2),
                new CriarPedidoRequest.ItemRequest(20L, 2)));

        PedidoResponse response = service.criar(request);

        assertThat(response.situacao()).isEqualTo(SituacaoPedido.CRIADO);
        assertThat(response.valorTotal()).isEqualByComparingTo("50.00");
        assertThat(response.itens()).singleElement().satisfies(item -> {
            assertThat(item.produtoId()).isEqualTo(20L);
            assertThat(item.quantidade()).isEqualTo(4);
            assertThat(item.precoUnitario()).isEqualByComparingTo("12.50");
            assertThat(item.subtotal()).isEqualByComparingTo("50.00");
        });
        verify(produto).baixarEstoque(4);
        verify(pedidoRepository).save(any(Pedido.class));
    }

    @Test
    void rejeitaPedidoQuandoClienteNaoExiste() {
        when(clienteRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.criar(request(2)))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus().value())
                .isEqualTo(404);
        verify(produtoRepository, never()).buscarParaAtualizarEstoque(anyCollection());
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void rejeitaPedidoQuandoProdutoNaoExiste() {
        when(produtoRepository.buscarParaAtualizarEstoque(anyCollection())).thenReturn(List.of());

        assertThatThrownBy(() -> service.criar(request(2)))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus().value())
                .isEqualTo(404);
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void rejeitaPedidoComEstoqueInsuficienteSemSalvarOuBaixarEstoque() {
        when(produto.getQuantidadeEstoque()).thenReturn(1);
        when(produtoRepository.buscarParaAtualizarEstoque(anyCollection())).thenReturn(List.of(produto));

        assertThatThrownBy(() -> service.criar(request(2)))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus().value())
                .isEqualTo(409);
        verify(produto, never()).baixarEstoque(anyInt());
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void rejeitaProdutoComPrecoInvalidoSemBaixarEstoque() {
        when(produto.getQuantidadeEstoque()).thenReturn(10);
        when(produto.getPrecoUnitario()).thenReturn(BigDecimal.ZERO);
        when(produtoRepository.buscarParaAtualizarEstoque(anyCollection())).thenReturn(List.of(produto));

        assertThatThrownBy(() -> service.criar(request(1)))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus().value())
                .isEqualTo(409);
        verify(produto, never()).baixarEstoque(anyInt());
        verify(pedidoRepository, never()).save(any());
    }

    @Test
    void rejeitaSomaDeQuantidadesQueExcedeInteiro() {
        CriarPedidoRequest request = new CriarPedidoRequest(7L, List.of(
                new CriarPedidoRequest.ItemRequest(20L, Integer.MAX_VALUE),
                new CriarPedidoRequest.ItemRequest(20L, 1)));

        assertThatThrownBy(() -> service.criar(request))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus().value())
                .isEqualTo(400);
        verify(produtoRepository, never()).buscarParaAtualizarEstoque(anyCollection());
    }

    @Test
    void finalizaPedidoCriado() {
        Pedido pedido = pedidoCriado();
        when(pedidoRepository.buscarParaAtualizar(42L)).thenReturn(Optional.of(pedido));

        PedidoResponse response = service.finalizar(42L);

        assertThat(response.situacao()).isEqualTo(SituacaoPedido.FINALIZADO);
    }

    @Test
    void naoPermiteFinalizarPedidoQueJaFoiFinalizado() {
        Pedido pedido = pedidoCriado();
        pedido.finalizar();
        when(pedidoRepository.buscarParaAtualizar(42L)).thenReturn(Optional.of(pedido));

        assertThatThrownBy(() -> service.finalizar(42L))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus().value())
                .isEqualTo(409);
    }

    @Test
    void cancelaPedidoERepõeEstoque() {
        when(produto.getQuantidadeEstoque()).thenReturn(5);
        Pedido pedido = pedidoCriado();
        pedido.adicionarItem(new ItemPedido(produto, 3, new BigDecimal("12.50")));
        when(pedidoRepository.buscarParaAtualizar(42L)).thenReturn(Optional.of(pedido));
        when(produtoRepository.buscarParaAtualizarEstoque(anyCollection())).thenReturn(List.of(produto));

        PedidoResponse response = service.cancelar(42L);

        assertThat(response.situacao()).isEqualTo(SituacaoPedido.CANCELADO);
        verify(produto).reporEstoque(3);
    }

    @Test
    void naoPermiteCancelarPedidoFinalizado() {
        Pedido pedido = pedidoCriado();
        pedido.finalizar();
        when(pedidoRepository.buscarParaAtualizar(42L)).thenReturn(Optional.of(pedido));

        assertThatThrownBy(() -> service.cancelar(42L))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus().value())
                .isEqualTo(409);
        verify(produtoRepository, never()).buscarParaAtualizarEstoque(anyCollection());
    }

    @Test
    void rejeitaCancelamentoQuandoReposicaoEstourariaEstoque() {
        when(produto.getQuantidadeEstoque()).thenReturn(Integer.MAX_VALUE);
        Pedido pedido = pedidoCriado();
        pedido.adicionarItem(new ItemPedido(produto, 1, new BigDecimal("12.50")));
        when(pedidoRepository.buscarParaAtualizar(42L)).thenReturn(Optional.of(pedido));
        when(produtoRepository.buscarParaAtualizarEstoque(anyCollection())).thenReturn(List.of(produto));

        assertThatThrownBy(() -> service.cancelar(42L))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus().value())
                .isEqualTo(409);
        verify(produto, never()).reporEstoque(anyInt());
        assertThat(pedido.getSituacao()).isEqualTo(SituacaoPedido.CRIADO);
    }

    private CriarPedidoRequest request(int quantidade) {
        return new CriarPedidoRequest(7L, List.of(new CriarPedidoRequest.ItemRequest(20L, quantidade)));
    }

    private Pedido pedidoCriado() {
        return new Pedido(cliente, Instant.parse("2026-01-01T00:00:00Z"));
    }
}
