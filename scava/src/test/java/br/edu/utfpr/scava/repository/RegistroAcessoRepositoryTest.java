package br.edu.utfpr.scava.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import br.edu.utfpr.scava.model.RegistroAcesso;
import br.edu.utfpr.scava.model.StatusAcesso;

@SpringBootTest
@Transactional
class RegistroAcessoRepositoryTest {

    @Autowired
    private RegistroAcessoRepository registroAcessoRepository;

    @Test
    void shouldReturnAccessRecordsInDescendingOrderForEveryDateRange() {
        String prefix = "TEST" + UUID.randomUUID().toString().replace("-", "");
        LocalDateTime base = LocalDateTime.now().withNano(0);
        List<RegistroAcesso> registros = registroAcessoRepository.saveAllAndFlush(List.of(
                registro(prefix + "1", base),
                registro(prefix + "2", base.plusSeconds(1)),
                registro(prefix + "3", base.plusSeconds(2))));

        assertOrder(registroAcessoRepository.findAllByOrderByDataHoraDesc(), prefix, prefix + "3", prefix + "2", prefix + "1");
        assertOrder(registroAcessoRepository.findByDataHoraBetweenOrderByDataHoraDesc(
                base, base.plusSeconds(1)), prefix, prefix + "2", prefix + "1");
        assertOrder(registroAcessoRepository.findByDataHoraGreaterThanEqualOrderByDataHoraDesc(
                base.plusSeconds(1)), prefix, prefix + "3", prefix + "2");
        assertOrder(registroAcessoRepository.findByDataHoraLessThanEqualOrderByDataHoraDesc(
                base.plusSeconds(1)), prefix, prefix + "2", prefix + "1");

        registroAcessoRepository.deleteAllInBatch(registros);
    }

    private RegistroAcesso registro(String placa, LocalDateTime dataHora) {
        RegistroAcesso registro = new RegistroAcesso();
        registro.setPlacaLida(placa);
        registro.setDataHora(dataHora);
        registro.setStatus(StatusAcesso.NEGADO);
        return registro;
    }

    private void assertOrder(List<RegistroAcesso> registros, String prefix, String... expected) {
        List<String> matchingPlates = registros.stream()
                .map(RegistroAcesso::getPlacaLida)
                .filter(placa -> placa.startsWith(prefix))
                .collect(Collectors.toList());

        assertEquals(List.of(expected), matchingPlates);
    }
}
