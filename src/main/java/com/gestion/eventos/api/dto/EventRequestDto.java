package com.gestion.eventos.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.Set;

@Data
@Schema(description = "Detalles de la solicitud para crear/actualizaar un evento.")
public class EventRequestDto {
    @Schema(description = "Nombre del evento", example = "Conferencia de Springboot")
    @NotBlank(message = "El nombre del evento no puede estar vacio.")
    private String name;

    @NotNull(message = "la fecha no puede ser nula.")
    private LocalDate date;

    @NotBlank(message = "La ubicación del evento no puede estar vacia.. ")
    private String location;

    @NotNull(message = "La categoria es obligatoría.")
    private Long categoryId;

    private Set<Long> speakersIds;
}
