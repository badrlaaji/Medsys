#!/usr/bin/env python3
"""Remplit MedSys avec des données de démonstration (patients entièrement inventés).

Les quatre services doivent tourner. À lancer une seule fois, sur une base neuve :
    python3 outils/donnees_demo.py
"""
import json
import urllib.error
import urllib.request
from datetime import date, timedelta

AUTH, PATIENT, RDV = "http://localhost:8082", "http://localhost:8081", "http://localhost:8085"
MOT_DE_PASSE = "Admin1234!"
jetons = {}


def appel(methode, url, corps=None, compte=None, entetes=None):
    h = {"Content-Type": "application/json", **(entetes or {})}
    if compte:
        h["Authorization"] = "Bearer " + jeton(compte)
    requete = urllib.request.Request(
        url, method=methode, headers=h, data=json.dumps(corps).encode() if corps is not None else None)
    try:
        with urllib.request.urlopen(requete) as r:
            texte = r.read()
            return json.loads(texte) if texte else None
    except urllib.error.HTTPError as e:
        raise SystemExit(f"{methode} {url} -> {e.code} : {e.read().decode()[:300]}")


def jeton(compte):
    if compte not in jetons:
        r = appel("POST", AUTH + "/api/v1/auth/login",
                  {"email": f"{compte}@medsys.ma", "password": MOT_DE_PASSE})
        jetons[compte] = r["token"]
    return jetons[compte]


PATIENTS = [
    # nom, prénom, CIN, naissance, sexe, groupe, ville, antécédent
    ("Tazi", "Mehdi", "DEMO101", "1962-03-08", "MASCULIN", "O_POSITIF", "Oujda", "Hypertension artérielle"),
    ("Ouali", "Salma", "DEMO102", "1995-07-21", "FEMININ", "A_POSITIF", "Berkane", "Asthme"),
    ("Idrissi", "Rachid", "DEMO103", "1971-12-02", "MASCULIN", "B_POSITIF", "Nador", "Diabète de type 2"),
    ("Chaoui", "Imane", "DEMO104", "1984-05-17", "FEMININ", "AB_POSITIF", "Oujda", None),
    ("Mansouri", "Hamza", "DEMO105", "2001-09-30", "MASCULIN", "O_NEGATIF", "Taourirt", None),
    ("Rahmouni", "Latifa", "DEMO106", "1956-01-25", "FEMININ", "A_NEGATIF", "Oujda", "Insuffisance cardiaque"),
]

CONSULTATIONS = [
    # compte, CIN, motif, diagnostic, traitement, poids, taille, systolique, diastolique, température
    ("medecin", "PAT001", "Palpitations à l'effort", "Tachycardie sinusale bénigne", "Repos, contrôle dans 3 mois", 78, 178, 128, 82, 36.8),
    ("medecin", "DEMO101", "Suivi de tension", "Hypertension stabilisée", "Poursuite du traitement", 84, 172, 135, 85, 36.6),
    ("medecin", "DEMO106", "Essoufflement", "Insuffisance cardiaque légère", "Diurétique, régime sans sel", 69, 160, 142, 88, 36.9),
    ("medecin2", "DEMO102", "Toux persistante", "Bronchite", "Repos et hydratation", 58, 165, 118, 74, 37.9),
    ("medecin2", "DEMO103", "Contrôle du diabète", "Glycémie équilibrée", "Poursuite du régime", 91, 180, 126, 80, 36.7),
]


def main():
    ids = {p["cin"]: p["id"] for p in
           appel("GET", PATIENT + "/api/v1/patients?size=100", compte="medecin")["content"]}
    if "DEMO101" in ids:
        raise SystemExit("Les données de démonstration sont déjà en place.")

    for i, (nom, prenom, cin, naissance, sexe, groupe, ville, antecedent) in enumerate(PATIENTS):
        p = appel("POST", PATIENT + "/api/v1/patients", {
            "nom": nom, "prenom": prenom, "cin": cin, "dateNaissance": naissance, "sexe": sexe,
            "groupeSanguin": groupe, "ville": ville, "telephone": f"06000001{i:02d}",
            "email": f"{prenom}.{nom}@example.com".lower(),
            "antecedents": [{"type": "MEDICAL", "description": antecedent, "actif": True}] if antecedent else [],
        }, "medecin")
        ids[cin] = p["id"]

    for compte, cin, motif, diag, trait, poids, taille, sys_, dia, temp in CONSULTATIONS:
        appel("POST", PATIENT + "/api/v1/medecin/me/consultations", {
            "patientId": ids[cin], "motif": motif, "diagnostic": diag, "traitement": trait, "poids": poids,
            "taille": taille, "tensionSystolique": sys_, "tensionDiastolique": dia, "temperature": temp}, compte)

    # Emplois du temps de la semaine, posés par la cheffe de service
    semaine = ["LUNDI", "MARDI", "MERCREDI", "JEUDI", "VENDREDI"]
    creneaux = [(1, j, "09:00", "12:00", "CONSULTATION", "Salle 12") for j in semaine]
    creneaux += [(1, "MARDI", "14:00", "17:00", "GARDE", "Cardiologie"), (4, "LUNDI", "08:00", "16:00", "AUTRE", "Accueil"),
                 (2, "MERCREDI", "14:00", "16:00", "REUNION", "Salle B")]
    creneaux += [(5, j, "08:00", "16:00", "GARDE", "Cardiologie") for j in semaine[:4]]
    creneaux += [(6, j, "08:00", "14:00", "GARDE", "Cardiologie") for j in semaine[1:]]
    creneaux += [(7, j, "09:00", "17:00", "GARDE", "Transport") for j in semaine[:3]]
    for personnel, jour, debut, fin, activite, salle in creneaux:
        appel("POST", PATIENT + "/api/chef/edt", {
            "personnelId": personnel, "serviceId": "CARDIO", "jourSemaine": jour, "heureDebut": debut,
            "heureFin": fin, "activite": activite, "salle": salle}, "chef", {"X-Chef-Id": "3"})

    # Rendez-vous pris par le secrétariat sur les créneaux libres du Dr. Dupont
    medecin = appel("GET", RDV + "/api/services/doctors/assigned", compte="secretaire")["id"]
    lundi = date.today() - timedelta(days=date.today().weekday())
    libres = [s for n in range(3)
              for s in appel("GET", f"{RDV}/api/slots/doctor/{medecin}/week?weekStart={lundi + timedelta(weeks=n)}")
              if s["status"] == "Available"]
    for (nom, prenom, *_), slot, motif in zip(
            PATIENTS, libres[1::4], ["Contrôle de tension", "Avis cardiologique", "Bilan annuel", "Électrocardiogramme"]):
        appel("POST", RDV + "/api/appointments", {
            "timeSlotId": slot["id"], "reason": motif, "patientName": f"{prenom} {nom}",
            "patientEmail": f"{prenom}.{nom}@example.com".lower()}, "secretaire")

    # Soins, hygiène et transport
    appel("POST", PATIENT + "/api/taches-soin", {
        "titre": "Électrocardiogramme de contrôle", "description": "Avant la visite de 11 h", "priorite": "HAUTE",
        "medecinId": 1, "infirmierId": 5, "patientId": ids["DEMO106"]}, "medecin")
    appel("POST", PATIENT + "/api/taches-soin", {
        "titre": "Prise de tension", "description": "Matin et soir pendant 3 jours", "priorite": "MOYENNE",
        "medecinId": 1, "infirmierId": 5, "patientId": ids["DEMO101"]}, "medecin")
    appel("POST", PATIENT + "/api/taches-hygiene", {
        "titre": "Aide au repas", "description": "Régime sans sel", "categorie": "Repas",
        "infirmierId": 5, "aideSoignantId": 6, "patientId": ids["DEMO106"]}, "infirmier")
    appel("POST", PATIENT + "/api/transport", {
        "patientId": ids["DEMO101"], "patientNom": "Tazi", "patientPrenom": "Mehdi", "infirmierId": 5,
        "serviceDepart": "Cardiologie", "serviceArrivee": "Radiologie", "motif": "Radio du thorax",
        "urgence": False, "notes": ""}, "infirmier")
    print(f"{len(PATIENTS)} patients, {len(CONSULTATIONS)} consultations, {len(creneaux)} créneaux de planning, "
          "4 rendez-vous, 3 tâches et 1 transport créés.\n"
          "Attendez une minute avant de vous connecter : ms-auth limite à 5 connexions par minute.")


if __name__ == "__main__":
    main()
