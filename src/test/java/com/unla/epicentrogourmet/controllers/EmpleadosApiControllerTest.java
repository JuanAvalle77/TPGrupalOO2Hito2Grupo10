package com.unla.epicentrogourmet.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.unla.epicentrogourmet.configuration.SecurityConfiguration;
import com.unla.epicentrogourmet.dtos.EmpleadoDTO;
import com.unla.epicentrogourmet.dtos.EmpleadoForm;
import com.unla.epicentrogourmet.dtos.FiltroEmpleadosForm;
import com.unla.epicentrogourmet.entities.Cajero;
import com.unla.epicentrogourmet.entities.FoodTruck;
import com.unla.epicentrogourmet.entities.Personal;
import com.unla.epicentrogourmet.entities.UnidadVenta;
import com.unla.epicentrogourmet.services.IEmpleadoService;
import com.unla.epicentrogourmet.services.implementation.SesionService;
import com.unla.epicentrogourmet.services.implementation.UserService;

/** Verifica permisos, CSRF y contratos HTTP de la API de empleados sin usar la base de datos. */
@WebMvcTest(com.unla.epicentrogourmet.controllers.api.EmpleadosApiController.class)
@Import(SecurityConfiguration.class)
class EmpleadosApiControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockBean
	private IEmpleadoService empleadoService;
	@MockBean
	private SesionService sesionService;
	@MockBean
	private UserService userService;

	private UnidadVenta unidadPropia;

	@BeforeEach
	void prepararUnidades() {
		unidadPropia = new FoodTruck();
		unidadPropia.setId(1L);
		unidadPropia.setNombreComercial("El Fueguito");
		when(sesionService.getUnidadesDelResponsable()).thenReturn(List.of(unidadPropia));
		when(empleadoService.filtrar(anyList(), any(FiltroEmpleadosForm.class))).thenReturn(List.of());
	}

	@Test
	void apiSinSesionDevuelve401() throws Exception {
		mockMvc.perform(get("/api/empleados").param("unidadId", "1"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void rolDistintoDeResponsableEsRechazado() throws Exception {
		mockMvc.perform(get("/api/empleados").param("unidadId", "1"))
				.andExpect(status().isForbidden());
		verify(empleadoService, never()).filtrar(anyList(), any(FiltroEmpleadosForm.class));
	}

	@Test
	@WithMockUser(roles = "RESPONSABLE")
	void responsablePuedeFiltrarEmpleadosDeSuUnidad() throws Exception {
		mockMvc.perform(get("/api/empleados")
				.param("unidadId", "1")
				.param("nombreApellido", "Ana")
				.param("dni", "1234567")
				.param("tipo", "CAJERO")
				.param("detalle", "MAÑANA"))
				.andExpect(status().isOk());

		verify(empleadoService).filtrar(eq(List.of(unidadPropia)), any(FiltroEmpleadosForm.class));
	}

	@Test
	@WithMockUser(roles = "RESPONSABLE")
	void responsableNoPuedeConsultarUnidadAjena() throws Exception {
		mockMvc.perform(get("/api/empleados").param("unidadId", "2"))
				.andExpect(status().isForbidden());
		verify(empleadoService, never()).filtrar(anyList(), any(FiltroEmpleadosForm.class));
	}

	@Test
	@WithMockUser(roles = "RESPONSABLE")
	void postSinTokenCsrfEsRechazado() throws Exception {
		mockMvc.perform(post("/api/empleados")
				.contentType(MediaType.APPLICATION_JSON)
				.content(cuerpoEmpleadoValido()))
				.andExpect(status().isForbidden());
		verify(empleadoService, never()).alta(any(EmpleadoForm.class), anyList());
	}

	@Test
	@WithMockUser(roles = "RESPONSABLE")
	void responsablePuedeCrearEmpleadoConCsrf() throws Exception {
		Personal creado = new Cajero();
		creado.setId(7L);
		EmpleadoDTO respuesta = new EmpleadoDTO(7L, "Pérez, Ana", 12345678, "ana@example.com",
				"11-1234-5678", "Cajero", "MAÑANA", LocalDate.parse("2020-01-01"), 6, "El Fueguito");
		when(empleadoService.alta(any(EmpleadoForm.class), anyList())).thenReturn(creado);
		when(empleadoService.listar(anyList(), eq(true))).thenReturn(List.of(respuesta));

		mockMvc.perform(post("/api/empleados")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(cuerpoEmpleadoValido()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(7))
				.andExpect(jsonPath("$.email").value("ana@example.com"));

		verify(empleadoService).alta(any(EmpleadoForm.class), eq(List.of(unidadPropia)));
	}

	@Test
	@WithMockUser(roles = "RESPONSABLE")
	void postConDatosInvalidosDevuelve400() throws Exception {
		mockMvc.perform(post("/api/empleados")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"unidadId\":1,\"nombre\":\"\"}"))
				.andExpect(status().isBadRequest());
		verify(empleadoService, never()).alta(any(EmpleadoForm.class), anyList());
	}

	@Test
	@WithMockUser(roles = "RESPONSABLE")
	void errorDeEmailDevuelve502() throws Exception {
		when(empleadoService.alta(any(EmpleadoForm.class), anyList()))
				.thenThrow(new MailSendException("SMTP no disponible"));

		mockMvc.perform(post("/api/empleados")
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content(cuerpoEmpleadoValido()))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.campo").value("mail"));
	}

	private String cuerpoEmpleadoValido() {
		return """
				{"unidadId":1,"nombre":"Ana","apellido":"Pérez","dni":12345678,
				"fechaNacimiento":"1995-03-10","fechaIngreso":"2020-01-01",
				"email":"ana@example.com","contacto":"11-1234-5678",
				"tipo":"CAJERO","turno":"MANANA"}
				""";
	}
}
