# Watcher Mod - instrukcja

To jest startowy projekt moda Forge 1.20.1.

## Co juz dziala w kodzie

- Encja `Watcher`.
- Spawn egg w kreatywnym menu.
- Automatyczny spawn jednego Watchera w swiecie okolo 60 kratek od gracza.
- Watcher wybiera najblizszego gracza w survival/adventure i powoli za nim idzie.
- Watcher jest teraz troche szybszy i ma wiekszy zasieg sledzenia.
- Watcher nie tonie i nie jest spychany przez wode.
- Ma ciemniejsza, bardziej horrorowa teksture z czerwonym okiem.
- Gdy jest w odleglosci 30 kratek, naklada Slowness.
- Gdy jest bardzo blisko, naklada krotkie efekty Darkness i Nausea.
- Po stronie klienta dodaje delikatne czerwono-czarne miganie ekranu, im blizej jest Watcher.
- Gdy sledzi gracza, czasem pokazuje niepokojace komunikaty na pasku akcji.
- Gdy gracz patrzy na Watchera za dlugo, Watcher znika i wraca po chwili.
- Watcher moze wbic sie w gracza, wyrzucic go w powietrze i zniknac na jakis czas.
- Watcher moze zostawiac male czarne struktury z czerwona pochodnia niedaleko gracza.
- Podczas snu moze wystapic koszmar, ktory budzi gracza i odpala haunt.
- Dodane sa drobne haunt eventy: kroki za plecami, gaszenie pochodni, migniecie ciemnosci, dodatkowe komunikaty i male sculkowe znaki.
- Gdy Watcher jest bardzo blisko, moze odpalic krotki jumpscare z ciemna twarza i czerwonymi oczami (tez po szarzy, teleportacji i patrzeniu).
- Watcher moze **szarzowac**: najpierw wind-up (dzwiek charge), potem szybki pogon i uderzenie z jumpscare.
- Watcher moze **teleportowac**: krotki blink za plecy gracza, daleki relocate oraz teleport blizej gdy dlugo nie ma linii widzenia.
- Co jakis czas odpala horrorowy ambient, heartbeat, shrieker i niskie wardenowe dzwieki przy graczu.
- Wiecej drobnych hauntow: falszywy teleport, krotsza slepota, spowolnienie, lekki jumpscare z daleka, ambient jaskini.

## Jak uruchomic

Najlatwiej:

1. Pobierz Forge MDK dla Minecraft 1.20.1.
2. Skopiuj z MDK pliki `gradlew`, `gradlew.bat` i folder `gradle` do tego projektu.
3. Otworz folder projektu w IntelliJ IDEA.
4. W terminalu odpal:

```powershell
.\gradlew genIntellijRuns
.\gradlew runClient
```

Alternatywnie, jesli masz Gradle zainstalowany globalnie:

```powershell
gradle genIntellijRuns
gradle runClient
```

## Gdzie edytowac zachowanie

- AI i ruch: `src/main/java/pl/jastk/watcher/entity/WatcherEntity.java`
- Auto-spawn: `src/main/java/pl/jastk/watcher/event/WatcherWorldEvents.java`
- Miganie ekranu: `src/main/java/pl/jastk/watcher/client/WatcherClientEvents.java`
- Rejestracja moda, encji i jajka: `src/main/java/pl/jastk/watcher/WatcherMod.java`
- Model: `src/main/java/pl/jastk/watcher/client/model/WatcherModel.java`
- Renderer: `src/main/java/pl/jastk/watcher/client/renderer/WatcherRenderer.java`
- Tekstura: `src/main/resources/assets/watchermod/textures/entity/watcher.png`

## Pomysly na kolejne eventy horrorowe

- Gaszenie pochodni blisko gracza.
- Kroki za plecami bez widocznego moba.
- Krzyk, gdy Watcher jest daleko, ale patrzy na gracza.
- Znikanie, gdy gracz patrzy na niego za dlugo.
- Spawn dopiero po kilku nocach w swiecie.
