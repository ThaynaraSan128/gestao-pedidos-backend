package br.com.academia.gestaopedidos.service;

import br.com.academia.gestaopedidos.dto.CategoriaRequest;
import br.com.academia.gestaopedidos.dto.CategoriaResponse;
import br.com.academia.gestaopedidos.entity.Categoria;
import br.com.academia.gestaopedidos.exception.ApiException;
import br.com.academia.gestaopedidos.repository.CategoriaRepository;
import br.com.academia.gestaopedidos.repository.ProdutoRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoriaService {
    private final CategoriaRepository repository;
    private final ProdutoRepository produtoRepository;

    public CategoriaService(CategoriaRepository repository, ProdutoRepository produtoRepository) {
        this.repository = repository;
        this.produtoRepository = produtoRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar() {
        return repository.findAll().stream().map(CategoriaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CategoriaResponse buscar(Long id) { return CategoriaResponse.from(obter(id)); }

    public CategoriaResponse criar(CategoriaRequest request) {
        String nome = normalizarNome(request.nome());
        if (repository.existsByNomeIgnoreCase(nome)) throw ApiException.conflict("Categoria com esse nome já cadastrada.");
        return CategoriaResponse.from(repository.save(new Categoria(nome, normalizarDescricao(request.descricao()))));
    }

    public CategoriaResponse atualizar(Long id, CategoriaRequest request) {
        Categoria categoria = obter(id);
        String nome = normalizarNome(request.nome());
        if (repository.existsByNomeIgnoreCaseAndIdNot(nome, id)) throw ApiException.conflict("Categoria com esse nome já cadastrada.");
        categoria.atualizar(nome, normalizarDescricao(request.descricao()));
        return CategoriaResponse.from(categoria);
    }

    public void excluir(Long id) {
        Categoria categoria = obter(id);
        if (produtoRepository.existsByCategoriaId(id)) {
            throw ApiException.conflict("Não é possível excluir uma categoria que possui produtos.");
        }
        repository.delete(categoria);
    }

    private Categoria obter(Long id) {
        return repository.findById(id).orElseThrow(() -> ApiException.notFound("Categoria"));
    }
    private String normalizarNome(String nome) { return nome.trim(); }
    private String normalizarDescricao(String descricao) {
        return descricao == null || descricao.isBlank() ? null : descricao.trim();
    }
}
