package vsa;

import jakarta.persistence.*;

@Entity
@Table(name="TOVAR")
public class Tovar
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="ID")
    private Long id;
    
    @Column(name="NAZOV",nullable=false,unique=true)
    private String nazov;
    
    @Column(name="CENA",nullable=true)
    private Double cena;

    public void setId(Long id) {
        this.id = id;
    }

    public void setNazov(String nazov) {
        this.nazov = nazov;
    }

    public void setCena(Double cena) {
        this.cena = cena;
    }

    public Long getId() {
        return id;
    }

    public String getNazov() {
        return nazov;
    }

    public Double getCena() {
        return cena;
    }
    
    
}
