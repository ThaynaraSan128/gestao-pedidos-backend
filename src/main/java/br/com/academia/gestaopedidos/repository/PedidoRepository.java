package br.com.academia.gestaopedidos.repository;

import br.com.academia.gestaopedidos.entity.Pedido;
import br.com.academia.gestaopedidos.entity.SituacaoPedido;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.id = :id")
    Optional<Pedido> buscarParaAtualizar(@Param("id") Long id);

    @EntityGraph(attributePaths = {"itens", "itens.produto"})
    @Query("select distinct p from Pedido p where p.id = :id")
    Optional<Pedido> buscarComItens(@Param("id") Long id);

    @EntityGraph(attributePaths = {"itens", "itens.produto"})
    @Query("select distinct p from Pedido p")
    List<Pedido> listarComItens();

    @EntityGraph(attributePaths = {"itens", "itens.produto"})
    @Query("select distinct p from Pedido p where p.cliente.id = :clienteId")
    List<Pedido> listarPorCliente(@Param("clienteId") Long clienteId);

    @EntityGraph(attributePaths = {"itens", "itens.produto"})
    @Query("select distinct p from Pedido p where p.situacao = :situacao")
    List<Pedido> listarPorSituacao(@Param("situacao") SituacaoPedido situacao);

    @EntityGraph(attributePaths = {"itens", "itens.produto"})
    @Query("select distinct p from Pedido p where p.cliente.id = :clienteId and p.situacao = :situacao")
    List<Pedido> listarPorClienteESituacao(@Param("clienteId") Long clienteId,
                                           @Param("situacao") SituacaoPedido situacao);
}
