## Telefonní účet – výpočet částky k úhradě

Tento projekt je jednoduchý Maven modul v jazyce Java, který počítá částku k úhradě za telefonní účet podle výpisu hovorů.

Implementuje rozhraní z testovacího zadání:

```java
package com.phonecompany.billing;

import java.math.BigDecimal;

public interface TelephoneBillCalculator {
    BigDecimal calculate(String phoneLog);
}
```

### Formát vstupu

Metoda `calculate` očekává vstupní řetězec `phoneLog`, který obsahuje výpis hovorů ve formátu CSV, každý hovor na jednom řádku:

- **Telefonní číslo** – pouze číslice, např. `420774567453`
- **Začátek hovoru** – formát `dd-MM-yyyy HH:mm:ss`
- **Konec hovoru** – formát `dd-MM-yyyy HH:mm:ss`

Příklad vstupu:

```text
420774577453,13-01-2020 18:10:15,13-01-2020 18:12:57
420776562353,18-01-2020 08:59:20,18-01-2020 09:10:00
```

Pro účely tohoto zadání se předpokládá, že vstupní data **striktně splňují** uvedený formát (není řešena robustní validace chybných řádků).

### Pravidla účtování

Výpočet ceny vychází z následujících pravidel:

- **Základní minutová sazba**
  - V intervalu **\<08:00:00, 16:00:00)** je sazba **1,00 Kč** za každou započatou minutu.
  - Mimo tento interval je sazba **0,50 Kč** za každou započatou minutu.
  - Pro každou minutu hovoru je směrodatný čas **začátku dané minuty**.

- **Sleva pro hovory delší než pět minut**
  - Pro hovory, které trvají déle než 5 započatých minut, platí pro **každou další započatou minutu** (od 6. minuty dál) snížená sazba **0,20 Kč**, a to **bez ohledu na denní dobu**.

- **Promo akce operátora**
  - Hovory na **nejčastěji volané číslo** v rámci celého výpisu **nejsou zpoplatněny**.
  - V případě, že je takových čísel více, nezpoplatněny budou hovory na číslo s **aritmeticky nejvyšší hodnotou** (porovnání číselné hodnoty telefonního čísla).

### Architektura řešení

Hlavní části modulu:

- `TelephoneBillCalculator` – rozhraní definované zadáním.
- `TelephoneBillCalculatorImpl` – implementace logiky účtování:
  - parsuje výpis volání pomocí `PhoneLogParser`,
  - vybere promo číslo podle frekvence výskytu a aritmetické hodnoty,
  - spočítá cenu každého hovoru podle tarifních pravidel a promo akce.
- `Call` – `record` představující jeden telefonní hovor (číslo, začátek, konec).
- `PhoneLogParser` – pomocná třída, která převádí textový výpis (`String`) na seznam objektů `Call`.

Implementace používá `java.time` API (`LocalDateTime`, `LocalTime`) a `BigDecimal` pro přesnou práci s penězi.

### Build a spuštění testů

Projekt používá **Maven**.

- **Sestavení projektu:**

```bash
mvn clean install
```

- **Spuštění jednotkových testů:**

```bash
mvn test
```

Jednotkové testy (`TelephoneBillCalculatorImplTest`) pokrývají:

- výpočet při prázdném logu,
- logiku promo čísla včetně tie-breaku podle aritmeticky nejvyššího čísla,
- zaokrouhlování započatých minut (1s, 60s, 61s),
- uplatnění slevy po páté minutě,
- hranice denní/nižší sazby (časové body 07:59:30/08:00:00 a 15:59:30/16:00:00).

