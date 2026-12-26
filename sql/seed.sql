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
