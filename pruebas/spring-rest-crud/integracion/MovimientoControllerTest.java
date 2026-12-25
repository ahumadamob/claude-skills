package com.empresa.proyecto.movimiento;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.empresa.proyecto.categoria.Categoria;
import com.empresa.proyecto.usuario.Usuario;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

/** Lo copia verificar.sh en el proyecto generado. El agente no lo ve. */
@SpringBootTest
class MovimientoControllerTest {

    private static final String RUTA = "/api/movimientos";

    @Autowired WebApplicationContext contexto;
    @Autowired EntityManager em;
    @Autowired TransactionTemplate tx;

    MockMvc mvc;
    UUID ana;
    UUID beto;
    UUID categoria;

    @BeforeEach
    void datos() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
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
    }

    @Test
    void altaLecturaModificacionYBaja() throws Exception {
        String respuesta = enviar(post(RUTA), json("  A-1 ", "10.50", "2026-01-02"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(RUTA + "/")))
                .andExpect(jsonPath("$.codigo").value("A-1"))
                .andExpect(jsonPath("$.fecha").value("2026-01-02"))
                .andExpect(jsonPath("$.tipo").value("EGRESO"))
                .andExpect(jsonPath("$.categoria.nombre").value("Comida"))
                .andExpect(jsonPath("$.usuario").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(respuesta, "$.id");

        pedir(get(RUTA + "/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));
        enviar(put(RUTA + "/" + id), json("A-2", "20", "2026-01-03"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.codigo").value("A-2"));
        pedir(delete(RUTA + "/" + id)).andExpect(status().isNoContent());
        pedir(get(RUTA + "/" + id)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(endsWith("no existe.")));
    }

    @Test
    void datosInvalidos_todosLosCamposYTodosLosMensajesEnEspanol() throws Exception {
        enviar(post(RUTA), "{\"codigo\":\" \",\"importe\":-1.555}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.codigo", contains("Es obligatorio.")))
                .andExpect(jsonPath("$.errors.descripcion", contains("Es obligatorio.")))
                .andExpect(jsonPath("$.errors.fecha", contains("Es obligatorio.")))
                .andExpect(jsonPath("$.errors.tipo", contains("Es obligatorio.")))
                .andExpect(jsonPath("$.errors.categoriaId", contains("Es obligatorio.")))
                .andExpect(jsonPath("$.errors.importe", containsInAnyOrder(
                        "Tiene que ser mayor que cero.",
                        "Admite hasta 13 enteros y 2 decimales.")));
    }

    @Test
    void valorIlegible_marcaElCampo() throws Exception {
        enviar(post(RUTA), json("A-1", "10", "hola"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fecha", hasSize(1)));
        enviar(post(RUTA), "{\"codigo\":").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void duplicadoYCategoriaInexistente_marcanElCampo() throws Exception {
        enviar(post(RUTA), json("A-1", "10", "2026-01-02")).andExpect(status().isCreated());
        enviar(post(RUTA), json("a-1", "10", "2026-01-02")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.codigo", hasSize(1)));
        categoria = UUID.randomUUID();
        enviar(post(RUTA), json("A-2", "10", "2026-01-02"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errors.categoriaId", hasSize(1)));
    }

    @Test
    void listado_ordenYLimites() throws Exception {
        for (String codigo : new String[] {"B", "A", "C"}) {
            enviar(post(RUTA), json(codigo, "10", "2026-01-02")).andExpect(status().isCreated());
        }
        pedir(get(RUTA)).andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0)).andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[*].codigo", contains("C", "A", "B")));
        pedir(get(RUTA + "?sort=codigo,asc"))
                .andExpect(jsonPath("$.content[*].codigo", contains("A", "B", "C")));
        pedir(get(RUTA + "?sort=fecha,asc"))
                .andExpect(jsonPath("$.content[*].codigo", contains("C", "A", "B")));
        pedir(get(RUTA + "?size=5000")).andExpect(jsonPath("$.size").value(100));
        pedir(get(RUTA + "?sort=noExiste")).andExpect(status().isBadRequest());
        pedir(get(RUTA + "?sort=usuario.nombre")).andExpect(status().isBadRequest());
    }

    @Test
    void otroUsuario_404_ySinUsuario_401() throws Exception {
        String respuesta = enviar(post(RUTA), json("A-1", "10", "2026-01-02"))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(respuesta, "$.id");
        mvc.perform(get(RUTA)).andExpect(status().isUnauthorized());
        ana = beto;
        pedir(get(RUTA + "/" + id)).andExpect(status().isNotFound());
        pedir(delete(RUTA + "/" + id)).andExpect(status().isNotFound());
        pedir(get(RUTA)).andExpect(jsonPath("$.totalElements").value(0));
    }

    private String json(String codigo, String importe, String fecha) {
        return """
                {"codigo": "%s", "descripcion": "Compra", "importe": %s, "fecha": "%s",
                 "tipo": "EGRESO", "categoriaId": "%s"}
                """.formatted(codigo, importe, fecha, categoria);
    }

    private ResultActions enviar(MockHttpServletRequestBuilder pedido, String json) throws Exception {
        return pedir(pedido.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions pedir(MockHttpServletRequestBuilder pedido) throws Exception {
        return mvc.perform(pedido.header("X-Usuario-Id", ana).header("Accept-Language", "en"));
    }
}
