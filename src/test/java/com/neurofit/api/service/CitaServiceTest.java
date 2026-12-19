package com.neurofit.api.service;

import com.neurofit.api.dto.CitaRequest;
import com.neurofit.api.dto.CitaResponse;
import com.neurofit.api.exception.CampoInvalidoException;
import com.neurofit.api.exception.OperacionNoPermitidaException;
import com.neurofit.api.exception.RecursoNoEncontradoException;
import com.neurofit.api.mapper.CitaMapper;
import com.neurofit.api.model.Cita;
import com.neurofit.api.model.EstadoCita;
import com.neurofit.api.model.Paciente;
import com.neurofit.api.model.Servicio;
import com.neurofit.api.repository.CitaRepository;
import com.neurofit.api.repository.PacienteRepository;
import com.neurofit.api.repository.ServicioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.neurofit.api.dto.ResumenCitas;
import com.neurofit.api.exception.SolicitudInvalidaException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CitaServiceTest {

    @Mock CitaRepository citaRepository;
    @Mock PacienteRepository pacienteRepository;
    @Mock ServicioRepository servicioRepository;

    static final LocalDate HOY = LocalDate.of(2026, 12, 18);
    final Clock reloj = Clock.fixed(HOY.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());

    CitaService service;
    Paciente paciente;
    Servicio servicio;
    Servicio otroServicio;

    @BeforeEach
    void setUp() {
        service = new CitaService(citaRepository, pacienteRepository, servicioRepository, new CitaMapper(), reloj);
        paciente = new Paciente();
        paciente.setId(1L);
        paciente.setNombre("Ana");
        paciente.setApellidos("Torres");
        servicio = servicio(1L, "Evaluación Inicial");
        otroServicio = servicio(2L, "Terapia Física");
    }

    @Test
    @DisplayName("agendar crea la cita en estado PENDIENTE")
    void agendarCreaCitaPendiente() {
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(servicioRepository.findById(1L)).thenReturn(Optional.of(servicio));
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> {
            Cita c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        CitaResponse r = service.agendar(request(1L, 1L, "  Dolor lumbar  "));

        assertThat(r.id()).isEqualTo(10L);
        assertThat(r.estado()).isEqualTo(EstadoCita.PENDIENTE);
        assertThat(r.pacienteNombre()).isEqualTo("Ana Torres");
        assertThat(r.servicioNombre()).isEqualTo("Evaluación Inicial");
        assertThat(r.motivo()).isEqualTo("Dolor lumbar");
    }

    @Test
    @DisplayName("agendar con un paciente inexistente lanza RecursoNoEncontrado y no guarda")
    void agendarPacienteInexistente() {
        when(pacienteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.agendar(request(99L, 1L, "Dolor")))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No se encontró Paciente con id 99");
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("actualizar cambia servicio, fecha y motivo de una cita pendiente")
    void actualizarCitaPendiente() {
        Cita cita = cita(EstadoCita.PENDIENTE);
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita));
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(servicioRepository.findById(2L)).thenReturn(Optional.of(otroServicio));
        when(citaRepository.save(cita)).thenReturn(cita);
        CitaRequest req = request(1L, 2L, "Control");

        CitaResponse r = service.actualizar(5L, req);

        assertThat(r.servicioId()).isEqualTo(2L);
        assertThat(r.motivo()).isEqualTo("Control");
        assertThat(r.fechaHora()).isEqualTo(req.fechaHora());
        assertThat(r.estado()).isEqualTo(EstadoCita.PENDIENTE);
    }

    @ParameterizedTest
    @EnumSource(value = EstadoCita.class, names = {"CANCELADA", "COMPLETADA"})
    @DisplayName("no se puede editar una cita cancelada o completada")
    void actualizarCitaCerradaFalla(EstadoCita estado) {
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita(estado)));

        assertThatThrownBy(() -> service.actualizar(5L, request(1L, 1L, "Cambio")))
                .isInstanceOf(OperacionNoPermitidaException.class);
        verify(citaRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = EstadoCita.class, names = {"PENDIENTE", "CONFIRMADA"})
    @DisplayName("cancelar pasa la cita a CANCELADA")
    void cancelarCitaActiva(EstadoCita estado) {
        Cita cita = cita(estado);
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita));
        when(citaRepository.save(cita)).thenReturn(cita);

        assertThat(service.cancelar(5L).estado()).isEqualTo(EstadoCita.CANCELADA);
    }

    @Test
    @DisplayName("cancelar una cita ya cancelada lanza OperacionNoPermitida")
    void cancelarDosVecesFalla() {
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita(EstadoCita.CANCELADA)));

        assertThatThrownBy(() -> service.cancelar(5L))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessage("La cita ya está cancelada");
    }

    @Test
    @DisplayName("cancelar una cita inexistente lanza RecursoNoEncontrado")
    void cancelarInexistente() {
        when(citaRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cancelar(404L)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("agendar en una fecha pasada lanza CampoInvalido sobre fechaHora")
    void agendarEnElPasado() {
        CitaRequest req = new CitaRequest(1L, 1L, HOY.atTime(8, 0), "Tarde");

        assertThatThrownBy(() -> service.agendar(req))
                .isInstanceOf(CampoInvalidoException.class)
                .extracting("campo").isEqualTo("fechaHora");
        verifyNoInteractions(citaRepository);
    }

    @Test
    @DisplayName("se puede corregir el motivo de una cita ya pasada si no se cambia la fecha")
    void editarCitaPasadaSinCambiarFecha() {
        Cita cita = cita(EstadoCita.CONFIRMADA);
        cita.setFechaHora(HOY.atTime(8, 30)); // anterior a las 9:00 del reloj fijo
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita));
        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(servicioRepository.findById(1L)).thenReturn(Optional.of(servicio));
        when(citaRepository.save(cita)).thenReturn(cita);

        CitaResponse r = service.actualizar(5L, new CitaRequest(1L, 1L, HOY.atTime(8, 30), "Motivo corregido"));

        assertThat(r.motivo()).isEqualTo("Motivo corregido");
    }

    @Test
    @DisplayName("mover una cita a una fecha pasada lanza CampoInvalido")
    void moverAlPasado() {
        when(citaRepository.findById(5L)).thenReturn(Optional.of(cita(EstadoCita.PENDIENTE)));

        assertThatThrownBy(() -> service.actualizar(5L, new CitaRequest(1L, 1L, HOY.minusDays(1).atTime(10, 0), "Cambio")))
                .isInstanceOf(CampoInvalidoException.class);
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("resumen cuenta las citas de hoy desde las 00:00 hasta las 00:00 del día siguiente, sin canceladas")
    void resumen() {
        when(citaRepository.countByEstado(EstadoCita.PENDIENTE)).thenReturn(4L);
        when(citaRepository.countByEstado(EstadoCita.CANCELADA)).thenReturn(2L);
        when(citaRepository.countByFechaHoraGreaterThanEqualAndFechaHoraLessThanAndEstadoNot(
                HOY.atStartOfDay(), HOY.plusDays(1).atStartOfDay(), EstadoCita.CANCELADA)).thenReturn(3L);
        when(citaRepository.count()).thenReturn(9L);
        when(pacienteRepository.count()).thenReturn(7L);

        assertThat(service.resumen()).isEqualTo(new ResumenCitas(4, 3, 2, 9, 7));
    }

    @Test
    @DisplayName("listar con un rango de fechas invertido lanza SolicitudInvalida")
    void rangoInvertido() {
        assertThatThrownBy(() -> service.listar(null, HOY, HOY.minusDays(1)))
                .isInstanceOf(SolicitudInvalidaException.class);
        verifyNoInteractions(citaRepository);
    }

    private CitaRequest request(Long pacienteId, Long servicioId, String motivo) {
        return new CitaRequest(pacienteId, servicioId, LocalDateTime.now().plusDays(3).withNano(0), motivo);
    }

    private Cita cita(EstadoCita estado) {
        Cita c = new Cita();
        c.setId(5L);
        c.setPaciente(paciente);
        c.setServicio(servicio);
        c.setFechaHora(LocalDateTime.now().plusDays(1));
        c.setMotivo("Original");
        c.setEstado(estado);
        return c;
    }

    private static Servicio servicio(Long id, String nombre) {
        Servicio s = new Servicio();
        s.setId(id);
        s.setNombre(nombre);
        return s;
    }
}
