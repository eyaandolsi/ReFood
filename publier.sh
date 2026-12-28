#!/bin/bash
# Pousse les images ReFood sur Docker Hub (publiques), pour Intel/AMD (KillerCoda).
# Apple Silicon en plus : PLATEFORMES=linux/amd64,linux/arm64 ./publier.sh
# Avant : docker login     Autre compte : DOCKERHUB_USER=moncompte ./publier.sh
# Un seul service : ./publier.sh ms03-events
cd "$(dirname "$0")/Backend" || exit 1
export PATH="$PATH:/usr/local/bin:/opt/homebrew/bin:$HOME/.docker/bin"
sh ./mvnw -B -ntp -q clean install -Dmaven.test.skip=true || exit 1
docker buildx inspect refood >/dev/null 2>&1 || docker buildx create --name refood --driver docker-container || exit 1
# Un service à la fois, avec reprise : une coupure réseau n'annule pas les images déjà envoyées
for service in ${*:-frontend keycloak eureka-server api-gateway ms01-offers ms02-articles ms03-events ms04-donations ms05-recipes ms06-intelligence ml-service}; do
  for essai in 1 2 3 4 5 6; do
    docker buildx bake --builder refood -f docker-compose.yml --allow=fs.read=.. --progress=quiet \
      --set "*.platform=${PLATEFORMES:-linux/amd64}" --push "$service" && echo "PUBLIÉ  $service" && continue 2
    echo "Essai $essai échoué pour $service, reprise dans 5 s"; sleep 5
  done
  echo "ÉCHEC   $service"; echecs="$echecs $service"
done
[ -z "$echecs" ] && echo "Images publiées. Test : docker-compose.hub.yml dans KillerCoda." || { echo "Non publiées :$echecs"; exit 1; }
