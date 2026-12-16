package com.glumine.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.glumine.backend.dto.AlimentoDetalleResponse;
import com.glumine.backend.dto.AlimentoResumenResponse;
import com.glumine.backend.dto.PaginaResponse;
import com.glumine.backend.service.AlimentoService;
import com.glumine.backend.service.AlimentoService.Busqueda;

import jakarta.validation.constraints.Min;

/** Food catalog with the data of Open Food Facts (RF-05, RF-07, RF-08, CU-12, CU-14). Needs a token. */
@RestController
public class AlimentoController {

	private final AlimentoService alimentoService;

	public AlimentoController(AlimentoService alimentoService) {
		this.alimentoService = alimentoService;
	}

	/** Search. Example: /api/alimentos?q=pan&amp;necesidad=CELIAQUIA */
	@GetMapping("/api/alimentos")
	public PaginaResponse<AlimentoResumenResponse> buscar(
			@RequestParam(required = false) String q,
			@RequestParam(name = "necesidad", required = false) List<String> necesidades,
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "La página no puede ser negativa") int pagina,
			@RequestParam(defaultValue = "20") @Min(value = 1, message = "El tamaño debe ser mayor que cero") int tamano) {
		return alimentoService.buscar(new Busqueda(q, necesidades), pagina, tamano);
	}

	@GetMapping("/api/alimentos/{id}")
	public AlimentoDetalleResponse obtener(@PathVariable Long id) {
		return alimentoService.obtener(id);
	}
}
