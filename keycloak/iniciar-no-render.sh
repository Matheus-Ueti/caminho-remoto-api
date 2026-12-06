#!/bin/bash
# Liga o Keycloak com o endereço e a porta que o Render informa ao contêiner.
# Se KC_HOSTNAME ou KC_HTTP_PORT forem definidos no painel, eles valem mais.
export KC_HOSTNAME="${KC_HOSTNAME:-$RENDER_EXTERNAL_URL}"
export KC_HTTP_PORT="${KC_HTTP_PORT:-${PORT:-8080}}"
exec /opt/keycloak/bin/kc.sh "$@"
