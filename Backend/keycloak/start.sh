#!/bin/bash
# Lance Keycloak et importe le realm refood.
# La console d'administration (realm master) exige HTTPS par défaut, ce qui la bloque
# derrière Docker Desktop : on lève cette règle depuis l'intérieur du conteneur.
# Développement local uniquement.
KCADM=/opt/keycloak/bin/kcadm.sh
CONF=/tmp/kcadm.config
(
  for i in $(seq 1 60); do
    sleep 5
    if $KCADM config credentials --config $CONF --server http://localhost:8080 --realm master \
         --user "$KC_BOOTSTRAP_ADMIN_USERNAME" --password "$KC_BOOTSTRAP_ADMIN_PASSWORD" >/dev/null 2>&1 \
       && $KCADM update realms/master --config $CONF -s sslRequired=NONE; then
      echo "Console d'administration accessible en HTTP"
      exit 0
    fi
  done
  echo "ÉCHEC : règle HTTPS du realm master non modifiée"
) &
exec /opt/keycloak/bin/kc.sh start-dev --import-realm
