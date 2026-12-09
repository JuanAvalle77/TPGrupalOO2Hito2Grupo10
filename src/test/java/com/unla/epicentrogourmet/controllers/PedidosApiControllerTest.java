package com.unla.epicentrogourmet.controllers;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.unla.epicentrogourmet.configuration.SecurityConfiguration;
import com.unla.epicentrogourmet.controllers.api.PedidosApiController;
import com.unla.epicentrogourmet.dtos.api.CrearPedidoApiRequest;
import com.unla.epicentrogourmet.dtos.api.PedidoApiResponse;
import com.unla.epicentrogourmet.entities.Cajero;
import com.unla.epicentrogourmet.entities.FoodTruck;
import com.unla.epicentrogourmet.entities.Personal;
import com.unla.epicentrogourmet.entities.UnidadVenta;
import com.unla.epicentrogourmet.services.implementation.PedidosApiService;
import com.unla.epicentrogourmet.services.implementation.SesionService;
import com.unla.epicentrogourmet.services.implementation.UserService;

/** Verifica el control de rol, unidad y CSRF de los endpoints de pedidos sin usar MySQL. */
@WebMvcTest(PedidosApiController.class)
@Import({SecurityConfiguration.class, PedidosApiControllerTest.TestDoubles.class})
class PedidosApiControllerTest {

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private FakePedidosApiService pedidosApiService;
	@Autowired
	private FakeSesionService sesionService;

	private UnidadVenta unidadPropia;

	@BeforeEach
	void prepararUnidades() {
		unidadPropia = new FoodTruck();
		unidadPropia.setId(1L);
		unidadPropia.setNombreComercial("Unidad propia");
		sesionService.unidadesResponsable = List.of(unidadPropia);
		Personal cajero = new Cajero();
		cajero.setUnidades(Set.of(unidadPropia));
		sesionService.personal = cajero;
		pedidosApiService.limpiarLlamadas();
	}

	@Test
	void apiSinSesionDevuelve401() throws Exception {
		mockMvc.perform(get("/api/pedidos").param("festivalId", "1").param("unidadId", "1")
				.param("fecha", "2026-12-09"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	@WithMockUser(roles = "RESPONSABLE")
	void responsablePuedeConsultarSuUnidad() throws Exception {
		mockMvc.perform(get("/api/pedidos").param("festivalId", "1").param("unidadId", "1")
				.param("fecha", "2026-12-09"))
			.andExpect(status().isOk());
	}

	@Test
	@WithMockUser(roles = "EMPLEADO")
	void empleadoPuedeConsultarUnaUnidadAsignada() throws Exception {
		mockMvc.perform(get("/api/pedidos").param("festivalId", "1").param("unidadId", "1")
				.param("fecha", "2026-12-09"))
			.andExpect(status().isOk());
	}

	@Test
	@WithMockUser(roles = "RESPONSABLE")
	void responsableNoPuedeConsultarUnidadAjena() throws Exception {
		mockMvc.perform(get("/api/pedidos").param("festivalId", "1").param("unidadId", "2")
				.param("fecha", "2026-12-09"))
			.andExpect(status().isForbidden());
		org.junit.jupiter.api.Assertions.assertEquals(0, pedidosApiService.consultas);
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void otroRolNoPuedeConsultarPedidos() throws Exception {
		mockMvc.perform(get("/api/pedidos").param("festivalId", "1").param("unidadId", "1")
				.param("fecha", "2026-12-09"))
			.andExpect(status().isForbidden());
		org.junit.jupiter.api.Assertions.assertEquals(0, pedidosApiService.consultas);
	}

	@Test
	@WithMockUser(roles = "RESPONSABLE")
	void swaggerPuedeObtenerElCookieCsrf() throws Exception {
		mockMvc.perform(get("/api/pedidos").param("festivalId", "1").param("unidadId", "1")
				.param("fecha", "2026-12-09"))
			.andExpect(status().isOk())
			.andExpect(cookie().exists("XSRF-TOKEN"));
	}

	@Test
	@WithMockUser(roles = "RESPONSABLE")
	void postSinTokenCsrfEsRechazadoAntesDeCrearPedido() throws Exception {
		mockMvc.perform(post("/api/pedidos").contentType("application/json").content(cuerpoPedido(1)))
			.andExpect(status().isForbidden());
		org.junit.jupiter.api.Assertions.assertEquals(0, pedidosApiService.altas);
	}

	@Test
	@WithMockUser(roles = "RESPONSABLE")
	void responsablePuedeCrearPedidoEnSuUnidadConTokenCsrf() throws Exception {
		mockMvc.perform(post("/api/pedidos").with(csrf()).contentType("application/json").content(cuerpoPedido(1)))
			.andExpect(status().isCreated());
		org.junit.jupiter.api.Assertions.assertEquals(1, pedidosApiService.altas);
	}

	@Test
	@WithMockUser(roles = "RESPONSABLE")
	void postEnUnidadAjenaSeRechaza() throws Exception {
		mockMvc.perform(post("/api/pedidos").with(csrf()).contentType("application/json").content(cuerpoPedido(2)))
			.andExpect(status().isForbidden());
		org.junit.jupiter.api.Assertions.assertEquals(0, pedidosApiService.altas);
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void postDeRolNoPermitidoSeRechaza() throws Exception {
		mockMvc.perform(post("/api/pedidos").with(csrf()).contentType("application/json").content(cuerpoPedido(1)))
			.andExpect(status().isForbidden());
		org.junit.jupiter.api.Assertions.assertEquals(0, pedidosApiService.altas);
	}

	private String cuerpoPedido(int unidadId) {
		return """
				{"festivalId":1,"unidadId":%d,"fecha":"2026-12-09","detalles":[{"platoId":1,"cantidad":1}]}
				""".formatted(unidadId);
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class TestDoubles {
		@Bean
		FakePedidosApiService fakePedidosApiService() {
			return new FakePedidosApiService();
		}

		@Bean
		FakeSesionService fakeSesionService() {
			return new FakeSesionService();
		}

		@Bean
		UserService userService() {
			// Los tests usan usuarios simulados por @WithMockUser; no consultan esta instancia.
			return new UserService(null);
		}
	}

	static class FakeSesionService extends SesionService {
		List<UnidadVenta> unidadesResponsable = List.of();
		Personal personal;

		FakeSesionService() {
			super(null, null);
		}

		@Override
		public List<UnidadVenta> getUnidadesDelResponsable() {
			return unidadesResponsable;
		}

		@Override
		public Personal getPersonalActual() {
			return personal;
		}
	}

	static class FakePedidosApiService extends PedidosApiService {
		int consultas;
		int altas;

		FakePedidosApiService() {
			super(null, null, null, null, null);
		}

		@Override
		public List<PedidoApiResponse> buscar(Long festivalId, Long unidadId, LocalDate fecha) {
			consultas++;
			return List.of();
		}

		@Override
		public PedidoApiResponse crear(CrearPedidoApiRequest request) {
			altas++;
			return new PedidoApiResponse(10L, request.getFecha(), request.getFestivalId(), "Festival",
					request.getUnidadId(), "Unidad propia", 100.0, List.of());
		}

		void limpiarLlamadas() {
			consultas = 0;
			altas = 0;
		}
	}
}
