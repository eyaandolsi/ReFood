#!/bin/bash
# Lance Keycloak et importe le realm refood.
# --import-realm n'écrase pas un realm déjà présent dans le volume : une fois Keycloak démarré,
# on applique donc aussi les réglages importants avec kcadm (les comptes existants sont conservés).
# Développement local uniquement.
KCADM=/opt/keycloak/bin/kcadm.sh
CONF=/tmp/kcadm.config
kc() { "$KCADM" "$@" --config $CONF; }

reglages() {
  # La console d'administration (realm master) exige HTTPS par défaut, ce qui la bloque derrière Docker Desktop
  kc update realms/master -s sslRequired=NONE || return 1
  # Inscription en français, mot de passe solide, jeton d'accès de 5 minutes, page aux couleurs de ReFood
  kc update realms/refood -s registrationAllowed=true -s rememberMe=true -s displayName=ReFood -s loginTheme=refood \
    -s internationalizationEnabled=true -s 'supportedLocales=["fr","en"]' -s defaultLocale=fr \
    -s 'passwordPolicy=length(8) and digits(1) and notUsername(undefined)' -s accessTokenLifespan=300 || return 1
  # Tout nouvel inscrit reçoit le rôle CITOYEN ; les autres rôles sont donnés par l'admin
  kc add-roles -r refood --rname default-roles-refood --rolename CITOYEN || return 1
  # Les comptes de démonstration peuvent changer leur mot de passe
  for u in adminrefood commercant1 association1 citoyen1; do
    kc add-roles -r refood --uusername $u --cclientid account --rolename manage-account --rolename view-profile
  done
  return 0
}

(
  for i in $(seq 1 60); do
    sleep 5
    if kc config credentials --server "${KC_LOCAL:-http://localhost:8080}" --realm master \
         --user "$KC_BOOTSTRAP_ADMIN_USERNAME" --password "$KC_BOOTSTRAP_ADMIN_PASSWORD" >/dev/null 2>&1 \
       && reglages; then
      echo "Realm refood : inscription, rôle CITOYEN et réglages appliqués"
      exit 0
    fi
  done
  echo "ÉCHEC : réglages du realm refood non appliqués"
) &
exec /opt/keycloak/bin/kc.sh start-dev --import-realm
