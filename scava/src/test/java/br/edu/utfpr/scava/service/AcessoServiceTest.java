package br.edu.utfpr.scava.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

import br.edu.utfpr.scava.dto.AcessoValidacaoResponse;
import br.edu.utfpr.scava.exception.AcessoNegadoException;
import br.edu.utfpr.scava.exception.AuditoriaIndisponivelException;
import br.edu.utfpr.scava.exception.RequisicaoInvalidaException;
import br.edu.utfpr.scava.model.RegistroAcesso;
import br.edu.utfpr.scava.model.StatusAcesso;
import br.edu.utfpr.scava.model.Veiculo;
import br.edu.utfpr.scava.repository.VeiculoRepository;

@ExtendWith(MockitoExtension.class)
class AcessoServiceTest {

    @Mock
    private VeiculoRepository veiculoRepository;

    @Mock
    private AuditoriaService auditoriaService;

    private AcessoService acessoService;

    @BeforeEach
    void setUp() {
        acessoService = new AcessoService(veiculoRepository, auditoriaService);
    }

    @Test
    void shouldAllowAuthorizedVehicleAndAuditNormalizedPlate() {
        Veiculo veiculo = vehicle(true);
        when(veiculoRepository.findByPlacaIgnoreCase("ABC123")).thenReturn(Optional.of(veiculo));
        when(auditoriaService.registrar(any(RegistroAcesso.class))).thenReturn(true);

        AcessoValidacaoResponse response = acessoService.validarAcesso(" ab-c 123 ");

        assertEquals(new AcessoValidacaoResponse("ABC123", "Ana", "Apt 102"), response);
        ArgumentCaptor<RegistroAcesso> registroCaptor = ArgumentCaptor.forClass(RegistroAcesso.class);
        verify(auditoriaService).registrar(registroCaptor.capture());
        assertEquals("ABC123", registroCaptor.getValue().getPlacaLida());
        assertEquals(StatusAcesso.LIBERADO, registroCaptor.getValue().getStatus());
        assertEquals("Ana", registroCaptor.getValue().getProprietario());
        assertNotNull(registroCaptor.getValue().getDataHora());
    }

    @Test
    void shouldDenyUnknownVehicleAndAuditDeniedEvent() {
        when(veiculoRepository.findByPlacaIgnoreCase("XYZ987")).thenReturn(Optional.empty());
        when(auditoriaService.registrar(any(RegistroAcesso.class))).thenReturn(true);

        AcessoNegadoException exception = assertThrows(AcessoNegadoException.class,
                () -> acessoService.validarAcesso("xyz-987"));

        assertTrue(exception.getMessage().contains("não cadastrada"));
        ArgumentCaptor<RegistroAcesso> registroCaptor = ArgumentCaptor.forClass(RegistroAcesso.class);
        verify(auditoriaService).registrar(registroCaptor.capture());
        assertEquals(StatusAcesso.NEGADO, registroCaptor.getValue().getStatus());
        assertEquals("XYZ987", registroCaptor.getValue().getPlacaLida());
        assertNull(registroCaptor.getValue().getProprietario());
    }

    @Test
    void shouldDenyUnauthorizedVehicleAndRecordOwner() {
        when(veiculoRepository.findByPlacaIgnoreCase("ABC123")).thenReturn(Optional.of(vehicle(false)));
        when(auditoriaService.registrar(any(RegistroAcesso.class))).thenReturn(true);

        assertThrows(AcessoNegadoException.class, () -> acessoService.validarAcesso("ABC123"));

        ArgumentCaptor<RegistroAcesso> registroCaptor = ArgumentCaptor.forClass(RegistroAcesso.class);
        verify(auditoriaService).registrar(registroCaptor.capture());
        assertEquals(StatusAcesso.NEGADO, registroCaptor.getValue().getStatus());
        assertEquals("Ana", registroCaptor.getValue().getProprietario());
    }

    @Test
    void shouldDenyAndWriteLocallyWhenAuthorizationQueryFails() {
        when(veiculoRepository.findByPlacaIgnoreCase("ABC123"))
                .thenThrow(new DataAccessResourceFailureException("database unavailable"));
        when(auditoriaService.registrarFalhaConsulta(any(RegistroAcesso.class))).thenReturn(true);

        AcessoNegadoException exception = assertThrows(AcessoNegadoException.class,
                () -> acessoService.validarAcesso("abc-123"));

        assertTrue(exception.getMessage().contains("Verificação de autorização indisponível"));
        ArgumentCaptor<RegistroAcesso> registroCaptor = ArgumentCaptor.forClass(RegistroAcesso.class);
        verify(auditoriaService).registrarFalhaConsulta(registroCaptor.capture());
        assertEquals(StatusAcesso.NEGADO, registroCaptor.getValue().getStatus());
        assertEquals("ABC123", registroCaptor.getValue().getPlacaLida());
        verify(auditoriaService, never()).registrar(any(RegistroAcesso.class));
    }

    @Test
    void shouldKeepForbiddenWhenQueryAndLocalAuditBothFail() {
        when(veiculoRepository.findByPlacaIgnoreCase("ABC123"))
                .thenThrow(new DataAccessResourceFailureException("database unavailable"));
        when(auditoriaService.registrarFalhaConsulta(any(RegistroAcesso.class))).thenReturn(false);

        AcessoNegadoException exception = assertThrows(AcessoNegadoException.class,
                () -> acessoService.validarAcesso("ABC123"));

        assertTrue(exception.getMessage().contains("falha na auditoria"));
    }

    @Test
    void shouldNotAllowVehicleWhenBothAuditDestinationsFail() {
        when(veiculoRepository.findByPlacaIgnoreCase("ABC123")).thenReturn(Optional.of(vehicle(true)));
        when(auditoriaService.registrar(any(RegistroAcesso.class))).thenReturn(false);

        AuditoriaIndisponivelException exception = assertThrows(AuditoriaIndisponivelException.class,
                () -> acessoService.validarAcesso("ABC123"));

        assertTrue(exception.getMessage().contains("acesso não liberado"));
    }

    @Test
    void shouldKeepForbiddenWhenDeniedEventCannotBeAudited() {
        when(veiculoRepository.findByPlacaIgnoreCase("XYZ987")).thenReturn(Optional.empty());
        when(auditoriaService.registrar(any(RegistroAcesso.class))).thenReturn(false);

        AcessoNegadoException exception = assertThrows(AcessoNegadoException.class,
                () -> acessoService.validarAcesso("XYZ987"));

        assertTrue(exception.getMessage().contains("Falha na auditoria"));
    }

    @Test
    void shouldRejectPlateThatBecomesEmptyAfterNormalization() {
        assertThrows(RequisicaoInvalidaException.class, () -> acessoService.validarAcesso(" -  "));
        verifyNoInteractions(veiculoRepository, auditoriaService);
    }

    private Veiculo vehicle(boolean authorized) {
        Veiculo veiculo = new Veiculo();
        veiculo.setPlaca("ABC123");
        veiculo.setProprietario("Ana");
        veiculo.setUnidade("Apt 102");
        veiculo.setAutorizado(authorized);
        return veiculo;
    }
}
