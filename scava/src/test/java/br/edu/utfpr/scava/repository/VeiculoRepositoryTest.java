package br.edu.utfpr.scava.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

import br.edu.utfpr.scava.model.Veiculo;

@SpringBootTest
class VeiculoRepositoryTest {

    @Autowired
    private VeiculoRepository veiculoRepository;

    @Test
    void shouldPersistVehicleAndEnforceDatabasePlateUniqueness() {
        String placa = UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
        Veiculo veiculo = new Veiculo();
        veiculo.setPlaca(placa);
        veiculo.setProprietario("Ana");
        Veiculo salvo = veiculoRepository.saveAndFlush(veiculo);

        try {
            Veiculo recuperado = veiculoRepository.findById(salvo.getId()).orElseThrow();
            assertEquals(placa, recuperado.getPlaca());
            assertTrue(recuperado.getAutorizado());

            Veiculo duplicado = new Veiculo();
            duplicado.setPlaca(placa);
            duplicado.setProprietario("Bia");
            assertThrows(DataIntegrityViolationException.class, () -> veiculoRepository.saveAndFlush(duplicado));
        } finally {
            veiculoRepository.deleteById(salvo.getId());
        }
    }
}