# Projektni zadatak: SVT i KVT

Student: SR 41/2023

---

# SitApp

WhatsApp-slična aplikacija za razmenu poruka — projekat KVT/SVT 2026.

## Trenutni obuhvat: ocena 6 + 7

| ID | Funkcionalnost |
|----|----------------|
| K1 | Registracija korisnika (admin odobrava) |
| K2 | Prijava / odjava |
| K3 | Pretraga korisnika, pokretanje razgovora |
| K4* | Tekstualne poruke (osnovno — slanje/primanje) |
| K5 | Statusi isporuke (poslato / isporučeno / pročitano) |
| K6 | Lista razgovora, nepročitane poruke |
| K9 | Promena lozinke + email |
| A1 | Admin: odobravanje registracije + email |
| A2 | Admin: blokiranje korisnika |

*\*Reply, forward i emoji reakcije — ocena 8 (kasnije).*

Real-time: **polling** (WebSocket dolazi u oceni 10).

## Struktura projekta

```
├── backend/          Spring Boot (Java 17)
├── frontend/         Angular 17+
├── docs/             UML dijagrami
├── docker-compose.yml   PostgreSQL + MailHog
└── ProjekatKVT2026.pdf
```

## Brzi start

### 1. Infrastruktura (baza + email)

```bash
docker compose up -d
```

| Servis | URL / port |
|--------|------------|
| PostgreSQL | `localhost:5432` (db/user/pass: `sitapp`) |
| MailHog UI | http://localhost:8025 |

### 2. Backend

Potrebna je **Java 17**.

```bash
cd backend
./mvnw spring-boot:run
```

| Endpoint | URL |
|----------|-----|
| Health check | http://localhost:8080/api/health |

Provera:

```bash
curl http://localhost:8080/api/health
```

Očekivani odgovor:

```json
{"status":"UP","service":"sitapp-backend"}
```

Dev admin nalog (kreira se pri prvom pokretanju):

| Polje | Vrednost |
|-------|----------|
| Username | `admin` |
| Password | `admin123` |

### 3. Frontend

Potreban je **Node.js 18+**.

```bash
cd frontend
npm install
npm start
```

| Aplikacija | URL |
|------------|-----|
| Angular UI | http://localhost:4200 |

**Sign in** (dev admin): `admin` / `admin123`

Tok za testiranje: registracija → admin odobri (MailHog) → sign in → chat (pretraga, poruke, polling) → profil (promena lozinke).

## Dokumentacija

- [`docs/UML-puna-verzija.md`](docs/UML-puna-verzija.md) — arhitektura (Mermaid)
- [`docs/SitApp-UML.drawio`](docs/SitApp-UML.drawio) — isto u draw.io formatu
