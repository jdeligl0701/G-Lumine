package com.glumine.backend.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.glumine.backend.model.Alimento;

/** Search with filters: see AlimentoFiltros. */
public interface AlimentoRepository extends JpaRepository<Alimento, Long>, JpaSpecificationExecutor<Alimento> {

	List<Alimento> findByCodigoOffIn(Collection<String> codigos);
}
