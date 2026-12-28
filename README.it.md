# Task planner

[English](README.md) · **Italiano**

Planning personale dei task: vista settimanale (lunedì–venerdì più i non schedulati) con drag & drop,
vista giornaliera raggruppata per stato, note di avanzamento e import dei task da un file JSON o CSV.
Gira solo in locale, senza login.

## Come funziona

```
browser ──► localhost:8080 ──► nginx (container frontend)
                                 ├─ /assets/*, /week, /tasks/5, ...  → file della SPA (index.html)
                                 └─ /api/*  ──► Spring Boot (container backend) ──► data/planner.db
```

- **Frontend:** una single page application Vue. nginx serve solo file statici; ogni URL che non è un
  file (`/week`, `/tasks/5`) riceve `index.html` e lo risolve il router di Vue nel browser.
- **Backend:** un'API REST JSON sotto `/api`, senza HTML. Tutta la logica sta qui: il frontend chiede i
  dati, li mostra e, dopo ogni modifica, li rilegge. "Oggi" lo decide il server, non il browser.
- **Proxy:** browser, SPA e API stanno sulla stessa origine (`localhost:8080`), quindi non serve CORS.
  In sviluppo fa lo stesso lavoro il proxy di Vite su `localhost:5173`.
- **Database:** un file SQLite montato nel container del backend. Lo schema lo crea e aggiorna Flyway.

### Il modello

Un **task** ha titolo, progetto (testo libero), giorno, stato e una lista di **note di avanzamento**.
Se arriva da un import ha anche `externalId` (per non importarlo due volte) e il link all'originale.

Gli stati sono `NON_SCHEDULATO`, `DA_FARE`, `IN_LAVORAZIONE` e `FATTO`. Un task è `NON_SCHEDULATO`
se e solo se non ha un giorno: la regola la garantisce l'entità `Task`, che non espone setter per
giorno e stato ma solo metodi come `scheduleOn()`, `unschedule()` e `advanceStatus()`.

Un task è **scaduto** se ha un giorno passato e non è `FATTO`. La vista Settimana mostra solo lunedì–
venerdì: di sabato e domenica si apre la settimana successiva, e gli scaduti si spostano a lunedì.

## Struttura del repository

```
task-planner/
├─ backend/                         Spring Boot 3.5, Java 21, Maven (wrapper ./mvnw)
│  ├─ Dockerfile                    build con JDK, immagine finale con solo JRE e utente non root
│  └─ src/main/
│     ├─ java/it/sivieri/taskplanner/
│     │  ├─ task/                   il cuore dell'app
│     │  │  ├─ Task, ProgressNote, TaskStatus     entità JPA e regole di dominio
│     │  │  ├─ TaskRepository                     Spring Data JPA
│     │  │  ├─ TaskService                        casi d'uso: crea, pianifica, avanza, scaduti, ...
│     │  │  ├─ PlanningController                 /api/week, /api/day, /api/overdue, /api/projects
│     │  │  ├─ TaskController                     /api/tasks/**
│     │  │  ├─ WeekView, DayView, TaskCard, ...   record JSON restituiti dall'API
│     │  │  ├─ Workdays                           calendario lunedì–venerdì
│     │  │  └─ *Converter                         come date e istanti finiscono nelle colonne SQLite
│     │  ├─ importer/               import dei task da JSON o CSV (POST /api/imports)
│     │  ├─ web/
│     │  │  ├─ OriginCheckFilter    accetta solo Host localhost/127.0.0.1 e Origin coerente
│     │  │  └─ ApiExceptionHandler  trasforma le eccezioni in errori ProblemDetail (RFC 9457)
│     │  └─ config/                 Clock iniettabile (i test fissano la data) e cartella del DB
│     └─ resources/
│        ├─ application.yaml        configurazione di sviluppo (127.0.0.1, ../data/planner.db)
│        ├─ application-docker.yaml override per il container (0.0.0.0, /data/planner.db)
│        └─ db/migration/           migrazioni Flyway (V1__init.sql, ...)
├─ frontend/                        Vue 3, TypeScript, Vite, Tailwind v4, Vue Router
│  ├─ Dockerfile                    build con Node, immagine finale nginx non root
│  ├─ nginx.conf                    file statici, cache degli asset, proxy di /api verso il backend
│  ├─ .npmrc                        tiene lo store di pnpm in frontend/.pnpm-store (nel .gitignore)
│  ├─ vite.config.ts                in sviluppo inoltra /api a 127.0.0.1:8080
│  ├─ src/
│  │  ├─ api/                       types.ts (specchio dei record Java) e client.ts (una funzione per endpoint)
│  │  ├─ composables/               logica riusabile: caricamento dati, azioni della board, notifiche
│  │  ├─ components/                card del task, pannello scaduti, form di creazione, menu, notifiche
│  │  ├─ views/                     una per pagina: settimana, giorno, dettaglio task, import, 404
│  │  ├─ utils/                     date ISO in formato italiano, etichette degli stati
│  │  └─ router.ts                  rotte /week, /day, /tasks/:id, /import
│  ├─ e2e/                          test end-to-end Playwright (playwright.config.ts)
│  └─ docs-screenshots/             genera screenshot e GIF del README
├─ docs/                            screenshot e GIF del README
├─ .github/workflows/ci.yml         test a ogni push, immagini Docker su ghcr.io da main
├─ data/                            planner.db, creato al primo avvio (nel .gitignore)
└─ compose.yaml                     i due container, solo la porta 127.0.0.1:8080 pubblicata
```

I test stanno accanto al codice che verificano: `backend/src/test/java` con la stessa struttura dei
package, `__tests__/` dentro ogni cartella del frontend.

## API

Le date viaggiano come stringhe ISO (`2026-10-05`), gli stati con il loro nome (`DA_FARE`). Gli errori
sono `ProblemDetail` JSON con un campo `detail` leggibile, che il frontend mostra nelle notifiche.

| Metodo e percorso | Cosa fa |
|---|---|
| `GET /api/week?date=` | la settimana che contiene `date` (default: oggi), con i non schedulati |
| `GET /api/day?date=` | i task di un giorno raggruppati per stato |
| `GET /api/overdue` | i task scaduti |
| `GET /api/projects` | i nomi di progetto già usati, per l'autocompletamento |
| `POST /api/overdue/move` | sposta a oggi (lunedì nel weekend) uno scaduto, se il corpo ha `id`, o tutti |
| `GET /api/tasks/{id}` | dettaglio con tutte le note |
| `POST /api/tasks` | crea un task |
| `PATCH /api/tasks/{id}` | cambia titolo e progetto |
| `DELETE /api/tasks/{id}` | elimina il task e le sue note |
| `PUT /api/tasks/{id}/day` | pianifica su un giorno (`null` = non schedulato) |
| `POST /api/tasks/{id}/advance` | stato successivo: da fare → in lavorazione → fatto → da fare |
| `POST /api/tasks/{id}/notes` | aggiunge una nota di avanzamento |
| `POST /api/imports` | import dei task da JSON o CSV (multipart, campo `file`; CSV se il nome finisce in `.csv`) |

## Avvio con Docker (uso quotidiano)

### 1. Prerequisiti, una volta sola

1. Installa Docker Desktop: <https://www.docker.com/products/docker-desktop/>, oppure
   `brew install --cask docker`.
2. Apri Docker Desktop e aspetta che l'icona della balena nella barra dei menu smetta di animarsi
   (motore avviato).
3. Consigliato: in Docker Desktop → *Settings* → *General* attiva **Start Docker Desktop when you sign
   in to your computer**. Così il planner è disponibile a ogni accensione del Mac senza fare nulla.
4. Controlla da terminale che il comando `docker` funzioni:

   ```bash
   docker compose version
   ```

   Se risponde `command not found`, Docker Desktop non ha aggiunto i suoi comandi al `PATH`:
   aggiungi `$HOME/.docker/bin` al `PATH` della tua shell (per fish:
   `fish_add_path $HOME/.docker/bin`; per zsh/bash: `export PATH="$HOME/.docker/bin:$PATH"` in
   `~/.zshrc`), poi apri un nuovo terminale.

Java, Maven e Node non servono: tutto viene compilato dentro i container.

### 2. Primo avvio

Dalla cartella del progetto (quella che contiene `compose.yaml`):

```bash
cd task-planner
docker compose up -d --build
```

- `--build` costruisce le due immagini: la prima volta scarica Java, Node e le dipendenze e può
  metterci qualche minuto; le volte successive è molto più veloce.
- Senza `--build`, `docker compose up -d` scarica le immagini già pronte pubblicate dalla CI su
  `ghcr.io` (amd64 e arm64) e le costruisce solo se non le trova. Per aggiornarle:
  `docker compose pull`.
- `-d` lascia i container in background: puoi chiudere il terminale.
- Al primo avvio viene creata la cartella `data/` con il database `data/planner.db`.

Se arrivi dalla versione a un solo container (servizio `planner`), la prima volta aggiungi
`--remove-orphans`, così il vecchio container libera la porta 8080:

```bash
docker compose up -d --build --remove-orphans
```

Controlla che sia partito:

```bash
docker compose ps
```

`frontend` e `backend` devono risultare `Up`. Poi apri <http://localhost:8080>: si apre la vista
Settimana.

Apri l'app solo da <http://localhost:8080> o <http://127.0.0.1:8080>: altri nomi host vengono rifiutati
(403), per evitare che un sito esterno che punta a 127.0.0.1 possa leggere i tuoi task. L'app non è
raggiungibile da altri computer della rete, e il backend non pubblica porte: lo raggiunge solo nginx.

### 3. Uso di tutti i giorni

I container hanno `restart: unless-stopped`: ripartono da soli quando parte Docker Desktop, finché
non li fermi tu con `docker compose down`. Comandi utili, sempre dalla cartella del progetto:

| Cosa | Comando |
|---|---|
| Stato | `docker compose ps` |
| Log (Ctrl+C per uscire) | `docker compose logs -f` |
| Log del solo backend | `docker compose logs -f backend` |
| Fermare | `docker compose down` |
| Riavviare dopo averlo fermato | `docker compose up -d` |
| Aggiornare dopo una modifica al codice | `docker compose up -d --build` |

`docker compose down` ferma e rimuove i container, ma **non** cancella i dati: il database sta in
`data/planner.db`, fuori dai container.

### 4. Se qualcosa non va

- **`Cannot connect to the Docker daemon`**: Docker Desktop non è avviato. Aprilo e riprova.
- **`port is already allocated` / `address already in use`**: la porta 8080 è occupata, spesso da un
  `./mvnw spring-boot:run` rimasto aperto o dal vecchio container `planner`. Trova il processo con
  `lsof -i :8080`, chiudilo (o lancia `docker compose up -d --remove-orphans`) e riprova.
- **"Il server non risponde" subito dopo l'avvio**: la pagina è già servita da nginx, ma Spring
  impiega qualche secondo a partire; guarda `docker compose logs -f backend` finché compare
  `Started PlannerApplication`, poi ricarica.
- **Errore 403**: stai usando un indirizzo diverso da `localhost` o `127.0.0.1`.

## Avvio in sviluppo (senza Docker)

Servono Java 21 e Node 22 o successivo; Maven no, c'è il wrapper `./mvnw` che lo scarica da solo al
primo uso.

```bash
brew install openjdk@21 node pnpm
```

**Ferma prima il container** (`docker compose down`): usa la stessa porta 8080 e lo stesso file
SQLite (vedi Database). Poi, in due terminali:

```bash
# 1. backend: API su 127.0.0.1:8080
cd backend
export JAVA_HOME=/opt/homebrew/opt/openjdk@21   # fish: set -x JAVA_HOME /opt/homebrew/opt/openjdk@21
./mvnw spring-boot:run
```

```bash
# 2. frontend: Vite su localhost:5173, con le chiamate /api inoltrate al backend
cd frontend
pnpm install       # solo la prima volta o dopo un cambio di dipendenze
pnpm dev
```

Apri <http://localhost:5173>: le modifiche ai file sotto `frontend/src` si vedono subito, senza
ricaricare. Ctrl+C in ciascun terminale per fermare. Il backend va lanciato da `backend/`, perché il
database è il percorso relativo `../data/planner.db`: lo stesso file del container.

## Test

```bash
cd backend
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
./mvnw verify
```

```bash
cd frontend
pnpm test:unit --run
pnpm type-check
pnpm lint
pnpm build
```

Test end-to-end nel browser (Playwright): avviano il backend vero su un database temporaneo e la build
di produzione del frontend, su porte diverse da quelle di tutti i giorni (18080 e 4173).

```bash
cd backend && ./mvnw package -DskipTests && cd ..   # il jar che i test avviano
cd frontend
pnpm exec playwright install chromium               # solo la prima volta
pnpm test:e2e
```

Gli screenshot e la GIF del README (`docs/`) si rigenerano con `pnpm docs:screenshots`, su un database
nuovo riempito di dati dimostrativi.

A ogni push la CI di GitHub Actions (`.github/workflows/ci.yml`) esegue tutti questi controlli; su `main`
pubblica poi le immagini Docker su `ghcr.io` per amd64 e arm64.

I test del backend usano un database SQLite temporaneo e un orologio fisso (venerdì 2 ottobre 2026);
quelli del frontend girano con il fuso `Europe/Rome`. Nessuno tocca i tuoi dati o dipende dal giorno
in cui gira.

## Database

Il database è il file `data/planner.db` nella cartella del progetto, creato al primo avvio.
`data/` è nel `.gitignore`.

- **Backup:** con l'app ferma (`docker compose down`) copia `data/planner.db`.
- **Ripristino:** con l'app ferma rimetti il file al suo posto e riavvia.
- **Accesso concorrente:** SQLite è pensato per un solo processo che scrive. Non tenere aperti insieme
  il container e `./mvnw spring-boot:run`, e non modificare il file con altri strumenti mentre l'app è
  avviata.

Lo schema è gestito da Flyway (`backend/src/main/resources/db/migration`): le migrazioni si applicano
da sole all'avvio.

## Import da JSON o CSV

Pagina **Importa**: carica un file `.json` o `.csv` con i task da aggiungere al planner. Serve a portare dentro
in un colpo solo i task che arrivano da un altro strumento, senza ricrearli a mano.

### Formato JSON

Il file contiene un **array di task** oppure un **singolo task** (un oggetto, senza parentesi quadre).
Di ogni task vengono letti solo questi campi:

| Campo | Tipo | Obbligatorio | Uso nel planner |
|---|---|---|---|
| `id` | numero o stringa | sì | identifica il task per non importarlo due volte. Max 64 caratteri |
| `title` | stringa | sì | titolo del task. Max 200 caratteri |
| `project` | oggetto `{ "name": "…" }` oppure `null` | no | `project.name` diventa il progetto mostrato sul task |
| `status` | stringa | no | se vale `done` o `canceled` (maiuscole o minuscole) il task non viene importato |
| `url` | stringa | no | link al task originale, tenuto solo se inizia con `http://` o `https://` |

Qualsiasi altro campo viene ignorato, quindi si può caricare un export completo senza ripulirlo prima.

Esempio minimo:

```json
[
  {
    "id": 101,
    "title": "Aggiornare la pagina dei contatti",
    "project": { "name": "Sito aziendale" },
    "status": "doing",
    "url": "https://example.com/tasks/101"
  },
  {
    "id": "102",
    "title": "Analisi della nuova area riservata"
  }
]
```

Un esempio più completo, con campi in più che vengono ignorati, è in
`backend/src/test/resources/import/gestionale-tasks.json`.

### Formato CSV

Gli stessi campi del JSON, uno per colonna, con queste regole:

- separatore `;` (quello che usa Excel con le impostazioni italiane), codifica UTF-8;
- la **prima riga** contiene i nomi delle colonne, almeno `id` e `title`, in qualsiasi ordine;
- `project` contiene direttamente il nome del progetto, non un oggetto;
- una cella vuota vale come campo assente; colonne in più, righe vuote e `;` finali vengono ignorati;
- un valore che contiene `;` va tra virgolette: `"Analisi; seconda parte"`.

I file salvati da Excel come "CSV UTF-8" vanno bene così come sono (BOM iniziale e righe Windows).
Il formato viene scelto dall'estensione: `.csv` è letto come CSV, tutto il resto come JSON.

Esempio equivalente a quello JSON:

```csv
id;title;project;status;url
101;Aggiornare la pagina dei contatti;Sito aziendale;doing;https://example.com/tasks/101
102;Analisi della nuova area riservata;;;
```

### Cosa succede a ogni task

Le regole sono le stesse per i due formati, e un task importato da JSON viene riconosciuto anche se
ricompare in un CSV (e viceversa).

| Caso | Risultato |
|---|---|
| `status` `done` o `canceled` | escluso |
| `id` già importato in passato | saltato, il task locale non viene toccato |
| `id` ripetuto nello stesso file | vale la prima occorrenza |
| `id` o `title` mancante, `project` che non è un oggetto, campo troppo lungo, elemento che non è un oggetto | errore sulla riga, gli altri task vengono importati |
| JSON non valido, CSV non valido o senza le colonne `id` e `title` | nessun task importato |
| tutti gli altri | importato come *Non schedulato* |

`id` numerico e testuale sono equivalenti: `5`, `"5"` e `" 5 "` sono lo stesso task. Il file può pesare
fino a 20MB. Al termine la pagina mostra quanti task sono stati importati, saltati ed esclusi, più
l'elenco degli errori con la posizione nel file: `Elemento N` per il JSON (contando da 1), `Riga N`
per il CSV (la riga del file, l'intestazione è la riga 1).

## Roadmap

### Fatto

| Fase | Cosa |
|---|---|
| 1 | Prima versione: Spring MVC + Thymeleaf in un solo container, SQLite, viste Settimana e Giorno, note di avanzamento, scaduti, import da JSON |
| 2 | Separazione in API REST JSON + SPA Vue 3/TypeScript, due container con nginx come reverse proxy. Funzionalità identiche alla fase 1 |
| 3 | Import da CSV separato da `;`, con le stesse regole del JSON |
| 4 | Test end-to-end con Playwright, CI su GitHub Actions, immagini Docker pubblicate su `ghcr.io` |

### Possibili sviluppi

Idee lasciate fuori finora, senza un ordine deciso. Il criterio resta lo stesso: l'app
deve restare semplice da far girare e da capire.

**Funzionalità**

- Ordinamento manuale dei task dentro una colonna (oggi l'ordine lo decide il server).
- Sabato e domenica nella vista Settimana, almeno come opzione.
- Import delle note o della descrizione dei task, non solo del titolo.
- Aggiornamento dello stato nello strumento di origine quando un task diventa `FATTO` (oggi l'import
  va solo in un verso).

**Qualità e manutenzione**

- Tipi TypeScript generati dall'API (OpenAPI) invece di tenere `frontend/src/api/types.ts` allineato
  a mano.
- Backup automatico di `data/planner.db`, oggi da fare a mano a container fermo.

**Esplicitamente fuori:** login e multiutente. L'app resta personale e raggiungibile solo da
localhost.
