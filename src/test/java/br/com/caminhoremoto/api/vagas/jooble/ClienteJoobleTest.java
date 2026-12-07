package br.com.caminhoremoto.api.vagas.jooble;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ClienteJoobleTest {

    @Test
    void aChaveNaoApareceNaMensagemDeErro() {
        ClienteJooble cliente = new ClienteJooble();
        // Uma porta fechada nesta máquina: o pedido falha na hora, como quando o Jooble está fora do ar.
        ReflectionTestUtils.setField(cliente, "endereco", "http://127.0.0.1:9/api/");
        ReflectionTestUtils.setField(cliente, "chave", "chave-de-teste-123");
        ReflectionTestUtils.setField(cliente, "palavrasChave", List.of("home office"));
        ReflectionTestUtils.setField(cliente, "local", "Brasil");
        ReflectionTestUtils.setField(cliente, "paginas", 1);

        assertThatThrownBy(cliente::buscarVagas)
                .hasMessageContaining("[chave]")
                .hasMessageNotContaining("chave-de-teste-123");
    }
}
