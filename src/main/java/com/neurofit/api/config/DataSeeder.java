package com.neurofit.api.config;

import com.neurofit.api.model.Servicio;
import com.neurofit.api.repository.ServicioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Carga el catálogo inicial de servicios cuando la tabla está vacía,
 * para que una instalación nueva pueda agendar citas desde el primer arranque.
 */
@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final ServicioRepository servicioRepository;

    public DataSeeder(ServicioRepository servicioRepository) {
        this.servicioRepository = servicioRepository;
    }

    @Override
    public void run(String... args) {
        if (servicioRepository.count() > 0) {
            return;
        }
        List<Servicio> servicios = List.of(
                servicio("Evaluación Inicial", "Evaluación física y diagnóstico funcional para definir tu plan de tratamiento.", 80.0, 45),
                servicio("Terapia Física y Rehabilitación", "Recuperación de lesiones musculoesqueléticas, dolor crónico y post-operatorios.", 70.0, 60),
                servicio("Rehabilitación Neurológica", "Tratamiento para secuelas de ACV, Parkinson y otras condiciones neurológicas.", 70.0, 60),
                servicio("Psicología y Salud Mental", "Acompañamiento psicológico para el manejo del dolor, ansiedad y estrés.", 90.0, 50)
        );
        servicioRepository.saveAll(servicios);
        log.info("Catálogo inicial cargado: {} servicios", servicios.size());
    }

    private static Servicio servicio(String nombre, String descripcion, Double precio, Integer duracion) {
        Servicio s = new Servicio();
        s.setNombre(nombre);
        s.setDescripcion(descripcion);
        s.setPrecio(precio);
        s.setDuracionMinutos(duracion);
        return s;
    }
}
