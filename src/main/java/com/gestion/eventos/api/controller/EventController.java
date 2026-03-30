package com.gestion.eventos.api.controller;

import com.gestion.eventos.api.domain.Event;
import com.gestion.eventos.api.dto.EventRequestDto;
import com.gestion.eventos.api.dto.EventResponseDto;
import com.gestion.eventos.api.mapper.EventMapper;
import com.gestion.eventos.api.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/events")
@RequiredArgsConstructor
@Tag(name = "Eventos", description = "Operaciones relacionadas con la gestion de eventos")
public class EventController {

    private final EventService eventService;
    private final EventMapper eventMapper;

    private final Logger logger = LoggerFactory.getLogger(EventController.class);

    @GetMapping("/optimized/all-details")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    @Operation(summary = "Obtener todos los eventos con todos los detalles optimizados",
            description = "Devuelve una lista de todos los eventos con todos sus detalles relacionados, cargados de forma eficiente.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de eventos obtenida exitosamente"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado")
    })
    public ResponseEntity<List<Event>> getAllEventsWithAllDetails() {
        logger.info("Recibida solicitud GET /optimized/all-details.");
        List<Event> events = eventService.getAllWithAllDetails();
        logger.debug("Devolviendo {} eventos desde /optimized/all-details.", events.size());
        return ResponseEntity.ok(events);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    @Operation(summary = "Obtener todos los eventos paginados y filtrados",
            description = "Devuelve una página de eventos. Se puede filtrar por nombre y se admite paginación.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Página de eventos obtenida exitosamente"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado")
    })
    public ResponseEntity<Page<EventResponseDto>> getAllEvents(
            @RequestParam(required = false) String name,
            @PageableDefault(page = 0, size = 10, sort = "name") Pageable pageable
    ){
        logger.info("Recibida solicitud GET /events con nombre '{}' y paginación {}.", name, pageable);
        Page<EventResponseDto> events = eventService.findAll(name, pageable);
        logger.debug("Devolviendo {} eventos paginados.", events.getTotalElements());
        return ResponseEntity.ok(events);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN')")
    @Operation(summary = "Crear un nuevo evento",
            description = "Permite a un administrador crear un nuevo evento en el sistema.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Evento creado exitosamente"),
            @ApiResponse(responseCode = "400", description = "Solicitud inválida"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor")
    })
    public ResponseEntity<EventResponseDto> createEvent(@Valid @RequestBody EventRequestDto requestDto){
        logger.info("Recibida solicitud POST para crear evento: {}", requestDto.getName());
        Event eventSaved = eventService.save(requestDto);
        EventResponseDto responseDto = eventMapper.toResponseDto(eventSaved);
        logger.debug("Evento creado exitosamente con ID: {}", eventSaved.getId()); // Usamos ID para ser más preciso
        return new ResponseEntity<>(responseDto, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    @Operation(summary = "Obtener un evento por su ID", description = "Devuelve los detalles de un evento específico por su ID.")
    @ApiResponses(
            value = {
                    @ApiResponse(responseCode = "200", description = "Evento encontrado exitosamente"),
                    @ApiResponse(responseCode = "404", description = "Evento no encontrado"),
                    @ApiResponse(responseCode = "403", description = "Acceso denegado")
            }
    )
    public ResponseEntity<EventResponseDto> getEventById(@PathVariable Long id){
        logger.info("Recibida solicitud GET /events/{} para buscar evento.", id);
        Event event = eventService.findById(id); // Si no lo encuentra, IEventService lanzará ResourceNotFoundException
        EventResponseDto responseDto = eventMapper.toResponseDto(event);
        logger.debug("Evento con ID {} encontrado y mapeado.", id);
        return ResponseEntity.ok(responseDto);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @Operation(summary = "Actualizar evento por ID",
            description = "Actualiza la información de un evento existente por su ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Evento actualizado exitosamente"),
            @ApiResponse(responseCode = "400", description = "Solicitud inválida"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Evento no encontrado"),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor")
    })
    public ResponseEntity<EventResponseDto> updateEvent( @PathVariable Long id,
                                                         @Valid @RequestBody EventRequestDto requestDto
    ){
        logger.info("Recibida solicitud PUT /events/{} para actualizar evento: {}", id, requestDto.getName());
        Event updateEvent = eventService.update(id, requestDto); // Si falla, GlobalExceptionHandler lo captura
        logger.debug("Evento con ID {} actualizado exitosamente.", id);
        return ResponseEntity.ok(eventMapper.toResponseDto(updateEvent));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @Operation(summary = "Eliminar evento por ID",
            description = "Elimina un evento del sistema por su ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Evento eliminado exitosamente"),
            @ApiResponse(responseCode = "403", description = "Acceso denegado"),
            @ApiResponse(responseCode = "404", description = "Evento no encontrado"),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor")
    })
    public ResponseEntity<Void> deleteEvent(@PathVariable Long id){
        logger.info("Recibida solicitud DELETE /events/{} para eliminar evento.", id);
        eventService.deleteById(id); // Si falla, GlobalExceptionHandler lo captura
        logger.debug("Evento con ID {} eliminado exitosamente.", id);
        return ResponseEntity.noContent().build();
    }
}
