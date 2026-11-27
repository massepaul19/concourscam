create table candidature_connue (
  numero_candidature varchar(20) primary key,
  concours_id uuid not null,
  filiere_id uuid not null
);
create table epreuve (
  id uuid primary key,
  concours_id uuid not null,
  intitule varchar(120) not null,
  coefficient numeric(4,2) not null,
  date_epreuve timestamptz not null
);
create table copie (
  id uuid primary key,
  epreuve_id uuid not null references epreuve(id),
  numero_candidature varchar(20) not null,
  numero_copie varchar(12) not null unique,
  statut varchar(20) not null,
  note_finale numeric(4,2),
  motif_arbitrage varchar(500),
  unique (epreuve_id, numero_candidature)
);
create table correction (
  id uuid primary key,
  copie_id uuid not null references copie(id),
  correcteur_id varchar(64) not null,
  note numeric(4,2) not null,
  saisie_le timestamptz not null,
  unique (copie_id, correcteur_id)
);
create table quota (
  id uuid primary key,
  concours_id uuid not null,
  filiere_id uuid not null,
  places integer not null,
  unique (concours_id, filiere_id)
);
create table deliberation (
  concours_id uuid primary key,
  statut varchar(20) not null,
  calcule_le timestamptz,
  cloturee_le timestamptz
);
create table resultat_candidat (
  id uuid primary key,
  concours_id uuid not null,
  filiere_id uuid not null,
  numero_candidature varchar(20) not null,
  moyenne numeric(4,2) not null,
  rang integer not null,
  decision varchar(20) not null,
  rang_liste_attente integer,
  unique (concours_id, numero_candidature)
);
