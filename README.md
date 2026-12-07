# Examen Systèmes Distribués Agentiques

## Diagramme de classes

![Diagramme de classes UML du POC bancaire](docs/diagramme-classes.png)

## Architecture

![Architecture des services et des flux](docs/architecture.png)

Les services bénéficiaires et virements utilisent CQRS et Event Sourcing avec Axon Server. Les projections H2 alimentent les lectures REST et les outils MCP du chatbot. React accède aux API par la passerelle, qui résout les services avec Eureka. Config Server fournit les routes et les paramètres communs.

## Lancer l’application

Prérequis : Java 21, Node.js 24, Docker et Docker Compose. Depuis la racine du projet :

```bash
./mvnw verify
(cd frontend && npm ci && npm run build)
docker compose up --build -d
```

- Application web sur [localhost:3000](http://localhost:3000/).
- API Gateway sur [localhost:8080](http://localhost:8080/actuator/health).
- Eureka sur [localhost:8761](http://localhost:8761/).
- Axon Server sur [localhost:8024](http://localhost:8024/).

Le démarrage attend que l’état d’Axon soit sain. Les ports exposés se configurent avec `WEB_PORT`, `GATEWAY_PORT`, `DISCOVERY_PORT` et `AXON_DASHBOARD_PORT`. Le chatbot fonctionne avec des réponses de consultation locales ou avec un modèle configuré par `CHAT_MODEL_URL`, `CHAT_MODEL_NAME` et `CHAT_MODEL_KEY`. Le pont Telegram s’active avec `TELEGRAM_BOT_TOKEN` et `TELEGRAM_ALLOWED_CHAT_ID`. Renseigner ces variables dans le fichier local `.env`, ignoré par Git.

```bash
docker compose ps
python3 scripts/smoke.py
docker compose down
```

Le test intégré crée des données fictives et vérifie la création d’un bénéficiaire, la création et l’exécution d’un virement, puis la consultation par le chatbot. GitHub Actions compile, teste et déploie une pile Compose éphémère pour exécuter ce même scénario.

## Rapport et captures

Le [rapport PDF](rapport/Rapport-Mahboub-Marouane.pdf) commence par l’architecture et le diagramme de classes. Sa source se trouve dans [rapport.tex](rapport/rapport.tex).

```bash
./rapport/compile.sh
```

Déposer les captures numérotées dans `rapport/figures/`, puis relancer la compilation. Le mode `./rapport/compile.sh --watch` reconstruit le PDF à chaque modification. La [proposition de sécurité](docs/securite.md) décrit les contrôles envisagés pour un déploiement réel.

### Résultats des tests

| Capture | Résultat |
|---|---|
| [01 — Tests Axon du service bénéficiaires](rapport/figures/01_Tests%20Axon%20du%20service%20b%C3%A9n%C3%A9ficiaires.png) | Maven confirme deux tests réussis, sans échec ni erreur. |
| [02 — Création API du bénéficiaire](rapport/figures/02_Cr%C3%A9ation%20API%20du%20b%C3%A9n%C3%A9ficiaire.png) | La passerelle retourne HTTP 202 et l’identifiant de Nour El Idrissi. |
| [03 — Lecture API du bénéficiaire](rapport/figures/03_Lecture%20API%20du%20b%C3%A9n%C3%A9ficiaire.png) | HTTP 200 confirme que la projection contient Nour El Idrissi. |
| [04 — RIB invalide refusé par API](rapport/figures/04_RIB%20invalide%20refus%C3%A9%20par%20API.png) | HTTP 400 pour le RIB à trois chiffres transmis par Postman. |
| [05 — Tests Axon du service virements](rapport/figures/05_Tests%20Axon%20du%20service%20virements.png) | Maven confirme sept tests réussis, sans échec ni erreur. |
| [06 — Création API du virement](rapport/figures/06_Cr%C3%A9ation%20API%20du%20virement.png) | HTTP 202 et identifiant renvoyé pour le virement de 525 DH. |
| [09 — Transition interdite après exécution](rapport/figures/09_Transition%20interdite%20apr%C3%A8s%20ex%C3%A9cution.png) | HTTP 400 confirme que le virement exécuté ne peut plus être rejeté. |
| [10 — Telegram](rapport/figures/10_R%C3%A9ponse%20du%20chatbot%20dans%20Telegram.png) | Le chatbot répond à une demande de comptage dans le canal Telegram après consultation des deux projections. |
| [10b — Consultations et total dans Telegram](rapport/figures/10b_Consultations%20et%20total%20des%20virements%20dans%20Telegram.png) | Le bot liste les bénéficiaires, filtre les virements par statut et calcule un total de 1 275 MAD. |
| [11 — Découverte d’un outil MCP en lecture seule](rapport/figures/11_D%C3%A9couverte%20d%27un%20outil%20MCP%20en%20lecture%20seule.png) | La réponse JSON-RPC à tools/list indique readOnlyHint à true. |
| [12 — Consultation des deux projections par le chatbot](rapport/figures/12_Consultation%20des%20deux%20projections%20par%20le%20chatbot.png) | HTTP 200 et réponse indiquant sept bénéficiaires et trois virements. |
| [13 — Quatre applications enregistrées dans Eureka](rapport/figures/13_Quatre%20applications%20enregistr%C3%A9es%20dans%20Eureka.png) | Les services bénéficiaires, virements, chatbot et passerelle sont tous UP. |
| [14 — Routage centralisé dans Config Server](rapport/figures/14_Routage%20centralis%C3%A9%20dans%20Config%20Server.png) | HTTP 200 avec les trois routes lb:// vers les services applicatifs. |
| [15 — Services métier connectés au contexte Axon](rapport/figures/15_Services%20m%C3%A9tier%20connect%C3%A9s%20au%20contexte%20Axon.png) | Les deux applications métier apparaissent connectées au contexte default. |
| [15b — Contrôle de santé du Gateway](rapport/figures/15b_Contr%C3%B4le%20de%20sant%C3%A9%20du%20Gateway.png) | La réponse HTTP 200 indique que la passerelle est UP. |
| [16 — Déploiement Compose et test de bout en bout](rapport/figures/16_D%C3%A9ploiement%20Compose%20et%20test%20de%20bout%20en%20bout.png) | Les huit conteneurs sont actifs, Axon est sain et le scénario intégré réussit. |
| [16b — Conteneurs Docker actifs](rapport/figures/16b_Conteneurs%20Docker%20en%20cours%20d%27ex%C3%A9cution.png) | La commande docker ps affiche les huit conteneurs de la pile de test et les ports publiés. |
| [17 — Liste initiale des bénéficiaires](rapport/figures/17_Liste%20initiale%20des%20b%C3%A9n%C3%A9ficiaires.png) | La projection affiche les cinq bénéficiaires fictifs. |
| [18 — RIB trop court refusé par le formulaire](rapport/figures/18_RIB%20trop%20court%20refus%C3%A9%20par%20le%20formulaire.png) | Le navigateur bloque la soumission du RIB à trois chiffres. |
| [19 — Création d'un bénéficiaire valide](rapport/figures/19_Cr%C3%A9ation%20d%27un%20b%C3%A9n%C3%A9ficiaire%20valide.png) | Le formulaire confirme la création et la liste passe de cinq à six bénéficiaires. |
| [20 — Virement de 300 DH en attente](rapport/figures/20_Virement%20de%20300%20DH%20en%20attente.png) | Après création, le virement vers Salma El Mansouri apparaît en attente. |
| [21 — Virement de 300 DH exécuté](rapport/figures/21_Virement%20de%20300%20DH%20ex%C3%A9cut%C3%A9.png) | La projection affiche le même virement au statut Exécuté. |
| [22 — Montant de 99 DH refusé](rapport/figures/22_Montant%20de%2099%20DH%20refus%C3%A9.png) | Le formulaire indique un minimum de 100,01 DH. |
| [23 — Solde insuffisant pour 10 001 DH](rapport/figures/23_Solde%20insuffisant%20pour%2010%20001%20DH.png) | Le service refuse un montant supérieur au solde simulé de 10 000 DH. |
| [24 — Virement de 450 DH rejeté](rapport/figures/24_Virement%20de%20450%20DH%20rejet%C3%A9.png) | La liste affiche le virement vers Yassine Berrada au statut Rejeté. |
