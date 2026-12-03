# Item Giver (NeoForge 1.21.1, client)

Сборка: установите JDK 21 и Gradle (или скопируйте gradlew из NeoForge MDK), затем:

    gradle build

Готовый мод: build/libs/itemgiver-1.0.0.jar -> положить в папку mods.
Запуск из среды разработки: gradle runClient

Управление: G - открыть список; ЛКМ - 1 предмет; Shift+ЛКМ - полный стак; колесо - страницы.

Работает в креативе (даже на серверах) и там, где у вас есть право на /give (одиночная игра с читами, оператор).
Версию NeoForge можно поменять в build.gradle (neoForge.version).
