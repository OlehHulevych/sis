# School Information System
**Cíl**:Systém je určen pro dva hlavní typy uživatelů:\
**Vyučující**: spravují kurzy a jejich rozvrh.\
**Studenti**: zapisují se na vypsané kurzy.
## Stručný popis:
Cílem projektu je vytvořit zjednodušenou verzi školního informačního systému (podobného systému KOS). Systém bude spravovat kurzy, studenty, učitele a místnosti. Učitelé budou mít možnost vytvářet nové kurzy a alokovat je do konkrétních místností, přičemž kapacita místnosti striktně omezuje maximální počet studentů v daném kurzu. Studenti si budou moci tyto kurzy prohlížet a zapisovat se na ně, dokud není naplněna kapacita. Systém navíc poskytne personalizované přehledy - studenti uvidí seznam kurzů, na které jsou zapsáni, a učitelé uvidí kurzy, které vyučují.
## Seznam hlavních funkcí aplikace:
Systémové požadavky pro správu kurzů
* **Správa kurzů, místností, studentů a učitelů** (základní operace).
* **Vytváření kurzů učiteli** a jejich přiřazování do místností (s ohledem na omezenou kapacitu).
* **Zápis studentů na kurzy** s automatickou validací volné kapacity.
* **Zobrazení osobního seznamu** zapsaných kurzů pro studenty a vyučovaných kurzů pro učitele.

---

# Zpráva o projektu

Autoři: Oleh Hulevych, Nikita Besarab

## Popis a struktura
REST aplikace v Javě (Spring Boot 3.5, Spring Data JPA s Hibernate, Spring Security, PostgreSQL). Data se ukládají přes vlastní DAO třídy nad `EntityManager`.

| Balíček (`cz.cvut.fel.ear.sis`) | Obsah |
|---|---|
| `model` | entity `User` → `Student`, `Teacher` (dědičnost JOINED), `Course`, `Enrollment`, `Room`, `Building`, `Department` |
| `dao` | přístup k databázi |
| `service` | business logika, transakce a kontrola oprávnění |
| `rest` | kontrolery, DTO a převod výjimek na HTTP kódy |
| `security` | HTTP Basic, přihlášení uživatele z databáze |
| `config` | testovací data a popis API (Swagger) |

**Role:** administrátor spravuje uživatele, katedry, budovy a místnosti. Vyučující vytváří a upravuje své kurzy. Student se zapisuje na kurzy a ruší zápis.

**Hlavní pravidla:**
* zapsat se lze jen na kurz s místností, jen jednou a jen dokud není plná kapacita;
* v jedné místnosti se nesmí časově překrývat dva kurzy;
* kurz musí mít alespoň jednoho vyučujícího;
* nelze smazat budovu s místnostmi, místnost s kurzy ani katedru s vyučujícími;
* osobní číslo studenta se generuje automaticky.

**Perzistence:** `@OrderBy`, `@NamedQuery`, kaskádní operace (zápisy se mažou s kurzem i se studentem) a vyhledávání kurzů přes Criteria API se statickým metamodelem.

## Instalace a spuštění

### Požadavky
* JDK 21 nebo novější
* Maven 3.9
* PostgreSQL s existující databází

### Konfigurace
Připojení k databázi se nastavuje proměnnými prostředí:

| Proměnná | Význam | Výchozí hodnota |
|---|---|---|
| `PGHOST`, `PGPORT`, `PGDATABASE` | adresa a název databáze | – |
| `PGUSER`, `PGPASSWORD` | přihlašovací údaje | – |
| `SIS_SEED_ENABLED` | vložit testovací data | `true` |
| `SIS_SEED_PASSWORD` | heslo všech testovacích uživatelů | `changeme` |

> **Pozor:** `spring.jpa.hibernate.ddl-auto=create` při každém spuštění smaže a znovu vytvoří tabulky aplikace. Použijte samostatnou databázi. Pro zachování dat změňte hodnotu na `update`.

### Sestavení a spuštění
Testy běží nad databází H2 v paměti, PostgreSQL k sestavení potřeba není.

```bash
mvn clean package

export PGHOST=localhost PGPORT=5432 PGDATABASE=sis PGUSER=sis PGPASSWORD=...
java -jar target/sis-0.1.0-SNAPSHOT.jar
```

V PowerShellu se proměnné nastavují jako `$env:PGHOST="localhost"`. Aplikace běží na `http://localhost:8080`.

### Testovací data

| Uživatel | Role |
|---|---|
| `admin` | administrátor |
| `novak`, `dvorak` | vyučující (katedra KSI) |
| `eva`, `adam`, `petr` | studenti |

Budova `T9` má místnosti `T9:105` (kapacita 2) a `T9:301` (kapacita 30).

| Kurz | Vyučující | Termín | Místnost |
|---|---|---|---|
| `EAR` | novak | pondělí 9:15–10:45 | `T9:105` |
| `OMO` | dvorak | úterý 11:00–12:30 | `T9:301` |
| `WA2` | novak | pondělí 10:00–11:30 | žádná |

Bez testovacích dat neexistuje žádný administrátor.

## Ověření funkčnosti
* **Swagger UI:** `http://localhost:8080/swagger-ui.html`, přihlášení tlačítkem *Authorize*.
* **Postman:** importujte `postman/sis.postman_collection.json`, spusťte aplikaci s čistou databází a spusťte složky v uvedeném pořadí. Proměnné `baseUrl` a `password` lze upravit v kolekci. Z příkazové řádky: `npx newman run postman/sis.postman_collection.json`.

Scénáře pokrývají CRUD operace, naplnění kapacity kurzu, časové kolize místností, oprávnění a neplatné vstupy.

## Získané zkušenosti
* **Starší PostgreSQL:** server 9.6 nepodporuje identity sloupce, takže vytvoření tabulek selhávalo. Všechna ID proto generujeme ze sekvencí.
* **Souběžný zápis:** aby dva studenti nezabrali poslední místo, zápis zvyšuje verzi kurzu (optimistické zamykání). Zámek zadaný přímo v `em.find` se použil i na připojenou místnost bez verze a každý zápis končil chybou. Zamykáme proto až načtený kurz pomocí `em.lock`.
* **Zabezpečení metod:** drobná chyba ve výrazu `@PreAuthorize` dokáže tiše zakázat přístup všem. Osvědčily se testy, které ověřují povolený i zakázaný přístup.
* **Spojování větví:** po sloučení byl dvakrát definován bean `PasswordEncoder` a aplikace nenastartovala. Po každém sloučení je potřeba spustit celé sestavení.
* **Testy a transakce:** porušení unikátnosti se projeví až při commitu, takže transakční testy ho mohou skrýt. Testy nových kontrolerů proto běží bez `@Transactional`.
