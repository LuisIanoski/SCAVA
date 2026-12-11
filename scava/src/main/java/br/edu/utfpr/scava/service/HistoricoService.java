package br.edu.utfpr.scava.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import br.edu.utfpr.scava.exception.RequisicaoInvalidaException;
import br.edu.utfpr.scava.model.RegistroAcesso;
import br.edu.utfpr.scava.repository.RegistroAcessoRepository;

@Service
public class HistoricoService {

    private final RegistroAcessoRepository registroAcessoRepository;

    public HistoricoService(RegistroAcessoRepository registroAcessoRepository) {
        this.registroAcessoRepository = registroAcessoRepository;
    }

    public List<RegistroAcesso> listar(LocalDateTime dataInicial, LocalDateTime dataFinal) {
        if (dataInicial != null && dataFinal != null) {
            if (dataInicial.isAfter(dataFinal)) {
                throw new RequisicaoInvalidaException("A data inicial não pode ser posterior à data final.");
            }
            return registroAcessoRepository.findByDataHoraBetweenOrderByDataHoraDesc(dataInicial, dataFinal);
        }
        if (dataInicial != null) {
            return registroAcessoRepository.findByDataHoraGreaterThanEqualOrderByDataHoraDesc(dataInicial);
        }
        if (dataFinal != null) {
            return registroAcessoRepository.findByDataHoraLessThanEqualOrderByDataHoraDesc(dataFinal);
        }
        return registroAcessoRepository.findAllByOrderByDataHoraDesc();
    }
}
