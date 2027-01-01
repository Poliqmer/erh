# NetherScout (Fabric, Minecraft 1.21.11)

**Stan:** logika chodzenia przeszła testy na sztucznym świecie. Reszta moda nie była
jeszcze kompilowana ani uruchamiana.

## Jak dostać NetherScout.jar
1. Załóż puste repozytorium na github.com.
2. Rozpakuj ZIP i wgraj całą zawartość folderu `netherscout`, także ukryty folder `.github`.
   Jeśli przeglądarka go pominie: Add file → Create new file, nazwa
   `.github/workflows/build.yml`, i wklej zawartość pliku.
3. Zakładka **Actions** → ostatni przebieg `build` → **Artifacts** → `NetherScout`.
4. Jeśli przebieg jest czerwony, skopiuj log kroku z błędem i wklej go Claude'owi.

## Instalacja
Fabric Loader 0.18.4+ i Fabric API dla 1.21.11. `NetherScout.jar` do folderu `mods`.
Panel: prawy Shift (gdy jesteś w świecie lub na serwerze).

## Pierwsze użycie
- Wpisz adres serwera (`host` lub `host:port`).
- Jeśli serwer wymaga logowania, w „Po wejściu” wpisz np. `login MojeHaslo`.
  Dla nowych nicków zwykle najpierw `register MojeHaslo MojeHaslo`.
  Hasło jest zapisane jawnym tekstem w `config/netherscout/config.json`.
- START przy jednym bocie i sprawdź konsolę, dopiero potem START ALL.

Boty wchodzą tam, gdzie postawi je serwer. Patrol w Netherze zadziała, gdy bot już
w nim jest (np. po `/tpa` lub komendzie serwera wpisanej w konsoli). Środek okręgu to
miejsce startu patrolu.

## Ograniczenia
- Boty chodzą pieszo: nie budują, nie kopią, nie walczą i nie pływają.
- Nick ma 16 znaków (limit Minecrafta).
- „Wys. Y” to preferencja przy wyborze drogi, nie sztywna wysokość (0 = dowolna).
- Punkty na mapie: skrzynie, beczki, shulkery, spawnery, portale, stoły rzemieślnicze,
  piece, kowadła, beacony, kotwice odrodzenia. Anti-xray na serwerze może je ukrywać
  lub fałszować. Skrzynie bywają też w naturalnych strukturach.
- Serwery z antybotem, captchą lub wymaganą weryfikacją mogą boty wyrzucać.
- 6 botów często łamie regulamin serwera albo limit kont z jednego IP.
