#!/usr/bin/env bash
# Génère l'arborescence VIDE du projet ConcoursCam (15 conteneurs, Maven, React, Flutter, Compose, Kubernetes)
# Usage : ./init-concourscam.sh [dossier-racine]     (défaut : concourscam)
# Non destructif : peut être relancé sans écraser un fichier déjà rempli.
set -euo pipefail

ROOT="${1:-concourscam}"
mkdir -p "$ROOT"
cd "$ROOT"

# Crée chaque fichier (et ses dossiers parents), sans toucher au contenu existant
touch_all() {
  local p
  for p in "$@"; do
    mkdir -p "$(dirname "$p")"
    touch "$p"
  done
}

# Prépare un service Spring Boot : définit S, J, T, R (chemins) et crée le socle commun
#   $1 = nom du dossier du service   $2 = package Java racine
use_service() {
  S="services/$1"
  J="$S/src/main/java/cm/concourscam/$2"
  T="$S/src/test/java/cm/concourscam/$2"
  R="$S/src/main/resources"
  touch_all "$S"/{pom.xml,Dockerfile,.dockerignore,README.md}
  touch_all "$R"/{application.yml,application-dev.yml,application-prod.yml,logback-spring.xml}
  touch_all "$J"/config/{SecurityConfig,OpenApiConfig}.java "$J"/exception/GlobalExceptionHandler.java
}

# ---------------------------------------------------------------- Racine
touch_all README.md .gitignore .editorconfig .env.example pom.xml docker-compose.yml Makefile
touch_all .gitlab-ci.yml sonar-project.properties .github/workflows/ci.yml

# ---------------------------------------------------------------- Gateway
S=services/gateway
J=$S/src/main/java/cm/concourscam/gateway
T=$S/src/test/java/cm/concourscam/gateway
touch_all "$S"/{pom.xml,Dockerfile,.dockerignore,README.md}
touch_all "$S"/src/main/resources/{application.yml,application-dev.yml,application-prod.yml}
touch_all "$J/GatewayApplication.java" "$T/GatewayApplicationTests.java"
touch_all "$J"/config/{SecurityConfig,RateLimiterConfig,CorsConfig}.java
touch_all "$J"/filter/{RequestLoggingFilter,CorrelationIdFilter}.java

# ---------------------------------------------------------------- concours-service (catalogue + centres)
use_service concours-service concours
touch_all "$J/ConcoursServiceApplication.java" "$T/ConcoursServiceApplicationTests.java"
touch_all "$J"/catalogue/domain/{Etablissement,Filiere,Concours,RegleEligibilite,Calendrier}.java
touch_all "$J"/catalogue/application/{ConcoursService,FiliereService,EtablissementService}.java
touch_all "$J"/catalogue/api/{ConcoursController,FiliereController,EtablissementController}.java
touch_all "$J"/catalogue/infrastructure/{ConcoursRepository,FiliereRepository,EtablissementRepository}.java
touch_all "$J"/centre/domain/{Centre,Salle,Repartition,Presence}.java
touch_all "$J"/centre/application/{CentreService,RepartitionService,PresenceService}.java
touch_all "$J"/centre/api/{CentreController,PresenceController}.java
touch_all "$J"/centre/infrastructure/{CentreRepository,SalleRepository,PresenceRepository}.java
touch_all "$J"/infrastructure/kafka/{DossierValideListener,CandidatAffectePublisher}.java
touch_all "$R"/db/migration/{V1__catalogue.sql,V2__centres.sql}

# ---------------------------------------------------------------- candidature-service (dossier + pièces)
use_service candidature-service candidature
touch_all "$J/CandidatureServiceApplication.java" "$T/CandidatureServiceApplicationTests.java"
touch_all "$J"/domain/{Candidat,Candidature,StatutCandidature,PieceJustificative,Instruction,Convocation}.java
touch_all "$J"/domain/eligibility/{EligibilityRule,AgeRule,DiplomeRule,SerieBacRule,EligibilityEngine}.java
touch_all "$J"/application/{CandidatureService,InstructionService,PieceService,ConvocationService,DoublonDetectionService}.java
touch_all "$J"/api/{CandidatureController,InstructionController,PieceController,ConvocationController}.java
touch_all "$J"/infrastructure/persistence/{CandidatRepository,CandidatureRepository,PieceRepository}.java
touch_all "$J"/infrastructure/storage/MinioStorageAdapter.java
touch_all "$J"/infrastructure/pdf/{ConvocationPdfGenerator,QrCodeGenerator}.java
touch_all "$J"/infrastructure/image/PhotoNormalizer.java
touch_all "$J"/infrastructure/scan/{FileScanner,TikaFileScanner,ClamAvScanner}.java
touch_all "$J"/infrastructure/external/EtatCivilClient.java
touch_all "$J"/infrastructure/kafka/{CandidatureSoumisePublisher,DossierValidePublisher,PaiementConfirmeListener,CandidatAffecteListener}.java
touch_all "$J"/infrastructure/rabbit/ConvocationBatchPublisher.java
touch_all "$R"/db/migration/{V1__candidatures.sql,V2__pieces.sql}

# ---------------------------------------------------------------- paiement-service
use_service paiement-service paiement
touch_all "$J/PaiementServiceApplication.java" "$T/PaiementServiceApplicationTests.java"
touch_all "$J"/domain/{Paiement,StatutPaiement,Operateur,FraisConcours}.java
touch_all "$J"/application/{PaiementService,ReconciliationService}.java
touch_all "$J"/api/{PaiementController,WebhookController}.java
touch_all "$J"/infrastructure/mobilemoney/{MobileMoneyProvider,MtnMomoProvider,OrangeMoneyProvider,MobileMoneySimulator}.java
touch_all "$J"/infrastructure/persistence/PaiementRepository.java
touch_all "$J"/infrastructure/kafka/{CandidatureSoumiseListener,PaiementConfirmePublisher}.java
touch_all "$R"/db/migration/V1__paiements.sql

# ---------------------------------------------------------------- deliberation-service
use_service deliberation-service deliberation
touch_all "$J/DeliberationServiceApplication.java" "$T/DeliberationServiceApplicationTests.java"
touch_all "$J"/domain/{Epreuve,Copie,Correction,Note,Moyenne,Classement,QuotaFiliere,ListeAttente}.java
touch_all "$J"/application/{AnonymatService,CorrectionService,MoyenneService,ClassementService,DeliberationService}.java
touch_all "$J"/api/{AnonymatController,NoteController,DeliberationController}.java
touch_all "$J"/infrastructure/persistence/{CopieRepository,NoteRepository,ClassementRepository}.java
touch_all "$J"/infrastructure/kafka/{CandidatAffecteListener,DeliberationClotureePublisher}.java
touch_all "$R"/db/migration/{V1__copies_notes.sql,V2__classements.sql}

# ---------------------------------------------------------------- resultat-service (lecture intensive : Redis + PostgreSQL)
use_service resultat-service resultat
touch_all "$J/ResultatServiceApplication.java" "$T/ResultatServiceApplicationTests.java"
touch_all "$J"/domain/{Resultat,ListeOfficielle,SessionPublication}.java
touch_all "$J"/application/{PublicationService,ConsultationService}.java
touch_all "$J"/api/{ConsultationController,PublicationController,ListeController}.java
touch_all "$J"/infrastructure/cache/ResultatCache.java
touch_all "$J"/infrastructure/persistence/ResultatRepository.java
touch_all "$J"/infrastructure/pdf/ListeOfficiellePdfGenerator.java
touch_all "$J"/infrastructure/export/ListeExcelExporter.java
touch_all "$J"/infrastructure/kafka/{DeliberationClotureeListener,ResultatsPubliesPublisher}.java
touch_all "$R"/db/migration/V1__resultats.sql

# ---------------------------------------------------------------- notification-service (MongoDB + RabbitMQ)
use_service notification-service notification
touch_all "$J/NotificationServiceApplication.java" "$T/NotificationServiceApplicationTests.java"
touch_all "$J"/domain/{Notification,Canal,ModeleMessage}.java
touch_all "$J"/application/{NotificationService,SmsBatchService}.java
touch_all "$J"/api/NotificationController.java
touch_all "$J"/infrastructure/mongo/NotificationRepository.java
touch_all "$J"/infrastructure/sms/{SmsProvider,SmsSimulator}.java
touch_all "$J"/infrastructure/mail/EmailSender.java
touch_all "$J"/infrastructure/rabbit/{RabbitConfig,SmsBatchConsumer,ConvocationConsumer}.java
touch_all "$J"/infrastructure/kafka/EventsListener.java

# ---------------------------------------------------------------- Contrats (événements Kafka + OpenAPI)
touch_all contracts/events/{candidature.soumise,paiement.confirme,dossier.valide,candidat.affecte,deliberation.cloturee,resultats.publies}.json
touch_all contracts/openapi/{concours,candidature,paiement,deliberation,resultat,notification}-service.yaml

# ---------------------------------------------------------------- Web (React + Vite + TypeScript)
touch_all web/{package.json,vite.config.ts,tsconfig.json,index.html,Dockerfile,nginx.conf,.env.example,.dockerignore,README.md}
touch_all web/src/{main.tsx,App.tsx,router.tsx,vite-env.d.ts}
touch_all web/src/api/{client,concours,candidatures,paiements,centres,deliberation,resultats}.ts
touch_all web/src/auth/{keycloak.ts,AuthProvider.tsx,ProtectedRoute.tsx}
touch_all web/src/features/candidat/pages/{Accueil,ListeConcours,Inscription,SuiviDossier,Paiement,Convocation,Resultats}.tsx
touch_all web/src/features/candidat/components/{StepperInscription,UploadPieces,PhotoCapture}.tsx
touch_all web/src/features/backoffice/pages/{Dashboard,Concours,Filieres,Centres,Dossiers,Notes,Deliberation,Utilisateurs}.tsx
touch_all web/src/components/{Layout,Navbar,Footer}.tsx
touch_all web/src/hooks/useAuth.ts web/src/types/index.ts web/src/utils/format.ts web/src/styles/main.css
touch_all web/src/i18n/{fr,en}.json

# ---------------------------------------------------------------- Mobile (Flutter)
# Ensuite, dans mobile/ : flutter create --org cm.concourscam --project-name concourscam_mobile .
touch_all mobile/{pubspec.yaml,analysis_options.yaml,README.md}
touch_all mobile/lib/{main.dart,app.dart}
touch_all mobile/lib/core/api/api_client.dart mobile/lib/core/auth/auth_service.dart
touch_all mobile/lib/core/router/app_router.dart mobile/lib/core/theme/app_theme.dart mobile/lib/core/storage/secure_storage.dart
touch_all mobile/lib/features/auth/presentation/login_page.dart
touch_all mobile/lib/features/dossier/{data/dossier_repository.dart,domain/dossier.dart,presentation/dossier_page.dart}
touch_all mobile/lib/features/convocation/{data/convocation_repository.dart,presentation/convocation_page.dart}
touch_all mobile/lib/features/resultats/{data/resultats_repository.dart,presentation/resultats_page.dart}
touch_all mobile/lib/features/presence/{data/presence_repository.dart,presentation/scan_presence_page.dart}
touch_all mobile/test/widget_test.dart

# ---------------------------------------------------------------- Infra (configuration des conteneurs)
touch_all infra/postgres/init/01-create-databases.sql
touch_all infra/keycloak/realm-concourscam.json
touch_all infra/kafka/create-topics.sh
touch_all infra/rabbitmq/{definitions.json,rabbitmq.conf}
touch_all infra/minio/init-buckets.sh
touch_all infra/mongo/init.js
touch_all infra/clamav/README.md
touch_all infra/observability/{prometheus/prometheus.yml,grafana/provisioning/datasources/datasource.yml,grafana/dashboards/concourscam.json,elk/logstash.conf}

# ---------------------------------------------------------------- Kubernetes (Kustomize : base + overlays)
touch_all k8s/base/{kustomization.yaml,namespace.yaml,configmap-global.yaml,secrets.example.yaml,ingress.yaml}
for c in postgresql redis minio mongodb kafka rabbitmq; do
  touch_all k8s/base/$c/{statefulset.yaml,service.yaml}
done
touch_all k8s/base/postgresql/init-configmap.yaml
for c in keycloak gateway web; do
  touch_all k8s/base/$c/{deployment.yaml,service.yaml}
done
for s in concours candidature paiement deliberation resultat notification; do
  touch_all k8s/base/services/$s-service/{deployment.yaml,service.yaml}
done
touch_all k8s/base/services/resultat-service/hpa.yaml
touch_all k8s/optional/clamav/{deployment.yaml,service.yaml}
for e in dev test prod; do
  touch_all k8s/overlays/$e/{kustomization.yaml,patch-resources.yaml}
done
touch_all k8s/overlays/prod/{patch-replicas.yaml,ingress-tls.yaml}

# ---------------------------------------------------------------- Ansible (mise en production)
touch_all ansible/{ansible.cfg,inventory/hosts.ini,group_vars/all.yml,playbooks/{harden-server,install-k3s,deploy}.yml}

# ---------------------------------------------------------------- Tests transverses
touch_all tests/load/k6/{resultats-consultation.js,inscriptions.js}
touch_all tests/e2e/cypress/{cypress.config.ts,support/commands.ts,fixtures/.gitkeep,e2e/{inscription-complete,consultation-resultats}.cy.ts}
touch_all tests/security/zap/zap-baseline.conf

# ---------------------------------------------------------------- Documentation
touch_all docs/{architecture,evenements-kafka,regles-eligibilite,deploiement-compose,deploiement-kubernetes,repartition-equipe}.md
touch_all docs/adr/{0001-quinze-conteneurs,0002-postgresql-unique-plusieurs-bases,0003-sans-eureka-ni-config-server}.md

# ---------------------------------------------------------------- Scripts utilitaires
touch_all scripts/{dev-up,dev-down,build-all,k8s-apply,tag-session}.sh
find . -name '*.sh' -exec chmod +x {} +

# ---------------------------------------------------------------- Bilan
NB_DIRS=$(( $(find . -type d | wc -l) - 1 ))
NB_FILES=$(find . -type f | wc -l)
echo "Terminé : $NB_DIRS dossiers et $NB_FILES fichiers vides dans $(pwd)"
if command -v tree >/dev/null 2>&1; then
  tree -a -L 2
fi
