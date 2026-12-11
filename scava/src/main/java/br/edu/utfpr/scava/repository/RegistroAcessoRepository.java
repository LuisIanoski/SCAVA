package br.edu.utfpr.scava.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.utfpr.scava.model.RegistroAcesso;

public interface RegistroAcessoRepository extends JpaRepository<RegistroAcesso, Long> {

    List<RegistroAcesso> findAllByOrderByDataHoraDesc();

    List<RegistroAcesso> findByDataHoraBetweenOrderByDataHoraDesc(LocalDateTime dataInicial, LocalDateTime dataFinal);

    List<RegistroAcesso> findByDataHoraGreaterThanEqualOrderByDataHoraDesc(LocalDateTime dataInicial);

    List<RegistroAcesso> findByDataHoraLessThanEqualOrderByDataHoraDesc(LocalDateTime dataFinal);
}
