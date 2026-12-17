package es.meseta.erp.compras.controller;

import es.meseta.erp.compras.dto.PropuestaReposicionLineaResponse;
import es.meseta.erp.compras.service.ReposicionService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Propuesta de reposición a partir de los productos bajo mínimo (I4).
 */
@RestController
@RequestMapping("/api/reposicion")
public class ReposicionController {

    private final ReposicionService reposicionService;

    public ReposicionController(ReposicionService reposicionService) {
        this.reposicionService = reposicionService;
    }

    /**
     * @param proveedorId opcional: limita la propuesta a lo que suministra ese proveedor
     */
    @GetMapping("/propuesta")
    public List<PropuestaReposicionLineaResponse> propuesta(
            @RequestParam(required = false) Long proveedorId) {
        return reposicionService.propuesta(proveedorId);
    }
}
