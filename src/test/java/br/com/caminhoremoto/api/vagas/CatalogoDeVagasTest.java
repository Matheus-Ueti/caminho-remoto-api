package br.com.caminhoremoto.api.vagas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.caminhoremoto.api.vagas.jooble.ClienteJooble;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

/** As vagas guardadas no banco: a API só busca no Jooble de novo depois de uma semana e meia. */
@SpringBootTest
class CatalogoDeVagasTest {

    private static final Duration SEMANA_E_MEIA = Duration.parse("P10DT12H");
    private static final OffsetDateTime PRIMEIRA_BUSCA = OffsetDateTime.parse("2026-12-07T09:00:00-03:00");
    private static final Vaga ATENDENTE = new Vaga("jooble-1", "Atendente de Suporte", "Empresa A",
            "São Paulo, SP", null, "Atendimento por chat.", "https://exemplo.com/1", "2026-12-06");
    private static final Vaga VENDEDOR = new Vaga("jooble-2", "Vendedor Online", "Empresa B",
            "Brasil", "R$ 2.000", "Vendas pela internet.", "https://exemplo.com/2", "2026-12-05");

    @Autowired
    private VagasGuardadas vagasGuardadas;

    @Autowired
    private JdbcClient banco;

    // Jooble falso, para os testes rodarem sem internet e sem gastar o limite da chave.
    private final ClienteJooble jooble = mock(ClienteJooble.class);

    @BeforeEach
    @AfterEach
    void limparOBanco() {
        banco.sql("DELETE FROM api.vaga").update();
        banco.sql("DELETE FROM api.busca_de_vagas").update();
    }

    /** Uma API que acabou de subir (ou de acordar no Render): nada na memória. */
    private CatalogoDeVagas apiQueAcabouDeSubir() {
        return new CatalogoDeVagas(jooble, vagasGuardadas, SEMANA_E_MEIA);
    }

    @Test
    void semVagasGuardadasBuscaNoJoobleEGuardaNoBanco() {
        when(jooble.buscarVagas()).thenReturn(List.of(ATENDENTE, VENDEDOR));
        CatalogoDeVagas catalogo = apiQueAcabouDeSubir();

        catalogo.atualizarSePreciso(PRIMEIRA_BUSCA);

        assertThat(catalogo.buscarVagas(null)).containsExactly(ATENDENTE, VENDEDOR);
        assertThat(vagasGuardadas.buscar()).hasValueSatisfying(guardadas -> {
            assertThat(guardadas.vagas()).containsExactly(ATENDENTE, VENDEDOR);
            assertThat(guardadas.feitaEm()).isAtSameInstantAs(PRIMEIRA_BUSCA);
        });
    }

    @Test
    void aoAcordarAntesDaSemanaEMeiaUsaAsGuardadasSemChamarOJooble() {
        vagasGuardadas.guardar(List.of(ATENDENTE, VENDEDOR), PRIMEIRA_BUSCA);
        CatalogoDeVagas catalogo = apiQueAcabouDeSubir();

        catalogo.atualizarSePreciso(PRIMEIRA_BUSCA.plusDays(10));

        assertThat(catalogo.buscarVagas(null)).containsExactly(ATENDENTE, VENDEDOR);
        assertThat(catalogo.buscarVagaPorId("jooble-2")).isEqualTo(VENDEDOR);
        verifyNoInteractions(jooble);
    }

    @Test
    void depoisDaSemanaEMeiaBuscaDeNovoETrocaAsGuardadas() {
        vagasGuardadas.guardar(List.of(ATENDENTE), PRIMEIRA_BUSCA);
        when(jooble.buscarVagas()).thenReturn(List.of(VENDEDOR));
        CatalogoDeVagas catalogo = apiQueAcabouDeSubir();

        catalogo.atualizarSePreciso(PRIMEIRA_BUSCA.plus(SEMANA_E_MEIA));

        assertThat(catalogo.buscarVagas(null)).containsExactly(VENDEDOR);
        assertThat(vagasGuardadas.buscar()).hasValueSatisfying(
                guardadas -> assertThat(guardadas.vagas()).containsExactly(VENDEDOR));
    }

    @Test
    void acordadaPorDiasConfereSemChamarOJooblePorNada() {
        when(jooble.buscarVagas()).thenReturn(List.of(ATENDENTE));
        CatalogoDeVagas catalogo = apiQueAcabouDeSubir();

        catalogo.atualizarSePreciso(PRIMEIRA_BUSCA);
        catalogo.atualizarSePreciso(PRIMEIRA_BUSCA.plusDays(5));
        catalogo.atualizarSePreciso(PRIMEIRA_BUSCA.plusDays(10));

        verify(jooble, times(1)).buscarVagas();
    }

    @Test
    void seOJoobleFalharContinuaComAsGuardadasETentaDeNovoDepois() {
        vagasGuardadas.guardar(List.of(ATENDENTE), PRIMEIRA_BUSCA);
        when(jooble.buscarVagas()).thenThrow(new IllegalStateException("429 Too Many Requests"));
        CatalogoDeVagas catalogo = apiQueAcabouDeSubir();

        catalogo.atualizarSePreciso(PRIMEIRA_BUSCA.plusDays(11));

        assertThat(catalogo.buscarVagas(null)).containsExactly(ATENDENTE);
        // A data da busca não muda: na próxima conferência, a API tenta o Jooble outra vez.
        assertThat(vagasGuardadas.buscar()).hasValueSatisfying(
                guardadas -> assertThat(guardadas.feitaEm()).isAtSameInstantAs(PRIMEIRA_BUSCA));
    }

    @Test
    void semChaveDoJoobleNaoApagaAsGuardadas() {
        vagasGuardadas.guardar(List.of(ATENDENTE), PRIMEIRA_BUSCA);
        when(jooble.buscarVagas()).thenReturn(List.of());
        CatalogoDeVagas catalogo = apiQueAcabouDeSubir();

        catalogo.atualizarSePreciso(PRIMEIRA_BUSCA.plusDays(11));

        assertThat(catalogo.buscarVagas(null)).containsExactly(ATENDENTE);
        assertThat(vagasGuardadas.buscar()).hasValueSatisfying(
                guardadas -> assertThat(guardadas.vagas()).containsExactly(ATENDENTE));
    }
}
