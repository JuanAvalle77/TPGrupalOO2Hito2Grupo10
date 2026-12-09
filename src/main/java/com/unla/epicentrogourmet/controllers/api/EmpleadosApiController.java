package com.unla.epicentrogourmet.controllers.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.unla.epicentrogourmet.dtos.EmpleadoDTO;
import com.unla.epicentrogourmet.dtos.EmpleadoForm;
import com.unla.epicentrogourmet.dtos.FiltroEmpleadosForm;
import com.unla.epicentrogourmet.dtos.api.CrearEmpleadoApiRequest;
import com.unla.epicentrogourmet.entities.Personal;
import com.unla.epicentrogourmet.entities.UnidadVenta;
import com.unla.epicentrogourmet.enums.TipoEmpleado;
import com.unla.epicentrogourmet.exceptions.ReglaDeNegocioException;
import com.unla.epicentrogourmet.services.IEmpleadoService;
import com.unla.epicentrogourmet.services.implementation.SesionService;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** API REST de administración de empleados por parte del responsable de la unidad. */
@RestController
@RequestMapping("/api/empleados")
@Validated
@PreAuthorize("hasRole('RESPONSABLE')")
@Tag(name = "Empleados", description = "Alta y búsqueda de empleados de las unidades a cargo")
public class EmpleadosApiController {

	private final IEmpleadoService empleadoService;
	private final SesionService sesionService;

	public EmpleadosApiController(IEmpleadoService empleadoService, SesionService sesionService) {
		this.empleadoService = empleadoService;
		this.sesionService = sesionService;
	}

	/** Crea un cajero o cocinero en una unidad a cargo del responsable autenticado. */
	@PostMapping
	@Operation(summary = "Dar de alta un empleado",
			description = "Crea el usuario del empleado y envía sus credenciales al email indicado. "
					+ "El responsable solo puede elegir una unidad propia.")
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Empleado creado"),
			@ApiResponse(responseCode = "400", description = "Los datos o una regla de negocio no son válidos"),
			@ApiResponse(responseCode = "403", description = "La sesión no corresponde a un Responsable"),
			@ApiResponse(responseCode = "502", description = "No se pudo enviar el email de alta")
	})
	public ResponseEntity<EmpleadoDTO> crear(@Valid @RequestBody CrearEmpleadoApiRequest request) {
		List<UnidadVenta> unidades = sesionService.getUnidadesDelResponsable();
		EmpleadoForm form = aFormulario(request);
		Personal creado = empleadoService.alta(form, unidades);
		EmpleadoDTO response = empleadoService.listar(unidades, true).stream()
				.filter(empleado -> empleado.getId().equals(creado.getId()))
				.findFirst()
				.orElseThrow(() -> new IllegalStateException("No se encontró el empleado recién creado"));
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	/**
	 * Lista empleados activos de una unidad propia. Admite filtros combinables por nombre/apellido,
	 * DNI, tipo de empleado y detalle (turno o rol de cocina).
	 */
	@GetMapping
	@Operation(summary = "Buscar empleados activos",
			description = "La unidad es obligatoria y debe estar a cargo del responsable. "
					+ "Los otros filtros se pueden combinar o dejar vacíos.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Empleados activos de la unidad"),
			@ApiResponse(responseCode = "400", description = "Algún filtro no es válido"),
			@ApiResponse(responseCode = "403", description = "La sesión no corresponde a un Responsable o la unidad no está a su cargo")
	})
	public List<EmpleadoDTO> buscar(
			@Parameter(description = "ID de la unidad propia que se quiere consultar", example = "1")
			@Positive @RequestParam Long unidadId,
			@Parameter(description = "Coincidencia parcial con nombre o apellido", example = "Lucía")
			@Size(max = 100) @RequestParam(required = false) String nombreApellido,
			@Parameter(description = "Coincidencia parcial con el DNI", example = "1234567")
			@Pattern(regexp = "^$|^[0-9]{1,8}$") @RequestParam(required = false) String dni,
			@Parameter(description = "Tipo de empleado", example = "CAJERO")
			@RequestParam(required = false) TipoEmpleado tipo,
			@Parameter(description = "Turno del cajero o rol de cocina", example = "MAÑANA")
			@Size(max = 100) @RequestParam(required = false) String detalle) {
		List<UnidadVenta> unidades = sesionService.getUnidadesDelResponsable().stream()
				.filter(unidad -> unidad.getId().equals(unidadId))
				.toList();
		if (unidades.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La unidad no está a tu cargo");
		}

		FiltroEmpleadosForm filtro = new FiltroEmpleadosForm();
		filtro.setNombreApellido(nombreApellido);
		filtro.setDni(dni);
		filtro.setTipo(tipo == null ? null : tipo.getDescripcion());
		filtro.setDetalle(detalle);
		return empleadoService.filtrar(unidades, filtro);
	}

	@ExceptionHandler(ReglaDeNegocioException.class)
	public ResponseEntity<ApiError> manejarReglaDeNegocio(ReglaDeNegocioException ex) {
		return ResponseEntity.badRequest().body(new ApiError(ex.getCampo(), ex.getMessage()));
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ApiError> manejarParametrosInvalidos(ConstraintViolationException ex) {
		return ResponseEntity.badRequest()
				.body(new ApiError("filtros", "Revisá los filtros del empleado"));
	}

	@ExceptionHandler(MailException.class)
	public ResponseEntity<ApiError> manejarErrorDeMail(MailException ex) {
		return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
				.body(new ApiError("mail", "No se pudo enviar el email; no se completó el alta"));
	}

	private EmpleadoForm aFormulario(CrearEmpleadoApiRequest request) {
		EmpleadoForm form = new EmpleadoForm();
		form.setUnidadId(request.getUnidadId());
		form.setNombre(request.getNombre());
		form.setApellido(request.getApellido());
		form.setDni(request.getDni());
		form.setFechaNacimiento(request.getFechaNacimiento());
		form.setFechaIngreso(request.getFechaIngreso());
		form.setEmail(request.getEmail());
		form.setContacto(request.getContacto());
		form.setTipo(request.getTipo());
		form.setTurno(request.getTurno());
		form.setRolCocina(request.getRolCocina());
		return form;
	}

	public record ApiError(String campo, String mensaje) {
	}
}
