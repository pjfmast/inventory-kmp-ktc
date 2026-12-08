# Inventory met Room 3, Kotlin en Compose Multiplatform

Deze handleiding volgt de 13 onderdelen van Google's [Persist data with Room](https://developer.android.com/codelabs/basic-android-kotlin-compose-persisting-data-room) en past ze toe op dit project. De uitleg is zelfstandig geschreven; raadpleeg de oorspronkelijke codelab voor de Android-versie en aanvullende achtergrond.

Het project is al geïmplementeerd: gebruik de stappen om de code te begrijpen en de toepassing uit te proberen. Het is geen reeks commits of een starterproject waarmee je elke stap afzonderlijk kunt bouwen. De oorspronkelijke codelab bouwt met Gradle een Android-app en eindigt bij het opslaan van een item. Deze variant gebruikt Kotlin Toolchain met Amper-projectbestanden, Room 3, Compose Multiplatform en Navigation 3; de huidige app bevat ook bekijken, verkopen, wijzigen en verwijderen.

## 1. Voor je begint

Je hebt basiskennis nodig van Kotlin, Compose, coroutines, `Flow`, ViewModels en SQL. Voor Android zijn een Android SDK en een emulator of apparaat nodig; voor iOS zijn macOS en Xcode nodig. Gebruik een geschikte IDE met ondersteuning voor Kotlin Multiplatform en de Kotlin Toolchain. Voor de webapp is een browser nodig met ondersteuning voor WebAssembly, Web Workers en het Origin Private File System (OPFS).

Open de projectmap in de IDE. De wrappers `kotlin` en `kotlin.bat` halen de vastgelegde toolchain bij het eerste gebruik op. Vanuit de projectroot, op Windows:

```powershell
.\kotlin.bat build
.\kotlin.bat test -m shared
```

Op macOS en Linux gebruik je `./kotlin` in plaats van `.\kotlin.bat`. Beschikbaarheid van platformbuilds hangt af van je besturingssysteem en geïnstalleerde SDK's; een iOS-build kun je niet op Windows uitvoeren.

## 2. Appoverzicht

Inventory beheert artikelen met een naam, prijs en voorraad. Het startscherm toont de lijst; via de toevoegknop maak je een artikel. Selecteer een artikel voor details, verkoop één exemplaar, wijzig de gegevens of verwijder het artikel na bevestiging.

De oorspronkelijke codelab richt zich op het toevoegen en opslaan; de andere acties horen daar bij een vervolgcodelab. Ze zijn in dit project al aanwezig en worden hieronder als extra controle besproken. Room bewaart de gegevens op Android, iOS en desktop in een databasebestand. De webvariant bewaart de database in de OPFS-opslag van de browser; alleen als OPFS niet beschikbaar is, valt die terug op een database in het geheugen die bij herladen verdwijnt.

## 3. Project en startercode verkennen

Anders dan de oorspronkelijke Android-starterbranch is deze repository het bestaande eindresultaat. Begin bij:

- [`project.yaml`](../project.yaml): registreert de modules.
- [`shared/module.yaml`](../shared/module.yaml): gedeelde targets en afhankelijkheden.
- [`shared/src`](../shared/src): gemeenschappelijke code; [`data`](../shared/src/data) bevat de datalaag en [`ui`](../shared/src/ui) de schermen, ViewModels, navigatie en het thema. `shared/src@android`, `src@jvm`, `src@ios` en `src@wasmJs` bevatten platformspecifieke code.
- [`androidApp`](../androidApp), [`desktopApp`](../desktopApp), [`iosApp`](../iosApp) en [`webApp`](../webApp): platformapps.
- [`InventoryApp.kt`](../shared/src/InventoryApp.kt) en [`InventoryNavGraph.kt`](../shared/src/ui/navigation/InventoryNavGraph.kt): Compose-app en navigatie.

De mappenstructuur volgt niet de packagenaam: de bestanden staan direct onder `src`, `src/data` en `src/ui`, maar de packages heten `avd.fsa.inventoryapp`, `avd.fsa.inventoryapp.data` en `avd.fsa.inventoryapp.ui...`.

In plaats van de `NavHost` en `NavController` van Navigation 2 gebruikt dit project Navigation 3. `InventoryRoute` definieert getypeerde routes; `NavDisplay` toont de bovenste bestemming van de expliciete backstack. Details en bewerken dragen het item-ID mee. De routes zijn serialiseerbaar en geregistreerd voor opslag en herstel; decorators koppelen opgeslagen UI-status en ViewModel-levensduur aan de navigatie-items.

## 4. De hoofdcomponenten van Room en de configuratie

Room vormt een laag boven SQLite. Een **entity** beschrijft een tabel, een **DAO** definieert bewerkingen en query's, en een **database** verbindt die onderdelen. De Room-compiler genereert implementaties en controleert ondersteunde query's tijdens de build.

Dit project gebruikt geen Gradle-bestanden voor zijn projectconfiguratie. In [`libs.versions.toml`](../libs.versions.toml) staan Room 3 (`androidx.room3`, versie `3.0.3`), SQLite (`2.7.1`) en de overige catalogusversies. In `shared/module.yaml` staat de runtime (`room3-runtime`) in de gemeenschappelijke dependencies en de KSP-processor `room3-compiler` onder `settings.kotlin.ksp.processors`. De Kotlin-serialisatie-instelling is nodig voor de Navigation 3-routes.

De drivers zijn platformspecifiek: `sqlite-bundled` voor Android, JVM en iOS; `sqlite-web` voor Wasm. De module heeft de targets `jvm`, `android`, `iosArm64`, `iosSimulatorArm64` en `wasmJs`. Raadpleeg de catalogus en moduleconfiguratie als de versies later veranderen.

## 5. Maak de item-entity

Bekijk [`Item.kt`](../shared/src/data/Item.kt). `@Entity(tableName = "items")` maakt van `Item` een tabel. De automatisch gegenereerde `id` is de primaire sleutel; `name`, `price` en `quantity` zijn de overige gegevens. Dit model staat in de gedeelde code en wordt op alle geconfigureerde targets gebruikt.

Vergelijk dit met de entity-stap in de oorspronkelijke codelab. Als je een kolom toevoegt of wijzigt, veranderen zowel het Kotlin-model als het databaseschema: denk daarbij ook aan versiebeheer en migratie, niet alleen aan de UI.

## 6. Maak de item-DAO

Bekijk [`ItemDao.kt`](../shared/src/data/ItemDao.kt). De interface gebruikt `@Dao`, `@Insert`, `@Update`, `@Delete` en `@Query`. Insert, update en delete zijn `suspend`-bewerkingen; `insert` gebruikt `OnConflictStrategy.IGNORE`. De query's leveren een `Flow`: `getItem(id)` geeft `Flow<Item?>` en `getAllItems()` geeft `Flow<List<Item>>`, gesorteerd op naam. Room genereert de implementatie via KSP.

Volg bijvoorbeeld de lijstquery van de DAO naar de repository en vervolgens naar `HomeViewModel`. Een wijziging in de database levert zo een nieuwe lijstwaarde aan de UI. De query voor één item levert `null` als het item niet (meer) bestaat, bijvoorbeeld na verwijderen. DAO en repository declareren daarom allebei `Flow<Item?>`, en `ItemDetailsViewModel` en `ItemEditViewModel` filteren de `null`-waarden met `filterNotNull()`.

## 7. Maak de database-instantie

Bekijk [`InventoryDatabase.kt`](../shared/src/data/InventoryDatabase.kt): `@Database` registreert `Item`, versie `1` en de DAO. `@ConstructedBy` verwijst naar de `expect`-constructor waarvoor Room code genereert. [`DatabaseBuilder.kt`](../shared/src/data/DatabaseBuilder.kt) declareert drie `expect`-declaraties: `getDatabaseBuilder()`, `getDatabaseDriver()` en `inventoryDatabaseDispatcher`. De gemeenschappelijke functie `getInventoryDatabase()` combineert ze met `setDriver(...)` en `setQueryCoroutineContext(...)` en roept daarna `build()` aan. De `actual`-implementaties verschillen per platform:

| Platform | Builder en opslag |
| --- | --- |
| Android | [`DatabaseBuilder.android.kt`](../shared/src@android/data/DatabaseBuilder.android.kt): `item_database.db` via `getDatabasePath` van de application-context, met `BundledSQLiteDriver` en `Dispatchers.IO`. [`MainActivity.kt`](../androidApp/src/MainActivity.kt) roept `setAppContext(...)` aan voordat de UI start. |
| Desktop/JVM | [`DatabaseBuilder.jvm.kt`](../shared/src@jvm/data/DatabaseBuilder.jvm.kt): `item_database.db` in `%APPDATA%\InventoryApp` (Windows) of anders in `~/.inventoryapp`, met `BundledSQLiteDriver` en `Dispatchers.IO`. De map wordt aangemaakt als die nog niet bestaat. |
| iOS | [`DatabaseBuilder.ios.kt`](../shared/src@ios/data/DatabaseBuilder.ios.kt): `item_database.db` in de Documents-map van de app, met `BundledSQLiteDriver` en `Dispatchers.IO`. |
| Web/Wasm | [`DatabaseBuilder.wasmJs.kt`](../shared/src@wasmJs/data/DatabaseBuilder.wasmJs.kt): `Room.databaseBuilder` met de naam `item_database.db`, `WebWorkerSQLiteDriver` en `Dispatchers.Default`. De [`worker`](../webApp/resources/sqlite-web-worker.js) gebruikt de meegeleverde [`sqlite-wasm`](../webApp/resources/sqlite-wasm) (`@sqlite.org/sqlite-wasm`) en slaat de database op in OPFS. Is OPFS niet beschikbaar, dan meldt de worker dat in de browserconsole en gebruikt hij een database in het geheugen. |

De container maakt de database en repository lazy aan en hergebruikt ze. `room.schemaLocation` is wel geconfigureerd (`./schemas`), maar `exportSchema = false`: er wordt dus geen schemahistorie geëxporteerd. Er is momenteel geen migratiepad voor een schemawijziging; richt schema-export en een migratiestrategie in voordat je bestaande databases wijzigt.

## 8. Implementeer de repository

Bekijk [`ItemsRepository.kt`](../shared/src/data/ItemsRepository.kt) voor het contract en [`OfflineItemsRepository.kt`](../shared/src/data/OfflineItemsRepository.kt) voor de delegatie naar de DAO. [`AppContainer.kt`](../shared/src/data/AppContainer.kt) koppelt database, DAO en repository; `AppContainerProvider` in `DatabaseBuilder.kt` maakt die container één keer lazy aan.

[`AppViewModelProvider.kt`](../shared/src/ui/AppViewModelProvider.kt) bevat een `Factory` voor `HomeViewModel` en `ItemEntryViewModel`. `ItemDetailsViewModel` en `ItemEditViewModel` hebben ook het item-ID nodig. Die worden in `InventoryNavGraph.kt` aangemaakt met `viewModel { ... }`, met het `itemId` uit de route en de repository uit `AppViewModelProvider.container`.

De richting is: scherm → ViewModel → repository → DAO → Room/SQLite. De repository houdt de UI onafhankelijk van directe DAO-aanroepen.

## 9. Voeg opslaan toe

Volg de bestaande implementatie in [`ItemEntryScreen.kt`](../shared/src/ui/item/ItemEntryScreen.kt) en [`ItemEntryViewModel.kt`](../shared/src/ui/item/ItemEntryViewModel.kt):

1. De gebruiker voert naam, prijs en hoeveelheid in; elke wijziging roept `updateUiState(...)` aan en werkt de UI-state bij.
2. De knop Opslaan is alleen actief wanneer de velden niet leeg zijn. `saveItem()` valideert opnieuw, voorkomt dubbel opslaan en converteert de invoer met `toItem()` naar een `Item`.
3. Een coroutine in `viewModelScope` roept via de repository de DAO aan en zet daarna `isSaved` op `true`. Het scherm reageert daarop in een `LaunchedEffect` en navigeert terug.
4. `HomeViewModel` ontvangt de nieuwe lijst via `Flow`, waarna het startscherm opnieuw wordt weergegeven.

Let op: de huidige validatie controleert alleen of velden niet leeg zijn. Niet-converteerbare prijs- of hoeveelheidstekst wordt bij conversie `0.0` of `0`; dit is geen volledige numerieke validatie. De toetsenbordindeling is geen garantie dat de invoer geldig is.

## 10. Controleer de database-inhoud

De oorspronkelijke codelab gebruikt Android Studio Database Inspector. Die ondersteunt de Android SQLite-bibliotheek, maar niet de meegeleverde SQLite-bibliotheek die deze app via `BundledSQLiteDriver` gebruikt. Ga er daarom niet van uit dat Database Inspector de database van deze app kan openen.

Controleer de werking praktisch:

1. Start bijvoorbeeld de desktopapp met `.\kotlin.bat run -m desktopApp` of de Android-app met `.\kotlin.bat run -m androidApp`; gebruik op macOS/Linux `./kotlin`.
2. Voeg een item toe, controleer de lijst en open de details. Sluit de app en start opnieuw om herstel uit het databasebestand te controleren. Op desktop vind je `item_database.db` in `%APPDATA%\InventoryApp` of `~/.inventoryapp`; sluit de app voordat je het bestand met een SQLite-tool bekijkt.
3. Start de webapp met `.\kotlin.bat run -m webApp`, voeg een item toe en herlaad de pagina: met OPFS blijft het item bewaard. Meldt de browserconsole dat OPFS niet beschikbaar is, dan draait de database in het geheugen en begint hij na herladen leeg.
4. Voer de gedeelde tests uit met `.\kotlin.bat test -m shared`. De JVM-databasetests in [`ItemDaoTest.kt`](../shared/test@jvm/data/ItemDaoTest.kt) gebruiken een tijdelijk databasebestand; [`InventoryNavigationTest.kt`](../shared/test/ui/navigation/InventoryNavigationTest.kt) test de terugnavigatie op de backstack. Deze tests bewijzen niet automatisch dat opslag op elk platform werkt.

Aanvullend op de oorspronkelijke codelab: wijzig een item, verkoop tot de voorraad nul is en verwijder het na bevestiging. Controleer dat de lijst en details overeenkomen. Test iOS afzonderlijk op een Mac en controleer ook navigatie en statusherstel op de beoogde apparaten.

## 11. Bekijk de oplossingscode

Deze repository **is** de KMP/CMP-variant van de oplossing; de relevante bestanden staan in de stappen hierboven. De oorspronkelijke codelab verwijst voor zijn Android-oplossing naar de `room`-branch en voor de starter naar de `starter`-branch. Gebruik die code als vergelijking, niet als vervanging voor de Amper-configuratie en platformbuilders van dit project.

## 12. Samenvatting

- `Item` beschrijft de tabel; `ItemDao` definieert query's en mutaties; `InventoryDatabase` verbindt ze.
- KSP genereert Room-code. De repository verbindt de datalaag met ViewModels en Compose-schermen.
- Gedeelde Kotlin-code wordt gecombineerd met platformspecifieke databasebuilders, SQLite-drivers en dispatchers.
- Navigation 3 beheert getypeerde routes en een expliciete backstack; dit staat los van de Room-opslag.
- Webopslag gebruikt OPFS, met een database in het geheugen als terugval; desktopopslag staat in een vaste gebruikersmap. Controleer persistentie per platform en maak bij schemawijzigingen expliciet een migratieplan.

## 13. Meer leren

- [Oorspronkelijke Room-codelab](https://developer.android.com/codelabs/basic-android-kotlin-compose-persisting-data-room)
- [Room voor Kotlin Multiplatform](https://developer.android.com/kotlin/multiplatform/room)
- [Navigation 3 in Compose Multiplatform](https://kotlinlang.org/docs/multiplatform/compose-navigation-3.html)
- [Kotlin Toolchain](https://kotlin-toolchain.org/dev/)
- [Compose Multiplatform](https://kotlinlang.org/compose-multiplatform/)
- [Project-README met start- en testcommando's](../README.md)
