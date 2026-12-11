package br.edu.utfpr.scava.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "registros_acesso")
@Getter
@Setter
@NoArgsConstructor
@Schema(name = "RegistroAcesso", description = "Evento de acesso persistido no banco de dados.")
public class RegistroAcesso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identificador do registro.", example = "42")
    private Long id;

    @Column(nullable = false)
    @Schema(description = "Placa normalizada que foi lida.", example = "ABC1D23", requiredMode = Schema.RequiredMode.REQUIRED)
    private String placaLida;

    @Column(nullable = false)
    @Schema(description = "Data e hora do evento, em ISO-8601 sem fuso horário.", example = "2030-01-15T10:30:00",
            format = "date-time", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime dataHora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Schema(description = "Resultado da decisão de acesso.", example = "LIBERADO", requiredMode = Schema.RequiredMode.REQUIRED)
    private StatusAcesso status;

    @Schema(description = "Proprietário quando identificado; pode ser nulo para uma placa não cadastrada.",
            example = "Ana Silva", nullable = true)
    private String proprietario;
}
