# Imagem do Keycloak (as telas de login) para hospedar fora desta máquina (hoje, no Render).
# Veja "Hospedagem (Render)" no README. Nesta máquina continua valendo o iniciar-keycloak.cmd.

# Primeira etapa: pega o tema das telas de login no repositório do front, que é onde ele é mantido.
FROM alpine:3 AS tema
ARG RAMO_DO_FRONT=main
ADD https://codeload.github.com/Matheus-Ueti/caminho-remoto/tar.gz/refs/heads/${RAMO_DO_FRONT} /tmp/front.tar.gz
RUN mkdir /tmp/front \
 && tar -xzf /tmp/front.tar.gz -C /tmp/front --strip-components=1 \
 && cp -r /tmp/front/tema-keycloak/caminho-remoto /tema

# Segunda etapa: prepara o Keycloak para o banco Postgres. Fazer isso na imagem deixa a partida mais
# rápida, o que conta no plano gratuito do Render (pouca CPU e o serviço dorme sem uso).
FROM quay.io/keycloak/keycloak:26.8.2 AS compilacao
ENV KC_DB=postgres \
    KC_CACHE=local \
    KC_HEALTH_ENABLED=false \
    KC_METRICS_ENABLED=false
RUN /opt/keycloak/bin/kc.sh build

FROM quay.io/keycloak/keycloak:26.8.2
COPY --from=compilacao /opt/keycloak/ /opt/keycloak/
COPY --from=tema /tema /opt/keycloak/themes/caminho-remoto
# O realm só é importado na primeira partida, quando ainda não existe no banco.
COPY realm-caminho-remoto.json /opt/keycloak/data/import/
COPY iniciar-no-render.sh /opt/keycloak/iniciar-no-render.sh

# HTTP por dentro: o Render recebe o HTTPS e repassa, avisando o endereço original nos cabeçalhos X-Forwarded.
# KC_CACHE=local também na hora de rodar: sem ele, o Keycloak liga o modo cluster (portas 7800 e 57800),
# que gasta memória e não serve para um contêiner só.
ENV KC_HTTP_ENABLED=true \
    KC_PROXY_HEADERS=xforwarded \
    KC_CACHE=local
# Memória: o plano gratuito tem 512 MB. Medido com estas opções, o Keycloak ficou perto de 430 MB.
ENV JAVA_OPTS="-XX:ActiveProcessorCount=1 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:MaxMetaspaceSize=160m -XX:ReservedCodeCacheSize=48m -Xss256k -XX:MaxDirectMemorySize=32m -XX:+ExitOnOutOfMemoryError -Dfile.encoding=UTF-8 -Djava.security.egd=file:/dev/urandom" \
    JAVA_OPTS_KC_HEAP="-Xms48m -Xmx192m"

EXPOSE 8080
ENTRYPOINT ["/bin/bash", "/opt/keycloak/iniciar-no-render.sh"]
CMD ["start", "--optimized", "--import-realm"]
