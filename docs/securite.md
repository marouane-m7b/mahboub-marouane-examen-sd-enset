# Proposition de sécurité

## Authentification et autorisation

- Utiliser Keycloak comme fournisseur OpenID Connect. L’application React utilise le flux Authorization Code avec PKCE. Un utilisateur s’authentifie auprès de Keycloak et présente son jeton d’accès au Gateway.
- Configurer le Gateway et les services métier en serveurs de ressources OAuth2. Vérifier la signature, l’émetteur, l’audience et l’expiration des JWT. Un jeton invalide entraîne une réponse 401.
- Limiter les accès selon le rôle et la propriété de la ressource. L’identifiant du client provient du sujet du jeton et est lié aux comptes et bénéficiaires en base. Appliquer ce filtre à chaque liste, lecture par identifiant et commande. Une opération hors périmètre retourne 403 ou 404 selon la politique de divulgation.
- Distinguer les droits `beneficiaires:lecture`, `beneficiaires:ecriture`, `virements:lecture`, `virements:creation` et `virements:validation`. Réserver l’exécution et le rejet à un opérateur habilité. Vérifier à nouveau le solde lors de l’exécution et utiliser une clé d’idempotence pour les tentatives répétées.

## Communications et données

- Terminer HTTPS à l’entrée et utiliser TLS mutuel entre les services, y compris pour gRPC vers Axon Server. Activer aussi l’authentification et les droits propres aux contextes Axon. Isoler les consoles et ports techniques sur le réseau interne.
- Donner au chatbot une identité de service et des droits limités aux outils MCP de lecture. Transmettre une identité client vérifiable aux services métier pour appliquer les mêmes filtres que sur l’API. Masquer les RIB et limiter les champs remontés au fournisseur du modèle. Garder Telegram réservé au POC ou relier chaque chat à un compte vérifié avec consentement explicite.
- Conserver les identifiants et clés dans un gestionnaire de secrets et les injecter à l’exécution. Chiffrer les bases, les sauvegardes et le magasin d’événements. Journaliser les décisions d’accès et les transitions de virement sans recopier les RIB, les clés ou les jetons.
- Limiter le débit des requêtes et tracer les opérations sensibles avec un identifiant de corrélation. Déclencher une alerte sur les refus répétés, les changements d’état inhabituels et les anomalies de connexion.

## Périmètre du POC

Le POC utilise des données fictives, du HTTP sur le poste de test, une projection H2 et une vérification de solde simulée. La console Eureka, la passerelle et la console Axon sont publiées uniquement sur la boucle locale par Compose. La proposition ci-dessus décrit les contrôles à intégrer avant une ouverture à des clients réels.
