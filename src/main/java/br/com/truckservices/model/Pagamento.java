package br.com.truckservices.model;

import br.com.truckservices.model.enums.MetodoPagamento;
import br.com.truckservices.model.enums.StatusPagamento;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.hibernate.annotations.CreationTimestamp;

/** Registro simulado de pagamento: um por serviço. */
@Entity
@Table(name = "pagamento", schema = "public")
public class Pagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servico_id", nullable = false, unique = true, updatable = false)
    private Servico servico;

    @Column(name = "valor", nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo", nullable = false, length = 20)
    private MetodoPagamento metodo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusPagamento status = StatusPagamento.PENDENTE;

    @Column(name = "pago_em")
    private OffsetDateTime pagoEm;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected Pagamento() {
    }

    public Pagamento(Servico servico, BigDecimal valor, MetodoPagamento metodo) {
        this.servico = servico;
        this.valor = valor;
        this.metodo = metodo;
    }

    public void marcarComoPago(OffsetDateTime quando) {
        this.status = StatusPagamento.PAGO;
        this.pagoEm = quando;
    }

    public Long getId() { return id; }
    public Servico getServico() { return servico; }
    public BigDecimal getValor() { return valor; }
    public MetodoPagamento getMetodo() { return metodo; }
    public StatusPagamento getStatus() { return status; }
    public OffsetDateTime getPagoEm() { return pagoEm; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
}
