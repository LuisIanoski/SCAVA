package br.edu.utfpr.scava.service;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.utfpr.scava.dto.VeiculoRequest;
import br.edu.utfpr.scava.dto.VeiculoResponse;
import br.edu.utfpr.scava.exception.PlacaDuplicadaException;
import br.edu.utfpr.scava.exception.RecursoNaoEncontradoException;
import br.edu.utfpr.scava.model.Veiculo;
import br.edu.utfpr.scava.repository.VeiculoRepository;

@Service
public class VeiculoService {

    private final VeiculoRepository veiculoRepository;

    public VeiculoService(VeiculoRepository veiculoRepository) {
        this.veiculoRepository = veiculoRepository;
    }

    @Transactional
    public VeiculoResponse cadastrar(VeiculoRequest request) {
        String placa = PlacaUtils.normalizar(request.placa());
        verificarPlacaDisponivel(placa, null);

        Veiculo veiculo = new Veiculo();
        veiculo.setPlaca(placa);
        veiculo.setProprietario(request.proprietario().trim());
        veiculo.setUnidade(normalizarUnidade(request.unidade()));
        veiculo.setAutorizado(request.autorizado() == null || request.autorizado());
        return salvar(veiculo);
    }

    @Transactional(readOnly = true)
    public List<VeiculoResponse> listarTodos() {
        return veiculoRepository.findAll().stream()
                .map(VeiculoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public VeiculoResponse buscarPorId(Long id) {
        return VeiculoResponse.from(obterVeiculo(id));
    }

    @Transactional
    public VeiculoResponse atualizar(Long id, VeiculoRequest request) {
        Veiculo veiculo = obterVeiculo(id);
        String placa = PlacaUtils.normalizar(request.placa());
        verificarPlacaDisponivel(placa, id);

        veiculo.setPlaca(placa);
        veiculo.setProprietario(request.proprietario().trim());
        veiculo.setUnidade(normalizarUnidade(request.unidade()));
        if (request.autorizado() != null) {
            veiculo.setAutorizado(request.autorizado());
        }
        return salvar(veiculo);
    }

    @Transactional
    public void deletar(Long id) {
        veiculoRepository.delete(obterVeiculo(id));
    }

    @Transactional
    public VeiculoResponse alternarAutorizacao(Long id) {
        Veiculo veiculo = obterVeiculo(id);
        veiculo.setAutorizado(!Boolean.TRUE.equals(veiculo.getAutorizado()));
        return salvar(veiculo);
    }

    private Veiculo obterVeiculo(Long id) {
        return veiculoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Veículo não encontrado para o ID " + id + "."));
    }

    private void verificarPlacaDisponivel(String placa, Long idAtual) {
        veiculoRepository.findByPlacaIgnoreCase(placa)
                .filter(veiculo -> !veiculo.getId().equals(idAtual))
                .ifPresent(veiculo -> {
                    throw new PlacaDuplicadaException("Já existe um veículo cadastrado com a placa " + placa + ".");
                });
    }

    private VeiculoResponse salvar(Veiculo veiculo) {
        try {
            return VeiculoResponse.from(veiculoRepository.saveAndFlush(veiculo));
        } catch (DataIntegrityViolationException exception) {
            throw new PlacaDuplicadaException("Já existe um veículo cadastrado com a placa " + veiculo.getPlaca() + ".");
        }
    }

    private String normalizarUnidade(String unidade) {
        return unidade == null || unidade.isBlank() ? null : unidade.trim();
    }
}
