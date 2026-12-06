package com.unla.epicentrogourmet.services.implementation;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.unla.epicentrogourmet.dtos.api.CrearPedidoApiRequest;
import com.unla.epicentrogourmet.dtos.api.DetallePedidoApiResponse;
import com.unla.epicentrogourmet.dtos.api.PedidoApiResponse;
import com.unla.epicentrogourmet.entities.DetallesPedido;
import com.unla.epicentrogourmet.entities.Festival;
import com.unla.epicentrogourmet.entities.Pedido;
import com.unla.epicentrogourmet.entities.Plato;
import com.unla.epicentrogourmet.entities.UnidadVenta;
import com.unla.epicentrogourmet.repositories.IFestivalRepository;
import com.unla.epicentrogourmet.repositories.IPlatoRepository;
import com.unla.epicentrogourmet.repositories.IPedidoRepository;
import com.unla.epicentrogourmet.repositories.IUnidadVentaRepository;
import com.unla.epicentrogourmet.services.IPedidoService;

@Service
public class PedidosApiService {

	private final IFestivalRepository festivalRepository;
	private final IUnidadVentaRepository unidadVentaRepository;
	private final IPlatoRepository platoRepository;
	private final IPedidoRepository pedidoRepository;
	private final IPedidoService pedidoService;

	public PedidosApiService(IFestivalRepository festivalRepository,
			IUnidadVentaRepository unidadVentaRepository,
			IPlatoRepository platoRepository,
			IPedidoRepository pedidoRepository,
			IPedidoService pedidoService) {
		this.festivalRepository = festivalRepository;
		this.unidadVentaRepository = unidadVentaRepository;
		this.platoRepository = platoRepository;
		this.pedidoRepository = pedidoRepository;
		this.pedidoService = pedidoService;
	}

	@Transactional
	public PedidoApiResponse crear(CrearPedidoApiRequest request) {
		Festival festival = festivalRepository.findById(request.getFestivalId())
				.orElseThrow(() -> noEncontrado("No existe el festival " + request.getFestivalId()));
		UnidadVenta unidad = unidadVentaRepository.findById(request.getUnidadId())
				.orElseThrow(() -> noEncontrado("No existe la unidad " + request.getUnidadId()));

		if (!unidad.getFestival().getId().equals(festival.getId())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"La unidad no pertenece al festival indicado");
		}
		if (!festival.estaActivo(request.getFecha())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El festival no está activo en la fecha del pedido");
		}

		Pedido pedido = new Pedido();
		pedido.setFecha(request.getFecha());
		pedido.setFestival(festival);
		pedido.setUnidadVenta(unidad);

		for (var detalleRequest : request.getDetalles()) {
			Plato plato = platoRepository.findById(detalleRequest.getPlatoId())
					.orElseThrow(() -> noEncontrado("No existe el plato " + detalleRequest.getPlatoId()));
			if (!plato.getUnidadVenta().getId().equals(unidad.getId())) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"El plato " + plato.getId() + " no pertenece a la unidad indicada");
			}

			DetallesPedido detalle = new DetallesPedido();
			detalle.setPlato(plato);
			detalle.setCantidad(detalleRequest.getCantidad());
			detalle.setPedido(pedido);
			pedido.getDetalles().add(detalle);
		}

		return toResponse(pedidoService.crear(pedido));
	}

	@Transactional(readOnly = true)
	public List<PedidoApiResponse> buscar(Long festivalId, Long unidadId, LocalDate fecha) {
		return pedidoRepository.buscarPorFestivalUnidadYFecha(festivalId, unidadId, fecha)
				.stream().map(this::toResponse).toList();
	}

	private PedidoApiResponse toResponse(Pedido pedido) {
		List<DetallePedidoApiResponse> detalles = pedido.getDetalles().stream()
				.sorted((a, b) -> a.getPlato().getId().compareTo(b.getPlato().getId()))
				.map(detalle -> new DetallePedidoApiResponse(
						detalle.getPlato().getId(),
						detalle.getPlato().getNombre(),
						detalle.getCantidad(),
						detalle.getPlato().getPrecioVenta(),
						detalle.getPlato().getPrecioVenta() * detalle.getCantidad()))
				.toList();
		return new PedidoApiResponse(
				pedido.getId(), pedido.getFecha(), pedido.getFestival().getId(), pedido.getFestival().getNombre(),
				pedido.getUnidadVenta().getId(), pedido.getUnidadVenta().getNombreComercial(),
				pedido.calcularTotal(), detalles);
	}

	private ResponseStatusException noEncontrado(String mensaje) {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, mensaje);
	}
}
