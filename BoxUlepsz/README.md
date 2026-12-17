# BoxUlepsz (Paper 26.4 / Java 25)

Plugin BoxPvP obsługujący komendę `/ulepsz` (oraz alias `/ulpesz`) do ulepszania **Setu** (hełm, klata, spodnie, buty), **Kilofa**, **Miecza** oraz **Elytry** za pieniądze z **Vault**.

## Wymagania na serwerze
1. **Paper 26.4** (lub Purpur/Leaf na wersji 26.4)
2. **Java 25** (wymagana przez Minecraft 26.4)
3. **Vault** + dowolny plugin ekonomii (np. **EssentialsX**, **CMI**)

## Jak skompilować plik .jar?
Najprościej za pomocą **Gradle** (zalecane przez PaperMC):
```bash
gradle build
```
Gotowy plik `.jar` znajdziesz w folderze `build/libs/BoxUlepsz-1.0.0.jar`.

Możesz też użyć **Maven** (w `pom.xml` podaj dokładny numer buildu Paper 26.4 w `<paper.version>`, jeśli Twój mirror nie pobiera snapshotów):
```bash
mvn clean package
```

## Konfiguracja
- `plugins/BoxUlepsz/config.yml` — wszystkie poziomy, ceny, zaklęcia (enchants), dźwięki i komunikaty.
- `plugins/BoxUlepsz/gui.yml` — tytuł menu, liczba rzędów, kolory szkła i pozycje slotów.
- Przeładowanie zmian w grze bez restartu serwera: `/ulepszadmin reload`.
