package com.glumine.backend.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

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
}
