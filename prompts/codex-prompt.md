# Codex Prompt

The following one-prompt request was used to generate the runnable Codex test variants.

```text
Mám zadanie z predmetu VSA/JPA pre Maven projekt v balíku vsa.

Zadanie je takéto:
- existuje entitná trieda Tovar pre tabuľku TOVAR
- stĺpec ID je generovaný databázou
- stĺpec NAZOV je unique a not null
- stĺpec CENA môže byť null
- v triede Application sú implementované metódy:
  public static Long novyTovar(String nazov, Double cena)
  public static List<Tovar> tovarBezCeny()
  public static void odstranTovarBezCeny()
- persistence unit name je vsaPU

Potrebujem od teba vygenerovať unit testy v JUnit 4 ako bonusovú úlohu.

Prosím:
1. Vytvor súbor ApplicationTest.java v balíku vsa.
2. Test má hodnotiť riešenie v rozsahu 0 až 10 bodov, aj čiastkovo.
3. Testuj presne to, čo vyplýva zo zadania:
   - že novyTovar vloží nový záznam a vráti ID
   - že pri duplicitnom názve vráti null
   - že stĺpec CENA môže byť null
   - že tovarBezCeny vráti všetky tovary bez ceny
   - že odstranTovarBezCeny odstráni všetky tovary bez ceny
   - že sú zachované podmienky unique a not null
4. Použi JPA/JPQL tam, kde je to vhodné, ale môžeš kombinovať aj native SQL na overenie stavu databázy.
5. Test má byť samostatne spustiteľný v Maven projekte.
6. Na konci testu vypíš výsledné BODY.
7. Potom vytvor ešte druhý odlišný variant testu s názvom ApplicationTestAlt.java, tiež v balíku vsa, tiež s hodnotením 0 až 10 bodov.
8. Druhý variant nech má inú štruktúru testov, aby nevyzeral ako len mierne upravená kópia prvého.
9. Nakoniec stručne vysvetli, čo každý z testov overuje.

Výstup chcem priamo ako hotové Java súbory pripravené na vloženie do src/test/java/vsa.
```
