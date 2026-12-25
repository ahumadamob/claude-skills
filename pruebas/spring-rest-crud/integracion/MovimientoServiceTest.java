package com.empresa.proyecto.movimiento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.empresa.proyecto.categoria.Categoria;
import com.empresa.proyecto.movimiento.dto.MovimientoRequest;
import com.empresa.proyecto.shared.error.ConflictoException;
import com.empresa.proyecto.shared.error.NoEncontradoException;
import com.empresa.proyecto.shared.error.ReglaNegocioException;
import com.empresa.proyecto.usuario.Usuario;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

/** Lo copia verificar.sh en el proyecto generado. El agente no lo ve. */
@SpringBootTest
class MovimientoServiceTest {

    @Autowired MovimientoService service;
    @Autowired EntityManager em;
    @Autowired TransactionTemplate tx;

    UUID ana;
    UUID beto;
    UUID categoria;

    @BeforeEach
    void datos() {
        tx.executeWithoutResult(s -> {
            Usuario a = new Usuario();
            a.setNombre("Ana");
            em.persist(a);
            Usuario b = new Usuario();
            b.setNombre("Beto");
            em.persist(b);
            Categoria c = new Categoria();
            c.setNombre("Comida");
            em.persist(c);
            ana = a.getId();
            beto = b.getId();
            categoria = c.getId();
        });
        entrar(ana);
    }

    @AfterEach
    void salir() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void altaYLectura() {
        var creado = service.create(request("A-1", categoria));
        var leido = service.getById(creado.id());
        assertThat(leido).isEqualTo(creado);
        assertThat(leido.categoria().nombre()).isEqualTo("Comida");
    }

    @Test
    void duplicadoSinDistinguirMayusculas_409ConCampo() {
        service.create(request("A-1", categoria));
        var e = catchThrowableOfType(
                ConflictoException.class, () -> service.create(request("a-1", categoria)));
        assertThat(e.getCampo()).isEqualTo("codigo");
    }

    @Test
    void otroUsuarioPuedeRepetirElCodigo() {
        service.create(request("A-1", categoria));
        entrar(beto);
        assertThat(service.create(request("A-1", categoria)).id()).isNotNull();
    }

    @Test
    void categoriaInexistente_422ConCampo() {
        var e = catchThrowableOfType(
                ReglaNegocioException.class,
                () -> service.create(request("A-1", UUID.randomUUID())));
        assertThat(e.getCampo()).isEqualTo("categoriaId");
    }

    @Test
    void loDeOtroUsuario_404EnTodo() {
        UUID id = service.create(request("A-1", categoria)).id();
        entrar(beto);
        assertThatThrownBy(() -> service.getById(id)).isInstanceOf(NoEncontradoException.class);
        assertThatThrownBy(() -> service.update(id, request("A-1", categoria)))
                .isInstanceOf(NoEncontradoException.class);
        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(NoEncontradoException.class);
        assertThat(service.findEntity(id)).isEmpty();
        assertThat(service.getAll(PageRequest.of(0, 20)).content()).isEmpty();
    }

    @Test
    void listadoPaginado() {
        for (int i = 0; i < 3; i++) {
            service.create(request("A-" + i, categoria));
        }
        var pagina = service.getAll(PageRequest.of(0, 2));
        assertThat(pagina.content()).hasSize(2);
        assertThat(pagina.totalElements()).isEqualTo(3);
        assertThat(pagina.totalPages()).isEqualTo(2);
    }

    @Test
    void modificacion() {
        UUID id = service.create(request("A-1", categoria)).id();
        service.create(request("A-2", categoria));
        service.update(id, request("A-1b", categoria));
        assertThat(service.getById(id).codigo()).isEqualTo("A-1b");
        assertThat(service.update(id, request("a-1B", categoria)).codigo()).isEqualTo("a-1B");
        assertThatThrownBy(() -> service.update(id, request("A-2", categoria)))
                .isInstanceOf(ConflictoException.class);
        assertThat(service.getById(id).codigo()).isEqualTo("a-1B");
    }

    @Test
    void baja() {
        UUID id = service.create(request("A-1", categoria)).id();
        service.delete(id);
        assertThatThrownBy(() -> service.getById(id)).isInstanceOf(NoEncontradoException.class);
    }

    @Test
    void bajaEnUso_409() {
        UUID id = service.create(request("A-1", categoria)).id();
        tx.executeWithoutResult(s -> em.createNativeQuery(
                "drop table if exists referencia").executeUpdate());
        tx.executeWithoutResult(s -> em.createNativeQuery(
                "create table referencia (m uuid references movimiento(id))").executeUpdate());
        tx.executeWithoutResult(s -> em.createNativeQuery("insert into referencia values (?1)")
                .setParameter(1, id).executeUpdate());
        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(ConflictoException.class);
        assertThat(service.getById(id).id()).isEqualTo(id);
    }

    @Test
    void sinUsuario_401() {
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest()));
        assertThatThrownBy(() -> service.getAll(PageRequest.of(0, 20)))
                .isInstanceOf(ResponseStatusException.class);
    }

    private static MovimientoRequest request(String codigo, UUID categoriaId) {
        return new MovimientoRequest(
                codigo, "Compra", new BigDecimal("10.50"), LocalDate.of(2026, 1, 2),
                TipoMovimiento.EGRESO, categoriaId);
    }

    private static void entrar(UUID usuario) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Usuario-Id", usuario.toString());
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
}
