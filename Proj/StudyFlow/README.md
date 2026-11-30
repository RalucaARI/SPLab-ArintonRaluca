# StudyFlow – Planificator academic

**Autor:** Arinton Raluca-Ioana

## Descrierea proiectului

StudyFlow este o aplicație web destinată studenților, care permite organizarea activităților academice și a resurselor de studiu prin intermediul unei structuri arborescente.

## Tehnologii utilizate

- Java 17

- Spring Boot

- Spring Data JPA

- H2 Database

- RESTful API

- HTML, CSS, JavaScript

- Gradle

- JUnit

## Structura arborescentă

StudyFlow → Semestru → Materie

Fiecare materie conține două categorii:

- Activities – teme și examene;

- Resources – notițe și linkuri utile.

## Funcționalități

- Adăugarea, vizualizarea, editarea și ștergerea elementelor.

- Organizarea semestrelor și a materiilor.

- Stabilirea termenelor-limită și a priorităților.

- Marcarea activităților finalizate.

- Estimarea duratei de studiu.

- Filtrarea activităților în funcție de status.

- Sortarea activităților după prioritate sau termen-limită.

- Generarea statisticilor generale și individuale.

- Vizualizarea progresului.

- Salvarea persistentă a datelor.

## Șabloane de proiectare utilizate

- **Composite** – reprezentarea și gestionarea structurii arborescente.

- **Visitor** – parcurgerea arborelui și calcularea statisticilor.

- **Strategy** – implementarea strategiilor de sortare a activităților.

- **Dependency Injection** – gestionarea dependențelor dintre componentele aplicației.

## REST API

| Metodă | Endpoint | Funcționalitate |
|---|---|---|
| GET | /api/tree | Vizualizarea arborelui |
| POST | /api/nodes | Adăugarea unui element |
| PUT | /api/nodes/{id} | Editarea unui element |
| DELETE | /api/nodes/{id} | Ștergerea unui element |
| GET | /api/summary | Generarea statisticilor |
| GET | /api/tasks | Filtrarea și sortarea activităților |

## Pornirea aplicației

Se deschide terminalul în directorul StudyFlow și se execută comanda:

`.\gradlew.bat bootRun`

Aplicația poate fi accesată în browser la adresa:

http://localhost:8081/

Baza de date H2 este creată automat la prima pornire a aplicației.

## Testarea aplicației

Pentru rularea testelor automate se execută comanda:

`.\gradlew.bat test`

Testele verifică structura arborescentă, operațiile asupra datelor, statisticile, filtrarea și sortarea activităților.

## Organizarea proiectului în Git

Proiectul a fost dezvoltat incremental, utilizând branch-uri și commit-uri separate pentru fiecare etapă de implementare.

## Proiect individual – StudyFlow

StudyFlow este o aplicație web pentru organizarea
activităților academice și a resurselor de studiu.

Proiectul complet se află în folderul `Proj`,
pe branch-ul `proj-final`.

- [Proiectul complet](https://github.com/RalucaARI/SPLab-ArintonRaluca/tree/proj-final/Proj)
- [Documentația proiectului](https://github.com/RalucaARI/SPLab-ArintonRaluca/blob/proj-final/Proj/StudyFlow/README.md)
