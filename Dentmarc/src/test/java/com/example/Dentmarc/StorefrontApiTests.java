package com.example.Dentmarc;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.example.Dentmarc.models.Producto;
import com.example.Dentmarc.repository.ProductoRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StorefrontApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductoRepository productoRepository;

    @Test
    void publicCatalogReturnsProductsAsDtos() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").exists())
                .andExpect(jsonPath("$[0].categoria.id").exists())
                .andExpect(jsonPath("$[0].contrasenia").doesNotExist());
    }

    @Test
    void privateAccountRequiresJwtAndReturnsStructuredError() throws Exception {
        mockMvc.perform(get("/api/v1/account"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/v1/account"));
    }

    @Test
    void customerCanLogInAndReadTheirAccountWithJwt() throws Exception {
        String login = """
                {"email":"mariana@clinicadental.mx","contrasenia":"Cliente123!"}
                """;
        String response = mockMvc.perform(post("/api/v1/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(login))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(response);

        mockMvc.perform(get("/api/v1/account")
                        .header("Authorization", "Bearer " + json.get("token").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("mariana@clinicadental.mx"))
                .andExpect(jsonPath("$.contrasenia").doesNotExist());
    }

    @Test
    @Transactional
    void customerCanUpdateTheirOwnAccount() throws Exception {
        String login = """
                {"email":"mariana@clinicadental.mx","contrasenia":"Cliente123!"}
                """;
        String response = mockMvc.perform(post("/api/v1/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(login))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(response).get("token").asText();

        mockMvc.perform(put("/api/v1/account")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Mariana Elena","apellidos":"López García","telefono":"5512345678",
                                 "tipoPractica":"LABORATORIO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Mariana Elena"))
                .andExpect(jsonPath("$.tipoPractica").value("LABORATORIO"))
                .andExpect(jsonPath("$.email").value("mariana@clinicadental.mx"));

        mockMvc.perform(put("/api/v1/account")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Mariana","apellidos":"López García","telefono":"123",
                                 "tipoPractica":"CLINICA"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].campo").exists());
    }

    @Test
    @Transactional
    void customerCanCheckoutAndOnlyReadTheirOwnOrders() throws Exception {
        String registration = """
                {"nombre":"Cliente","apellidos":"Prueba","email":"cliente-%s@dentmarc.mx",
                 "telefono":"5512345678","tipoPractica":"CLINICA","contrasenia":"Cliente123!"}
                """.formatted(System.nanoTime());
        String auth = mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registration))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(auth).get("token").asText();
        Producto producto = productoRepository.findAll().stream()
                .filter(p -> p.getCantidad() > 0 && p.getCategoria().isActiva())
                .findFirst().orElseThrow();
        int stockBefore = producto.getCantidad();

        mockMvc.perform(post("/api/v1/cart/items")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + producto.getId() + ",\"cantidad\":1}"))
                .andExpect(status().isOk());

        String orderResponse = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"direccionEntrega":"Av. Dental 123, Centro, Hermosillo, Sonora"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("RECIBIDO"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.total").isNumber())
                .andReturn().getResponse().getContentAsString();
        long orderId = objectMapper.readTree(orderResponse).get("id").asLong();

        mockMvc.perform(get("/api/v1/orders")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/v1/cart")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty());
        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"direccionEntrega":"Av. Dental 123, Centro, Hermosillo, Sonora"}
                                """))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/v1/orders/" + orderId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId));

        String otherLogin = """
                {"email":"javier@consultorio.mx","contrasenia":"Cliente123!"}
                """;
        String otherAuth = mockMvc.perform(post("/api/v1/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(otherLogin))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String otherToken = objectMapper.readTree(otherAuth).get("token").asText();
        mockMvc.perform(get("/api/v1/orders/" + orderId)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());

        org.assertj.core.api.Assertions.assertThat(productoRepository.findById(producto.getId()).orElseThrow()
                .getCantidad()).isEqualTo(stockBefore - 1);
    }

    @Test
    void registrationRejectsInvalidInputWithFieldDetails() throws Exception {
        String registration = """
                {"nombre":"","apellidos":"Prueba","email":"no-es-correo","telefono":"123",
                 "tipoPractica":"CLINICA","contrasenia":"corta"}
                """;
        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registration))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors.length()").value(org.hamcrest.Matchers.greaterThan(0)));
    }

    @Test
    void storefrontPagesRenderTheApiBackedViews() throws Exception {
        for (String path : new String[]{"/inicio", "/categorias", "/productos", "/login", "/registro", "/cuenta", "/carrito"}) {
            mockMvc.perform(get(path)).andExpect(status().isOk());
        }
        mockMvc.perform(get("/storefront-api.js")).andExpect(status().isOk());
        mockMvc.perform(get("/storefront-catalog.js")).andExpect(status().isOk());
    }

    @Test
    void customerCartSupportsAddUpdateAndRemoveWithStockChecks() throws Exception {
        String login = """
                {"email":"mariana@clinicadental.mx","contrasenia":"Cliente123!"}
                """;
        String loginResponse = mockMvc.perform(post("/api/v1/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(login))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(loginResponse).get("token").asText();
        Producto producto = productoRepository.findAll().stream()
                .filter(p -> p.getCantidad() >= 2 && p.getCategoria().isActiva())
                .findFirst().orElseThrow();
        String item = "{\"productId\":" + producto.getId() + ",\"cantidad\":1}";

        mockMvc.perform(post("/api/v1/cart/items")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(item))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidadProductos").value(1));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
                        "/api/v1/cart/items/" + producto.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cantidad\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidadProductos").value(2));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
                        "/api/v1/cart/items/" + producto.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty());
    }
}
