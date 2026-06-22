package vsa;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.util.List;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runners.MethodSorters;

import static org.junit.Assert.*;

@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class ApplicationTest {

    private static EntityManagerFactory emf;
    private static int BODY;

    @BeforeClass
    public static void setUpClass() {
        emf = Persistence.createEntityManagerFactory("vsaPU");
        BODY = 0;
    }

    @AfterClass
    public static void tearDownClass() {
        if (emf != null) {
            emf.close();
        }
        System.out.println("CELKOVE BODY (ApplicationTest) = " + BODY + "/10");
    }

    @Test
    public void test01_novyTovarVytvoriZaznam() {
        dropTable();
        createTable();
        Long id = Application.novyTovar("P0", 12.5);
        assertNotNull("novyTovar vratil null", id);

        EntityManager em = emf.createEntityManager();
        try {
            List<?> rows = em.createNativeQuery("SELECT ID, NAZOV, CENA FROM TOVAR").getResultList();
            assertEquals("V tabulke ma byt 1 zaznam", 1, rows.size());

            Object[] row = (Object[]) rows.get(0);
            assertEquals("P0", row[1]);
            assertEquals(12.5, ((Number) row[2]).doubleValue(), 0.0001);
        } finally {
            em.close();
        }
        BODY += 2;
    }

    @Test
    public void test02_strukturaTabulky() {
        assertTrue("CENA ma vediet byt NULL", insertRow(2L, "P1", null));
        assertTrue("NAZOV ma byt NOT NULL", insertMustFail("INSERT INTO TOVAR (ID, NAZOV, CENA) VALUES (3, NULL, 10.0)"));
        assertTrue("NAZOV ma byt UNIQUE", insertMustFail("INSERT INTO TOVAR (ID, NAZOV, CENA) VALUES (4, 'P0', 15.0)"));
        BODY += 3;
    }

    @Test
    public void test03_novyTovarDuplicitnyNazov() {
        Long id = null;
        try {
            id = Application.novyTovar("P0", 99.9);
        } catch (Exception e) {
            fail("Metoda nesmie vyhodit vynimku pri duplicite, ma vratit null");
        }

        assertNull("Pri duplicitnom nazve sa ma vratit null", id);
        assertEquals("V tabulke ma ostat len jeden tovar s nazvom P0", 1, countRows("SELECT COUNT(*) FROM TOVAR WHERE NAZOV = 'P0'"));
        BODY += 2;
    }

    @Test
    public void test04_tovarBezCeny() {
        dropTable();
        createTable();

        insertRow(11L, "A", null);
        insertRow(12L, "B", 20.0);
        insertRow(13L, "C", null);

        List<Tovar> list = Application.tovarBezCeny();
        assertEquals("Maju sa vratit 2 tovary bez ceny", 2, list.size());

        for (Tovar t : list) {
            assertNull("Kazdy vrateny tovar ma mat cenu null", t.getCena());
        }
        BODY += 2;
    }

    @Test
    public void test05_odstranTovarBezCeny() {
        dropTable();
        createTable();

        insertRow(21L, "X", null);
        insertRow(22L, "Y", 50.0);
        insertRow(23L, "Z", null);

        Application.odstranTovarBezCeny();

        assertEquals(1, countRows("SELECT COUNT(*) FROM TOVAR"));
        assertEquals(1, countRows("SELECT COUNT(*) FROM TOVAR WHERE CENA IS NOT NULL"));
        assertEquals(0, countRows("SELECT COUNT(*) FROM TOVAR WHERE CENA IS NULL"));
        BODY += 1;
    }

    // --- Pomocne metody pre pracu so schemou ---

    private static void dropTable() {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            try {
                em.createNativeQuery("DROP TABLE IF EXISTS TOVAR").executeUpdate();
            } catch (Exception e) {
                em.getTransaction().rollback();
                em.getTransaction().begin();
                try {
                    em.createNativeQuery("DROP TABLE TOVAR").executeUpdate();
                } catch (Exception ignored) {}
            }
            em.getTransaction().commit();
        } finally {
            em.close();
        }
    }

    private static void createTable() {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            em.createNativeQuery(
                "CREATE TABLE TOVAR (" +
                "ID BIGSERIAL PRIMARY KEY, " +
                "NAZOV VARCHAR(255) UNIQUE NOT NULL, " +
                "CENA float8" +
                ")"
            ).executeUpdate();
            em.getTransaction().commit();
        } finally {
            em.close();
        }
    }

    private static boolean insertRow(Long id, String nazov, Double cena) {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            String sql;
            if (nazov == null && cena == null) {
                sql = "INSERT INTO TOVAR (ID, NAZOV, CENA) VALUES (" + id + ", NULL, NULL)";
            } else if (nazov == null) {
                sql = "INSERT INTO TOVAR (ID, NAZOV, CENA) VALUES (" + id + ", NULL, " + cena + ")";
            } else if (cena == null) {
                sql = "INSERT INTO TOVAR (ID, NAZOV, CENA) VALUES (" + id + ", '" + nazov + "', NULL)";
            } else {
                sql = "INSERT INTO TOVAR (ID, NAZOV, CENA) VALUES (" + id + ", '" + nazov + "', " + cena + ")";
            }
            em.createNativeQuery(sql).executeUpdate();
            em.getTransaction().commit();
            return true;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            return false;
        } finally {
            em.close();
        }
    }

    private static boolean insertMustFail(String sql) {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            em.createNativeQuery(sql).executeUpdate();
            em.getTransaction().commit();
            return false;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            return true;
        } finally {
            em.close();
        }
    }

    private static long countRows(String sql) {
        EntityManager em = emf.createEntityManager();
        try {
            Number n = (Number) em.createNativeQuery(sql).getSingleResult();
            return n.longValue();
        } finally {
            em.close();
        }
    }
}