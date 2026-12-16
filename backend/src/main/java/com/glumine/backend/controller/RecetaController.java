package com.glumine.backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.glumine.backend.dto.NecesidadResponse;
import com.glumine.backend.dto.PaginaResponse;
import com.glumine.backend.dto.RecetaDetalleResponse;
import com.glumine.backend.dto.RecetaResumenResponse;
import com.glumine.backend.model.Dificultad;
import com.glumine.backend.service.RecetaService;
import com.glumine.backend.service.RecetaService.Busqueda;

import jakarta.validation.constraints.Min;

/** Recipe catalog (RF-06, RF-07, RF-08, CU-13, CU-14). Needs a token, like the rest of the API. */
@RestController
public class RecetaController {

	private final RecetaService recetaService;

	public RecetaController(RecetaService recetaService) {
		this.recetaService = recetaService;
	}

	/**
	 * Search. Example: /api/recetas?q=ensalada&amp;necesidad=VEGANA&amp;necesidad=CELIAQUIA&amp;tiempoMax=30
	 */
	@GetMapping("/api/recetas")
	public PaginaResponse<RecetaResumenResponse> buscar(
			@RequestParam(required = false) String q,
			@RequestParam(name = "necesidad", required = false) List<String> necesidades,
			@RequestParam(required = false) String categoria,
			@RequestParam(required = false) Dificultad dificultad,
			@RequestParam(name = "tiempoMax", required = false) @Min(value = 1, message = "El tiempo máximo debe ser mayor que cero") Integer tiempoMaximo,
			@RequestParam(required = false) String ingrediente,
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "La página no puede ser negativa") int pagina,
			@RequestParam(defaultValue = "20") @Min(value = 1, message = "El tamaño debe ser mayor que cero") int tamano) {
		return recetaService.buscar(
				new Busqueda(q, necesidades, categoria, dificultad, tiempoMaximo, ingrediente),
				pagina, tamano);
	}

	@GetMapping("/api/recetas/{id}")
	public RecetaDetalleResponse obtener(@PathVariable Long id) {
		return recetaService.obtener(id);
	}

	/** The dietary needs, to show the filter options in the app. */
	@GetMapping("/api/necesidades")
	public List<NecesidadResponse> necesidades() {
		return recetaService.listarNecesidades();
	}
}
