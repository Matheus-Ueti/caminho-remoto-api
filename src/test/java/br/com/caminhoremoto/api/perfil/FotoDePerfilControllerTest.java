package br.com.caminhoremoto.api.perfil;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
class FotoDePerfilControllerTest {

    // Só o começo de cada formato, que é o que a API confere, mais alguns bytes quaisquer.
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3};
    private static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 4, 5, 6};
    private static final byte[] GIF = {0x47, 0x49, 0x46, 0x38, 0x39, 0x61, 7, 8};

    @Autowired
    private MockMvc mockMvc;

    // Cada teste usa uma pessoa diferente, porque o banco dos testes é o mesmo para todos.
    private static RequestPostProcessor logadoComo(String id) {
        return oidcLogin().idToken(token -> token.subject(id));
    }

    @Test
    void quemNaoEstaLogadoNaoVeNemMudaFoto() throws Exception {
        mockMvc.perform(get("/perfil/foto")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/perfil/foto").content(JPEG)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/perfil/foto")).andExpect(status().isUnauthorized());
    }

    @Test
    void quemAindaNaoTemFotoRecebeNaoEncontrado() throws Exception {
        mockMvc.perform(get("/perfil/foto").with(logadoComo("sem-foto")))
                .andExpect(status().isNotFound());
    }

    @Test
    void guardaAFotoEDevolveAMesma() throws Exception {
        mockMvc.perform(put("/perfil/foto").with(logadoComo("ana")).contentType(MediaType.IMAGE_JPEG).content(JPEG))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/perfil/foto").with(logadoComo("ana")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(JPEG));
    }

    @Test
    void enviarDeNovoTrocaAFotoAnterior() throws Exception {
        mockMvc.perform(put("/perfil/foto").with(logadoComo("bruno")).content(JPEG));
        mockMvc.perform(put("/perfil/foto").with(logadoComo("bruno")).content(PNG))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/perfil/foto").with(logadoComo("bruno")))
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(PNG));
    }

    @Test
    void cadaPessoaSoVeAPropriaFoto() throws Exception {
        mockMvc.perform(put("/perfil/foto").with(logadoComo("carla")).content(JPEG));

        mockMvc.perform(get("/perfil/foto").with(logadoComo("davi")))
                .andExpect(status().isNotFound());
    }

    @Test
    void recusaArquivoQueNaoEJpgNemPng() throws Exception {
        // O tipo informado diz JPEG, mas o conteúdo é um GIF: vale o conteúdo.
        mockMvc.perform(put("/perfil/foto").with(logadoComo("elisa")).contentType(MediaType.IMAGE_JPEG).content(GIF))
                .andExpect(status().isUnsupportedMediaType());

        mockMvc.perform(get("/perfil/foto").with(logadoComo("elisa")))
                .andExpect(status().isNotFound());
    }

    @Test
    void recusaFotoGrandeDemais() throws Exception {
        byte[] grande = new byte[FotoDePerfilController.TAMANHO_MAXIMO_EM_BYTES + 1];
        System.arraycopy(JPEG, 0, grande, 0, JPEG.length);

        mockMvc.perform(put("/perfil/foto").with(logadoComo("fabio")).content(grande))
                .andExpect(status().isContentTooLarge());
    }

    @Test
    void removerApagaAFoto() throws Exception {
        mockMvc.perform(put("/perfil/foto").with(logadoComo("gabi")).content(JPEG));

        mockMvc.perform(delete("/perfil/foto").with(logadoComo("gabi")))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/perfil/foto").with(logadoComo("gabi")))
                .andExpect(status().isNotFound());
    }
}
