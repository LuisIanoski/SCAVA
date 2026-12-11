package br.edu.utfpr.scava.service;

import java.time.LocalDateTime;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import br.edu.utfpr.scava.dto.AcessoValidacaoResponse;
import br.edu.utfpr.scava.exception.AcessoNegadoException;
import br.edu.utfpr.scava.exception.AuditoriaIndisponivelException;
import br.edu.utfpr.scava.model.RegistroAcesso;
import br.edu.utfpr.scava.model.StatusAcesso;
import br.edu.utfpr.scava.model.Veiculo;
import br.edu.utfpr.scava.repository.VeiculoRepository;

@Service
public class AcessoService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AcessoService.class);

    private final VeiculoRepository veiculoRepository;
    private final AuditoriaService auditoriaService;

    public AcessoService(VeiculoRepository veiculoRepository, AuditoriaService auditoriaService) {
        this.veiculoRepository = veiculoRepository;
        this.auditoriaService = auditoriaService;
    }

    public AcessoValidacaoResponse validarAcesso(String placaInformada) {
        String placa = PlacaUtils.normalizar(placaInformada);
        Optional<Veiculo> resultado;
        try {
            resultado = veiculoRepository.findByPlacaIgnoreCase(placa);
        } catch (RuntimeException exception) {
            LOGGER.error("Falha ao consultar a autorização da placa {}.", placa, exception);
            RegistroAcesso registro = criarRegistro(placa, StatusAcesso.NEGADO, null);
            boolean auditado = auditoriaService.registrarFalhaConsulta(registro);
            String mensagem = auditado
                    ? "Verificação de autorização indisponível; acesso negado."
                    : "Verificação de autorização indisponível e falha na auditoria; acesso negado.";
            throw new AcessoNegadoException(mensagem, exception);
        }

        if (resultado.isEmpty()) {
            negar(placa, null, "Placa não cadastrada; acesso negado.");
        }

        Veiculo veiculo = resultado.orElseThrow();
        if (!Boolean.TRUE.equals(veiculo.getAutorizado())) {
            negar(placa, veiculo.getProprietario(), "Veículo não autorizado; acesso negado.");
        }

        RegistroAcesso registro = criarRegistro(placa, StatusAcesso.LIBERADO, veiculo.getProprietario());
        if (!auditoriaService.registrar(registro)) {
            throw new AuditoriaIndisponivelException("Falha na auditoria; acesso não liberado.");
        }

        return new AcessoValidacaoResponse(placa, veiculo.getProprietario(), veiculo.getUnidade());
    }

    private void negar(String placa, String proprietario, String mensagem) {
        RegistroAcesso registro = criarRegistro(placa, StatusAcesso.NEGADO, proprietario);
        if (!auditoriaService.registrar(registro)) {
            mensagem += " Falha na auditoria do evento.";
        }
        throw new AcessoNegadoException(mensagem);
    }

    private RegistroAcesso criarRegistro(String placa, StatusAcesso status, String proprietario) {
        RegistroAcesso registro = new RegistroAcesso();
        registro.setPlacaLida(placa);
        registro.setDataHora(LocalDateTime.now());
        registro.setStatus(status);
        registro.setProprietario(proprietario);
        return registro;
    }
}
