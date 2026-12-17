package br.com.academia.gestaopedidos.repository;

import br.com.academia.gestaopedidos.entity.Produto;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {
    boolean existsByCategoriaId(Long categoriaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Produto p where p.id in :ids order by p.id")
    List<Produto> buscarParaAtualizarEstoque(@Param("ids") Collection<Long> ids);

    @Query("select case when count(i) > 0 then true else false end from ItemPedido i where i.produto.id = :produtoId")
    boolean estaVinculadoAPedido(@Param("produtoId") Long produtoId);
}
