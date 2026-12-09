package ar.utn.donatrack.front.sesion;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Auditoría B3: sin sesión, un enlace roto mandaba al login sin explicar nada, en lugar de un 404. */
@SpringBootTest
@AutoConfigureMockMvc
class RutaInexistenteSinSesionTest {

    @Autowired
    MockMvc mvc;

    @Test
    void unaRutaQueNoExisteEsUn404AunqueNoHayaSesion() throws Exception {
        mvc.perform(get("/no-existe")).andExpect(status().isNotFound());
    }

    @Test
    void unaRutaProtegidaQueExisteSigueMandandoAlLogin() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().isFound()).andExpect(redirectedUrlPattern("**/login"));
    }
}
