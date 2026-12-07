package com.jaime.inventario_api.controller;

import com.jayway.jsonpath.JsonPath;
import com.jaime.inventario_api.model.Rol;
import com.jaime.inventario_api.model.Usuario;
import com.jaime.inventario_api.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Prueba de extremo a extremo: HTTP + seguridad JWT + servicios + base de datos H2. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InventarioApiIntegrationTest {

    private static final String PASSWORD = "Secreta123!";

    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired CategoriaRepository categoriaRepository;
    @Autowired ProductoRepository productoRepository;
    @Autowired MovimientoStockRepository movimientoRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void limpiarYCrearAdmin() {
        movimientoRepository.deleteAll();
        productoRepository.deleteAll();
        categoriaRepository.deleteAll();
        usuarioRepository.deleteAll();

        Usuario admin = new Usuario();
        admin.setUsername("admin");
        admin.setEmail("admin@test.local");
        admin.setPasswordHash(passwordEncoder.encode(PASSWORD));
        admin.setRol(Rol.ADMIN);
        usuarioRepository.save(admin);
    }

    @Test
    void sinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/productos")).andExpect(status().isUnauthorized());
    }

    @Test
    void loginConContrasenaIncorrectaDevuelve401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"mala\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validacionDevuelve400ConErroresPorCampo() throws Exception {
        String admin = login("admin", PASSWORD);
        mvc.perform(post("/api/productos").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"\",\"nombre\":\"X\",\"precio\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.sku").exists())
                .andExpect(jsonPath("$.errores.precio").exists())
                .andExpect(jsonPath("$.errores.categoriaId").exists());
    }

    @Test
    void flujoCompletoConRoles() throws Exception {
        String admin = login("admin", PASSWORD);

        // ADMIN crea categoría y productos
        String catJson = mvc.perform(post("/api/categorias").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Periféricos\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int catId = JsonPath.read(catJson, "$.id");

        String prodJson = mvc.perform(post("/api/productos").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"per-1","nombre":"Teclado mecánico","precio":59.90,
                                 "stockMinimo":5,"stockInicial":10,"categoriaId":%d}""".formatted(catId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("PER-1"))
                .andExpect(jsonPath("$.stock").value(10))
                .andReturn().getResponse().getContentAsString();
        int prodId = JsonPath.read(prodJson, "$.id");

        mvc.perform(post("/api/productos").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"PER-2","nombre":"Ratón óptico","precio":15,"categoriaId":%d}""".formatted(catId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bajoStock").value(true));

        // SKU duplicado -> 409
        mvc.perform(post("/api/productos").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"PER-1","nombre":"Otro","precio":1,"categoriaId":%d}""".formatted(catId)))
                .andExpect(status().isConflict());

        // Un usuario se registra y hace login
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"lucia\",\"email\":\"lucia@test.local\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("USER"));
        String user = login("lucia", PASSWORD);

        // USER puede consultar con filtros y paginación...
        mvc.perform(get("/api/productos").param("nombre", "TECLADO").param("size", "1")
                        .header("Authorization", "Bearer " + user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido", hasSize(1)))
                .andExpect(jsonPath("$.contenido[0].sku").value("PER-1"))
                .andExpect(jsonPath("$.totalElementos").value(1));
        mvc.perform(get("/api/productos").param("bajoStock", "true").header("Authorization", "Bearer " + user))
                .andExpect(jsonPath("$.contenido[*].sku", contains("PER-2")));
        mvc.perform(get("/api/productos").param("size", "1").param("sort", "precio,desc")
                        .header("Authorization", "Bearer " + user))
                .andExpect(jsonPath("$.totalPaginas").value(2))
                .andExpect(jsonPath("$.contenido[0].sku").value("PER-1"));

        // ...pero no modificar el catálogo
        mvc.perform(delete("/api/productos/" + prodId).header("Authorization", "Bearer " + user))
                .andExpect(status().isForbidden());

        // USER registra una salida: el stock baja
        mvc.perform(post("/api/movimientos").header("Authorization", "Bearer " + user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":%d,\"tipo\":\"SALIDA\",\"cantidad\":4}".formatted(prodId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario").value("lucia"));
        mvc.perform(get("/api/productos/" + prodId).header("Authorization", "Bearer " + user))
                .andExpect(jsonPath("$.stock").value(6));

        // Salida mayor que el stock -> 409
        mvc.perform(post("/api/movimientos").header("Authorization", "Bearer " + user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":%d,\"tipo\":\"SALIDA\",\"cantidad\":7}".formatted(prodId)))
                .andExpect(status().isConflict());

        // Historial: entrada inicial + salida
        mvc.perform(get("/api/movimientos").param("productoId", String.valueOf(prodId))
                        .header("Authorization", "Bearer " + user))
                .andExpect(jsonPath("$.totalElementos").value(2));

        // No se puede borrar un producto con movimientos ni una categoría con productos
        mvc.perform(delete("/api/productos/" + prodId).header("Authorization", "Bearer " + admin))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/categorias/" + catId).header("Authorization", "Bearer " + admin))
                .andExpect(status().isConflict());

        // Producto inexistente -> 404
        mvc.perform(get("/api/productos/999999").header("Authorization", "Bearer " + user))
                .andExpect(status().isNotFound());
    }

    @Test
    void swaggerEsPublico() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Inventario API")));
    }

    @Test
    void panelWebEsPublico() throws Exception {
        mvc.perform(get("/index.html")).andExpect(status().isOk());
        mvc.perform(get("/app.js")).andExpect(status().isOk());
    }

    private String login(String username, String password) throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }
}
