package br.edu.utfpr.scava.controller;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.utfpr.scava.dto.VeiculoRequest;
import br.edu.utfpr.scava.dto.VeiculoResponse;
import br.edu.utfpr.scava.service.VeiculoService;

@RestController
@RequestMapping("/api/v1/veiculos")
@CrossOrigin(origins = "*")
public class VeiculoController {

    private final VeiculoService veiculoService;

    public VeiculoController(VeiculoService veiculoService) {
        this.veiculoService = veiculoService;
    }

    @Operation(
            summary = "Cadastrar veículo",
            description = "Cadastra um veículo. A placa é normalizada para maiúsculas sem espaços ou traços; se omitido, autorizado assume true.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados do veículo a cadastrar.",
                    required = true,
                    content = @Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = VeiculoRequest.class),
                            examples = @ExampleObject(
                                    name = "veiculo",
                                    summary = "Cadastro autorizado",
                                    value = "{\"placa\":\"ABC1D23\",\"proprietario\":\"Ana Silva\",\"unidade\":\"Apt 102\",\"autorizado\":true}"))))
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Veículo cadastrado.",
                    headers = @Header(name = "Location", description = "URI do veículo criado.",
                            schema = @Schema(type = "string", format = "uri", example = "/api/v1/veiculos/1")),
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = VeiculoResponse.class))),
            @ApiResponse(responseCode = "400", description = "Placa ou proprietário ausente ou inválido.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Já existe um veículo cadastrado com a placa informada.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class))),
            @ApiResponse(responseCode = "500", description = "Erro inesperado ao processar a requisição.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class)))
    })
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VeiculoResponse> cadastrar(@Valid @RequestBody VeiculoRequest request) {
        VeiculoResponse response = veiculoService.cadastrar(request);
        return ResponseEntity.created(URI.create("/api/v1/veiculos/" + response.id())).body(response);
    }

    @Operation(summary = "Listar veículos", description = "Lista todos os veículos cadastrados.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de veículos.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = VeiculoResponse.class)))),
            @ApiResponse(responseCode = "500", description = "Erro inesperado ao processar a requisição.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class)))
    })
    @GetMapping
    public ResponseEntity<List<VeiculoResponse>> listarTodos() {
        return ResponseEntity.ok(veiculoService.listarTodos());
    }

    @Operation(summary = "Buscar veículo por ID", description = "Consulta os dados de um veículo cadastrado pelo identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Veículo encontrado.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = VeiculoResponse.class))),
            @ApiResponse(responseCode = "404", description = "Não existe veículo com esse identificador.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class))),
            @ApiResponse(responseCode = "500", description = "Erro inesperado ao processar a requisição.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<VeiculoResponse> buscarPorId(
            @Parameter(description = "Identificador do veículo.", example = "1", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(veiculoService.buscarPorId(id));
    }

    @Operation(
            summary = "Atualizar veículo",
            description = "Atualiza os dados do veículo. A placa é normalizada para maiúsculas sem espaços ou traços; se autorizado for omitido, o valor atual é preservado.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados atualizados do veículo.",
                    required = true,
                    content = @Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = VeiculoRequest.class),
                            examples = @ExampleObject(
                                    name = "atualizacao",
                                    summary = "Atualização sem alterar autorização",
                                    value = "{\"placa\":\"ABC1D23\",\"proprietario\":\"Ana Silva\",\"unidade\":\"Apt 102\"}"))))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Veículo atualizado.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = VeiculoResponse.class))),
            @ApiResponse(responseCode = "400", description = "Placa ou proprietário ausente ou inválido.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Não existe veículo com esse identificador.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class))),
            @ApiResponse(responseCode = "409", description = "A placa já está cadastrada para outro veículo.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class))),
            @ApiResponse(responseCode = "500", description = "Erro inesperado ao processar a requisição.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class)))
    })
    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VeiculoResponse> atualizar(
            @Parameter(description = "Identificador do veículo.", example = "1", required = true) @PathVariable Long id,
            @Valid @RequestBody VeiculoRequest request) {
        return ResponseEntity.ok(veiculoService.atualizar(id, request));
    }

    @Operation(summary = "Excluir veículo", description = "Remove o veículo cadastrado com o identificador informado.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Veículo excluído; a resposta não contém corpo."),
            @ApiResponse(responseCode = "404", description = "Não existe veículo com esse identificador.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class))),
            @ApiResponse(responseCode = "500", description = "Erro inesperado ao processar a requisição.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(
            @Parameter(description = "Identificador do veículo.", example = "1", required = true) @PathVariable Long id) {
        veiculoService.deletar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Alternar autorização do veículo", description = "Inverte o valor de autorizado e retorna o veículo atualizado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Autorização alternada.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = VeiculoResponse.class))),
            @ApiResponse(responseCode = "404", description = "Não existe veículo com esse identificador.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class))),
            @ApiResponse(responseCode = "500", description = "Erro inesperado ao processar a requisição.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class)))
    })
    @PatchMapping("/{id}/autorizacao")
    public ResponseEntity<VeiculoResponse> alternarAutorizacao(
            @Parameter(description = "Identificador do veículo.", example = "1", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(veiculoService.alternarAutorizacao(id));
    }
}
