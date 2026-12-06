package com.unla.epicentrogourmet.controllers.api;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.unla.epicentrogourmet.dtos.api.CrearPedidoApiRequest;
import com.unla.epicentrogourmet.dtos.api.PedidoApiResponse;
import com.unla.epicentrogourmet.services.implementation.PedidosApiService;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/pedidos")
@Validated
@Tag(name = "Pedidos", description = "Alta y consulta de pedidos de venta")
public class PedidosApiController {

	private final PedidosApiService pedidosApiService;

	public PedidosApiController(PedidosApiService pedidosApiService) {
		this.pedidosApiService = pedidosApiService;
	}

	@PostMapping
	@Operation(summary = "Crear un pedido", description = "La fecha debe ser hoy y cada cantidad mayor que cero.")
	public ResponseEntity<PedidoApiResponse> crear(@Valid @RequestBody CrearPedidoApiRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(pedidosApiService.crear(request));
	}

	@GetMapping
	@Operation(summary = "Buscar pedidos", description = "Filtra por festival, unidad y fecha.")
	public List<PedidoApiResponse> buscar(
			@Positive @RequestParam Long festivalId,
			@Positive @RequestParam Long unidadId,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
		return pedidosApiService.buscar(festivalId, unidadId, fecha);
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<ApiError> manejarReglaDePedido(IllegalArgumentException ex) {
		return ResponseEntity.badRequest().body(new ApiError(ex.getMessage()));
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ApiError> manejarParametrosInvalidos(ConstraintViolationException ex) {
		return ResponseEntity.badRequest().body(new ApiError("Los filtros del pedido no son válidos"));
	}

	public record ApiError(String mensaje) {
	}
}
