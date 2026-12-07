package br.com.caminhoremoto.api.vagas;

import br.com.caminhoremoto.api.vagas.jooble.ClienteJooble;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * As vagas que o site mostra. Ficam na memória e guardadas no banco, e só são buscadas de novo no Jooble
 * quando passa o intervalo de atualização (uma semana e meia).
 *
 * Guardadas no banco porque, no plano gratuito do Render, a API dorme sem visitas e começa do zero ao
 * acordar: se as vagas ficassem só na memória, cada vez que ela acorda seria uma busca nova, e o Jooble
 * tem limite de pedidos por dia. Se o banco estiver fora do ar, as vagas funcionam só na memória.
 */
@Service
public class CatalogoDeVagas {

    private static final Logger LOG = LoggerFactory.getLogger(CatalogoDeVagas.class);

    private final ClienteJooble clienteJooble;
    private final VagasGuardadas vagasGuardadas;
    private final Duration intervaloDeAtualizacao;

    private volatile List<Vaga> vagas = List.of();
    // Quando as vagas da memória foram buscadas no Jooble. Fica vazio até a primeira busca que deu certo.
    private OffsetDateTime buscadasEm;

    public CatalogoDeVagas(ClienteJooble clienteJooble, VagasGuardadas vagasGuardadas,
            @Value("${vagas.intervalo-de-atualizacao}") Duration intervaloDeAtualizacao) {
        this.clienteJooble = clienteJooble;
        this.vagasGuardadas = vagasGuardadas;
        this.intervaloDeAtualizacao = intervaloDeAtualizacao;
    }

    /** Ao subir, depois da PreparacaoDoBanco, que cria as tabelas. */
    @EventListener(ApplicationReadyEvent.class)
    @Order(Ordered.LOWEST_PRECEDENCE)
    public void aoSubir() {
        atualizarSePreciso(OffsetDateTime.now());
    }

    /** A API pode ficar dias acordada: de tempos em tempos, confere se já passou o intervalo. */
    @Scheduled(initialDelayString = "${vagas.intervalo-de-conferencia}",
            fixedDelayString = "${vagas.intervalo-de-conferencia}")
    public void conferir() {
        atualizarSePreciso(OffsetDateTime.now());
    }

    /** Usa as vagas guardadas e só busca no Jooble se não houver nenhuma ou se elas já passaram do intervalo. */
    synchronized void atualizarSePreciso(OffsetDateTime agora) {
        if (buscadasEm == null) {
            carregarDoBanco();
        }
        if (buscadasEm == null || !agora.isBefore(buscadasEm.plus(intervaloDeAtualizacao))) {
            buscarNoJooble(agora);
        }
    }

    public List<Vaga> buscarVagas(String busca) {
        if (busca == null) {
            return vagas;
        }
        String buscaEmMinusculas = busca.toLowerCase();
        return vagas.stream().filter(vaga -> vaga.titulo().toLowerCase().contains(buscaEmMinusculas)).toList();
    }

    public Vaga buscarVagaPorId(String id) {
        return vagas.stream().filter(vaga -> vaga.id().equals(id)).findFirst().orElse(null);
    }

    private void carregarDoBanco() {
        try {
            vagasGuardadas.buscar().ifPresent(guardadas -> {
                vagas = guardadas.vagas();
                buscadasEm = guardadas.feitaEm();
                LOG.info("Vagas guardadas no banco: {}, buscadas no Jooble em {}", vagas.size(), buscadasEm);
            });
        } catch (DataAccessException erro) {
            LOG.warn("Não foi possível ler as vagas guardadas no banco: {}", erro.getMessage());
        }
    }

    private void buscarNoJooble(OffsetDateTime agora) {
        List<Vaga> novas;
        try {
            novas = clienteJooble.buscarVagas();
        } catch (RuntimeException erro) {
            // O site continua com as vagas anteriores, e a próxima conferência tenta de novo.
            LOG.error("Falha ao buscar vagas no Jooble: {}", erro.getMessage());
            return;
        }
        if (novas.isEmpty()) {
            // Sem a chave do Jooble, nesta máquina, a busca não acontece: as vagas guardadas ficam.
            LOG.warn("Nenhuma vaga nova do Jooble (a variável JOOBLE_API_KEY está definida?)");
            return;
        }
        vagas = novas;
        buscadasEm = agora;
        LOG.info("Vagas atualizadas: {}", novas.size());
        try {
            vagasGuardadas.guardar(novas, agora);
        } catch (DataAccessException erro) {
            LOG.warn("Não foi possível guardar as vagas no banco: {}", erro.getMessage());
        }
    }
}
