package com.glumine.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.glumine.backend.dto.UsuarioResponse;
import com.glumine.backend.exception.UsuarioNoEncontradoException;
import com.glumine.backend.repository.UsuarioRepository;

/** Account of the logged-in user (RF-11). */
@Service
public class UsuarioService {

	private final UsuarioRepository usuarios;

	public UsuarioService(UsuarioRepository usuarios) {
		this.usuarios = usuarios;
	}

	@Transactional(readOnly = true)
	public UsuarioResponse obtener(Long id) {
		return usuarios.findById(id)
				.map(UsuarioResponse::de)
				.orElseThrow(UsuarioNoEncontradoException::new);
	}

	/**
	 * Deletes the account (RNF-01, CU-16). When the health records exist (#8), their foreign keys
	 * must use ON DELETE CASCADE so they are deleted with the account.
	 */
	@Transactional
	public void eliminar(Long id) {
		if (!usuarios.existsById(id)) {
			throw new UsuarioNoEncontradoException();
		}
		usuarios.deleteById(id);
	}
}
