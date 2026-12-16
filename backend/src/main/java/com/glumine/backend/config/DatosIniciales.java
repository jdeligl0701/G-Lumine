package com.glumine.backend.config;

import static com.glumine.backend.model.NecesidadAlimentaria.CELIAQUIA;
import static com.glumine.backend.model.NecesidadAlimentaria.DIABETES;
import static com.glumine.backend.model.NecesidadAlimentaria.SIN_LACTOSA;
import static com.glumine.backend.model.NecesidadAlimentaria.VEGANA;
import static com.glumine.backend.model.NecesidadAlimentaria.VEGETARIANA;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.glumine.backend.model.Dificultad;
import com.glumine.backend.model.NecesidadAlimentaria;
import com.glumine.backend.model.Receta;
import com.glumine.backend.repository.NecesidadAlimentariaRepository;
import com.glumine.backend.repository.RecetaRepository;

/**
 * Data the app needs to work, created when the backend starts:
 * <ul>
 * <li>The 5 dietary needs (RF-07). They are created if missing, every time.</li>
 * <li>Some example recipes, only if there are no recipes yet. They are examples to try the app:
 * their labels must be reviewed before using real data.</li>
 * </ul>
 */
@Component
public class DatosIniciales implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

	private static final Map<String, String> NECESIDADES = new LinkedHashMap<>();
	static {
		NECESIDADES.put(DIABETES, "Diabetes");
		NECESIDADES.put(CELIAQUIA, "Sin gluten (celiaquía)");
		NECESIDADES.put(SIN_LACTOSA, "Sin lactosa");
		NECESIDADES.put(VEGETARIANA, "Vegetariana");
		NECESIDADES.put(VEGANA, "Vegana");
	}

	private final NecesidadAlimentariaRepository necesidades;
	private final RecetaRepository recetas;

	public DatosIniciales(NecesidadAlimentariaRepository necesidades, RecetaRepository recetas) {
		this.necesidades = necesidades;
		this.recetas = recetas;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		Map<String, NecesidadAlimentaria> porCodigo = new LinkedHashMap<>();
		NECESIDADES.forEach((codigo, nombre) -> porCodigo.put(codigo, necesidades.findByCodigo(codigo)
				.orElseGet(() -> necesidades.save(new NecesidadAlimentaria(codigo, nombre)))));

		if (recetas.count() == 0) {
			List<Receta> ejemplos = recetasDeEjemplo(porCodigo);
			recetas.saveAll(ejemplos);
			log.info("Created {} example recipes", ejemplos.size());
		}
	}

	private static List<Receta> recetasDeEjemplo(Map<String, NecesidadAlimentaria> n) {
		return List.of(
				new Receta("Ensalada de garbanzos con verduras",
						"Ensalada fresca de legumbres, rica en fibra.", "Comida", Dificultad.FACIL, 15, 2)
						.conNecesidad(n.get(DIABETES)).conNecesidad(n.get(CELIAQUIA))
						.conNecesidad(n.get(SIN_LACTOSA)).conNecesidad(n.get(VEGETARIANA)).conNecesidad(n.get(VEGANA))
						.conIngrediente("Garbanzos cocidos", cantidad("400"), "g")
						.conIngrediente("Tomate", cantidad("2"), "unidades")
						.conIngrediente("Pepino", cantidad("1"), "unidad")
						.conIngrediente("Cebolla morada", cantidad("0.5"), "unidad")
						.conIngrediente("Aceite de oliva virgen extra", cantidad("2"), "cucharadas")
						.conIngrediente("Zumo de limón", cantidad("1"), "cucharada")
						.conIngrediente("Sal", null, null)
						.conPaso("Escurre y enjuaga los garbanzos.")
						.conPaso("Corta el tomate, el pepino y la cebolla en dados pequeños.")
						.conPaso("Mezcla todo en un bol y aliña con el aceite, el limón y la sal."),

				new Receta("Tortilla de calabacín",
						"Tortilla jugosa con calabacín y cebolla.", "Cena", Dificultad.MEDIA, 30, 3)
						.conNecesidad(n.get(DIABETES)).conNecesidad(n.get(CELIAQUIA))
						.conNecesidad(n.get(SIN_LACTOSA)).conNecesidad(n.get(VEGETARIANA))
						.conIngrediente("Huevos", cantidad("4"), "unidades")
						.conIngrediente("Calabacín", cantidad("1"), "unidad")
						.conIngrediente("Cebolla", cantidad("0.5"), "unidad")
						.conIngrediente("Aceite de oliva virgen extra", cantidad("2"), "cucharadas")
						.conIngrediente("Sal", null, null)
						.conPaso("Corta el calabacín y la cebolla en láminas finas.")
						.conPaso("Pocha las verduras en una sartén con el aceite a fuego medio durante 15 minutos.")
						.conPaso("Bate los huevos con la sal y mézclalos con las verduras.")
						.conPaso("Cuaja la tortilla por los dos lados."),

				new Receta("Salmón al horno con brócoli",
						"Pescado azul con verdura, listo en el horno.", "Cena", Dificultad.FACIL, 25, 2)
						.conNecesidad(n.get(DIABETES)).conNecesidad(n.get(CELIAQUIA)).conNecesidad(n.get(SIN_LACTOSA))
						.conIngrediente("Lomos de salmón", cantidad("2"), "unidades")
						.conIngrediente("Brócoli", cantidad("300"), "g")
						.conIngrediente("Ajo", cantidad("1"), "diente")
						.conIngrediente("Aceite de oliva virgen extra", cantidad("1"), "cucharada")
						.conIngrediente("Limón", cantidad("0.5"), "unidad")
						.conPaso("Precalienta el horno a 200 °C.")
						.conPaso("Coloca el salmón y el brócoli en una bandeja con el ajo picado y el aceite.")
						.conPaso("Hornea 15 minutos y sirve con unas gotas de limón."),

				new Receta("Gachas de avena con frutos rojos",
						"Desayuno caliente con bebida de soja.", "Desayuno", Dificultad.FACIL, 10, 1)
						.conNecesidad(n.get(SIN_LACTOSA)).conNecesidad(n.get(VEGETARIANA)).conNecesidad(n.get(VEGANA))
						.conIngrediente("Copos de avena", cantidad("60"), "g")
						.conIngrediente("Bebida de soja sin azúcar", cantidad("250"), "ml")
						.conIngrediente("Frutos rojos", cantidad("100"), "g")
						.conIngrediente("Canela", null, null)
						.conPaso("Calienta la bebida de soja con la avena a fuego suave, removiendo, durante 5 minutos.")
						.conPaso("Sirve con los frutos rojos y una pizca de canela."),

				new Receta("Lentejas estofadas con verduras",
						"Guiso de legumbres tradicional sin carne.", "Comida", Dificultad.MEDIA, 50, 4)
						.conNecesidad(n.get(DIABETES)).conNecesidad(n.get(CELIAQUIA))
						.conNecesidad(n.get(SIN_LACTOSA)).conNecesidad(n.get(VEGETARIANA)).conNecesidad(n.get(VEGANA))
						.conIngrediente("Lentejas pardinas", cantidad("300"), "g")
						.conIngrediente("Zanahoria", cantidad("2"), "unidades")
						.conIngrediente("Pimiento verde", cantidad("1"), "unidad")
						.conIngrediente("Cebolla", cantidad("1"), "unidad")
						.conIngrediente("Tomate triturado", cantidad("200"), "g")
						.conIngrediente("Pimentón dulce", cantidad("1"), "cucharadita")
						.conIngrediente("Aceite de oliva virgen extra", cantidad("2"), "cucharadas")
						.conPaso("Pica la cebolla, el pimiento y la zanahoria y sofríelos en el aceite.")
						.conPaso("Añade el tomate y el pimentón y cocina 5 minutos.")
						.conPaso("Incorpora las lentejas y cubre con agua.")
						.conPaso("Cuece a fuego lento unos 35 minutos, hasta que estén tiernas."),

				new Receta("Yogur natural con nueces y canela",
						"Merienda rápida sin azúcar añadido.", "Merienda", Dificultad.FACIL, 5, 1)
						.conNecesidad(n.get(DIABETES)).conNecesidad(n.get(CELIAQUIA)).conNecesidad(n.get(VEGETARIANA))
						.conIngrediente("Yogur natural sin azúcar", cantidad("1"), "unidad")
						.conIngrediente("Nueces", cantidad("20"), "g")
						.conIngrediente("Canela", null, null)
						.conPaso("Pon el yogur en un cuenco.")
						.conPaso("Añade las nueces troceadas y espolvorea la canela."));
	}

	private static BigDecimal cantidad(String valor) {
		return new BigDecimal(valor);
	}
}
