package br.edu.utfpr.scava.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import br.edu.utfpr.scava.model.RegistroAcesso;
import br.edu.utfpr.scava.repository.RegistroAcessoRepository;

@Service
public class AuditoriaService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuditoriaService.class);

    private final RegistroAcessoRepository registroRepository;
    private final String arquivoHistorico;

    public AuditoriaService(
            RegistroAcessoRepository registroRepository,
            @Value("${scav.audit.file:historico_acessos.txt}") String arquivoHistorico) {
        this.registroRepository = registroRepository;
        this.arquivoHistorico = arquivoHistorico;
    }

    public boolean registrar(RegistroAcesso registro) {
        try {
            registroRepository.save(registro);
            return true;
        } catch (RuntimeException exception) {
            LOGGER.warn("Não foi possível registrar o acesso no PostgreSQL; tentando o arquivo local.", exception);
            return anexarAoArquivo(registro);
        }
    }

    public boolean registrarFalhaConsulta(RegistroAcesso registro) {
        return anexarAoArquivo(registro);
    }

    private synchronized boolean anexarAoArquivo(RegistroAcesso registro) {
        String linha = registro.getDataHora() + " | " + registro.getPlacaLida() + " | " + registro.getStatus()
                + System.lineSeparator();
        try {
            Files.writeString(Path.of(arquivoHistorico), linha,
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.APPEND);
            return true;
        } catch (IOException | RuntimeException exception) {
            LOGGER.error("Não foi possível gravar o histórico de acesso no arquivo local.", exception);
            return false;
        }
    }
}
