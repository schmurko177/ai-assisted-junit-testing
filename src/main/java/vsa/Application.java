package vsa;

import jakarta.persistence.*;
import java.util.List;

public class Application {

    public static void main(String[] args) {
        System.out.println("" + novyTovar("P1", 33.3));
        //System.out.println("" + novyTovar("P2", null));
        //System.out.println("" + novyTovar("P3", null));
        //System.out.println("" + tovarBezCeny().size());
        //odstranTovarBezCeny();
        //System.out.println("" + tovarBezCeny().size());
    }
    
    private final static EntityManagerFactory efm = Persistence.createEntityManagerFactory("vsaPU");
    
    public static Long novyTovar(String nazov, Double cena) 
    {
       
       EntityManager em = efm.createEntityManager(); 
       try
       {
            
            TypedQuery<Long>query=em.createQuery
            ("SELECT COUNT(t) FROM Tovar t WHERE t.nazov=:nazov",Long.class);
            
            query.setParameter("nazov", nazov);
            
            if(query.getSingleResult()>0) return null;
            
            Tovar tovar = new Tovar();
            tovar.setNazov(nazov);
            tovar.setCena(cena);
            
            em.getTransaction().begin();
            em.persist(tovar);
            em.getTransaction().commit();
            
            return tovar.getId();
       }
       catch(Exception e)
       {
           if(em.getTransaction().isActive()){em.getTransaction().rollback();}
           return null;
       }
       finally{em.close();}
    }

    public static List<Tovar> tovarBezCeny() 
    {
        EntityManager em = efm.createEntityManager();
        try
        {
            
            TypedQuery<Tovar>query = em.createQuery
            ("SELECT t FROM Tovar t WHERE t.cena IS NULL",Tovar.class);
            
            return query.getResultList();
            
        }
        finally{em.close();}
    }

    public static void odstranTovarBezCeny() 
    {
        EntityManager em = efm.createEntityManager();
        try
        {
            em.getTransaction().begin();
            em.createQuery("DELETE FROM Tovar t WHERE t.cena IS NULL").executeUpdate();
            em.getTransaction().commit();
        }
        finally{em.close();}
    }
    
}
