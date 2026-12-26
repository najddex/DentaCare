-- =====================================================================
--  DentaCare - schéma de la base de données (MySQL 8)
--  Exécution :  mysql -u root -p < sql/schema.sql
--  Conforme au modèle de données du document de conception (§ 6).
-- =====================================================================

CREATE DATABASE IF NOT EXISTS dentacare
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE dentacare;

-- ---------------------------------------------------------------------
--  Module Auth
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS utilisateur (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    login         VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,          -- BCrypt (jamais de mot de passe en clair)
    nom_complet   VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    actif         BOOLEAN      NOT NULL DEFAULT TRUE,
    derniere_connexion DATETIME NULL,              -- affichée dans le profil et le tableau de bord admin
    code_secours_hash  VARCHAR(100) NULL,          -- code de secours à usage unique (BCrypt)
    PRIMARY KEY (id),
    CONSTRAINT uq_utilisateur_login UNIQUE (login),
    CONSTRAINT ck_utilisateur_role CHECK (role IN ('ADMIN', 'DENTISTE', 'SECRETAIRE'))
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
--  Module Patient
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS patient (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    numero_dossier VARCHAR(20)  NOT NULL,
    nom            VARCHAR(80)  NOT NULL,
    prenom         VARCHAR(80)  NOT NULL,
    date_naissance DATE         NOT NULL,
    telephone      VARCHAR(20),
    email          VARCHAR(120),
    adresse        VARCHAR(255),
    antecedents    TEXT,
    archive        BOOLEAN      NOT NULL DEFAULT FALSE,   -- archivage logique (RG3)
    date_creation  DATE,
    PRIMARY KEY (id),
    CONSTRAINT uq_patient_numero_dossier UNIQUE (numero_dossier),
    INDEX idx_patient_nom (nom),
    INDEX idx_patient_telephone (telephone)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
--  Module Agenda / RDV
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS rendez_vous (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    patient_id    BIGINT       NOT NULL,
    dentiste_id   BIGINT       NOT NULL,
    date_heure    DATETIME     NOT NULL,
    duree_minutes INT          NOT NULL,
    motif         VARCHAR(255),
    statut        VARCHAR(10)  NOT NULL DEFAULT 'PLANIFIE',
    PRIMARY KEY (id),
    CONSTRAINT fk_rdv_patient  FOREIGN KEY (patient_id)  REFERENCES patient (id),
    CONSTRAINT fk_rdv_dentiste FOREIGN KEY (dentiste_id) REFERENCES utilisateur (id),
    CONSTRAINT ck_rdv_duree  CHECK (duree_minutes > 0),
    CONSTRAINT ck_rdv_statut CHECK (statut IN ('PLANIFIE', 'CONFIRME', 'TERMINE', 'ANNULE', 'ABSENT')),
    INDEX idx_rdv_dentiste_date (dentiste_id, date_heure)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
--  Module Finance
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS acte (
    id      BIGINT         NOT NULL AUTO_INCREMENT,
    libelle VARCHAR(120)   NOT NULL,
    prix    DECIMAL(10, 2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_acte_libelle UNIQUE (libelle),
    CONSTRAINT ck_acte_prix CHECK (prix >= 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS facture (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    numero     VARCHAR(20) NOT NULL,
    patient_id BIGINT      NOT NULL,
    `date`     DATE        NOT NULL,
    statut     VARCHAR(10) NOT NULL DEFAULT 'IMPAYEE',
    PRIMARY KEY (id),
    CONSTRAINT uq_facture_numero UNIQUE (numero),
    CONSTRAINT fk_facture_patient FOREIGN KEY (patient_id) REFERENCES patient (id),
    CONSTRAINT ck_facture_statut CHECK (statut IN ('IMPAYEE', 'PARTIELLE', 'PAYEE'))
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS ligne_facture (
    id            BIGINT         NOT NULL AUTO_INCREMENT,
    facture_id    BIGINT         NOT NULL,
    acte_id       BIGINT         NOT NULL,
    quantite      INT            NOT NULL,
    prix_unitaire DECIMAL(10, 2) NOT NULL,        -- prix figé au moment de la facturation (RG6)
    PRIMARY KEY (id),
    CONSTRAINT fk_ligne_facture FOREIGN KEY (facture_id) REFERENCES facture (id),
    CONSTRAINT fk_ligne_acte    FOREIGN KEY (acte_id)    REFERENCES acte (id),
    CONSTRAINT ck_ligne_quantite CHECK (quantite > 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS paiement (
    id         BIGINT         NOT NULL AUTO_INCREMENT,
    facture_id BIGINT         NOT NULL,
    `date`     DATE           NOT NULL,
    montant    DECIMAL(10, 2) NOT NULL,
    mode       VARCHAR(10)    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_paiement_facture FOREIGN KEY (facture_id) REFERENCES facture (id),
    CONSTRAINT ck_paiement_montant CHECK (montant > 0),
    CONSTRAINT ck_paiement_mode CHECK (mode IN ('ESPECES', 'CARTE', 'CHEQUE', 'VIREMENT'))
) ENGINE = InnoDB;

-- Actes réalisés par le dentiste (FIN-2) : base de la facturation
CREATE TABLE IF NOT EXISTS acte_realise (
    id            BIGINT         NOT NULL AUTO_INCREMENT,
    patient_id    BIGINT         NOT NULL,
    acte_id       BIGINT         NOT NULL,
    dentiste_id   BIGINT         NOT NULL,
    rdv_id        BIGINT         NULL,
    `date`        DATE           NOT NULL,
    quantite      INT            NOT NULL,
    prix_unitaire DECIMAL(10, 2) NOT NULL,        -- copié du catalogue (RG6)
    facture_id    BIGINT         NULL,            -- NULL tant que l'acte n'est pas facturé
    PRIMARY KEY (id),
    CONSTRAINT fk_ar_patient  FOREIGN KEY (patient_id)  REFERENCES patient (id),
    CONSTRAINT fk_ar_acte     FOREIGN KEY (acte_id)     REFERENCES acte (id),
    CONSTRAINT fk_ar_dentiste FOREIGN KEY (dentiste_id) REFERENCES utilisateur (id),
    CONSTRAINT fk_ar_facture  FOREIGN KEY (facture_id)  REFERENCES facture (id),
    CONSTRAINT ck_ar_quantite CHECK (quantite > 0),
    INDEX idx_ar_patient (patient_id)
) ENGINE = InnoDB;

-- Odontogramme : état des dents par patient (numérotation FDI)
CREATE TABLE IF NOT EXISTS etat_dent (
    patient_id  BIGINT      NOT NULL,
    dent        INT         NOT NULL,
    etat        VARCHAR(20) NOT NULL,
    note        VARCHAR(500),
    poche       INT         NOT NULL DEFAULT 0,
    traitement  VARCHAR(40),
    dentiste_id BIGINT,
    maj         DATETIME,
    PRIMARY KEY (patient_id, dent),
    FOREIGN KEY (patient_id) REFERENCES patient (id)
) ENGINE = InnoDB;
