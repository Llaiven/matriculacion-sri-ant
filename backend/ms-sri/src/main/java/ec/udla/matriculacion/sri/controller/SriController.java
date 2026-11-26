package ec.udla.matriculacion.sri.controller;

import ec.udla.matriculacion.sri.dto.ContribuyenteResponse;
import ec.udla.matriculacion.sri.dto.VehiculoResponse;
import ec.udla.matriculacion.sri.service.ContribuyenteService;
import ec.udla.matriculacion.sri.service.VehiculoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class SriController {

    private final ContribuyenteService contribuyenteService;
    private final VehiculoService vehiculoService;

    public SriController(ContribuyenteService contribuyenteService, VehiculoService vehiculoService) {
        this.contribuyenteService = contribuyenteService;
        this.vehiculoService = vehiculoService;
    }

    /** Verifica que el RUC sea contribuyente y persona natural, y devuelve su información. */
    @GetMapping("/contribuyentes/{ruc}")
    public ContribuyenteResponse contribuyente(@PathVariable String ruc) {
        return contribuyenteService.consultar(ruc.trim());
    }

    /** Verifica la placa, devuelve la información del vehículo y los valores de matrícula. */
    @GetMapping("/vehiculos/{placa}")
    public VehiculoResponse vehiculo(@PathVariable String placa) {
        return vehiculoService.consultar(placa);
    }
}
