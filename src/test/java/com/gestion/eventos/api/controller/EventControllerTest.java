package com.gestion.eventos.api.controller;

import com.gestion.eventos.api.domain.Category;
import com.gestion.eventos.api.domain.Event;
import com.gestion.eventos.api.domain.Speaker;
import com.gestion.eventos.api.dto.EventRequestDto;
import com.gestion.eventos.api.dto.EventResponseDto;
import com.gestion.eventos.api.dto.SpeakerResponseDto;
import com.gestion.eventos.api.exception.ResourceNotFoundException;
import com.gestion.eventos.api.mapper.EventMapper;
import com.gestion.eventos.api.security.jwt.JwtAuthEntryPoint;
import com.gestion.eventos.api.security.jwt.JwtAuthenticationFilter;
import com.gestion.eventos.api.security.jwt.JwtGenerator;
import com.gestion.eventos.api.service.EventServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(
        controllers = EventController.class,
        excludeAutoConfiguration = {
                SecurityAutoConfiguration.class,
                UserDetailsServiceAutoConfiguration.class //Excluye la configuracion de seguridad principal y UserDetails
        },
        // Añadimos excludeFilters para evitar que Spring escanee y cree tus beans de seguridad especificos
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = {
                JwtAuthenticationFilter.class,
                JwtGenerator.class,
                JwtAuthEntryPoint.class
        })
)
class EventControllerTest {

    @Autowired
    private MockMvc mockMvc; //Para simular peticiones HTTP


    private EventServiceImpl eventService;
    private EventMapper eventMapper;

    @Autowired
    private ObjectMapper objectMapper; // Serializar y deserialziar json

    private EventResponseDto eventResponseDto;
    private Event eventEntity;

    @TestConfiguration
    static class EventControllerTestConfig {

        @Bean
        @Primary
        EventServiceImpl eventService() {
            return mock(EventServiceImpl.class);
        }

        @Bean
        @Primary
        EventMapper eventMapper() {
            return mock(EventMapper.class);
        }
    }

    @BeforeEach
    void setUp(@Autowired EventServiceImpl eventServiceMock, @Autowired EventMapper eventMapperMock) {
        this.eventService = eventServiceMock;
        this.eventMapper = eventMapperMock;

        reset(eventService, eventMapper);

        // categoria, 2 speaker, 1 event, 2 event responsedto, speaker responsedtp 2

        Category category = new Category(10L, "Tecnología", "Eventos tecnológicos");
        Speaker speaker1 = new Speaker(20L, "Juan Pérez", "juan.perez@example.com", "Experto en Spring Boot.", new HashSet<>());
        Speaker speaker2 = new Speaker(21L, "María García", "maria.garcia@example.com", "Arquitecta de software.", new HashSet<>());

        eventEntity = new Event();
        eventEntity.setId(1L);
        eventEntity.setName("Conferencia Tech");
        eventEntity.setDate(LocalDate.of(2024, 11, 15));
        eventEntity.setLocation("Online");
        eventEntity.setCategory(category);
        eventEntity.addSpeaker(speaker1);
        eventEntity.addSpeaker(speaker2);

        eventResponseDto = new EventResponseDto();
        eventResponseDto.setId(1L);
        eventResponseDto.setName("Conferencia Tech");
        eventResponseDto.setDate(LocalDate.of(2024, 11, 15));
        eventResponseDto.setLocation("Online");
        eventResponseDto.setCategoryName("Tecnología");
        eventResponseDto.setCategoryId(10L);

        // DTOs de Speakers para el EventResponseDto
        SpeakerResponseDto speakerResponse1 = new SpeakerResponseDto(20L, "Juan Pérez", "juan.perez@example.com", "Experto en Spring Boot.");
        SpeakerResponseDto speakerResponse2 = new SpeakerResponseDto(21L, "María García", "maria.garcia@example.com", "Arquitecta de software.");

        Set<SpeakerResponseDto> speakerResponseDtos = new HashSet<>();
        speakerResponseDtos.add(speakerResponse1);
        speakerResponseDtos.add(speakerResponse2);

        eventResponseDto.setSpeakers(speakerResponseDtos);

    }

    @Test
    @DisplayName("GET /api/v1/events/{id} - Debe retornar un evento por ID cuando existe")
    @WithMockUser(username = "testUser", roles = "USER")
    void shouldReturnEventById() throws Exception {

        // Preparación
        when(eventService.findById(anyLong())).thenReturn(eventEntity);
        when(eventMapper.toResponseDto(any(Event.class))).thenReturn(eventResponseDto);

        // Ejecución
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/events/{id}", 1L)
                        .accept(MediaType.APPLICATION_JSON)
                )
                // Verificacion
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Conferencia Tech"))
                .andExpect(jsonPath("$.location").value("Online"))
                .andExpect(jsonPath("$.speakers.length()").value(2))
                .andExpect(jsonPath("$.speakers[2]").doesNotExist())

                // Verificación completa de Juan Pérez (sin asumir si es [0] o [1])
                .andExpect(jsonPath("$.speakers[?(@.name == 'Juan Pérez')].name").value("Juan Pérez"))
                .andExpect(jsonPath("$.speakers[?(@.name == 'Juan Pérez')].email").value("juan.perez@example.com"))
                .andExpect(jsonPath("$.speakers[?(@.name == 'Juan Pérez')].bio").value("Experto en Spring Boot."))

                // Verificación completa de María García (sin asumir si es [0] o [1])
                .andExpect(jsonPath("$.speakers[?(@.name == 'María García')].name").value("María García"))
                .andExpect(jsonPath("$.speakers[?(@.name == 'María García')].email").value("maria.garcia@example.com"))
                .andExpect(jsonPath("$.speakers[?(@.name == 'María García')].bio").value("Arquitecta de software."));


        verify(eventService, times(1)).findById(1L);
        verify(eventMapper, times(1)).toResponseDto(eventEntity);
    }


    @Test
    @DisplayName("GET /api/v1/events/{id} - Debe retornar 404 Not Found cuando el evento no existe")
    @WithMockUser(username = "testUser", roles = "USER")
    void shouldReturnNotFoundWhenEventDoesNotExist() throws Exception {
        when(eventService.findById(anyLong())).thenThrow(
                new ResourceNotFoundException("Evento no encontrado con id: 99")
        );

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/events/{id}", 99L).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Evento no encontrado con id: 99"))
                .andExpect(jsonPath("$.error").value("Not Found"));


        verify(eventService, times(1)).findById(99L);
        verify(eventMapper, never()).toResponseDto(any(Event.class));
    }


    @Test
    @DisplayName("GET /api/v1/events - Debe retornar todos los eventos paginados y filtrados")
    @WithMockUser(username = "testUser", roles = "USER")
    void shouldReturnAllEventsPagedAndFiltered() throws Exception {
        //Preparacion
        SpeakerResponseDto speakerResponseA = new SpeakerResponseDto(20L, "Juan Pérez", "juan.perez@example.com", "Experto en Spring Boot.");
        Set<SpeakerResponseDto> speakersA = new HashSet<>(Set.of(speakerResponseA));

        EventResponseDto eventResponse2 = new EventResponseDto();
        eventResponse2.setId(2L);
        eventResponse2.setName("Webinar de Spring Security");
        eventResponse2.setDate(LocalDate.of(2024, 12, 1));
        eventResponse2.setLocation("Virtual");
        eventResponse2.setCategoryName("Tecnología");
        eventResponse2.setCategoryId(10L);
        eventResponse2.setSpeakers(speakersA); // Asigna los speakers

        EventResponseDto eventResponse3 = new EventResponseDto();
        eventResponse3.setId(3L);
        eventResponse3.setName("Conferencia Cloud Nativo");
        eventResponse3.setDate(LocalDate.of(2025, 1, 20));
        eventResponse3.setLocation("Auditorio Principal");
        eventResponse3.setCategoryName("Tecnología");
        eventResponse3.setCategoryId(10L);
        eventResponse3.setSpeakers(speakersA); // Asigna los mismos speakers

        List<EventResponseDto> eventResponseList = List.of(eventResponse2, eventResponse3);

        Pageable pageable = PageRequest.of(0, 10);
        Page<EventResponseDto> eventResponseDtoPage = new PageImpl<>(eventResponseList,
                pageable, eventResponseList.size());


        when(eventService.findAll(eq("Spring"), any(Pageable.class))).thenReturn(eventResponseDtoPage);


        //Ejecucion
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/events")
                        .param("page", "0")
                        .param("size", "10")
                        .param("name", "Spring")
                        .accept(MediaType.APPLICATION_JSON)
                )
                //Verificacion
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content[0]").exists())
                .andExpect(jsonPath("$.content[1]").exists())
                .andExpect(jsonPath("$.content[2]").doesNotExist())

                .andExpect(jsonPath("$.content[0].id").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Webinar de Spring Security"))
                .andExpect(jsonPath("$.content[0].date").value("2024-12-01"))
                .andExpect(jsonPath("$.content[0].location").value("Virtual"))
                .andExpect(jsonPath("$.content[0].categoryName").value("Tecnología"))
                .andExpect(jsonPath("$.content[0].categoryId").value(10))
                .andExpect(jsonPath("$.content[0].speakers.length()").value(1))
                .andExpect(jsonPath("$.content[0].speakers[?(@.name == 'Juan Pérez')].name").value("Juan Pérez"))
                .andExpect(jsonPath("$.content[0].speakers[?(@.name == 'Juan Pérez')].email").value("juan.perez@example.com"))
                .andExpect(jsonPath("$.content[0].speakers[?(@.name == 'Juan Pérez')].bio").value("Experto en Spring Boot."))


                .andExpect(jsonPath("$.content[1].id").value(3))
                .andExpect(jsonPath("$.content[1].name").value("Conferencia Cloud Nativo"))
                .andExpect(jsonPath("$.content[1].date").value("2025-01-20"))
                .andExpect(jsonPath("$.content[1].location").value("Auditorio Principal"))
                .andExpect(jsonPath("$.content[1].categoryName").value("Tecnología"))
                .andExpect(jsonPath("$.content[1].categoryId").value(10))
                .andExpect(jsonPath("$.content[1].speakers.length()").value(1))
                .andExpect(jsonPath("$.content[1].speakers[?(@.name == 'Juan Pérez')].name").value("Juan Pérez"))
                .andExpect(jsonPath("$.content[1].speakers[?(@.name == 'Juan Pérez')].email").value("juan.perez@example.com"))
                .andExpect(jsonPath("$.content[1].speakers[?(@.name == 'Juan Pérez')].bio").value("Experto en Spring Boot."))
                .andExpect(jsonPath("$.pageable.pageNumber").value(0))
                .andExpect(jsonPath("$.pageable.pageSize").value(10))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.last").value(true));


        verify(eventService, times(1)).findAll(eq("Spring"), any(Pageable.class));
        //Test defensivo
        verify(eventService, never()).findById(anyLong()); //Explicito pero redundante

    }


    @Test
    @DisplayName("POST /api/v1/events - Debe crear y retornar 201 Created")
    @WithMockUser(username = "adminUser", roles = "ADMIN")
    void shouldCreateEventSuccessfully() throws Exception {
        // 1. Crear el DTO de entrada para la petición POST
        EventRequestDto eventRequestDto = new EventRequestDto();
        eventRequestDto.setName("Taller de Microservicios");
        eventRequestDto.setDate(LocalDate.of(2025, 3, 10));
        eventRequestDto.setLocation("Centro de Convenciones");
        eventRequestDto.setCategoryId(10L); // ID de la categoría (ej. Tecnología)
        eventRequestDto.setSpeakersIds(Set.of(20L, 21L)); // IDs de speakers (Juan Pérez, María García)


        // --- Datos para el Event que el servicio MOCK debería devolver ---
        // Este Event es lo que eventService.save() retornaría *antes* de ser mapeado.
        Event savedEventEntity = new Event();
        savedEventEntity.setId(5L); // El nuevo ID asignado
        savedEventEntity.setName("Taller de Microservicios");
        savedEventEntity.setDate(LocalDate.of(2025, 3, 10));
        savedEventEntity.setLocation("Centro de Convenciones");
        // Para el Event, necesitamos objetos Category y Speaker reales (o mocks si no tuvieras los comunes)
        Category categoryForSavedEvent = new Category(10L, "Tecnología", "Eventos tecnológicos");
        Speaker speaker1ForSavedEvent = new Speaker(20L, "Juan Pérez", "juan.perez@example.com", "Experto en Spring Boot.", new HashSet<>());
        Speaker speaker2ForSavedEvent = new Speaker(21L, "María García", "maria.garcia@example.com", "Arquitecta de software.", new HashSet<>());
        savedEventEntity.setCategory(categoryForSavedEvent);
        savedEventEntity.addSpeaker(speaker1ForSavedEvent);
        savedEventEntity.addSpeaker(speaker2ForSavedEvent);


        // --- Datos para el EventResponseDto que el mapper MOCK debería devolver ---
        // Este es el resultado final que el controlador enviará.
        EventResponseDto createdEventResponseDto = new EventResponseDto();
        createdEventResponseDto.setId(5L);
        createdEventResponseDto.setName("Taller de Microservicios");
        createdEventResponseDto.setDate(LocalDate.of(2025, 3, 10));
        createdEventResponseDto.setLocation("Centro de Convenciones");
        createdEventResponseDto.setCategoryName("Tecnología");
        createdEventResponseDto.setCategoryId(10L);

        SpeakerResponseDto speakerResponse1 = new SpeakerResponseDto(20L, "Juan Pérez", "juan.perez@example.com", "Experto en Spring Boot.");
        SpeakerResponseDto speakerResponse2 = new SpeakerResponseDto(21L, "María García", "maria.garcia@example.com", "Arquitecta de software.");
        Set<SpeakerResponseDto> speakersDto = new HashSet<>();
        speakersDto.add(speakerResponse1);
        speakersDto.add(speakerResponse2);
        createdEventResponseDto.setSpeakers(speakersDto);

        when(eventService.save(any(EventRequestDto.class))).thenReturn(savedEventEntity);
        when(eventMapper.toResponseDto(savedEventEntity)).thenReturn(createdEventResponseDto);

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/events") // Endpoint para crear
                        .contentType(MediaType.APPLICATION_JSON) //Por tener un body
                        .content(objectMapper.writeValueAsString(eventRequestDto))
                )
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.name").value("Taller de Microservicios"))
                .andExpect(jsonPath("$.date").value("2025-03-10"))
                .andExpect(jsonPath("$.location").value("Centro de Convenciones"))
                .andExpect(jsonPath("$.categoryName").value("Tecnología"))
                .andExpect(jsonPath("$.categoryId").value(10))
                .andExpect(jsonPath("$.speakers.length()").value(2))
                .andExpect(jsonPath("$.speakers[?(@.name == 'Juan Pérez')].id").value(20))
                .andExpect(jsonPath("$.speakers[?(@.name == 'Juan Pérez')].name").value("Juan Pérez"))
                .andExpect(jsonPath("$.speakers[?(@.name == 'Juan Pérez')].email").value("juan.perez@example.com"))
                .andExpect(jsonPath("$.speakers[?(@.name == 'Juan Pérez')].bio").value("Experto en Spring Boot."))

                .andExpect(jsonPath("$.speakers[?(@.name == 'María García')].id").value(21))
                .andExpect(jsonPath("$.speakers[?(@.name == 'María García')].name").value("María García"))
                .andExpect(jsonPath("$.speakers[?(@.name == 'María García')].email").value("maria.garcia@example.com"))
                .andExpect(jsonPath("$.speakers[?(@.name == 'María García')].bio").value("Arquitecta de software."));

        // Verificaciones de interaciones con mocks
        verify(eventService, times(1)).save(any(EventRequestDto.class));
        verify(eventMapper, times(1)).toResponseDto(savedEventEntity);

        // Verificaciones defensivas (que no se llamen otros métodos)
        verify(eventService, never()).findAll(anyString(), any(Pageable.class));
        verify(eventService, never()).findById(anyLong());
    }

    @Test
    @DisplayName("PUT /api/v1/events/{id} - Debe actualizar un evento existente y retornar 200 OK")
    @WithMockUser(username = "adminUser", roles = "ADMIN")
    void shouldUpdateEventSuccessfully() throws Exception {

        Long eventIdToUpdate = 5L;
        // 1. Crear el DTO de entrada para la petición PUT
        EventRequestDto updateEventRequestDto = new EventRequestDto();
        updateEventRequestDto.setName("Taller de Microservicios");
        updateEventRequestDto.setDate(LocalDate.of(2025, 3, 10));
        updateEventRequestDto.setLocation("Centro de Convenciones");
        updateEventRequestDto.setCategoryId(10L); // ID de la categoría (ej. Tecnología)
        updateEventRequestDto.setSpeakersIds(Set.of(20L, 21L)); // IDs de speakers (Juan Pérez, María García)


        // --- Datos para el Event que el servicio MOCK debería devolver ---
        // Este Event es lo que eventService.update() retornaría *antes* de ser mapeado.
        Event updatedEventEntity = new Event();
        updatedEventEntity.setId(5L);
        updatedEventEntity.setName("Taller de Microservicios 2");
        updatedEventEntity.setDate(LocalDate.of(2026, 3, 10));
        updatedEventEntity.setLocation("Centro de Convenciones");
        // Para el Event, necesitamos objetos Category y Speaker reales (o mocks si no tuvieras los comunes)
        Category categoryForSavedEvent = new Category(10L, "Tecnología", "Eventos tecnológicos");
        Speaker speaker1ForSavedEvent = new Speaker(20L, "Juan Pérez", "juan.perez@example.com", "Experto en Spring Boot.", new HashSet<>());
        Speaker speaker2ForSavedEvent = new Speaker(21L, "María García", "maria.garcia@example.com", "Arquitecta de software.", new HashSet<>());
        updatedEventEntity.setCategory(categoryForSavedEvent);
        updatedEventEntity.addSpeaker(speaker1ForSavedEvent);
        updatedEventEntity.addSpeaker(speaker2ForSavedEvent);


        // --- Datos para el EventResponseDto que el mapper MOCK debería devolver ---
        // Este es el resultado final que el controlador enviará.
        EventResponseDto updatedEventResponseDTO = new EventResponseDto();
        updatedEventResponseDTO.setId(5L);
        updatedEventResponseDTO.setName("Taller de Microservicios 2");
        updatedEventResponseDTO.setDate(LocalDate.of(2026, 3, 10));
        updatedEventResponseDTO.setLocation("Centro de Convenciones");
        updatedEventResponseDTO.setCategoryName("Tecnología");
        updatedEventResponseDTO.setCategoryId(10L);

        SpeakerResponseDto speakerResponse1 = new SpeakerResponseDto(20L, "Juan Pérez", "juan.perez@example.com", "Experto en Spring Boot.");
        SpeakerResponseDto speakerResponse2 = new SpeakerResponseDto(21L, "María García", "maria.garcia@example.com", "Arquitecta de software.");
        Set<SpeakerResponseDto> speakersDto = new HashSet<>();
        speakersDto.add(speakerResponse1);
        speakersDto.add(speakerResponse2);
        updatedEventResponseDTO.setSpeakers(speakersDto);

        when(eventService.update(eq(eventIdToUpdate), any(EventRequestDto.class))).thenReturn(updatedEventEntity);
        when(eventMapper.toResponseDto(any(Event.class))).thenReturn(updatedEventResponseDTO);

        mockMvc.perform(MockMvcRequestBuilders.put("/api/v1/events/{id}", 5L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateEventRequestDto))
                )
                // Verificación
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.name").value("Taller de Microservicios 2"))
                .andExpect(jsonPath("$.date").value("2026-03-10"))
                .andExpect(jsonPath("$.location").value("Centro de Convenciones"))
                .andExpect(jsonPath("$.categoryName").value("Tecnología"))
                .andExpect(jsonPath("$.categoryId").value(10))
                .andExpect(jsonPath("$.speakers.length()").value(2))
                .andExpect(jsonPath("$.speakers[?(@.name == 'Juan Pérez')].id").value(20))
                .andExpect(jsonPath("$.speakers[?(@.name == 'Juan Pérez')].name").value("Juan Pérez"))
                .andExpect(jsonPath("$.speakers[?(@.name == 'Juan Pérez')].email").value("juan.perez@example.com"))
                .andExpect(jsonPath("$.speakers[?(@.name == 'Juan Pérez')].bio").value("Experto en Spring Boot."))

                .andExpect(jsonPath("$.speakers[?(@.name == 'María García')].id").value(21))
                .andExpect(jsonPath("$.speakers[?(@.name == 'María García')].name").value("María García"))
                .andExpect(jsonPath("$.speakers[?(@.name == 'María García')].email").value("maria.garcia@example.com"))
                .andExpect(jsonPath("$.speakers[?(@.name == 'María García')].bio").value("Arquitecta de software."));


        verify(eventService, times(1)).update(eventIdToUpdate, updateEventRequestDto);
        verify(eventMapper, times(1)).toResponseDto(any(Event.class));

    }


    @Test
    @DisplayName("DELETE /api/v1/events/{id} - Debe eliminar un evento y retornar 204 No Content")
    @WithMockUser(username = "adminUser", roles = "ADMIN")
    void shouldDeleteEventSuccessfully() throws Exception {
        final Long eventIdToDelete = 1L;

        doNothing().when(eventService).deleteById(eventIdToDelete);

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/v1/events/{id}", eventIdToDelete))
                .andExpect(status().isNoContent());

        verify(eventService, times(1)).deleteById(anyLong());
    }

    @Test
    @DisplayName("DELETE /api/v1/events/{id} - Debe retornar 404 No Found si el evento a eliminar no existe")
    @WithMockUser(username = "adminUser", roles = "ADMIN")
    void shouldReturnNotFoundWhenDeletingNonExistentEvent() throws Exception {
        final Long eventIdToDelete = 99L;

        doThrow(new ResourceNotFoundException("Evento no encontrado con id: " + eventIdToDelete))
                .when(eventService).deleteById(eventIdToDelete);

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/v1/events/{id}", eventIdToDelete))
                        .andExpect(status().isNotFound())
                        .andExpect(jsonPath("$.status").value(404))
                        .andExpect(jsonPath("$.error").value("Not Found"))
                        .andExpect(jsonPath("$.message").value("Evento no encontrado con id: " + eventIdToDelete));

        verify(eventService, times(1)).deleteById(anyLong());
    }


}