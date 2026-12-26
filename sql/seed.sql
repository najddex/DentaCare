-- =====================================================================
--  DentaCare - données initiales (à exécuter APRÈS schema.sql)
--  Exécution :  mysql -u root -p dentacare < sql/seed.sql
--  Le script peut être relancé sans créer de doublons.
-- =====================================================================

USE dentacare;

-- Comptes de démonstration (mots de passe hachés avec BCrypt) :
--   admin             / Admin@123       (Administrateur)
--   dr.karim          / Dentiste@123    (Dentiste)
--   secretaire.nadia  / Secretaire@123  (Secrétaire)
-- À CHANGER avant toute utilisation réelle.
INSERT IGNORE INTO utilisateur (login, password_hash, nom_complet, role, actif) VALUES
    ('admin', '$2a$12$8u4GTLLXnmH2gAn3pnX1pOM6vSgIxoUn3hJzhiKKx05b6CF1kw1Dy', 'Administrateur du cabinet', 'ADMIN', TRUE),
    ('dr.karim', '$2a$12$Hu72mRliReRfzGjBxDz0ouAVgu41f1VNjAtZ1/pNvSyAUzKG45nvm', 'Dr Karim Benjelloun', 'DENTISTE', TRUE),
    ('secretaire.nadia', '$2a$12$TEhwVfq16LIxdxWFYZZANehRV0yI5pYY2n5n/VW45H2PlrFaZDzNe', 'Nadia El Idrissi', 'SECRETAIRE', TRUE);

-- Catalogue d'actes (tarifs en MAD, modifiables par l'administrateur)
INSERT IGNORE INTO acte (libelle, prix) VALUES
    ('Consultation', 200.00),
    ('Contrôle', 150.00),
    ('Détartrage', 400.00),
    ('Obturation (plombage)', 400.00),
    ('Dévitalisation (1 canal)', 700.00),
    ('Extraction simple', 300.00),
    ('Extraction dent de sagesse', 800.00),
    ('Couronne céramique', 2500.00),
    ('Blanchiment', 1800.00);

-- Patients de démonstration (les numéros de dossier suivent la convention DOS-000001)
INSERT IGNORE INTO patient (numero_dossier, nom, prenom, date_naissance, telephone, email, adresse, antecedents, archive, date_creation) VALUES
    ('DOS-000001', 'Alaoui', 'Youssef', '1990-04-12', '0661234567', 'youssef.alaoui@example.com', 'Casablanca', 'Aucun', FALSE, CURRENT_DATE),
    ('DOS-000002', 'Bennani', 'Salma', '1985-09-30', '0662345678', 'salma.bennani@example.com', 'Rabat', 'Allergie à la pénicilline', FALSE, CURRENT_DATE),
    ('DOS-000003', 'Chraibi', 'Omar', '2001-01-21', '0663456789', NULL, 'Marrakech', NULL, FALSE, CURRENT_DATE);

-- =====================================================================
--  Données de démonstration (activité des 5 derniers mois)
--  Chargées une seule fois, au premier lancement, pour que les écrans
--  Accueil et Statistiques aient des chiffres à calculer.
--  Tout est relatif à la date du jour (CURRENT_DATE).
-- =====================================================================

-- Dates d'arrivée des patients : réparties dans le temps (« nouveaux patients » par mois)
UPDATE patient SET date_creation = DATE_SUB(CURRENT_DATE, INTERVAL 5 MONTH) WHERE numero_dossier = 'DOS-000001';
UPDATE patient SET date_creation = DATE_SUB(CURRENT_DATE, INTERVAL 4 MONTH) WHERE numero_dossier = 'DOS-000002';
UPDATE patient SET date_creation = DATE_SUB(CURRENT_DATE, INTERVAL 3 MONTH) WHERE numero_dossier = 'DOS-000003';

-- Factures : 4 payées, 1 partielle, 1 impayée (numéros FAC-%06d comme dans l'application)
INSERT IGNORE INTO facture (numero, patient_id, `date`, statut) VALUES
    ('FAC-000001', (SELECT id FROM patient WHERE numero_dossier = 'DOS-000001'), DATE_SUB(CURRENT_DATE, INTERVAL 5 MONTH), 'PAYEE'),
    ('FAC-000002', (SELECT id FROM patient WHERE numero_dossier = 'DOS-000002'), DATE_SUB(CURRENT_DATE, INTERVAL 4 MONTH), 'PAYEE'),
    ('FAC-000003', (SELECT id FROM patient WHERE numero_dossier = 'DOS-000003'), DATE_SUB(CURRENT_DATE, INTERVAL 3 MONTH), 'PAYEE'),
    ('FAC-000004', (SELECT id FROM patient WHERE numero_dossier = 'DOS-000001'), DATE_SUB(CURRENT_DATE, INTERVAL 2 MONTH), 'PAYEE'),
    ('FAC-000005', (SELECT id FROM patient WHERE numero_dossier = 'DOS-000002'), DATE_SUB(CURRENT_DATE, INTERVAL 1 MONTH), 'PARTIELLE'),
    ('FAC-000006', (SELECT id FROM patient WHERE numero_dossier = 'DOS-000003'), CURRENT_DATE, 'IMPAYEE');

-- Lignes de facture : prix copié du catalogue (RG6)
INSERT INTO ligne_facture (facture_id, acte_id, quantite, prix_unitaire)
SELECT f.id, a.id, v.q, a.prix
FROM (SELECT 'FAC-000001' n, 'Détartrage' l, 1 q UNION ALL SELECT 'FAC-000001', 'Consultation', 1
      UNION ALL SELECT 'FAC-000002', 'Obturation (plombage)', 2
      UNION ALL SELECT 'FAC-000003', 'Couronne céramique', 1
      UNION ALL SELECT 'FAC-000004', 'Dévitalisation (1 canal)', 1 UNION ALL SELECT 'FAC-000004', 'Contrôle', 1
      UNION ALL SELECT 'FAC-000005', 'Blanchiment', 1
      UNION ALL SELECT 'FAC-000006', 'Détartrage', 1 UNION ALL SELECT 'FAC-000006', 'Consultation', 1) v
JOIN facture f ON f.numero = v.n
JOIN acte a ON a.libelle = v.l;

-- Actes réalisés correspondants (déjà facturés)
INSERT INTO acte_realise (patient_id, acte_id, dentiste_id, rdv_id, `date`, quantite, prix_unitaire, facture_id)
SELECT f.patient_id, l.acte_id, (SELECT id FROM utilisateur WHERE login = 'dr.karim'), NULL, f.`date`,
       l.quantite, l.prix_unitaire, f.id
FROM ligne_facture l JOIN facture f ON f.id = l.facture_id
WHERE f.numero IN ('FAC-000001', 'FAC-000002', 'FAC-000003', 'FAC-000004', 'FAC-000005', 'FAC-000006');

-- Paiements : le total payé de chaque facture correspond à son statut
INSERT INTO paiement (facture_id, `date`, montant, mode)
SELECT f.id, DATE_SUB(CURRENT_DATE, INTERVAL v.m MONTH), v.montant, v.mode
FROM (SELECT 'FAC-000001' n, 5 m, 600.00 montant, 'ESPECES' mode
      UNION ALL SELECT 'FAC-000002', 4, 800.00, 'CARTE'
      UNION ALL SELECT 'FAC-000003', 3, 1500.00, 'VIREMENT'
      UNION ALL SELECT 'FAC-000003', 2, 1000.00, 'CHEQUE'
      UNION ALL SELECT 'FAC-000004', 2, 850.00, 'CARTE'
      UNION ALL SELECT 'FAC-000005', 1, 1000.00, 'ESPECES') v
JOIN facture f ON f.numero = v.n;

-- Rendez-vous : passés (terminés, un annulé, un absent) et à venir
INSERT INTO rendez_vous (patient_id, dentiste_id, date_heure, duree_minutes, motif, statut)
SELECT p.id, (SELECT id FROM utilisateur WHERE login = 'dr.karim'),
       TIMESTAMP(DATE_SUB(CURRENT_DATE, INTERVAL v.j DAY), v.h), v.d, v.motif, v.statut
FROM (SELECT 'DOS-000001' n, 150 j, '09:00:00' h, 30 d, 'Détartrage' motif, 'TERMINE' statut
      UNION ALL SELECT 'DOS-000002', 120, '10:00:00', 60, 'Obturation', 'TERMINE'
      UNION ALL SELECT 'DOS-000003', 90, '11:00:00', 60, 'Couronne', 'TERMINE'
      UNION ALL SELECT 'DOS-000001', 60, '09:30:00', 60, 'Dévitalisation', 'TERMINE'
      UNION ALL SELECT 'DOS-000002', 30, '14:00:00', 60, 'Blanchiment', 'TERMINE'
      UNION ALL SELECT 'DOS-000003', 20, '15:00:00', 30, 'Contrôle', 'ANNULE'
      UNION ALL SELECT 'DOS-000001', 10, '16:00:00', 30, 'Contrôle', 'ABSENT'
      UNION ALL SELECT 'DOS-000003', 0, '10:00:00', 30, 'Détartrage', 'CONFIRME'
      UNION ALL SELECT 'DOS-000002', -1, '09:00:00', 30, 'Consultation', 'PLANIFIE'
      UNION ALL SELECT 'DOS-000001', -3, '11:30:00', 60, 'Soin carie', 'PLANIFIE') v
JOIN patient p ON p.numero_dossier = v.n;
