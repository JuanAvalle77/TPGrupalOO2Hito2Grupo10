package com.unla.epicentrogourmet.dtos.api;

import java.time.LocalDate;

import com.unla.epicentrogourmet.enums.RolCocina;
import com.unla.epicentrogourmet.enums.TipoEmpleado;
import com.unla.epicentrogourmet.enums.Turno;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Datos necesarios para dar de alta un empleado desde la API. */
@Getter
@Setter
@NoArgsConstructor
public class CrearEmpleadoApiRequest {

	@NotNull(message = "La unidad es obligatoria")
	@Positive(message = "El id de la unidad debe ser mayor a cero")
	private Long unidadId;

	@NotBlank(message = "El nombre es obligatorio")
	@Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
	private String nombre;

	@NotBlank(message = "El apellido es obligatorio")
	@Size(max = 100, message = "El apellido no puede superar los 100 caracteres")
	private String apellido;

	@NotNull(message = "El DNI es obligatorio")
	@Min(value = 1_000_000, message = "El DNI debe tener entre 7 y 8 dígitos")
	@Max(value = 99_999_999, message = "El DNI debe tener entre 7 y 8 dígitos")
	private Integer dni;

	@NotNull(message = "La fecha de nacimiento es obligatoria")
	@Past(message = "La fecha de nacimiento debe ser anterior a hoy")
	private LocalDate fechaNacimiento;

	@NotNull(message = "La fecha de ingreso es obligatoria")
	@PastOrPresent(message = "La fecha de ingreso no puede ser futura")
	private LocalDate fechaIngreso;

	@NotBlank(message = "El email es obligatorio")
	@Pattern(regexp = "^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$", message = "El email no tiene un formato válido")
	@Size(max = 100, message = "El email no puede superar los 100 caracteres")
	private String email;

	@Size(max = 100, message = "El contacto no puede superar los 100 caracteres")
	private String contacto;

	@NotNull(message = "El tipo de empleado es obligatorio")
	private TipoEmpleado tipo;

	private Turno turno;

	private RolCocina rolCocina;
}
