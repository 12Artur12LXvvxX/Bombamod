# BOMBAMOD (Fabric 1.21.4)

Towarzyski mod do zabawy ze znajomymi na serwerze Minecraft. **Dziala wylacznie
pomiedzy graczami, ktorzy sami zainstalowali tego moda** - nie ingeruje w
serwer, nie atakuje cudzego polaczenia ani nie blokuje nikomu sterowania.
Gracze bez moda nigdy nie dostana zadnego pakietu BOMBAMOD i nic nie zauwazaja.

## Co robi

- **Klawisz `L`** otwiera ladne GUI (ciemny motyw z akcentowym kolorem, animacje, zaokraglone panele).
- **Zakladka "Gracze"**: lista wszystkich graczy na serwerze + wyszukiwarka w prawym gornym rogu.
  Przy kazdym graczu jest przycisk **BOMBA**.
- Po kliknieciu BOMBA: nad glowa danego gracza (w swiecie, nie w GUI) pojawia sie
  animowany, pulsujacy napis **BOMBA** z odliczaniem **30 -> 0 sekund**
  (kolor zmienia sie z zoltego, przez pomaranczowy, do czerwonego w miare zblizania sie do zera).
- Gdy czas minie: **u samego zbombardowanego gracza** (na jego wlasnym ekranie)
  odpala sie kosmetyczny efekt wybuchu - delikatne trzesienie kamery, czerwony
  blysk na ekranie i dzwiek eksplozji. To tylko efekt graficzny/dzwiekowy -
  **gracz cay czas normalnie steruje postacia**, nic mu sie "nie zawiesza".
- **Podwojne kliknięcie** gracza na liscie -> okienko z jego **publicznymi**
  statystykami: zdrowie, trzymany przedmiot, zalozony pancerz (to sa dane,
  ktore gra i tak pokazuje kazdemu graczowi w pobliu - nie ma tu zadnego "podgladu" ukrytego ekwipunku).
- **Zakladka "Mody"**: przelacznik **Tracer** (linia do aktualnie zbombardowanego
  gracza, zasieg **40 blokow**) i przelacznik **Ramka (ESP-box)** wokol niego.
- **Zakladka "Motyw"**: kilka gotowych, ladnych presetow kolorystycznych.
- **Zakladka "Statystyki"**: tablica wynikow - kto w tej sesji gry najczesciej
  odpalal bomby, a kto najczesciej je obrywal (liczone lokalnie na kliencie).
- **Zakladka "Historia"**: log ostatnich zdarzen ("X odpalil BOMBE na Y", "BUM! Y oberwal...").
- **Tykajacy dzwiek** przy aktywnej bombie, ktory przyspiesza (rosnie pitch) w miare zblizania sie do zera.
- **Czastki (dym, a pod koniec iskry/lawa)** unoszace sie nad zbombardowanym graczem - czysto
  wizualny, lokalny efekt widoczny tylko u osob z zainstalowanym modem.
- **Duzy napis ostrzegawczy** (tytul na ekranie + dzwiek) dla ofiary w momencie odpalenia bomby,
  zeby wiedziala o tym nawet bez patrzenia w GUI.

## Jak to dziala "pod maska" (dla ciekawskich)

- Klikniecie BOMBA wysyla do serwera prosty pakiet C2S "zacznij odliczanie dla gracza X".
- Serwer rozglasza to dalej **tylko** do tych klientow, ktore same zarejestrowaly
  kanal sieciowy BOMBAMOD (czyli maja zainstalowanego moda) - sprawdza to przez
  `ServerPlayNetworking#canSend`. Gracze bez moda nie dostaja zadnego pakietu.
- Kazdy klient z modem liczy odliczanie lokalnie i renderuje napis/efekty.
- Gdy czas minie **u konkretnego gracza**, to jego wlasny klient (na podstawie
  porownania swojego UUID z UUID celu) odpala **lokalny** efekt kosmetyczny -
  zaden pakiet nie leci z powrotem do innych graczy, zaden kod nie wplywa na
  ich polaczenie sieciowe.

## Budowanie przez GitHub (bez instalowania niczego lokalnie)

Projekt ma gotowy workflow `.github/workflows/build.yml`. Wystarczy wrzucic
caly folder `bombamod` do repozytorium na GitHubie (patrz instrukcja ponizej
w rozmowie), a GitHub Actions sam zbuduje `.jar` i udostepni go do pobrania
w zakladce **Actions** danego uruchomienia (sekcja "Artifacts" na dole strony).

## Budowanie

Wymagania: JDK 21, dostep do internetu przy pierwszym buildzie (Gradle pobierze
Minecrafta, mapowania Yarn i Fabric API).

```bash
./gradlew build
```

Gotowy plik `.jar` znajdziesz w `build/libs/bombamod-1.0.0.jar`. Wrzuc go do
folderu `mods` w instalacji z **Fabric Loader** (pasujacym do Minecraft 1.21.4)
oraz **Fabric API** w tej samej wersji co w `gradle.properties`.

### Jesli build sie nie powiedzie

Wersje w `gradle.properties` byly sprawdzone pod katem 1.21.4, ale Fabric
czasem wypuszcza nowsze wydania. Jesli Gradle zglosi, ze nie znajduje danej
wersji:
1. Wejdz na https://fabricmc.net/develop i wybierz Minecraft 1.21.4.
2. Zaktualizuj w `gradle.properties`: `yarn_mappings`, `loader_version`, `fabric_version`.
3. W `build.gradle` ewentualnie zaktualizuj wersje pluginu `fabric-loom` (np. na nowszy snapshot/release z https://github.com/FabricMC/fabric-loom/releases).
4. Usun folder `.gradle` jesli Gradle trzyma sie starego cache, i uruchom ponownie `./gradlew build --refresh-dependencies`.

Najczestszy powod bledow kompilacji w modach na Fabric to drobne zmiany nazw
metod w mapowaniach Yarn miedzy snapshotami tej samej wersji gry - jesli
natrafisz na blad `cannot find symbol`, zwykle wystarczy poprawic nazwe metody
zgodnie z podpowiedzia kompilatora albo sprawdzic w przegladarce Yarn
(https://linkie.shedaniel.dev/mappings).

## Struktura projektu

```
src/main/java/...      kod wspolny (serwer + klient): rejestracja sieci, relay bomby
src/client/java/...    caly kod kliencki: GUI, rendering 3D, efekty, config
src/main/resources     fabric.mod.json, jezyki
src/client/resources   plik mixinow klienckich (shake kamery)
```

## Czego ten mod celowo NIE robi

- Nie wysyla zadnych pakietow do graczy bez zainstalowanego moda.
- Nie atakuje niczyjego polaczenia sieciowego ani serwera (brak spamu pakietow, brak DoS).
- Nie czyta prawdziwej zawartosci cudzego ekwipunku/plecaka - tylko dane,
  ktore standardowo widac w grze (pancerz, trzymany item, zdrowie).
- Nie blokuje sterowania innym graczom - efekt "wybuchu" jest czysto kosmetyczny
  i wystepuje wylacznie na ekranie osoby, ktorej dotyczy.
