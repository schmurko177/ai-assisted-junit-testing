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
public class ApplicationTestAlt {

    private static EntityManagerFactory emf;
    private static int BODY;

    @BeforeClass
    public static void init() {
        emf = Persistence.createEntityManagerFactory("vsaPU");
        BODY = 0;
        resetSchema();
    }

    @AfterClass
    public static void finish() {
        if (emf != null) {
            emf.close();
        }
        System.out.println("CELKOVE BODY (ApplicationTestAlt) = " + BODY + "/10");
    }

    @Test
    public void test01_vlozenieTovaru() {
        clearData();

        Long id = Application.novyTovar("AAA", 10.0);
        assertNotNull(id);

        Tovar t = findByNazov("AAA");
        assertNotNull(t);
        assertEquals("AAA", t.getNazov());
        assertEquals(10.0, t.getCena(), 0.0001);

        BODY += 2;
    }

    @Test
    public void test02_duplicitnyNazov() {
        clearData();

        assertNotNull(Application.novyTovar("BBB", 20.0));
        assertNull(Application.novyTovar("BBB", 30.0));

        assertEquals(1, count("SELECT COUNT(t) FROM Tovar t WHERE t.nazov = 'BBB'"));

        BODY += 2;
    }

    @Test
    public void test03_nullCena() {
        clearData();

        Long id = Application.novyTovar("CCC", null);
        assertNotNull(id);

        Tovar t = findByNazov("CCC");
        assertNotNull(t);
        assertNull(t.getCena());

        BODY += 2;
    }

    @Test
    public void test04_tovarBezCeny() {
        clearData();

        Application.novyTovar("D1", null);
        Application.novyTovar("D2", 5.0);
        Application.novyTovar("D3", null);

        List<Tovar> list = Application.tovarBezCeny();
        assertEquals(2, list.size());

        for (Tovar t : list) {
            assertNull(t.getCena());
        }

        BODY += 2;
    }

    @Test
    public void test05_odstranTovarBezCeny() {
        clearData();

        Application.novyTovar("E1", null);
        Application.novyTovar("E2", 99.0);
        Application.novyTovar("E3", null);

        Application.odstranTovarBezCeny();

        assertEquals(1, count("SELECT COUNT(t) FROM Tovar t"));
        assertEquals(1, count("SELECT COUNT(t) FROM Tovar t WHERE t.cena IS NOT NULL"));
        assertEquals(0, count("SELECT COUNT(t) FROM Tovar t WHERE t.cena IS NULL"));

        BODY += 2;
    }

    // --- Pomocne metody pre pracu s JPA/JPQL ---

    private static void resetSchema() {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            try {
                em.createNativeQuery("DROP TABLE IF EXISTS TOVAR").executeUpdate();
            } catch (Exception ignored) {}
            try {
                em.createNativeQuery(
                        "CREATE TABLE TOVAR (" +
                        "ID BIGSERIAL PRIMARY KEY, " +
                        "NAZOV VARCHAR(255) UNIQUE NOT NULL, " +
                        "CENA float8)"
                ).executeUpdate();
            } catch (Exception ignored) {}
            em.getTransaction().commit();
        } finally {
            em.close();
        }
    }

    private static void clearData() {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            em.createQuery("DELETE FROM Tovar t").executeUpdate();
            em.getTransaction().commit();
        } finally {
            em.close();
        }
    }

    private static Tovar findByNazov(String nazov) {
        EntityManager em = emf.createEntityManager();
        try {
            List<Tovar> list = em.createQuery(
                    "SELECT t FROM Tovar t WHERE t.nazov = :nazov",
                    Tovar.class
            ).setParameter("nazov", nazov).getResultList();

            return list.isEmpty() ? null : list.get(0);
        } finally {
            em.close();
        }
    }

    private static long count(String jpql) {
        EntityManager em = emf.createEntityManager();
        try {
            Number n = (Number) em.createQuery(jpql).getSingleResult();
            return n.longValue();
        } finally {
            em.close();
        }
    }
}