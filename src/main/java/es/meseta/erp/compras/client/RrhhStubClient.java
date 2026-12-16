package es.meseta.erp.compras.client;

import es.meseta.erp.compras.client.dto.EmpleadoDTO;
import es.meseta.erp.compras.exception.RecursoNoEncontradoException;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Implementación falsa de RRHH para desarrollo y demo (I5).
 *
 * <p>Se activa con el perfil {@code stub}, igual que {@link InventarioStubClient}.
 * Devuelve los empleados semilla del enunciado (apartado 4.6).</p>
 */
@Component
@Profile("stub")
public class RrhhStubClient implements RrhhClient {

    private static final Map<Long, EmpleadoDTO> EMPLEADOS = Map.of(
            1L, new EmpleadoDTO(1L, "Marta", "Gil Herrero", "DIRECCION", true),
            2L, new EmpleadoDTO(2L, "Lucía", "Pardo Martín", "COMERCIAL", true),
            3L, new EmpleadoDTO(3L, "Diego", "Sanz Ortega", "COMERCIAL", true),
            4L, new EmpleadoDTO(4L, "Andrés", "Rojo Calvo", "ALMACEN", true),
            5L, new EmpleadoDTO(5L, "Elena", "Ruiz Pastor", "COMPRAS", true),
            6L, new EmpleadoDTO(6L, "Pablo", "Vega Antón", "ADMINISTRACION", true)
    );

    @Override
    public EmpleadoDTO obtenerEmpleado(Long id) {
        EmpleadoDTO empleado = EMPLEADOS.get(id);
        if (empleado == null) {
            throw new RecursoNoEncontradoException("No existe en RRHH el empleado con id " + id);
        }
        return empleado;
    }
}
