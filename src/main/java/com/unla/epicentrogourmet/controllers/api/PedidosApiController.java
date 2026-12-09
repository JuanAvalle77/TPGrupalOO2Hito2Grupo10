package com.unla.epicentrogourmet.controllers.api;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.unla.epicentrogourmet.dtos.api.CrearPedidoApiRequest;
import com.unla.epicentrogourmet.dtos.api.PedidoApiResponse;
import com.unla.epicentrogourmet.entities.UnidadVenta;
import com.unla.epicentrogourmet.services.implementation.PedidosApiService;
import com.unla.epicentrogourmet.services.implementation.SesionService;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/pedidos")
@Validated
@PreAuthorize("hasAnyRole('RESPONSABLE', 'EMPLEADO')")
@Tag(name = "Pedidos", description = "Alta y consulta de pedidos de venta")
public class PedidosApiController {

	private final PedidosApiService pedidosApiService;
	private final SesionService sesionService;

	public PedidosApiController(PedidosApiService pedidosApiService, SesionService sesionService) {
		this.pedidosApiService = pedidosApiService;
		this.sesionService = sesionService;
	}

	@PostMapping
	@Operation(summary = "Crear un pedido", description = "La fecha debe ser hoy y cada cantidad mayor que cero.")
	public ResponseEntity<PedidoApiResponse> crear(@Valid @RequestBody CrearPedidoApiRequest request) {
		validarAccesoUnidad(request.getUnidadId());
		return ResponseEntity.status(HttpStatus.CREATED).body(pedidosApiService.crear(request));
	}

	@GetMapping
	@Operation(summary = "Buscar pedidos", description = "Filtra por festival, unidad y fecha.")
	public List<PedidoApiResponse> buscar(
			@Positive @RequestParam Long festivalId,
			@Positive @RequestParam Long unidadId,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
		validarAccesoUnidad(unidadId);
		return pedidosApiService.buscar(festivalId, unidadId, fecha);
	}

	private void validarAccesoUnidad(Long unidadId) {
		Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
		boolean esResponsable = autenticacion.getAuthorities().stream()
				.anyMatch(authority -> authority.getAuthority().equals("ROLE_RESPONSABLE"));
		List<UnidadVenta> unidadesAccesibles = esResponsable
				? sesionService.getUnidadesDelResponsable()
				: sesionService.getPersonalActual().getUnidades().stream().toList();
		boolean tieneAcceso = unidadesAccesibles.stream().anyMatch(unidad -> unidad.getId().equals(unidadId));
		if (!tieneAcceso) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN,
					"No tenés acceso a la unidad " + unidadId);
		}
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
