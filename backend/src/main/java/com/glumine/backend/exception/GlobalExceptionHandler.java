package com.glumine.backend.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Turns errors into JSON answers the app can show (format RFC 9457, "problem details"):
 * { "status": 400, "detail": "...", "errores": { "campo": "mensaje" } }
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	/** A field of the request is missing or not valid. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ProblemDetail datosNoValidos(MethodArgumentNotValidException ex) {
		Map<String, String> errores = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(e -> errores.putIfAbsent(e.getField(), e.getDefaultMessage()));
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Hay datos que no son válidos");
		problema.setProperty("errores", errores);
		return problema;
	}

	@ExceptionHandler(EmailYaRegistradoException.class)
	ProblemDetail emailYaRegistrado(EmailYaRegistradoException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
	}

	@ExceptionHandler(CredencialesIncorrectasException.class)
	ProblemDetail credencialesIncorrectas(CredencialesIncorrectasException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
	}

	@ExceptionHandler(UsuarioNoEncontradoException.class)
	ProblemDetail usuarioNoEncontrado(UsuarioNoEncontradoException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	@ExceptionHandler(RecetaNoEncontradaException.class)
	ProblemDetail recetaNoEncontrada(RecetaNoEncontradaException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	@ExceptionHandler(AlimentoNoEncontradoException.class)
	ProblemDetail alimentoNoEncontrado(AlimentoNoEncontradoException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	@ExceptionHandler(FuenteExternaNoDisponibleException.class)
	ProblemDetail fuenteExternaNoDisponible(FuenteExternaNoDisponibleException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
	}

	@ExceptionHandler(NecesidadDesconocidaException.class)
	ProblemDetail necesidadDesconocida(NecesidadDesconocidaException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
	}

	/** A parameter of the URL breaks a rule, for example ?tiempoMax=0. */
	@ExceptionHandler(HandlerMethodValidationException.class)
	ProblemDetail parametroNoValido(HandlerMethodValidationException ex) {
		Map<String, String> errores = new LinkedHashMap<>();
		ex.getParameterValidationResults().forEach(resultado -> resultado.getResolvableErrors()
				.forEach(e -> errores.putIfAbsent(nombreEnLaUrl(resultado.getMethodParameter()), e.getDefaultMessage())));
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Hay datos que no son válidos");
		problema.setProperty("errores", errores);
		return problema;
	}

	/** Name the app uses: ?tiempoMax=... rather than the Java name tiempoMaximo. */
	private static String nombreEnLaUrl(MethodParameter parametro) {
		RequestParam requestParam = parametro.getParameterAnnotation(RequestParam.class);
		if (requestParam != null && !requestParam.name().isEmpty()) {
			return requestParam.name();
		}
		return parametro.getParameterName();
	}

	/** A parameter of the URL has the wrong type, for example ?dificultad=MUY_FACIL or /api/recetas/abc. */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	ProblemDetail tipoNoValido(MethodArgumentTypeMismatchException ex) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
				"El valor de «" + ex.getName() + "» no es válido");
		problema.setProperty("errores", Map.of(ex.getName(), "Valor no válido: " + ex.getValue()));
		return problema;
	}
}
