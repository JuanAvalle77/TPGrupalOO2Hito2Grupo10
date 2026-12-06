package com.unla.epicentrogourmet.dtos.api;

import java.time.LocalDate;
import java.util.List;

public record PedidoApiResponse(
		Long id,
		LocalDate fecha,
		Long festivalId,
		String festivalNombre,
		Long unidadId,
		String unidadNombre,
		double total,
		List<DetallePedidoApiResponse> detalles) {
}
