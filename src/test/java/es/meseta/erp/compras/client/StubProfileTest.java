package es.meseta.erp.compras.client;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("stub")
class StubProfileTest {

    @Autowired
    private InventarioClient inventarioClient;

    @Test
    void elPerfilStubCargaElClienteFalso() {
        assertInstanceOf(InventarioStubClient.class, inventarioClient);
    }
}
