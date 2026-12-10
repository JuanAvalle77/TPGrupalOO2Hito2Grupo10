package com.unla.epicentrogourmet.dtos.api;

public record DetallePedidoApiResponse(
		Long platoId,
		String platoNombre,
		int cantidad,
		double precioUnitario,
		double subtotal) {
}
