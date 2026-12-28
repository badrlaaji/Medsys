# MedSys

Application web de gestion hospitalière : le patient prend rendez-vous en ligne, et chaque métier de l'hôpital (secrétaire, médecin, infirmier, aide-soignant, brancardier, chef de service, directeur, administrateur) a son propre espace.

[![Démo de MedSys](docs/demo/medsys-demo.gif)](docs/demo/medsys-demo.mp4)

**[Voir la démo complète en vidéo (5 min)](docs/demo/medsys-demo.mp4)** · l'aperçu ci-dessus en montre des extraits. Les patients sont inventés.

## Comprendre la démo

La vidéo suit Karim, un patient inventé dont le cœur s'emballe à l'effort, et montre qui intervient à chaque étape :

1. **Le patient** se connecte, choisit un cardiologue et réserve une heure libre, sans téléphoner à l'hôpital.
2. **La secrétaire** réserve pour ceux qui appellent. Tout arrive dans le même agenda, donc deux patients ne peuvent pas avoir la même heure.
3. **Le médecin** voit Karim dans sa liste, écrit la consultation, qui rejoint son dossier, puis confie un examen à l'infirmier.
4. **L'infirmier** reçoit la tâche, la démarre et la valide. Le médecin voit où elle en est.
5. **Le brancardier** conduit un patient d'un service à l'autre.
6. **La cheffe de service** compose le planning de la semaine de son équipe.
7. **La directrice** suit les chiffres de l'hôpital et génère un rapport PDF.

## Ce que fait chaque rôle

| Rôle | Dans l'application |
|---|---|
| Patient | Réserve un créneau (spécialité, médecin, horaire), annule, consulte son dossier et le télécharge en PDF, dépose des documents, s'inscrit en liste d'attente |
| Secrétaire | Gère l'agenda de son médecin : réserve pour un patient, annule, bloque des créneaux |
| Médecin | Voit ses rendez-vous, saisit les consultations, consulte les dossiers, confie des soins |
| Infirmier, aide-soignant | Reçoivent les tâches de soins ou d'hygiène, les démarrent et les valident |
| Brancardier | Prend en charge les transports de patients |
| Chef de service | Compose le planning de l'équipe, suit les statistiques et l'organigramme |
| Directeur | Suit l'activité de l'hôpital et génère les rapports PDF |
| Administrateur | Crée et gère les comptes du personnel |

## Architecture

| Dossier | Port | Rôle |
|---|---|---|
| `ms-auth` | 8082 | Comptes, connexion, jetons JWT |
| `ms-patient-personnel` | 8081 | Patients, dossiers médicaux, personnel, tâches, plannings, rapports |
| `appointment-service` | 8085 | Créneaux, rendez-vous, liste d'attente |
| `chatbot-service` | 8083 | Assistant du patient (Google Gemini, facultatif) |
| `medsys-web` | 5173 | Interface React, Vite et Tailwind |

Les services sont en Java 21 et Spring Boot 3, avec MySQL et RabbitMQ.

Le dépôt contient aussi `api-gateway`, `ms-notify`, `ms-personnel` (.NET), `ms-document-ai` (Python) et `medsys-mobile` (Expo). Ils ne sont pas branchés à l'interface web et ne servent pas pour la démo.

## Lancer le projet

Il faut Java 21, Maven, Node.js 18 ou plus, MySQL 8 sur le port **3307** (utilisateur `root` sans mot de passe) et RabbitMQ sur le port 5672. Les bases sont créées toutes seules au premier démarrage.

1. Lancer les quatre services, chacun dans son terminal (ou depuis IntelliJ) :

   ```bash
   cd ms-auth && mvn spring-boot:run
   cd ms-patient-personnel && mvn spring-boot:run
   cd appointment-service && mvn spring-boot:run
   cd chatbot-service && mvn spring-boot:run
   ```

2. Lancer l'interface :

   ```bash
   cd medsys-web
   npm ci
   npm run dev
   ```

3. Facultatif : remplir l'application avec des patients inventés, une seule fois et sur une base neuve.

   ```bash
   python3 outils/donnees_demo.py
   ```

4. Ouvrir http://localhost:5173. Après le script, attendre une minute avant de se connecter : la connexion est limitée à cinq essais par minute.

### Comptes de démonstration

Le mot de passe est `Admin1234!` pour tous.

| Espace patient | Espace personnel |
|---|---|
| `patient@medsys.ma`, `patient2@medsys.ma` | `admin@medsys.ma`, `directeur@medsys.ma`, `chef@medsys.ma`, `medecin@medsys.ma`, `medecin2@medsys.ma`, `secretaire@medsys.ma`, `infirmier@medsys.ma`, `aidesoignant@medsys.ma`, `brancardier@medsys.ma` |

### Réglages

Les réglages passent par des variables d'environnement, listées dans [`.env.example`](.env.example). Ce fichier sert de modèle, il n'est pas lu automatiquement. Les plus utiles :

- `DB_USERNAME`, `DB_PASSWORD`, `DB_AUTH_URL`, `DB_PATIENT_URL`, `DB_APPOINTMENT_URL` : la base de données
- `JWT_SECRET` : la clé des jetons, identique pour les quatre services
- `GEMINI_API_KEY` : active l'assistant ; sans clé, il répond qu'il n'est pas configuré
- `SMTP_USERNAME`, `SMTP_PASSWORD` : l'envoi des e-mails de mot de passe oublié

## Tests

```bash
cd ms-auth && mvn test
cd ms-patient-personnel && mvn test
cd appointment-service && mvn test
cd chatbot-service && mvn test
```

## Limites connues

- C'est un projet d'études : ne pas y mettre de vraies données de patients.
- Les adresses `/api/internal/**`, utilisées entre services, ne demandent pas de connexion. Elles ne doivent pas être accessibles de l'extérieur.
- Un médecin créé par l'administrateur n'a pas encore de créneaux : aucun écran ne permet de les ouvrir.
- Le rapport mensuel donne les chiffres globaux, pas ceux du seul mois choisi.
- La barre de recherche en haut de page n'est pas encore active.

## Équipe

Projet réalisé en équipe. Dépôt d'origine : [douaedr/medsys](https://github.com/douaedr/medsys).
