package com.unla.epicentrogourmet.dtos.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter @NoArgsConstructor
public class DetallePedidoApiRequest {

	@NotNull(message = "El plato es obligatorio")
	@Positive(message = "El id del plato debe ser mayor a cero")
	private Long platoId;

	@NotNull(message = "La cantidad es obligatoria")
	@Positive(message = "La cantidad debe ser mayor a cero")
	private Integer cantidad;
}
