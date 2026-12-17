package br.com.academia.gestaopedidos.service;

import br.com.academia.gestaopedidos.dto.ProdutoRequest;
import br.com.academia.gestaopedidos.dto.ProdutoResponse;
import br.com.academia.gestaopedidos.entity.Categoria;
import br.com.academia.gestaopedidos.entity.Produto;
import br.com.academia.gestaopedidos.exception.ApiException;
import br.com.academia.gestaopedidos.repository.CategoriaRepository;
import br.com.academia.gestaopedidos.repository.ProdutoRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProdutoService {
    private final ProdutoRepository repository;
    private final CategoriaRepository categoriaRepository;

    public ProdutoService(ProdutoRepository repository, CategoriaRepository categoriaRepository) {
        this.repository = repository;
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponse> listar() {
        return repository.findAll().stream().map(ProdutoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProdutoResponse buscar(Long id) { return ProdutoResponse.from(obter(id)); }

    public ProdutoResponse criar(ProdutoRequest request) {
        Categoria categoria = obterCategoria(request.categoriaId());
        Produto produto = new Produto(request.nome().trim(), request.descricao().trim(), request.precoUnitario(),
                request.quantidadeEstoque(), categoria);
        return ProdutoResponse.from(repository.save(produto));
    }

    public ProdutoResponse atualizar(Long id, ProdutoRequest request) {
        Produto produto = obter(id);
        Categoria categoria = obterCategoria(request.categoriaId());
        produto.atualizar(request.nome().trim(), request.descricao().trim(), request.precoUnitario(),
                request.quantidadeEstoque(), categoria);
        return ProdutoResponse.from(produto);
    }

    public void excluir(Long id) { repository.delete(obter(id)); }

    private Produto obter(Long id) {
        return repository.findById(id).orElseThrow(() -> ApiException.notFound("Produto"));
    }

    private Categoria obterCategoria(Long id) {
        return categoriaRepository.findById(id).orElseThrow(() -> ApiException.notFound("Categoria"));
    }
}
