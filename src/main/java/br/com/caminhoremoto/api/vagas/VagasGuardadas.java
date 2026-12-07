package br.com.caminhoremoto.api.vagas;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** As vagas da última busca no Jooble, guardadas no banco (tabelas api.vaga e api.busca_de_vagas). */
@Repository
public class VagasGuardadas {

    private static final String FONTE = "jooble";

    private final JdbcClient banco;

    public VagasGuardadas(JdbcClient banco) {
        this.banco = banco;
    }

    /** As vagas guardadas e quando foram buscadas. Vazio se nenhuma busca deu certo ainda. */
    public Optional<Guardadas> buscar() {
        return banco.sql("SELECT feita_em FROM api.busca_de_vagas WHERE fonte = ?")
                .param(FONTE)
                .query(OffsetDateTime.class)
                .optional()
                .map(feitaEm -> new Guardadas(lerVagas(), feitaEm));
    }

    /** Troca as vagas guardadas pelas novas, tudo de uma vez: ou fica a lista nova inteira, ou a antiga. */
    @Transactional
    public void guardar(List<Vaga> vagas, OffsetDateTime feitaEm) {
        banco.sql("DELETE FROM api.vaga").update();
        for (int posicao = 0; posicao < vagas.size(); posicao++) {
            Vaga vaga = vagas.get(posicao);
            banco.sql("INSERT INTO api.vaga (id, posicao, titulo, empresa, localizacao, salario, resumo, link, atualizada_em)"
                            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")
                    .params(vaga.id(), posicao, vaga.titulo(), vaga.empresa(), vaga.local(), vaga.salario(),
                            vaga.resumo(), vaga.link(), vaga.atualizadaEm())
                    .update();
        }
        int trocadas = banco.sql("UPDATE api.busca_de_vagas SET feita_em = ? WHERE fonte = ?")
                .params(feitaEm, FONTE)
                .update();
        if (trocadas == 0) {
            banco.sql("INSERT INTO api.busca_de_vagas (fonte, feita_em) VALUES (?, ?)")
                    .params(FONTE, feitaEm)
                    .update();
        }
    }

    private List<Vaga> lerVagas() {
        return banco.sql("SELECT id, titulo, empresa, localizacao, salario, resumo, link, atualizada_em"
                        + " FROM api.vaga ORDER BY posicao")
                .query((linha, numero) -> new Vaga(linha.getString("id"), linha.getString("titulo"),
                        linha.getString("empresa"), linha.getString("localizacao"), linha.getString("salario"),
                        linha.getString("resumo"), linha.getString("link"), linha.getString("atualizada_em")))
                .list();
    }

    public record Guardadas(List<Vaga> vagas, OffsetDateTime feitaEm) {
    }
}
