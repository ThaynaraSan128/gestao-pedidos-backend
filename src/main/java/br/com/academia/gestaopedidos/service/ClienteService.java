package br.com.academia.gestaopedidos.service;

import br.com.academia.gestaopedidos.dto.ClienteRequest;
import br.com.academia.gestaopedidos.dto.ClienteResponse;
import br.com.academia.gestaopedidos.entity.Cliente;
import br.com.academia.gestaopedidos.exception.ApiException;
import br.com.academia.gestaopedidos.repository.ClienteRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ClienteService {
    private final ClienteRepository repository;

    public ClienteService(ClienteRepository repository) { this.repository = repository; }

    @Transactional(readOnly = true)
    public List<ClienteResponse> listar() {
        return repository.findAll().stream().map(ClienteResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscar(Long id) { return ClienteResponse.from(obter(id)); }

    public ClienteResponse criar(ClienteRequest request) {
        String cpf = normalizarCpf(request.cpf());
        validarCpf(cpf);
        String email = normalizarEmail(request.email());
        if (repository.existsByCpf(cpf)) throw ApiException.conflict("CPF já cadastrado.");
        if (repository.existsByEmail(email)) throw ApiException.conflict("E-mail já cadastrado.");
        return ClienteResponse.from(repository.save(new Cliente(request.nomeCompleto().trim(), cpf, email,
                request.telefone().trim())));
    }

    public ClienteResponse atualizar(Long id, ClienteRequest request) {
        Cliente cliente = obter(id);
        String cpf = normalizarCpf(request.cpf());
        validarCpf(cpf);
        String email = normalizarEmail(request.email());
        if (repository.existsByCpfAndIdNot(cpf, id)) throw ApiException.conflict("CPF já cadastrado.");
        if (repository.existsByEmailAndIdNot(email, id)) throw ApiException.conflict("E-mail já cadastrado.");
        cliente.atualizar(request.nomeCompleto().trim(), cpf, email, request.telefone().trim());
        return ClienteResponse.from(cliente);
    }

    public void excluir(Long id) { repository.delete(obter(id)); }

    private Cliente obter(Long id) {
        return repository.findById(id).orElseThrow(() -> ApiException.notFound("Cliente"));
    }

    private String normalizarCpf(String cpf) {
        String valor = cpf.trim();
        if (!valor.matches("\\d{11}") && !valor.matches("\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}")) {
            throw ApiException.badRequest("CPF inválido.");
        }
        return valor.replaceAll("\\D", "");
    }
    private String normalizarEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }

    private void validarCpf(String cpf) {
        if (!cpf.matches("\\d{11}") || cpf.chars().distinct().count() == 1) {
            throw ApiException.badRequest("CPF inválido.");
        }
        int primeiro = digitoCpf(cpf, 9);
        int segundo = digitoCpf(cpf, 10);
        if (cpf.charAt(9) - '0' != primeiro || cpf.charAt(10) - '0' != segundo) {
            throw ApiException.badRequest("CPF inválido.");
        }
    }

    private int digitoCpf(String cpf, int limite) {
        int soma = 0;
        for (int i = 0; i < limite; i++) soma += (cpf.charAt(i) - '0') * (limite + 1 - i);
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
