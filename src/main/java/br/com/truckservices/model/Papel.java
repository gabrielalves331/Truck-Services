package br.com.truckservices.model;

import br.com.truckservices.model.enums.NomePapel;
import jakarta.persistence.*;

/** Perfil de um usuário. Os três registros já são criados pelo script do banco. */
@Entity
@Table(name = "papel", schema = "public")
public class Papel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Short id;

    @Enumerated(EnumType.STRING)
    @Column(name = "nome", nullable = false, unique = true, length = 30)
    private NomePapel nome;

    protected Papel() {
    }

    public Papel(NomePapel nome) {
        this.nome = nome;
    }

    public Short getId() { return id; }
    public NomePapel getNome() { return nome; }

    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        return outro instanceof Papel papel && nome == papel.getNome();
    }

    @Override
    public int hashCode() {
        return nome == null ? 0 : nome.hashCode();
    }
}
