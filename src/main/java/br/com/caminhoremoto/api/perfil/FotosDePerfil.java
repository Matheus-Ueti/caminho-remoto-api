package br.com.caminhoremoto.api.perfil;

import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** As fotos de perfil guardadas no banco, uma por pessoa (tabela api.foto_de_perfil). */
@Repository
public class FotosDePerfil {

    private final JdbcClient banco;

    public FotosDePerfil(JdbcClient banco) {
        this.banco = banco;
    }

    public Optional<FotoDePerfil> buscar(String idDoUsuario) {
        return banco.sql("SELECT tipo, conteudo FROM api.foto_de_perfil WHERE id_do_usuario = ?")
                .param(idDoUsuario)
                .query((linha, numero) -> new FotoDePerfil(linha.getString("tipo"), linha.getBytes("conteudo")))
                .optional();
    }

    /** Guarda a foto da pessoa. Se ela já tinha uma, a nova fica no lugar. */
    @Transactional
    public void guardar(String idDoUsuario, FotoDePerfil foto) {
        OffsetDateTime agora = OffsetDateTime.now();
        int trocadas = banco.sql("UPDATE api.foto_de_perfil SET tipo = ?, conteudo = ?, atualizada_em = ? WHERE id_do_usuario = ?")
                .params(foto.tipo(), foto.conteudo(), agora, idDoUsuario)
                .update();
        if (trocadas == 0) {
            banco.sql("INSERT INTO api.foto_de_perfil (id_do_usuario, tipo, conteudo, atualizada_em) VALUES (?, ?, ?, ?)")
                    .params(idDoUsuario, foto.tipo(), foto.conteudo(), agora)
                    .update();
        }
    }

    public void remover(String idDoUsuario) {
        banco.sql("DELETE FROM api.foto_de_perfil WHERE id_do_usuario = ?")
                .param(idDoUsuario)
                .update();
    }
}
