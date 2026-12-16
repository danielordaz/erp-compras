package es.meseta.erp.compras.controller;

import es.meseta.erp.compras.dto.EstadisticasResponse;
import es.meseta.erp.compras.service.EstadisticasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class EstadisticasController {

    private final EstadisticasService estadisticasService;

    public EstadisticasController(EstadisticasService estadisticasService) {
        this.estadisticasService = estadisticasService;
    }

    @GetMapping("/estadisticas")
    public EstadisticasResponse obtenerEstadisticas() {
        return estadisticasService.obtenerEstadisticas();
    }
}