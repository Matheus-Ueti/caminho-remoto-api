package br.com.caminhoremoto.api.config;

import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

/**
 * Cria as tabelas da API (banco/tabelas.sql) quando ela termina de subir.
 *
 * Feito aqui, e não pelo spring.sql.init do Spring, para a API subir mesmo com o banco fora do ar
 * (por exemplo, se o Postgres gratuito do Render vencer): as vagas continuam funcionando, só na memória;
 * a foto de perfil fica indisponível.
 *
 * Roda antes dos outros avisos de "API pronta", porque o CatalogoDeVagas lê as vagas guardadas logo depois.
 */
@Component
public class PreparacaoDoBanco {

    private static final Logger log = LoggerFactory.getLogger(PreparacaoDoBanco.class);

    private final DataSource banco;

    public PreparacaoDoBanco(DataSource banco) {
        this.banco = banco;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public void criarTabelas() {
        ResourceDatabasePopulator tabelas = new ResourceDatabasePopulator(new ClassPathResource("banco/tabelas.sql"));
        tabelas.setSqlScriptEncoding("UTF-8");
        try {
            tabelas.execute(banco);
        } catch (DataAccessException erro) {
            log.warn("Não foi possível preparar o banco de dados. A foto de perfil não vai funcionar, e as vagas ficam só na memória, até ele voltar.", erro);
        }
    }
}
