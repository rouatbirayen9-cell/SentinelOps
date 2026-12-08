# SentinelOps — Plateforme DevSecOps

SentinelOps est un projet universitaire de sécurisation du cycle de développement et de supervision d'une application Spring Boot. Il associe intégration continue, contrôles de sécurité, publication d'une image Docker et monitoring en temps réel.

## Architecture

```mermaid
flowchart TD
    A[Développeur / GitHub] --> B[GitHub Actions]
    B --> C[Gitleaks : détection de secrets]
    C --> D[Maven : compilation et tests / JaCoCo]
    D --> E[SonarCloud : analyse et Quality Gate]
    E --> F[Docker : construction et test]
    F --> G[Trivy : analyse de vulnérabilités]
    G --> H[Docker Hub : publication sur main]
    I[Spring Boot / Actuator / Micrometer] --> J[Prometheus]
    J --> K[Grafana]
    J --> L[Alertmanager]
    L --> M[Gmail SMTP : notification]
```

Le pipeline vérifie les modifications avant leur intégration dans la branche principale. La supervision locale collecte les métriques de l'application exécutée sur la machine hôte ; elle ne constitue pas un déploiement automatique en production.

## Technologies

| Outil | Rôle |
|---|---|
| Java 21 / Spring Boot / Maven | Application web et compilation |
| GitHub Actions | Automatisation CI/CD |
| Gitleaks | Détection de secrets dans Git |
| JaCoCo | Mesure de la couverture Java |
| SonarCloud | Analyse de code et contrôle qualité |
| Docker / Docker Hub | Construction et publication d'images |
| Trivy | Analyse de vulnérabilités de l'image |
| Actuator / Micrometer | Exposition des métriques |
| Prometheus / Grafana | Collecte et visualisation |
| Alertmanager / Gmail SMTP | Gestion et notification des incidents |

## Démarrage local (Windows / PowerShell)

Prérequis : Git, JDK 21, Docker Desktop et accès à Internet pour les téléchargements initiaux.

```powershell
git clone https://github.com/rouatbirayen9-cell/SentinelOps.git
cd SentinelOps
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

Laisser l'application en cours d'exécution. Les tests utilisent un port aléatoire. Le rapport JaCoCo est disponible dans `target/site/jacoco/index.html`.

### Configuration locale des notifications

Le fichier Compose de supervision utilise un dossier privé hors du dépôt : `$HOME\.sentinelops-secrets`. Créer ce dossier et deux fichiers locaux : `gmail-password.txt` (mot de passe d'application Gmail, sans espaces) et `alertmanager.yml` (configuration ci-dessous). Utiliser un compte autorisé avec validation en deux étapes et mot de passe d'application. Ne jamais publier ces fichiers ni les identifiants. Le mot de passe est conservé en clair localement : limiter l'accès à ce dossier.

Exemple de `alertmanager.yml` à personnaliser localement :

```yaml
global:
  smtp_smarthost: 'smtp.gmail.com:587'
  smtp_from: 'YOUR_EMAIL@gmail.com'
  smtp_auth_username: 'YOUR_EMAIL@gmail.com'
  smtp_auth_password_file: '/etc/alertmanager/local/gmail-password.txt'
  smtp_require_tls: true
route:
  receiver: 'sentinelops-email'
  group_by: ['alertname']
  group_wait: 5s
  group_interval: 10s
  repeat_interval: 1h
receivers:
  - name: 'sentinelops-email'
    email_configs:
      - to: 'YOUR_EMAIL@gmail.com'
        send_resolved: true
        headers:
          Subject: '[SentinelOps] {{ .Status | toUpper }} - {{ .CommonLabels.alertname }}'
```

Dans un second terminal, depuis la racine du projet :

```powershell
cd monitoring
docker compose up -d
docker compose ps
```

Dans Grafana, ajouter une source de données Prometheus avec l'URL `http://prometheus:9090`, puis importer `monitoring/SentinelOps-Security-Operations.json` et sélectionner cette source. Modifier le mot de passe administrateur initial si nécessaire.

| Service | Adresse locale |
|---|---|
| SentinelOps | http://localhost:8080 |
| Santé de l'application | http://localhost:8080/actuator/health |
| Métriques | http://localhost:8080/actuator/prometheus |
| Prometheus | http://localhost:9090 |
| Grafana | http://localhost:3001 |
| Alertmanager | http://localhost:9093 |

Les ports de supervision sont limités à la boucle locale dans Compose. L'application et les interfaces Actuator sont destinées à un environnement de démonstration de confiance ; ne pas les exposer publiquement sans contrôles d'accès adaptés.

## Validation et sécurité

- Six tests d'intégration réussis : démarrage, page d'accueil, santé, métriques, non-exposition de `/actuator/env` et réponse 404.
- Couverture JaCoCo : 100 % des instructions et lignes de l'unique classe Java actuelle (ne couvre pas le JavaScript ou HTML).
- SonarCloud : Quality Gate validé, 100 % de couverture mesurée, zéro problème de code ouvert et 0 % de duplication lors de l'analyse vérifiée.
- Pipeline GitHub Actions no 12 réussi : compilation, tests, analyse de sécurité, test du conteneur et publication Docker Hub.
- Gitleaks : test de détection avec un secret fictif sur une branche de test, pipeline bloqué.
- Trivy : contrôle bloquant des vulnérabilités HIGH et CRITICAL dans l'image analysée.
- Conteneur applicatif exécuté avec un utilisateur non-root.
- Branche principale : pull request et contrôle CI/CD requis, protection contre la suppression et les force pushes configurée.
- Prometheus : détection d'une indisponibilité après 15 secondes de condition d'alerte ; transmission à Alertmanager observée. Deux tentatives de notification SMTP sans échec enregistré lors des essais (la réception effective doit être vérifiée dans Gmail).

### Simulation d'incident

Arrêter Spring Boot avec Ctrl+C tout en conservant les conteneurs de supervision actifs. Vérifier le passage de la cible Prometheus à DOWN et de l'alerte `SentinelOpsApplicationDown` à FIRING. Contrôler le tableau Grafana et la réception de la notification. Redémarrer Spring Boot avec `.\mvnw.cmd spring-boot:run`, puis vérifier le retour à la normale et la notification de résolution.

### Risque résiduel

CVE-2026-14686 : HdrHistogram 2.2.2, dépendance transitive de Micrometer, signalée avec un score CVSS de 1,9/10. SonarCloud n'indiquait pas de version corrective disponible au 8 décembre 2026. La conservation temporaire de la dépendance est justifiée par la faible criticité et les besoins de supervision. Ce risque n'est pas corrigé et doit être réévalué lors des mises à jour.

## Liens

- Dépôt : https://github.com/rouatbirayen9-cell/SentinelOps
- Pipeline : https://github.com/rouatbirayen9-cell/SentinelOps/actions
- SonarCloud : https://sonarcloud.io/project/overview?id=rouatbirayen9-cell_SentinelOps
- Docker Hub : https://hub.docker.com/r/rayen009/sentinelops

Projet académique — démonstration d'une démarche DevSecOps et de gestion des risques.
