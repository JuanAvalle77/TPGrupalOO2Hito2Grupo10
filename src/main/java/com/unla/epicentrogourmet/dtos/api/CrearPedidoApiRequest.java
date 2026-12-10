package com.unla.epicentrogourmet.dtos.api;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter @NoArgsConstructor
public class CrearPedidoApiRequest {

	@NotNull(message = "El festival es obligatorio")
	@Positive(message = "El id del festival debe ser mayor a cero")
	private Long festivalId;

	@NotNull(message = "La unidad es obligatoria")
	@Positive(message = "El id de la unidad debe ser mayor a cero")
	private Long unidadId;

	@NotNull(message = "La fecha es obligatoria")
	private LocalDate fecha;

	@NotEmpty(message = "El pedido debe incluir al menos un detalle")
	private List<@NotNull @Valid DetallePedidoApiRequest> detalles;
}
