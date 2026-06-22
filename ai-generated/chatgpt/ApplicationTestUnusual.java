package vsa;

import org.junit.*;
import jakarta.persistence.*;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.Metamodel;
import jakarta.persistence.metamodel.SingularAttribute;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;


public class ApplicationTestUnusual {

    private static EntityManagerFactory emf;
    private static final AtomicInteger BODY = new AtomicInteger(0);
    private static final List<String> MISSES = new ArrayList<>();

    @BeforeClass
    public static void init() {
        emf = Persistence.createEntityManagerFactory("vsaPU");
    }

    @AfterClass
    public static void finish() {
        System.out.println("BODY: " + BODY.get() + "/10");
        if (!MISSES.isEmpty()) {
            System.out.println("Nesplnené časti:");
            for (String miss : MISSES) {
                System.out.println(" - " + miss);
            }
        }
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
    }

    @Before
    public void cleanBeforeEachTopLevelTest() {
        purgeAll();
    }

    @Test
    public void hodnotenieZadaniaNeobvyklymSposobom() {
        BODY.set(0);
        MISSES.clear();

        checkEntityAndMetamodel();
        checkIdDefinitionAndGeneration();
        checkNazovDefinition();
        checkCenaDefinition();
        checkNovyTovarReturnsId();
        checkNovyTovarReallyPersistsState();
        checkDuplicateNazovReturnsNullWithoutThrow();
        checkTovarBezCenyReturnsAllAndOnlyNullPriceItems();
        checkOdstranTovarBezCenyRemovesNullPriceItems();
        checkOdstranTovarBezCenyKeepsPricedItems();

        Assert.assertEquals("BODY: " + BODY.get() + "/10\n" + joinedMisses(), 10, BODY.get());
    }

    private void checkEntityAndMetamodel() {
        boolean ok = false;
        try {
            Entity entityAnn = Tovar.class.getAnnotation(Entity.class);

            EntityManager em = emf.createEntityManager();
            try {
                Metamodel metamodel = em.getMetamodel();
                EntityType<Tovar> entityType = metamodel.entity(Tovar.class);
                ok = entityAnn != null && entityType != null;
            } finally {
                em.close();
            }
        } catch (Exception ignored) {
            ok = false;
        }
        addPoint(ok, "Trieda Tovar nie je korektne rozpoznaná ako JPA entita v metamodeli.");
    }

    private void checkIdDefinitionAndGeneration() {
        boolean ok = false;
        try {
            EntityManager em = emf.createEntityManager();
            try {
                EntityType<Tovar> type = em.getMetamodel().entity(Tovar.class);
                SingularAttribute<? super Tovar, ?> idAttr = type.getId(Long.class);

                boolean typeOk = idAttr != null && Long.class.equals(idAttr.getJavaType());
                boolean generatedAnnOk =
                        hasAnnotationOnFieldOrAccessor(Tovar.class, "id", Id.class)
                                && hasAnnotationOnFieldOrAccessor(Tovar.class, "id", GeneratedValue.class);

                boolean generatedRuntimeOk = false;
                Object instance = newTovar("GEN_" + UUID.randomUUID(), 13.37);

                EntityTransaction tx = em.getTransaction();
                tx.begin();
                em.persist(instance);
                em.flush();

                Object generatedId = emf.getPersistenceUnitUtil().getIdentifier(instance);
                generatedRuntimeOk = (generatedId instanceof Long) && generatedId != null;

                tx.rollback();
                ok = typeOk && generatedAnnOk && generatedRuntimeOk;
            } finally {
                if (em.isOpen()) {
                    em.close();
                }
            }
        } catch (Exception ignored) {
            ok = false;
        }
        addPoint(ok, "Pole id nemá správny typ Long alebo nie je generované pomocou JPA/DB.");
    }

    private void checkNazovDefinition() {
        boolean ok = false;
        try {
            EntityManager em = emf.createEntityManager();
            try {
                EntityType<Tovar> type = em.getMetamodel().entity(Tovar.class);
                SingularAttribute<? super Tovar, ?> attr = findAttribute(type, "nazov");

                boolean typeOk = attr != null && String.class.equals(attr.getJavaType());

                Column column = getAnnotationOnFieldOrAccessor(Tovar.class, "nazov", Column.class);
                Basic basic = getAnnotationOnFieldOrAccessor(Tovar.class, "nazov", Basic.class);

                boolean uniqueOk = column != null && column.unique();
                boolean notNullOk = (column != null && !column.nullable())
                        || (basic != null && !basic.optional());

                ok = typeOk && uniqueOk && notNullOk;
            } finally {
                em.close();
            }
        } catch (Exception ignored) {
            ok = false;
        }
        addPoint(ok, "Pole nazov nemá typ String alebo nemá správne unique/not null nastavenie.");
    }

    private void checkCenaDefinition() {
        boolean ok = false;
        try {
            purgeAll();

            EntityManager em = emf.createEntityManager();
            try {
                EntityType<Tovar> type = em.getMetamodel().entity(Tovar.class);
                SingularAttribute<? super Tovar, ?> attr = findAttribute(type, "cena");
                boolean typeOk = attr != null && Double.class.equals(attr.getJavaType());

                Object instance = newTovar("NULL_PRICE_" + UUID.randomUUID(), null);

                EntityTransaction tx = em.getTransaction();
                tx.begin();
                em.persist(instance);
                em.flush();

                Object id = emf.getPersistenceUnitUtil().getIdentifier(instance);
                Tovar loaded = em.find(Tovar.class, id);

                boolean nullableOk = loaded != null && readValue(loaded, "cena") == null;

                tx.commit();
                ok = typeOk && nullableOk;
            } finally {
                em.close();
            }
        } catch (Exception ignored) {
            ok = false;
        }
        addPoint(ok, "Pole cena nemá typ Double alebo nie je možné uložiť null hodnotu.");
    }

    private void checkNovyTovarReturnsId() {
        boolean ok = false;
        purgeAll();

        try {
            Long id = Application.novyTovar("APP_ID_" + UUID.randomUUID(), 10.0);
            ok = id != null;
        } catch (Exception ignored) {
            ok = false;
        }

        addPoint(ok, "Metóda novyTovar nevrátila ID nového záznamu.");
    }

    private void checkNovyTovarReallyPersistsState() {
        boolean ok = false;
        purgeAll();

        String nazov = "APP_STATE_" + UUID.randomUUID();
        Double cena = 25.5;

        try {
            Long id = Application.novyTovar(nazov, cena);

            EntityManager em = emf.createEntityManager();
            try {
                Tovar t = em.find(Tovar.class, id);
                ok = t != null
                        && nazov.equals(readValue(t, "nazov"))
                        && Objects.equals(cena, readValue(t, "cena"));
            } finally {
                em.close();
            }
        } catch (Exception ignored) {
            ok = false;
        }

        addPoint(ok, "Metóda novyTovar nevložila korektný záznam so zadaným názvom a cenou.");
    }

    private void checkDuplicateNazovReturnsNullWithoutThrow() {
        boolean ok = false;
        purgeAll();

        String dup = "DUP_" + UUID.randomUUID();

        try {
            Long first = Application.novyTovar(dup, 1.0);
            Long second = Application.novyTovar(dup, 2.0);

            EntityManager em = emf.createEntityManager();
            try {
                List<Tovar> all = em.createQuery("select t from Tovar t", Tovar.class).getResultList();
                long withName = all.stream()
                        .filter(t -> dup.equals(readValue(t, "nazov")))
                        .count();

                ok = first != null && second == null && withName == 1;
            } finally {
                em.close();
            }
        } catch (Exception ignored) {
            ok = false;
        }

        addPoint(ok, "Pri duplicitnom názve metóda novyTovar nevrátila null alebo vyhodila výnimku.");
    }

    private void checkTovarBezCenyReturnsAllAndOnlyNullPriceItems() {
        boolean ok = false;
        purgeAll();

        String a = "A_" + UUID.randomUUID();
        String b = "B_" + UUID.randomUUID();
        String c = "C_" + UUID.randomUUID();
        String d = "D_" + UUID.randomUUID();

        seed(
                tuple(a, null),
                tuple(b, 11.0),
                tuple(c, null),
                tuple(d, 19.9)
        );

        try {
            List<Tovar> result = Application.tovarBezCeny();

            Set<String> names = result.stream()
                    .map(t -> (String) readValue(t, "nazov"))
                    .collect(Collectors.toSet());

            boolean allNull = result.stream()
                    .allMatch(t -> readValue(t, "cena") == null);

            ok = result.size() == 2
                    && allNull
                    && names.contains(a)
                    && names.contains(c)
                    && !names.contains(b)
                    && !names.contains(d);
        } catch (Exception ignored) {
            ok = false;
        }

        addPoint(ok, "Metóda tovarBezCeny nevrátila presne všetky tovary bez ceny.");
    }

    private void checkOdstranTovarBezCenyRemovesNullPriceItems() {
        boolean ok = false;
        purgeAll();

        String x = "X_" + UUID.randomUUID();
        String y = "Y_" + UUID.randomUUID();
        String z = "Z_" + UUID.randomUUID();

        seed(
                tuple(x, null),
                tuple(y, 3.0),
                tuple(z, null)
        );

        try {
            Application.odstranTovarBezCeny();

            EntityManager em = emf.createEntityManager();
            try {
                List<Tovar> remaining = allTovar(em);
                long nullCount = remaining.stream()
                        .filter(t -> readValue(t, "cena") == null)
                        .count();

                ok = nullCount == 0;
            } finally {
                em.close();
            }
        } catch (Exception ignored) {
            ok = false;
        }

        addPoint(ok, "Metóda odstranTovarBezCeny neodstránila všetky tovary s null cenou.");
    }

    private void checkOdstranTovarBezCenyKeepsPricedItems() {
        boolean ok = false;
        purgeAll();

        String keep1 = "KEEP1_" + UUID.randomUUID();
        String keep2 = "KEEP2_" + UUID.randomUUID();
        String drop1 = "DROP1_" + UUID.randomUUID();

        seed(
                tuple(keep1, 7.5),
                tuple(keep2, 8.5),
                tuple(drop1, null)
        );

        try {
            Application.odstranTovarBezCeny();

            EntityManager em = emf.createEntityManager();
            try {
                List<Tovar> remaining = allTovar(em);

                Set<String> names = remaining.stream()
                        .map(t -> (String) readValue(t, "nazov"))
                        .collect(Collectors.toSet());

                boolean noNulls = remaining.stream()
                        .noneMatch(t -> readValue(t, "cena") == null);

                ok = remaining.size() == 2
                        && noNulls
                        && names.contains(keep1)
                        && names.contains(keep2)
                        && !names.contains(drop1);
            } finally {
                em.close();
            }
        } catch (Exception ignored) {
            ok = false;
        }

        addPoint(ok, "Metóda odstranTovarBezCeny odstránila aj tovary, ktoré cenu mali.");
    }

    private void purgeAll() {
        EntityManager em = emf.createEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.createQuery("delete from Tovar").executeUpdate();
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) {
                tx.rollback();
            }
        } finally {
            em.close();
        }
    }

    private void seed(Object[]... items) {
        EntityManager em = emf.createEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            for (Object[] item : items) {
                String nazov = (String) item[0];
                Double cena = (Double) item[1];
                Object entity = newTovar(nazov, cena);
                em.persist(entity);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Seed zlyhal.", e);
        } finally {
            em.close();
        }
    }

    private Object[] tuple(String nazov, Double cena) {
        return new Object[]{nazov, cena};
    }

    private List<Tovar> allTovar(EntityManager em) {
        CriteriaQuery<Tovar> cq = em.getCriteriaBuilder().createQuery(Tovar.class);
        cq.select(cq.from(Tovar.class));
        return em.createQuery(cq).getResultList();
    }

    private void addPoint(boolean ok, String missMessage) {
        if (ok) {
            BODY.incrementAndGet();
        } else {
            MISSES.add(missMessage);
        }
    }

    private String joinedMisses() {
        if (MISSES.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder("Nesplnené:\n");
        for (String miss : MISSES) {
            sb.append(" - ").append(miss).append('\n');
        }
        return sb.toString();
    }

    private SingularAttribute<? super Tovar, ?> findAttribute(EntityType<Tovar> type, String name) {
        for (SingularAttribute<? super Tovar, ?> a : type.getSingularAttributes()) {
            if (name.equals(a.getName())) {
                return a;
            }
        }
        return null;
    }

    private <A extends Annotation> boolean hasAnnotationOnFieldOrAccessor(Class<?> clazz, String property, Class<A> annType) {
        return getAnnotationOnFieldOrAccessor(clazz, property, annType) != null;
    }

    private <A extends Annotation> A getAnnotationOnFieldOrAccessor(Class<?> clazz, String property, Class<A> annType) {
        try {
            Field f = clazz.getDeclaredField(property);
            A ann = f.getAnnotation(annType);
            if (ann != null) {
                return ann;
            }
        } catch (NoSuchFieldException ignored) {
        }

        String suffix = Character.toUpperCase(property.charAt(0)) + property.substring(1);
        for (String getterName : Arrays.asList("get" + suffix, "is" + suffix)) {
            try {
                Method m = clazz.getMethod(getterName);
                A ann = m.getAnnotation(annType);
                if (ann != null) {
                    return ann;
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private Object newTovar(String nazov, Double cena) {
        try {
            Constructor<Tovar> c = Tovar.class.getDeclaredConstructor();
            c.setAccessible(true);
            Tovar instance = c.newInstance();

            writeValue(instance, "nazov", nazov);
            writeValue(instance, "cena", cena);

            return instance;
        } catch (Exception e) {
            throw new RuntimeException("Nepodarilo sa vytvoriť inštanciu Tovar cez reflection.", e);
        }
    }

    private void writeValue(Object target, String property, Object value) {
        String suffix = Character.toUpperCase(property.charAt(0)) + property.substring(1);

        for (Method m : target.getClass().getMethods()) {
            if (m.getName().equals("set" + suffix) && m.getParameterCount() == 1) {
                try {
                    m.invoke(target, value);
                    return;
                } catch (Exception e) {
                    throw new RuntimeException("Nepodarilo sa nastaviť " + property + " setterom.", e);
                }
            }
        }

        try {
            Field f = target.getClass().getDeclaredField(property);
            f.setAccessible(true);
            f.set(target, value);
            return;
        } catch (Exception e) {
            throw new RuntimeException("Nepodarilo sa nastaviť " + property + " cez field access.", e);
        }
    }

    private Object readValue(Object target, String property) {
        String suffix = Character.toUpperCase(property.charAt(0)) + property.substring(1);

        for (String getterName : Arrays.asList("get" + suffix, "is" + suffix)) {
            try {
                Method m = target.getClass().getMethod(getterName);
                return m.invoke(target);
            } catch (Exception ignored) {
            }
        }

        try {
            Field f = target.getClass().getDeclaredField(property);
            f.setAccessible(true);
            return f.get(target);
        } catch (Exception e) {
            throw new RuntimeException("Nepodarilo sa prečítať " + property + ".", e);
        }
    }
}
