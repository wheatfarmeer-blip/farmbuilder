# Farm Builder (Fabric, Minecraft 26.4.1) — wersja 0.10

**Uwaga:** mod nie był jeszcze kompilowany ani uruchamiany z grą. Pierwszy build może pokazać błędy.

## Zbudowanie pliku .jar
Na komputerze: zainstaluj JDK 25 i Gradle 9.8.0, w folderze projektu wpisz `gradle build`.
Plik będzie w `build/libs/`.

Bez komputera do budowania: wrzuć całą zawartość folderu (razem z `.github`) do repozytorium na GitHubie,
otwórz zakładkę Actions i po zakończeniu `build` pobierz artefakt `farmbuilder`.

## Instalacja
Fabric Loader 0.20.1 dla 26.4.1, a w folderze `mods`: Fabric API (26.4.1) i plik farmbuilder.
Na serwerze mod musi być i na serwerze, i u graczy.

## Używanie
- Klawisz **K** otwiera listę (zmiana: Opcje → Sterowanie → Przypisania klawiszy → Farm Builder).
- Strzałkami zmieniasz kategorię. Jest szukajka i filtry: poziom, „Mam” (starczy przedmiotów).
- Kategorie: Jedzenie, Drewno, Kamień i lawa, Rzemiosło i mikstury, Zwierzęta, XP i moby. W każdej od prostych do zaawansowanych.
- Wybierz farmę i liczbę sztuk. Zielone = masz, czerwone = brakuje.
- **ZBUDUJ**: farma powstaje przed tobą, przedmioty znikają z ekwipunku (w kreatywnym nie).
- Wiadra z wodą (2) nie są zużywane. Wiadro z lawą jest, puste wraca.
- Potrzebne jest wolne miejsce (mod nie niszczy bloków).
- Łączenie (automaty: arbuz, dynia, bambus, trzcina, kaktus, kurnik): gdy taka sama farma stoi do 48 bloków,
  mod proponuje dobudowanie do tych samych lejków i jednej skrzyni.

## Automatyka
Arbuz, dynia, bambus, trzcina (automat), kaktus, kurnik: redstone i lejki. Piec i kompostownik przerabiają to,
co włożysz do górnej skrzyni. Pozostałe zbiera sam mod co 5 sekund do skrzyni obok farmy (gdy teren jest załadowany).
Włóż do tej skrzyni: karmę (zagroda), nożyce (ul), puste wiadra (lawa). Farma mobów dobija, gdy stoisz przy szczelinie.
Farmy zbudowane wersją 0.3 trzeba postawić od nowa.

## Farmy zależne od miejsca
Po wybraniu farmy GUI pokazuje, czy miejsce, w którym stoisz, się nadaje.
- Złoto: dach Netheru, biom nether wastes (lub crimson forest).
- Endermany: End, co najmniej 200 bloków od 0 0.
- Slime: slime chunk (liczony z seeda), nisko pod ziemią, z wykopaną przestrzenią. Mod podaje najbliższy chunk.
- Żelazo: Overworld, 5 villagerów; golemy pojawiają się rzadko.
„Sztuki” w złocie, slime i endermanach to liczba pięter. Moby zabija mod, gdy gracz jest w promieniu 128 bloków.

## Smok Kresu
Po pokonaniu pierwszego smoka postaw farmę (skrzynię) na głównej wyspie i włóż kryształy kresu.
Mod przywołuje smoka za 4 kryształy, zabija go i daje XP (500 za smoka) graczowi w pobliżu.
Działa, dopóki w skrzyni są kryształy. Żeby wyłączyć, wyjmij je.

## Rajdy (pillagerzy i totemy)
Postaw komórkę, wpuść jednego villagera (rozbij i postaw szkło), włóż do skrzyni złowieszcze butelki.
Stań w komórce lub tuż obok (do 48 bloków): mod daje Ci Zły Omen, zabija najeźdźców w promieniu 112 bloków
i zbiera łupy, w tym totemy, do skrzyni. Uwaga: zabija też zwykłe patrole i wiedźmy w tym promieniu.

## Strefy mobów (blaze, szkielety witherowe, strażnicy, creepery, utopce, hogliny, kałamarnice)
Mod tylko zabija dany rodzaj moba wokół farmy i zbiera łupy. Moby muszą się tam pojawiać same,
więc buduj we właściwym miejscu (twierdza, monument itd.; twierdzy i monumentu mod nie sprawdza).

## Kaktusy, piece i XP
1 sztuka = 2 piętra po 10 kaktusów (maks. 8 pięter). Węgiel włóż do najniższej skrzyni.
Kaktusy rosną powoli, więc XP przybywa wolno (rząd kilku punktów na minutę). Po XP wejdź drabiną na górę.

## Stanie w miejscu (AFK)
- Postaw **Magazyn AFK** i farmy w promieniu ok. 100 bloków od miejsca, w którym stoisz (dalej teren się nie ładuje).
- Magazyn: pierwsza skrzynia to zapasy (węgiel, nożyce, wiadra, kryształy, butelki, karma, smycze), trzy pozostałe to łupy.
- **Smycz w skrzyni farmy** włącza sprowadzanie zwierząt/villagerów z 48 bloków. Uwaga: może zabrać villagerów z bazy.
- XP z farm mobów i pieców trafia do Ciebie samo.
- Fantomy, ghasty i inne moby nadal pojawiają się tylko według zasad gry.

## Pierwsze testy (w kreatywnym, na płaskim świecie)
1. Trzcina (automat): po urośnięciu do 3 bloków tłoki ścinają, trzcina trafia do skrzyni.
2. Arbuz (automat): tłok ma się wysunąć, gdy wyrośnie owoc.
3. Rozbuduj jedną z nich i sprawdź, czy wszystko nadal płynie do jednej skrzyni.
4. Farma mobów: działa w nocy i w dzień (ciemno w środku), najlepiej gdy okolica jest oświetlona.

## Czego nie ma w 0.1
Shulkerów, mchu, grzybów, ogórków morskich, froglightów, pajęczyn i innych. Dodaje się je w `farm/Farms.java`.
