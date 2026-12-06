package br.com.caminhoremoto.api.perfil;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Foto de perfil de quem está logado. A pessoa dona da foto vem sempre da sessão, nunca do endereço:
 * assim, ninguém vê nem muda a foto de outra pessoa.
 *
 * O front reduz a foto antes de enviar (fica com cerca de 100 KB). O limite daqui só protege o banco
 * de arquivos enormes enviados por fora do site.
 */
@RestController
@RequestMapping("/perfil/foto")
public class FotoDePerfilController {

    static final int TAMANHO_MAXIMO_EM_BYTES = 2 * 1024 * 1024;

    // Os primeiros bytes de cada formato. Vale o conteúdo do arquivo, não o tipo que o navegador informa.
    private static final byte[] INICIO_DO_JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] INICIO_DO_PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    private final FotosDePerfil fotos;

    public FotoDePerfilController(FotosDePerfil fotos) {
        this.fotos = fotos;
    }

    /** A foto, ou 404 se a pessoa ainda não tem foto. */
    @GetMapping
    public ResponseEntity<byte[]> buscar(@AuthenticationPrincipal OidcUser usuario) {
        return fotos.buscar(usuario.getSubject())
                .map(foto -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(foto.tipo()))
                        .body(foto.conteudo()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /** Recebe os bytes da foto no corpo do pedido (JPG ou PNG, até 2 MB) e troca a anterior. */
    @PutMapping
    public ResponseEntity<Void> guardar(@AuthenticationPrincipal OidcUser usuario, InputStream corpo) throws IOException {
        // Lê só um byte além do limite: basta para saber se passou, sem pôr um arquivo enorme na memória.
        byte[] conteudo = corpo.readNBytes(TAMANHO_MAXIMO_EM_BYTES + 1);
        if (conteudo.length > TAMANHO_MAXIMO_EM_BYTES) {
            return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).build();
        }
        Optional<String> tipo = descobrirTipo(conteudo);
        if (tipo.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).build();
        }
        fotos.guardar(usuario.getSubject(), new FotoDePerfil(tipo.get(), conteudo));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> remover(@AuthenticationPrincipal OidcUser usuario) {
        fotos.remover(usuario.getSubject());
        return ResponseEntity.noContent().build();
    }

    private static Optional<String> descobrirTipo(byte[] conteudo) {
        if (comecaCom(conteudo, INICIO_DO_JPEG)) {
            return Optional.of(MediaType.IMAGE_JPEG_VALUE);
        }
        if (comecaCom(conteudo, INICIO_DO_PNG)) {
            return Optional.of(MediaType.IMAGE_PNG_VALUE);
        }
        return Optional.empty();
    }

    private static boolean comecaCom(byte[] conteudo, byte[] inicio) {
        return conteudo.length >= inicio.length
                && Arrays.equals(conteudo, 0, inicio.length, inicio, 0, inicio.length);
    }
}
