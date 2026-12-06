package br.com.caminhoremoto.api.perfil;

/** Uma foto de perfil: o tipo (image/jpeg ou image/png) e os bytes do arquivo. */
public record FotoDePerfil(String tipo, byte[] conteudo) {
}
