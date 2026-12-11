package br.com.truckservices.model;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "avaliacao", schema = "public",
        uniqueConstraints = @UniqueConstraint(columnNames = {"servico_id", "avaliador_id"}))
public class Avaliacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servico_id", nullable = false, updatable = false)
    private Servico servico;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "avaliador_id", nullable = false, updatable = false)
    private Usuario avaliador;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "avaliado_id", nullable = false, updatable = false)
    private Usuario avaliado;

    /** De 1 a 5. */
    @Column(name = "nota", nullable = false)
    private Short nota;

    @Column(name = "comentario", length = 500)
    private String comentario;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected Avaliacao() {
    }

    public Avaliacao(Servico servico, Usuario avaliador, Usuario avaliado, Short nota) {
        this.servico = servico;
        this.avaliador = avaliador;
        this.avaliado = avaliado;
        this.nota = nota;
    }

    public Long getId() { return id; }
    public Servico getServico() { return servico; }
    public Usuario getAvaliador() { return avaliador; }
    public Usuario getAvaliado() { return avaliado; }
    public Short getNota() { return nota; }
    public String getComentario() { return comentario; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }

    public void setComentario(String comentario) { this.comentario = comentario; }
}
