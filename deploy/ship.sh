#!/usr/bin/env bash
# Deploys from your computer: builds the images for the server's CPU, uploads them with the
# deployment files over SSH, and restarts the app when the server is already set up.
# The server never builds anything (Gradle and Vite would not fit in a small VPS's memory).
#
#   deploy/ship.sh deploy@cabinet.example.com            files go to ~/my-cabinet on the server
#   deploy/ship.sh deploy@cabinet.example.com other-dir
#
# Needs Docker (with buildx, as in Docker Desktop), ssh and rsync here; Docker on the server.
# The first time, it ends by telling you to run deploy/setup.sh on the server.
set -euo pipefail

HOST=${1:?usage: deploy/ship.sh user@host [remote-dir]}
DIR=${2:-my-cabinet}
cd "$(dirname "$0")/.."

VERSION=$(git rev-parse --short HEAD)
git diff --quiet HEAD -- backend frontend deploy compose.prod.yaml || VERSION="$VERSION-dirty"
IMAGES=(my-cabinet-backend my-cabinet-frontend my-cabinet-backup)
CONTEXTS=(backend frontend deploy/backup)

echo "→ Checking the server"
ARCH=$(ssh "$HOST" 'docker version --format "{{.Server.Arch}}"') || {
	echo "Can't run docker on $HOST: is Docker installed and is the user in the docker group?" >&2
	exit 1
}
case "$ARCH" in
amd64 | arm64) PLATFORM="linux/$ARCH" ;;
*) echo "Unsupported server CPU: $ARCH" >&2 && exit 1 ;;
esac

echo "→ Building $VERSION for $PLATFORM"
for i in "${!IMAGES[@]}"; do
	docker buildx build --platform "$PLATFORM" --load \
		-t "${IMAGES[$i]}:latest" -t "${IMAGES[$i]}:$VERSION" "${CONTEXTS[$i]}"
done

echo "→ Uploading the images (a few hundred MB the first time)"
TAGS=()
for image in "${IMAGES[@]}"; do TAGS+=("$image:latest" "$image:$VERSION"); done
docker save --platform "$PLATFORM" "${TAGS[@]}" | gzip -1 | ssh "$HOST" 'gunzip | docker load' | grep -v '^Loaded image' || true

echo "→ Uploading the deployment files"
ssh "$HOST" "mkdir -p '$DIR'"
rsync -az --relative compose.prod.yaml .env.example deploy docs "$HOST:$DIR/"

if ssh "$HOST" "test -f '$DIR/.env'"; then
	echo "→ Restarting with $VERSION"
	ssh "$HOST" "cd '$DIR' && docker compose up -d --no-build && docker image prune -f > /dev/null && docker compose ps"
	echo "Done. Migrations run by themselves when the backend starts."
else
	echo
	echo "Images and files are on the server. First time: finish there with"
	echo "  ssh $HOST"
	echo "  cd $DIR && deploy/setup.sh"
fi
