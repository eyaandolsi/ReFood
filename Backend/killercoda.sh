#!/bin/bash
# Les microservices ReFood sur KillerCoda (Playgrounds > Ubuntu : 1 processeur, 1,9 Go), depuis Docker Hub :
#   curl -sO https://raw.githubusercontent.com/eyaandolsi/ReFood/main/Backend/killercoda.sh
#   bash killercoda.sh                 vérifie les six microservices, par petits groupes (environ 10 minutes)
#   bash killercoda.sh ms03-events     lance un seul microservice et le laisse ouvert pour la démonstration
# La machine gratuite n'a pas assez de mémoire pour tout garder ouvert : les services déjà vérifiés sont arrêtés.
mkdir -p refood && cd refood || exit 1
curl -sf -o docker-compose.yml https://raw.githubusercontent.com/eyaandolsi/ReFood/main/Backend/docker-compose.hub.yml || { echo "Téléchargement impossible"; exit 1; }
docker compose version >/dev/null 2>&1 || { echo "Installation de Docker Compose..."; apt-get update && apt-get install -y docker-compose-v2; } >/dev/null 2>&1

code() { curl -s -m 10 -o /dev/null -w '%{http_code}' "$1"; }
infra() {   # démarre des bases et outils, puis attend qu'ils soient prêts
  for s in "$@"; do
    docker compose up -d --no-deps --quiet-pull "$s" >/dev/null 2>&1
    for i in $(seq 100); do [ "$(docker inspect -f '{{.State.Health.Status}}' "refood-$s")" = healthy ] && break; sleep 3; done
    echo "$s prêt"
  done
}
arreter() { docker compose stop "$@" >/dev/null 2>&1; }
ms() {   # ms service adresse : démarre, attend la réponse HTTP puis l'état UP dans Eureka
  debut=$SECONDS; c=000; e=absent
  docker compose up -d --no-deps --quiet-pull "$1" >/dev/null 2>&1
  for i in $(seq 100); do c=$(code "http://localhost:$2"); [ "$c" != 000 ] && break; sleep 3; done
  for i in $(seq 40); do e=$(curl -s "http://localhost:8761/eureka/apps/${1^^}" | grep -oE '<status>[A-Z]*' | tail -1 | cut -c9-); [ "$e" = UP ] && break; sleep 3; done
  ligne=$(printf '%-18s HTTP %s   Eureka %-7s %3s s   localhost:%s' "$1" "$c" "${e:-absent}" $((SECONDS - debut)) "$2")
  echo "$ligne"; bilan="$bilan$ligne"$'\n'
}
lancer() {
  case $1 in
    ms01-offers)       ms "$1" 8081/offres ;;
    ms02-articles)     ms "$1" 8082/articles ;;
    ms03-events)       ms "$1" 8083/events ;;
    ms04-donations)    ms "$1" 8084/associations/annuaire ;;
    ms05-recipes)      ms "$1" 8085/recettes ;;
    ms06-intelligence) ms "$1" 8086/recommendations/all ;;
    *) echo "Service inconnu : $1"; exit 1 ;;
  esac
}

if [ -n "$1" ]; then   # un seul service, avec ce dont il a besoin
  infra rabbitmq eureka-server
  case $1 in ms01*|ms04*|ms05*) infra mysql ;; ms06*) infra mongo ml-service ;; esac
  lancer "$1"
else
  infra rabbitmq eureka-server mysql
  lancer ms01-offers; lancer ms04-donations
  arreter ms01-offers; lancer ms03-events        # MS03 lit les associations de MS04
  arreter ms03-events ms04-donations; lancer ms05-recipes
  arreter ms05-recipes mysql; lancer ms02-articles
  arreter ms02-articles; infra mongo ml-service; lancer ms06-intelligence
  echo; echo "== Bilan des six microservices"; echo -n "$bilan" | sort
  echo "HTTP 401 pour MS06 : route protégée, réponse normale sans jeton."
fi
echo "Navigateur : menu Traffic / Ports, port 8761 pour Eureka."
