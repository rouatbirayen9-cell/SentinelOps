#Construire l'image Docker.
# Utiliser une image de base avec Java 21
FROM eclipse-temurin:21-jre-jammy

# Définir le dossier de travail dans le conteneur
WORKDIR /app

# Créer un utilisateur avec des permissions limitées
RUN groupadd --system sentinelops && \
    useradd --system --gid sentinelops sentinelops

# Copier l'application Java compilée dans le conteneur
COPY target/*.jar app.jar

# Exécuter l'application sans les droits administrateur (root)
USER sentinelops

# Indiquer le port utilisé par notre application
EXPOSE 8080

# Démarrer automatiquement l'application Java
ENTRYPOINT ["java", "-jar", "app.jar"]