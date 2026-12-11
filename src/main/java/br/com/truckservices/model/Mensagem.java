package br.com.truckservices.model;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "mensagem", schema = "public")
public class Mensagem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servico_id", nullable = false, updatable = false)
    private Servico servico;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "remetente_id", nullable = false, updatable = false)
    private Usuario remetente;

    @Column(name = "conteudo", nullable = false, columnDefinition = "text")
    private String conteudo;

    @CreationTimestamp
    @Column(name = "enviada_em", nullable = false, updatable = false)
    private OffsetDateTime enviadaEm;

    @Column(name = "lida", nullable = false)
    private boolean lida;

    protected Mensagem() {
    }

    public Mensagem(Servico servico, Usuario remetente, String conteudo) {
        this.servico = servico;
        this.remetente = remetente;
        this.conteudo = conteudo;
    }

    public Long getId() { return id; }
    public Servico getServico() { return servico; }
    public Usuario getRemetente() { return remetente; }
    public String getConteudo() { return conteudo; }
    public OffsetDateTime getEnviadaEm() { return enviadaEm; }
    public boolean isLida() { return lida; }
}
