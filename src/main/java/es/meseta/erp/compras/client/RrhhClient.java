package es.meseta.erp.compras.client;

import es.meseta.erp.compras.client.dto.EmpleadoDTO;

/**
 * Cliente REST hacia RRHH (integración I5).
 *
 * <p>El paquete B lo usa para validar al solicitante del pedido de compra;
 * el paquete C lo reutiliza para validar al aprobador.</p>
 */
public interface RrhhClient {

    /**
     * Obtiene un empleado por su identificador.
     *
     * @throws es.meseta.erp.compras.exception.RecursoNoEncontradoException si no existe
     * @throws es.meseta.erp.compras.exception.ServicioExternoNoDisponibleException si RRHH no responde
     */
    EmpleadoDTO obtenerEmpleado(Long id);
}
