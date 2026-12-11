package br.edu.utfpr.scava.controller;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

import java.time.LocalDateTime;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.format.annotation.DateTimeFormat;

import br.edu.utfpr.scava.dto.AcessoValidacaoRequest;
import br.edu.utfpr.scava.dto.AcessoValidacaoResponse;
import br.edu.utfpr.scava.model.RegistroAcesso;
import br.edu.utfpr.scava.service.AcessoService;
import br.edu.utfpr.scava.service.HistoricoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/acessos")
@CrossOrigin(origins = "*")
public class AcessoController {

    private final AcessoService acessoService;
    private final HistoricoService historicoService;

    public AcessoController(AcessoService acessoService, HistoricoService historicoService) {
        this.acessoService = acessoService;
        this.historicoService = historicoService;
    }

    @Operation(
            summary = "Validar acesso pela placa",
            description = "Verifica se a placa está cadastrada e autorizada. A placa é normalizada para maiúsculas sem espaços ou traços. "
                    + "A indisponibilidade da consulta também resulta em acesso negado (403).",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Placa lida para validação de acesso.",
                    required = true,
                    content = @Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            schema = @Schema(implementation = AcessoValidacaoRequest.class),
                            examples = @ExampleObject(
                                    name = "validacao",
                                    summary = "Placa para consulta",
                                    value = "{\"placa\":\"ABC1D23\"}"))))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Acesso liberado; dados do veículo retornados.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = AcessoValidacaoResponse.class))),
            @ApiResponse(responseCode = "400", description = "Placa ausente ou inválida.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class))),
            @ApiResponse(responseCode = "403", description = "Placa não cadastrada, veículo não autorizado ou verificação indisponível.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class))),
            @ApiResponse(responseCode = "503", description = "A liberação não pôde ser auditada; o acesso não foi liberado.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class))),
            @ApiResponse(responseCode = "500", description = "Erro inesperado ao processar a requisição.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class)))
    })
    @PostMapping("/validar")
    public ResponseEntity<AcessoValidacaoResponse> validar(@Valid @RequestBody AcessoValidacaoRequest request) {
        return ResponseEntity.ok(acessoService.validarAcesso(request.placa()));
    }

    @Operation(
            summary = "Consultar histórico de acessos",
            description = "Lista os registros em ordem decrescente de data e hora. Os limites são opcionais e inclusivos, usam "
                    + "LocalDateTime ISO-8601 sem fuso horário e não consultam nem sincronizam os eventos do fallback em arquivo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registros de acesso encontrados.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE,
                            array = @ArraySchema(schema = @Schema(implementation = RegistroAcesso.class)))),
            @ApiResponse(responseCode = "400", description = "Data inválida ou data inicial posterior à data final.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class))),
            @ApiResponse(responseCode = "500", description = "Erro inesperado ao processar a requisição.",
                    content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = br.edu.utfpr.scava.exception.ApiError.class)))
    })
    @GetMapping("/historico")
    public ResponseEntity<List<RegistroAcesso>> listarHistorico(
            @Parameter(description = "Limite inicial inclusivo em ISO-8601, sem fuso horário.", example = "2030-01-15T00:00:00")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dataInicial,
            @Parameter(description = "Limite final inclusivo em ISO-8601, sem fuso horário.", example = "2030-01-15T23:59:59")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dataFinal) {
        return ResponseEntity.ok(historicoService.listar(dataInicial, dataFinal));
    }
}
