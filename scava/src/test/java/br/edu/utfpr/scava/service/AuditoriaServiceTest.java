package br.edu.utfpr.scava.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

import br.edu.utfpr.scava.model.RegistroAcesso;
import br.edu.utfpr.scava.model.StatusAcesso;
import br.edu.utfpr.scava.repository.RegistroAcessoRepository;

@ExtendWith(MockitoExtension.class)
class AuditoriaServiceTest {

    @Mock
    private RegistroAcessoRepository registroRepository;

    @TempDir
    Path tempDir;

    @Test
    void shouldPersistToDatabaseWhenAvailable() {
        Path arquivo = tempDir.resolve("historico_acessos.txt");
        RegistroAcesso registro = registro();
        AuditoriaService auditoriaService = new AuditoriaService(registroRepository, arquivo.toString());

        assertTrue(auditoriaService.registrar(registro));

        verify(registroRepository).save(registro);
        assertFalse(Files.exists(arquivo));
    }

    @Test
    void shouldAppendToLocalFileWhenDatabaseSaveFails() throws IOException {
        Path arquivo = tempDir.resolve("historico_acessos.txt");
        Files.writeString(arquivo, "linha anterior" + System.lineSeparator());
        RegistroAcesso registro = registro();
        when(registroRepository.save(registro))
                .thenThrow(new DataAccessResourceFailureException("database unavailable"));
        AuditoriaService auditoriaService = new AuditoriaService(registroRepository, arquivo.toString());

        assertTrue(auditoriaService.registrar(registro));

        assertEquals(List.of("linha anterior", "2026-12-07T10:11:12 | ABC123 | NEGADO"), Files.readAllLines(arquivo));
    }

    @Test
    void shouldWriteQueryFailureDirectlyToLocalFile() throws IOException {
        Path arquivo = tempDir.resolve("historico_acessos.txt");
        AuditoriaService auditoriaService = new AuditoriaService(registroRepository, arquivo.toString());

        assertTrue(auditoriaService.registrarFalhaConsulta(registro()));

        assertEquals(List.of("2026-12-07T10:11:12 | ABC123 | NEGADO"), Files.readAllLines(arquivo));
    }

    @Test
    void shouldReportFailureWhenDatabaseAndLocalFileAreUnavailable() {
        RegistroAcesso registro = registro();
        when(registroRepository.save(registro))
                .thenThrow(new DataAccessResourceFailureException("database unavailable"));
        Path arquivoInexistente = tempDir.resolve("directory-does-not-exist").resolve("historico_acessos.txt");
        AuditoriaService auditoriaService = new AuditoriaService(registroRepository, arquivoInexistente.toString());

        assertFalse(auditoriaService.registrar(registro));

        verify(registroRepository).save(registro);
        assertFalse(Files.exists(arquivoInexistente));
    }

    private RegistroAcesso registro() {
        RegistroAcesso registro = new RegistroAcesso();
        registro.setPlacaLida("ABC123");
        registro.setDataHora(LocalDateTime.of(2026, 12, 7, 10, 11, 12));
        registro.setStatus(StatusAcesso.NEGADO);
        return registro;
    }
}
