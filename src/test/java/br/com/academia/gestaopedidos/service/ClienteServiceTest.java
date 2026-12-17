package br.com.academia.gestaopedidos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.academia.gestaopedidos.dto.ClienteRequest;
import br.com.academia.gestaopedidos.dto.ClienteResponse;
import br.com.academia.gestaopedidos.entity.Cliente;
import br.com.academia.gestaopedidos.exception.ApiException;
import br.com.academia.gestaopedidos.repository.ClienteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {
    @Mock private ClienteRepository repository;
    @InjectMocks private ClienteService service;

    @Test
    void criaClienteComCpfFormatadoEEmailNormalizado() {
        when(repository.existsByCpf("52998224725")).thenReturn(false);
        when(repository.existsByEmail("ana@example.com")).thenReturn(false);
        when(repository.save(any(Cliente.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ClienteResponse response = service.criar(new ClienteRequest(
                " Ana Silva ", "529.982.247-25", " ANA@EXAMPLE.COM ", " 11999999999 "));

        assertThat(response.nomeCompleto()).isEqualTo("Ana Silva");
        assertThat(response.cpf()).isEqualTo("52998224725");
        assertThat(response.email()).isEqualTo("ana@example.com");
        assertThat(response.telefone()).isEqualTo("11999999999");
        verify(repository).save(any(Cliente.class));
    }

    @Test
    void rejeitaCpfComDigitosVerificadoresInvalidos() {
        assertThatThrownBy(() -> service.criar(new ClienteRequest(
                "Ana Silva", "111.111.111-11", "ana@example.com", "11999999999")))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus().value())
                .isEqualTo(400);

        verify(repository, never()).save(any());
    }

    @Test
    void rejeitaCpfDuplicadoComConflito() {
        when(repository.existsByCpf("52998224725")).thenReturn(true);

        assertThatThrownBy(() -> service.criar(new ClienteRequest(
                "Ana Silva", "52998224725", "ana@example.com", "11999999999")))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus().value())
                .isEqualTo(409);

        verify(repository, never()).save(any());
    }

    @Test
    void rejeitaEmailDuplicadoComConflito() {
        when(repository.existsByCpf("52998224725")).thenReturn(false);
        when(repository.existsByEmail("ana@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.criar(new ClienteRequest(
                "Ana Silva", "52998224725", "ANA@example.com", "11999999999")))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getStatus().value())
                .isEqualTo(409);

        verify(repository, never()).save(any());
    }
}
