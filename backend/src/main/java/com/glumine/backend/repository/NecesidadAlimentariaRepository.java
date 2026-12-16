package com.glumine.backend.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.glumine.backend.model.NecesidadAlimentaria;

public interface NecesidadAlimentariaRepository extends JpaRepository<NecesidadAlimentaria, Short> {

	Optional<NecesidadAlimentaria> findByCodigo(String codigo);

	List<NecesidadAlimentaria> findByCodigoIn(Collection<String> codigos);

	List<NecesidadAlimentaria> findAllByOrderByIdAsc();
}
