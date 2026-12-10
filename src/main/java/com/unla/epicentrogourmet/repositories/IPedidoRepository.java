package com.unla.epicentrogourmet.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.unla.epicentrogourmet.entities.Pedido;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface IPedidoRepository extends JpaRepository<Pedido, Long> {
	List<Pedido> findByUnidadVenta_IdAndFecha(Long unidadVentaId, LocalDate fecha);
	List<Pedido> findByFestivalId(Long festivalId);

	@Query("""
			select distinct p from Pedido p
			left join fetch p.detalles d
			left join fetch d.plato
			where p.festival.id = :festivalId
			  and p.unidadVenta.id = :unidadId
			  and p.fecha = :fecha
			order by p.id
			""")
	List<Pedido> buscarPorFestivalUnidadYFecha(@Param("festivalId") Long festivalId,
			@Param("unidadId") Long unidadId, @Param("fecha") LocalDate fecha);
}
