package ec.udla.matriculacion.ant.controller;

import ec.udla.matriculacion.ant.dto.LicenciaResponse;
import ec.udla.matriculacion.ant.service.LicenciaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/licencias")
public class LicenciaController {

    private final LicenciaService service;

    public LicenciaController(LicenciaService service) {
        this.service = service;
    }

    /** Puntos de licencia y citaciones de una cédula (placa opcional). */
    @GetMapping("/{cedula}")
    public LicenciaResponse puntos(@PathVariable String cedula,
                                   @RequestParam(required = false, defaultValue = "") String placa) {
        return service.consultar(cedula.trim(), placa);
    }
}
