#!/usr/bin/env bash
# Complète le squelette de notification-service avec ce qui est commun aux autres services :
# classes d'erreurs, pagination, sécurité Keycloak (copiées de paiement-service, packages renommés)
# et pom.xml (parent et groupId repris de paiement-service). Ne remplace jamais un fichier existant.
set -eu
cd "$(dirname "$0")/.."

SRC=services/paiement-service
DST=services/notification-service
JSRC=$SRC/src/main/java/cm/concourscam/paiement
JDST=$DST/src/main/java/cm/concourscam/notification

[ -d "$JSRC" ] || { echo "ECHEC : $JSRC introuvable (lance ce script depuis le dépôt concourscam)"; exit 1; }
[ -d "$JDST" ] || { echo "ECHEC : $JDST introuvable (installe d'abord l'archive du squelette)"; exit 1; }

for c in ApiException Erreur GestionErreurs Pagination Validation SecurityConfig Utilisateur; do
  if [ -f "$JDST/$c.java" ]; then
    echo "$c : déjà présent, laissé tel quel"
  elif [ -f "$JSRC/$c.java" ]; then
    sed 's/cm\.concourscam\.paiement/cm.concourscam.notification/g' "$JSRC/$c.java" > "$JDST/$c.java"
    echo "$c : copié"
  else
    echo "$c : absent de paiement-service, à écrire à la main"
  fi
done

if [ -f "$DST/pom.xml" ]; then
  echo "pom.xml : déjà présent, laissé tel quel"
else
  PARENT=$(sed -n '/<parent>/,/<\/parent>/p' "$SRC/pom.xml")
  GROUP=$(sed '/<parent>/,/<\/parent>/d' "$SRC/pom.xml" | grep -o '<groupId>[^<]*</groupId>' | head -1)
  [ -n "$PARENT" ] && [ -n "$GROUP" ] || { echo "ECHEC : parent ou groupId introuvable dans $SRC/pom.xml"; exit 1; }
  cat > "$DST/pom.xml" <<POM
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
$PARENT
  $GROUP
  <artifactId>notification-service</artifactId>
  <version>0.1.0-SNAPSHOT</version>
  <name>notification-service</name>

  <properties>
    <java.version>21</java.version>
  </properties>

  <dependencies>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-web</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-validation</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-actuator</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-security</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-oauth2-resource-server</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-data-mongodb</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-amqp</artifactId></dependency>
    <dependency><groupId>org.springframework.kafka</groupId><artifactId>spring-kafka</artifactId></dependency>
    <dependency><groupId>org.springdoc</groupId><artifactId>springdoc-openapi-starter-webmvc-ui</artifactId><version>2.8.11</version></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-test</artifactId><scope>test</scope></dependency>
  </dependencies>

  <build>
    <plugins>
      <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
      </plugin>
    </plugins>
  </build>
</project>
POM
  echo "pom.xml : créé"
fi
echo
echo "Suite : cd $DST && mvn -q compile"
echo "Vérifie aussi si le pom.xml racine liste les services : grep -n '<module>' pom.xml"
