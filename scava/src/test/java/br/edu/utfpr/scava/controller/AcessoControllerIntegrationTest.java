package br.edu.utfpr.scava.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Locale;
import java.util.UUID;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import br.edu.utfpr.scava.model.RegistroAcesso;
import br.edu.utfpr.scava.model.StatusAcesso;
import br.edu.utfpr.scava.model.Veiculo;
import br.edu.utfpr.scava.repository.RegistroAcessoRepository;
import br.edu.utfpr.scava.repository.VeiculoRepository;

@SpringBootTest
@AutoConfigureMockMvc
class AcessoControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private VeiculoRepository veiculoRepository;

    @Autowired
    private RegistroAcessoRepository registroAcessoRepository;

    @Test
    void shouldReturnVehicleDataAndPersistAllowedAccess() throws Exception {
        String plate = randomPlate();
        saveVehicle(plate, true);

        mockMvc.perform(post("/api/v1/acessos/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"placa\":\" " + plate.substring(0, 3) + "-" + plate.substring(3) + " \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placa").value(plate))
                .andExpect(jsonPath("$.proprietario").value("Ana"))
                .andExpect(jsonPath("$.unidade").value("Apt 102"))
                .andExpect(jsonPath("$.id").doesNotExist());

        RegistroAcesso registro = registroFor(plate);
        assertNotNull(registro);
        assertEquals(StatusAcesso.LIBERADO, registro.getStatus());
        assertEquals("Ana", registro.getProprietario());
    }

    @Test
    void shouldReturnForbiddenAndPersistDeniedAccessForUnknownPlate() throws Exception {
        String plate = randomPlate();

        mockMvc.perform(post("/api/v1/acessos/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"placa\":\"" + plate + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value(403))
                .andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.containsString("não cadastrada")));

        RegistroAcesso registro = registroFor(plate);
        assertNotNull(registro);
        assertEquals(StatusAcesso.NEGADO, registro.getStatus());
        assertNull(registro.getProprietario());
    }

    @Test
    void shouldDenyUnauthorizedVehicleAndPersistOwnerInHistory() throws Exception {
        String plate = randomPlate();
        saveVehicle(plate, false);

        mockMvc.perform(post("/api/v1/acessos/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"placa\":\"" + plate + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.containsString("não autorizado")));

        RegistroAcesso registro = registroFor(plate);
        assertNotNull(registro);
        assertEquals(StatusAcesso.NEGADO, registro.getStatus());
        assertEquals("Ana", registro.getProprietario());
    }

    @Test
    void shouldListHistoryInDescendingOrderWithInclusiveAndPartialDateLimits() throws Exception {
        String prefix = randomPlate();
        LocalDateTime base = LocalDateTime.of(2100, 1, 1, 10, 0)
                .plusSeconds(Math.floorMod(UUID.randomUUID().getMostSignificantBits(), 1_000_000_000L));
        List<RegistroAcesso> fixture = List.of(
                saveRecord(prefix + "1", base.minusSeconds(1)),
                saveRecord(prefix + "2", base),
                saveRecord(prefix + "3", base.plusSeconds(1)),
                saveRecord(prefix + "4", base.plusSeconds(2)));

        try {
            mockMvc.perform(get("/api/v1/acessos/historico")
                            .param("dataInicial", base.toString())
                            .param("dataFinal", base.plusSeconds(1).toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].placaLida").value(prefix + "3"))
                    .andExpect(jsonPath("$[1].placaLida").value(prefix + "2"));

            mockMvc.perform(get("/api/v1/acessos/historico")
                            .param("dataInicial", base.plusSeconds(1).toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].placaLida", hasItem(prefix + "4")))
                    .andExpect(jsonPath("$[*].placaLida", not(hasItem(prefix + "2"))));

            mockMvc.perform(get("/api/v1/acessos/historico")
                            .param("dataFinal", base.plusSeconds(1).toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].placaLida", hasItem(prefix + "3")))
                    .andExpect(jsonPath("$[*].placaLida", hasItem(prefix + "1")))
                    .andExpect(jsonPath("$[*].placaLida", not(hasItem(prefix + "4"))));
        } finally {
            registroAcessoRepository.deleteAll(fixture);
        }
    }

    @Test
    void shouldRejectInvalidHistoryDateRangeAndMalformedDate() throws Exception {
        LocalDateTime base = LocalDateTime.of(2100, 1, 1, 10, 0);

        mockMvc.perform(get("/api/v1/acessos/historico")
                        .param("dataInicial", base.plusSeconds(1).toString())
                        .param("dataFinal", base.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400));

        mockMvc.perform(get("/api/v1/acessos/historico").param("dataInicial", "not-a-date"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400));
    }

    @Test
    void shouldAllowCrossOriginHistoryPreflight() throws Exception {
        mockMvc.perform(options("/api/v1/acessos/historico")
                        .header("Origin", "https://frontend.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"));
    }

    private void saveVehicle(String plate, boolean authorized) {
        Veiculo veiculo = new Veiculo();
        veiculo.setPlaca(plate);
        veiculo.setProprietario("Ana");
        veiculo.setUnidade("Apt 102");
        veiculo.setAutorizado(authorized);
        veiculoRepository.saveAndFlush(veiculo);
    }

    private RegistroAcesso registroFor(String plate) {
        return registroAcessoRepository.findAll().stream()
                .filter(registro -> registro.getPlacaLida().equals(plate))
                .findFirst()
                .orElse(null);
    }

    private RegistroAcesso saveRecord(String plate, LocalDateTime dataHora) {
        RegistroAcesso registro = new RegistroAcesso();
        registro.setPlacaLida(plate);
        registro.setDataHora(dataHora);
        registro.setStatus(StatusAcesso.NEGADO);
        return registroAcessoRepository.saveAndFlush(registro);
    }

    private String randomPlate() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 7).toUpperCase(Locale.ROOT);
    }
}
