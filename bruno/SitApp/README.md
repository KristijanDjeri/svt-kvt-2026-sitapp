# SitApp — Bruno API kolekcija

Kolekcija za testiranje celog backend API-ja (ocena 6+7).

## Kako otvoriti u Bruno

Bruno **ne koristi Postman JSON import** — otvara kolekcije kao folder:

1. Instaliraj [Bruno](https://www.usebruno.com/)
2. **Open Collection** → izaberi folder `bruno/SitApp` iz ovog repoa
3. Gore desno izaberi environment **Local**
4. Pokreni Docker + backend (vidi ispod)

## Pre pokretanja

```bash
# Terminal 1 — infrastruktura
docker compose up -d

# Terminal 2 — backend
cd backend
./mvnw spring-boot:run
```

- API: http://localhost:8080
- MailHog UI: http://localhost:8025
- Dev admin: `admin` / `admin123`

## Struktura kolekcije

| Folder | Sadržaj |
|--------|---------|
| `00 - Health` | Health check |
| `01 - Auth` | K1 registracija, K2 login (+ negativni testovi) |
| `02 - Admin` | A1 odobravanje, A2 blokiranje |
| `03 - Users` | K3 pretraga, K9 promena lozinke |
| `04 - Conversations` | K3 start razgovora, K6 lista |
| `05 - Messages` | K4 poruke/polling, K5 statusi |
| `99 - Test Flow` | E2E vodič korak po korak |

## Environment varijable (Local)

Automatski se popunjavaju post-response skriptama:

| Varijabla | Opis |
|-----------|------|
| `baseUrl` | http://localhost:8080 |
| `adminToken` | JWT nakon Login Admin |
| `userToken` | JWT nakon Login User |
| `pendingUserId` | ID PENDING korisnika |
| `participantId` | ID korisnika za chat/pretragu |
| `conversationId` | ID razgovora |
| `messageId` | ID poslednje poruke |
| `afterMessageId` | Za polling (id > afterId) |

## Preporučen E2E red

Detaljan korak-po-korak vodič je u requestu **99 - Test Flow → E2E Flow Guide**.

Kratak pregled:

1. Health Check
2. Register User → Login Pending (fail) → Login Admin → Approve
3. Login User → Search Users → Start Conversation
4. Send Message (admin) → Poll (user) → Delivered → Read
5. List Conversations (proveri unreadCount)
6. Change Password (user) → proveri MailHog
7. Block User (admin) → Login User (fail 403)

## Registracija — profilna slika

Request `Register User (K1)` koristi fajl:

```
bruno/SitApp/assets/profile.jpg
```

Uključen je minimalan test fajl. Možeš zameniti bilo kojom JPG/PNG slikom.

## Napomene

- Ako registracija padne sa **409 Conflict**, promeni `testUsername` / `testEmail` u environment-u
- Posle **Change Password**, lozinka u env-u više ne odgovara — ažuriraj `testPassword` na `newpassword123`
- Posle **Block User**, taj korisnik više ne može da se uloguje
- Negativni testovi (should fail) služe za proveru validacija

## Svi endpointi

| Metoda | URL | Auth |
|--------|-----|------|
| GET | /api/health | — |
| POST | /api/auth/register | — |
| POST | /api/auth/login | — |
| GET | /api/admin/registrations | ADMIN |
| POST | /api/admin/registrations/{id}/approve | ADMIN |
| POST | /api/admin/users/{id}/block | ADMIN |
| GET | /api/users/search | JWT |
| PATCH | /api/users/me/password | JWT |
| GET | /api/conversations | JWT |
| POST | /api/conversations | JWT |
| GET | /api/conversations/{id}/messages | JWT |
| POST | /api/conversations/{id}/messages | JWT |
| PATCH | /api/conversations/{id}/messages/{messageId}/status | JWT |
