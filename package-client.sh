set -euo pipefail

cd "$(dirname "$0")"

TYPE="${1:-deb}"
APP_NAME="IdpClient"
APP_VERSION="1.0.0"
INPUT="target/jpackage-input"
DIST="target/jpackage-dist"

echo "==> Сборка client + зависимостей"
mvn -q -pl client -am package dependency:copy-dependencies \
    -DoutputDirectory=target/lib -DskipTests

echo "==> Подготовка --input"
rm -rf "$INPUT"
mkdir -p "$INPUT"
cp client/target/client-1.0-SNAPSHOT.jar "$INPUT/"
cp client/target/lib/*.jar                  "$INPUT/"

echo "==> jpackage --type $TYPE"
rm -rf "$DIST"
jpackage \
  --type "$TYPE" \
  --name "$APP_NAME" \
  --app-version "$APP_VERSION" \
  --vendor "Coursework" \
  --description "Document processing client" \
  --input "$INPUT" \
  --main-jar client-1.0-SNAPSHOT.jar \
  --main-class org.coursework.client.Launcher \
  --module-path "$INPUT" \
  --add-modules javafx.controls,javafx.fxml,javafx.web \
  --dest "$DIST"

echo "==> Готово:"
find "$DIST" -maxdepth 2 -type f | sort
