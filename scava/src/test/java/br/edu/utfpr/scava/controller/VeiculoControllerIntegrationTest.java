package br.edu.utfpr.scava.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class VeiculoControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldNormalizePlateAndDefaultVehicleAsAuthorized() throws Exception {
        String plate = randomPlate();
        String submittedPlate = plate.substring(0, 3) + " - " + plate.substring(3);

        mockMvc.perform(post("/api/v1/veiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson(submittedPlate, "Ana", "Apt 102", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.placa").value(plate))
                .andExpect(jsonPath("$.proprietario").value("Ana"))
                .andExpect(jsonPath("$.autorizado").value(true));
    }

    @Test
    void shouldRejectDuplicateNormalizedPlate() throws Exception {
        String plate = randomPlate();
        mockMvc.perform(post("/api/v1/veiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson(plate, "Ana", null, null)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/veiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson(plate.substring(0, 3) + "-" + plate.substring(3), "Bia", null, null)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value(409));
    }

    @Test
    void shouldRejectEmptyNormalizedPlateAndMissingOwner() throws Exception {
        mockMvc.perform(post("/api/v1/veiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson(" -  ", "Ana", null, null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(400));

        mockMvc.perform(post("/api/v1/veiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson(randomPlate(), " ", null, null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").isNotEmpty());
    }

    @Test
    void shouldUpdatePreserveAuthorizationToggleAndDeleteVehicle() throws Exception {
        String plate = randomPlate();
        MvcResult created = mockMvc.perform(post("/api/v1/veiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson(plate, "Ana", "Apt 1", false)))
                .andExpect(status().isCreated())
                .andReturn();
        String location = Objects.requireNonNull(created.getResponse().getHeader("Location"));
        String id = location.replaceAll(".*/", "");

        String updatedPlate = randomPlate();
        mockMvc.perform(put("/api/v1/veiculos/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson(" " + updatedPlate.substring(0, 3) + "-" + updatedPlate.substring(3), "Bia", "Apt 2", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placa").value(updatedPlate))
                .andExpect(jsonPath("$.proprietario").value("Bia"))
                .andExpect(jsonPath("$.autorizado").value(false));

        mockMvc.perform(get("/api/v1/veiculos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placa").value(updatedPlate));
        mockMvc.perform(get("/api/v1/veiculos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].placa").value(hasItem(updatedPlate)));

        mockMvc.perform(patch("/api/v1/veiculos/{id}/autorizacao", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.autorizado").value(true));

        mockMvc.perform(delete("/api/v1/veiculos/{id}", id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/veiculos/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value(404));
    }

    @Test
    void shouldAllowCrossOriginVehiclePreflight() throws Exception {
        mockMvc.perform(options("/api/v1/veiculos")
                        .header("Origin", "https://frontend.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"));
    }

    private String randomPlate() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 7).toUpperCase(Locale.ROOT);
    }

    private String vehicleJson(String placa, String proprietario, String unidade, Boolean autorizado) {
        String authorization = autorizado == null ? "" : ",\"autorizado\":" + autorizado;
        String unit = unidade == null ? "" : unidade;
        String unitProperty = unidade == null ? "" : ",\"unidade\":\"" + unit + "\"";
        return "{\"placa\":\"" + placa + "\",\"proprietario\":\"" + proprietario + "\""
                + unitProperty + authorization + "}";
    }
}
