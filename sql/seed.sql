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
