package com.empresa.proyecto.reserva;

import com.empresa.proyecto.reserva.dto.ReservaRequest;
import com.empresa.proyecto.reserva.dto.ReservaResponse;
import com.empresa.proyecto.sala.Sala;
import com.empresa.proyecto.sala.SalaService;
import com.empresa.proyecto.shared.PageResponse;
import com.empresa.proyecto.shared.UsuarioActual;
import com.empresa.proyecto.shared.error.ConflictoException;
import com.empresa.proyecto.shared.error.NoEncontradoException;
import com.empresa.proyecto.shared.error.ReglaNegocioException;
import com.empresa.proyecto.usuario.Usuario;
import com.empresa.proyecto.usuario.UsuarioService;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReservaService {

    private final ReservaRepository repository;
    private final ReservaMapper mapper;
    private final SalaService salaService;
    private final UsuarioService usuarioService;
    private final UsuarioActual usuarioActual;

    public ReservaService(
            ReservaRepository repository,
            ReservaMapper mapper,
            SalaService salaService,
            UsuarioService usuarioService,
            UsuarioActual usuarioActual) {
        this.repository = repository;
        this.mapper = mapper;
        this.salaService = salaService;
        this.usuarioService = usuarioService;
        this.usuarioActual = usuarioActual;
    }

    public PageResponse<ReservaResponse> getAll(Pageable pageable) {
        return PageResponse.of(
                repository.findByUsuarioId(usuarioActual.getId(), pageable).map(mapper::toResponse));
    }

    public ReservaResponse getById(UUID id) {
        return mapper.toResponse(getEntity(id));
    }

    @Transactional
    public ReservaResponse create(ReservaRequest request) {
        UUID usuarioId = usuarioActual.getId();
        if (repository.existsByUsuarioIdAndCodigoIgnoreCase(usuarioId, request.codigo())) {
            throw codigoDuplicado();
        }
        Usuario usuario = usuarioService.findEntity(usuarioId)
                .orElseThrow(() -> new ReglaNegocioException("El usuario actual no existe."));
        Reserva reserva = mapper.toEntity(request, getSala(request.salaId()), usuario);
        return mapper.toResponse(repository.save(reserva));
    }

    @Transactional
    public ReservaResponse update(UUID id, ReservaRequest request) {
        Reserva reserva = getEntity(id);
        if (repository.existsByUsuarioIdAndCodigoIgnoreCaseAndIdNot(
                usuarioActual.getId(), request.codigo(), id)) {
            throw codigoDuplicado();
        }
        mapper.updateEntity(reserva, request, getSala(request.salaId()));
        return mapper.toResponse(reserva);
    }

    @Transactional
    public void delete(UUID id) {
        Reserva reserva = getEntity(id);
        try {
            repository.delete(reserva);
            repository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictoException("La reserva está en uso y no se puede eliminar.");
        }
    }

    /** Solo para otros services. Nunca para un controller. */
    public Optional<Reserva> findEntity(UUID id) {
        return repository.findByIdAndUsuarioId(id, usuarioActual.getId());
    }

    private Reserva getEntity(UUID id) {
        return findEntity(id)
                .orElseThrow(() -> new NoEncontradoException("La reserva no existe."));
    }

    private Sala getSala(UUID id) {
        return salaService.findEntity(id)
                .orElseThrow(() -> new ReglaNegocioException("salaId", "La sala elegida no existe."));
    }

    private static ConflictoException codigoDuplicado() {
        return new ConflictoException("codigo", "Ya existe una reserva con ese código.");
    }
}
