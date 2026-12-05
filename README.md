# NemoGeneratory (Paper 1.21.11)

Budowanie: `mvn package` -> plik `target/NemoGeneratory.jar` wrzucasz do `plugins/`.
Wymaga Javy 21. Do auto-sprzedaży potrzebny Vault + plugin ekonomii.

## Admin (`generatory.admin`)
- `/ageneratory wand` - różdżka (LPM = punkt 1, PPM = punkt 2)
- `/ageneratory create <nazwa>` - tworzy generator z zaznaczenia
- `/ageneratory` - lista generatorów -> edycja (bloki, cennik, czas odnowienia, odnów teraz, usuń)

## Gracz
- `/ustawienia` - auto-sprzedaż, auto-zbieranie, dźwięk, komunikat o zarobku, ostrzeżenie o pełnym eq

Cena w cenniku = za każdy wykopany blok (po wykopaniu blok znika, generator odnawia się cyklicznie).

## Hologram z odliczaniem
Każdy generator ma nad sobą hologram "Odnowienie za: 45s" (włączony domyślnie, bez dodatkowych pluginów).
W GUI generatora (`/ageneratory`, kliknij generator) przycisk **Hologram**: LPM = przenieś tam, gdzie stoisz,
PPM = włącz/wyłącz, Shift+LPM = wróć nad środek generatora.
