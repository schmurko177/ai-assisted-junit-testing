package vsa;

import jakarta.persistence.Column;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Persistence;
import jakarta.persistence.Table;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

public class ApplicationTestOriginal {

    private static EntityManagerFactory emf;

    @BeforeClass
    public static void setUpClass() {
        emf = Persistence.createEntityManagerFactory("vsaPU");
    }

    @AfterClass
    public static void tearDownClass() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
    }

    @Test
    public void ohodnotRiesenieOriginalnymSposobom() {
        int body = 0;
        StringBuilder report = new StringBuilder();

        body += ohodnotTypyPoli(report);                  // 1 bod
        body += ohodnotJPAAnotacie(report);              // 1 bod
        body += ohodnotNovyTovarAVlozenie(report);       // 2 body
        body += ohodnotDuplicituATovarBezCeny(report);   // 3 body
        body += ohodnotOdstranenieBezCeny(report);       // 3 body

        System.out.println(report.toString());
        System.out.println("BODY: " + body + "/10");
    }

    private int ohodnotTypyPoli(StringBuilder report) {
        try {
            Field id = Tovar.class.getDeclaredField("id");
            Field nazov = Tovar.class.getDeclaredField("nazov");
            Field cena = Tovar.class.getDeclaredField("cena");

            boolean ok =
                    id.getType().equals(Long.class)
                    && nazov.getType().equals(String.class)
                    && cena.getType().equals(Double.class);

            if (ok) {
                report.append("[1b] Typy polí v entite Tovar sú správne.\n");
                return 1;
            } else {
                report.append("[0b/1b] Typy polí v entite Tovar nie sú správne.\n");
                return 0;
            }
        } catch (Exception e) {
            report.append("[0b/1b] Nepodarilo sa overiť typy polí: ")
                    .append(e.getClass().getSimpleName()).append("\n");
            return 0;
        }
    }

    private int ohodnotJPAAnotacie(StringBuilder report) {
        try {
            if (!Tovar.class.isAnnotationPresent(jakarta.persistence.Entity.class)) {
                report.append("[0b/1b] Trieda Tovar nemá anotáciu @Entity.\n");
                return 0;
            }

            Table table = Tovar.class.getAnnotation(Table.class);
            if (table == null || !"TOVAR".equalsIgnoreCase(table.name())) {
                report.append("[0b/1b] Trieda Tovar nemá správnu anotáciu @Table(name=\"TOVAR\").\n");
                return 0;
            }

            Field id = Tovar.class.getDeclaredField("id");
            Field nazov = Tovar.class.getDeclaredField("nazov");
            Field cena = Tovar.class.getDeclaredField("cena");

            boolean idOk = id.isAnnotationPresent(Id.class)
                    && id.isAnnotationPresent(GeneratedValue.class)
                    && id.getAnnotation(GeneratedValue.class).strategy() == GenerationType.IDENTITY;

            Column nazovColumn = nazov.getAnnotation(Column.class);
            boolean nazovOk = nazovColumn != null
                    && "NAZOV".equalsIgnoreCase(nazovColumn.name())
                    && !nazovColumn.nullable()
                    && nazovColumn.unique();

            Column cenaColumn = cena.getAnnotation(Column.class);
            boolean cenaOk = cenaColumn != null
                    && "CENA".equalsIgnoreCase(cenaColumn.name())
                    && cenaColumn.nullable();

            if (idOk && nazovOk && cenaOk) {
                report.append("[1b] JPA anotácie entity Tovar sú správne.\n");
                return 1;
            } else {
                report.append("[0b/1b] JPA anotácie entity Tovar nie sú úplne správne.\n");
                return 0;
            }
        } catch (Exception e) {
            report.append("[0b/1b] Nepodarilo sa overiť anotácie: ")
                    .append(e.getClass().getSimpleName()).append("\n");
            return 0;
        }
    }

    private int ohodnotNovyTovarAVlozenie(StringBuilder report) {
        vycistiTabulku();

        try {
            Long id1 = Application.novyTovar("ORIG_A", 12.50);
            Long id2 = Application.novyTovar("ORIG_B", null);

            List<Tovar> vsetky = nacitajVsetko();
            Tovar a = najdiPodlaNazvu(vsetky, "ORIG_A");
            Tovar b = najdiPodlaNazvu(vsetky, "ORIG_B");

            int body = 0;

            boolean prveVlozenieOk = id1 != null
                    && a != null
                    && a.getId() != null
                    && a.getNazov().equals("ORIG_A")
                    && a.getCena() != null
                    && Double.valueOf(12.50).equals(a.getCena());

            if (prveVlozenieOk) {
                body += 1;
            }

            boolean nullCenaOk = id2 != null
                    && b != null
                    && b.getId() != null
                    && b.getNazov().equals("ORIG_B")
                    && b.getCena() == null;

            if (nullCenaOk) {
                body += 1;
            }

            report.append("[").append(body).append("b/2b] novyTovar vloží záznam a zvládne aj cenu null.\n");
            return body;
        } catch (Exception e) {
            report.append("[0b/2b] Chyba pri overovaní novyTovar: ")
                    .append(e.getClass().getSimpleName()).append("\n");
            return 0;
        } finally {
            vycistiTabulku();
        }
    }

    private int ohodnotDuplicituATovarBezCeny(StringBuilder report) {
        vycistiTabulku();

        try {
            Application.novyTovar("UNIKAT", 5.0);
            Long duplicitneId = Application.novyTovar("UNIKAT", 7.0);

            Application.novyTovar("BEZ_CENY_1", null);
            Application.novyTovar("BEZ_CENY_2", null);
            Application.novyTovar("S_CENOU", 99.9);

            List<Tovar> bezCeny = Application.tovarBezCeny();

            int body = 0;

            boolean duplicitaOk = duplicitneId == null
                    && pocetPodlaNazvu(nacitajVsetko(), "UNIKAT") == 1;
            if (duplicitaOk) {
                body += 1;
            }

            boolean zoznamNieJeNull = bezCeny != null;
            boolean vsetkySuBezCeny = zoznamNieJeNull && vsetkyMajuNullCenu(bezCeny);
            boolean vraciaPresneDva = zoznamNieJeNull && bezCeny.size() == 2;
            boolean obsahySedia = zoznamNieJeNull && obsahujeNazvy(bezCeny, "BEZ_CENY_1", "BEZ_CENY_2");

            if (vsetkySuBezCeny && vraciaPresneDva) {
                body += 1;
            }
            if (obsahySedia) {
                body += 1;
            }

            report.append("[").append(body).append("b/3b] Duplicitný názov vracia null a tovarBezCeny vracia správne dáta.\n");
            return body;
        } catch (Exception e) {
            report.append("[0b/3b] Chyba pri overovaní duplicity alebo tovarBezCeny: ")
                    .append(e.getClass().getSimpleName()).append("\n");
            return 0;
        } finally {
            vycistiTabulku();
        }
    }

    private int ohodnotOdstranenieBezCeny(StringBuilder report) {
        vycistiTabulku();

        try {
            Application.novyTovar("ZOSTAVA", 10.0);
            Application.novyTovar("MAZAT_1", null);
            Application.novyTovar("MAZAT_2", null);
            Application.novyTovar("TIEZ_ZOSTAVA", 25.0);

            Application.odstranTovarBezCeny();

            List<Tovar> poMazani = nacitajVsetko();
            List<Tovar> bezCenyPoMazani = Application.tovarBezCeny();

            int body = 0;

            boolean nullCenyOdstranene = bezCenyPoMazani != null && bezCenyPoMazani.isEmpty();
            if (nullCenyOdstranene) {
                body += 1;
            }

            boolean ostaliLenDva = poMazani.size() == 2;
            if (ostaliLenDva) {
                body += 1;
            }

            boolean spravneZostali = obsahujeNazvy(poMazani, "ZOSTAVA", "TIEZ_ZOSTAVA")
                    && !obsahujeNazov(poMazani, "MAZAT_1")
                    && !obsahujeNazov(poMazani, "MAZAT_2");

            if (spravneZostali) {
                body += 1;
            }

            report.append("[").append(body).append("b/3b] odstranTovarBezCeny odstráni len tovary bez ceny.\n");
            return body;
        } catch (Exception e) {
            report.append("[0b/3b] Chyba pri overovaní odstranTovarBezCeny: ")
                    .append(e.getClass().getSimpleName()).append("\n");
            return 0;
        } finally {
            vycistiTabulku();
        }
    }

    private void vycistiTabulku() {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            em.createQuery("DELETE FROM Tovar t").executeUpdate();
            em.getTransaction().commit();
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    private List<Tovar> nacitajVsetko() {
        EntityManager em = emf.createEntityManager();
        try {
            return em.createQuery("SELECT t FROM Tovar t", Tovar.class).getResultList();
        } finally {
            em.close();
        }
    }

    private Tovar najdiPodlaNazvu(List<Tovar> tovary, String nazov) {
        for (Tovar t : tovary) {
            if (nazov.equals(t.getNazov())) {
                return t;
            }
        }
        return null;
    }

    private int pocetPodlaNazvu(List<Tovar> tovary, String nazov) {
        int pocet = 0;
        for (Tovar t : tovary) {
            if (nazov.equals(t.getNazov())) {
                pocet++;
            }
        }
        return pocet;
    }

    private boolean vsetkyMajuNullCenu(List<Tovar> tovary) {
        for (Tovar t : tovary) {
            if (t.getCena() != null) {
                return false;
            }
        }
        return true;
    }

    private boolean obsahujeNazov(List<Tovar> tovary, String nazov) {
        for (Tovar t : tovary) {
            if (nazov.equals(t.getNazov())) {
                return true;
            }
        }
        return false;
    }

    private boolean obsahujeNazvy(List<Tovar> tovary, String... nazvy) {
        Set<String> ocakavane = new HashSet<>();
        for (String nazov : nazvy) {
            ocakavane.add(nazov);
        }

        Set<String> skutocne = new HashSet<>();
        for (Tovar t : tovary) {
            skutocne.add(t.getNazov());
        }

        return skutocne.containsAll(ocakavane);
    }
}