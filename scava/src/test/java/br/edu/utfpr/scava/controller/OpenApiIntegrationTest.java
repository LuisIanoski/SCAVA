package br.edu.utfpr.scava.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldPublishOpenApiSpecificationAndSwaggerConfiguration() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.openapi").isNotEmpty())
                .andExpect(jsonPath("$.info.title").value("SCAV API"));

        mockMvc.perform(get("/v3/api-docs/swagger-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("/v3/api-docs"));
    }

    @Test
    void shouldServeSwaggerUiAndItsEssentialResources() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("Swagger UI")));

        mockMvc.perform(get("/swagger-ui/swagger-ui.css"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/css"));

        mockMvc.perform(get("/swagger-ui/swagger-ui-bundle.js"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/javascript"));
    }

    @Test
    void shouldDocumentAllApiOperationsAndRelevantResponses() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos/{id}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos/{id}'].put").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos/{id}'].delete").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos/{id}/autorizacao'].patch").exists())
                .andExpect(jsonPath("$.paths['/api/v1/acessos/validar'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/acessos/historico'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos'].post.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos/{id}'].get.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos/{id}'].put.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos/{id}'].put.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos/{id}'].put.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos/{id}'].delete.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos/{id}/autorizacao'].patch.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/acessos/validar'].post.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/acessos/validar'].post.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/acessos/validar'].post.responses['403'].content['application/json'].schema.$ref")
                        .value("#/components/schemas/ApiError"))
                .andExpect(jsonPath("$.paths['/api/v1/acessos/validar'].post.responses['503'].content['application/json'].schema.$ref")
                        .value("#/components/schemas/ApiError"))
                .andExpect(jsonPath("$.paths['/api/v1/acessos/historico'].get.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos'].post.responses['500']").exists());
    }

    @Test
    void shouldDocumentRequestExamplesSchemasAndInclusiveDateParameters() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/veiculos'].post.requestBody.content['application/json'].examples.veiculo")
                        .exists())
                .andExpect(jsonPath("$.paths['/api/v1/acessos/validar'].post.requestBody.content['application/json'].examples.validacao")
                        .exists())
                .andExpect(jsonPath("$.components.schemas.VeiculoRequest.properties.placa.example").value("ABC1D23"))
                .andExpect(jsonPath("$.components.schemas.VeiculoRequest.properties.proprietario").exists())
                .andExpect(jsonPath("$.components.schemas.VeiculoResponse.properties.autorizado.type").value("boolean"))
                .andExpect(jsonPath("$.components.schemas.AcessoValidacaoRequest.properties.placa.example").value("ABC1D23"))
                .andExpect(jsonPath("$.components.schemas.AcessoValidacaoResponse.properties.unidade").exists())
                .andExpect(jsonPath("$.components.schemas.RegistroAcesso.properties.dataHora.format").value("date-time"))
                .andExpect(jsonPath("$.components.schemas.RegistroAcesso.properties.status.enum")
                        .value(containsInAnyOrder("LIBERADO", "NEGADO")))
                .andExpect(jsonPath("$.components.schemas.ApiError.properties.codigo.type").value("integer"))
                .andExpect(jsonPath("$.components.schemas.ApiError.properties.mensagem.type").value("string"))
                .andExpect(jsonPath("$.paths['/api/v1/acessos/historico'].get.parameters[*].name")
                        .value(containsInAnyOrder("dataInicial", "dataFinal")))
                .andExpect(jsonPath("$.paths['/api/v1/acessos/historico'].get.parameters[?(@.name=='dataInicial')].schema.format")
                        .value(hasItem("date-time")))
                .andExpect(jsonPath("$.paths['/api/v1/acessos/historico'].get.parameters[?(@.name=='dataFinal')].schema.format")
                        .value(hasItem("date-time")));
    }
}
