package es.meseta.erp.compras.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import es.meseta.erp.compras.dto.CatalogoProductoResponse;
import es.meseta.erp.compras.dto.ProductoProveedorRequest;
import es.meseta.erp.compras.dto.ProductoProveedorResponse;
import es.meseta.erp.compras.dto.ProveedorRequest;
import es.meseta.erp.compras.dto.ProveedorResponse;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("stub")
class ComprasControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void creaProveedorCatalogoYConsultaI8() throws Exception {
        ProveedorResponse proveedor = crearProveedor(cifUnico());
        ProductoProveedorResponse linea = crearLineaCatalogo(proveedor.id(), 2L, "MON-024-DI");

        assertEquals(2L, linea.productoId());
        assertEquals(new BigDecimal("110.50"), linea.precioCompra());
        assertTrue(linea.preferente());

        MvcResult catalogoResult = mockMvc.perform(get("/api/proveedores/{id}/catalogo", proveedor.id()))
                .andExpect(status().isOk())
                .andReturn();

        ProductoProveedorResponse[] catalogo = objectMapper.readValue(
                catalogoResult.getResponse().getContentAsString(),
                ProductoProveedorResponse[].class);
        assertEquals(1, catalogo.length);

        MvcResult i8Result = mockMvc.perform(get("/api/catalogo").param("productoId", "2"))
                .andExpect(status().isOk())
                .andReturn();

        CatalogoProductoResponse[] i8 = objectMapper.readValue(
                i8Result.getResponse().getContentAsString(),
                CatalogoProductoResponse[].class);

        assertTrue(i8.length >= 1);
        assertTrue(java.util.Arrays.stream(i8)
                .anyMatch(item -> item.proveedorId().equals(proveedor.id())
                        && proveedor.razonSocial().equals(item.proveedorNombre())
                        && proveedor.razonSocial().equals(item.razonSocial())));
    }

    @Test
    void cifDuplicadoDevuelve409() throws Exception {
        String cif = cifUnico();
        crearProveedor(cif);

        ProveedorRequest duplicado = new ProveedorRequest(
                cif, "Otro proveedor", "otro@example.com",
                "983000001", "Otra calle", "15 días");

        mockMvc.perform(post("/api/proveedores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicado)))
                .andExpect(status().isConflict());
    }

    @Test
    void productoInexistenteDevuelve404() throws Exception {
        ProveedorResponse proveedor = crearProveedor(cifUnico());

        mockMvc.perform(post("/api/proveedores/{id}/catalogo", proveedor.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lineaRequest(99L, "NO-EXISTE"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void productoDuplicadoEnElCatalogoDevuelve409() throws Exception {
        ProveedorResponse proveedor = crearProveedor(cifUnico());
        crearLineaCatalogo(proveedor.id(), 2L, "MON-024-DI");

        mockMvc.perform(post("/api/proveedores/{id}/catalogo", proveedor.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lineaRequest(2L, "MON-024-DI-2"))))
                .andExpect(status().isConflict());
    }

    @Test
    void laBajaDelProveedorEsLogica() throws Exception {
        ProveedorResponse proveedor = crearProveedor(cifUnico());

        mockMvc.perform(delete("/api/proveedores/{id}", proveedor.id()))
                .andExpect(status().isNoContent());

        MvcResult result = mockMvc.perform(get("/api/proveedores/{id}", proveedor.id()))
                .andExpect(status().isOk())
                .andReturn();

        ProveedorResponse despues = objectMapper.readValue(
                result.getResponse().getContentAsString(), ProveedorResponse.class);

        assertFalse(despues.activo());
    }

    private ProveedorResponse crearProveedor(String cif) throws Exception {
        ProveedorRequest request = new ProveedorRequest(
                cif,
                "Proveedor " + cif,
                "proveedor@example.com",
                "983000000",
                "Calle Mayor 10",
                "30 días");

        MvcResult result = mockMvc.perform(post("/api/proveedores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        ProveedorResponse response = objectMapper.readValue(
                result.getResponse().getContentAsString(), ProveedorResponse.class);
        assertNotNull(response.id());
        return response;
    }

    private ProductoProveedorResponse crearLineaCatalogo(Long proveedorId, Long productoId, String referencia)
            throws Exception {

        MvcResult result = mockMvc.perform(post("/api/proveedores/{id}/catalogo", proveedorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lineaRequest(productoId, referencia))))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readValue(
                result.getResponse().getContentAsString(), ProductoProveedorResponse.class);
    }

    private ProductoProveedorRequest lineaRequest(Long productoId, String referencia) {
        return new ProductoProveedorRequest(
                productoId, referencia, new BigDecimal("110.50"), 5, true);
    }

    private String cifUnico() {
        return String.format("B%08d", Math.abs(System.nanoTime() % 100_000_000L));
    }
}
