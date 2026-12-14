package br.com.truckservices.model;

import br.com.truckservices.model.enums.StatusServico;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Point;

/**
 * Solicitação de transporte. O status não tem setter de propósito:
 * a mudança é feita por ServicoRepository.atualizarStatus.
 */
@Entity
@Table(name = "servico", schema = "public")
public class Servico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "demandante_id", nullable = false, updatable = false)
    private Usuario demandante;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "motorista_id", nullable = false, updatable = false)
    private Usuario motorista;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "veiculo_id", nullable = false, updatable = false)
    private Veiculo veiculo;

    @Column(name = "tipo_carga", length = 60)
    private String tipoCarga;

    @Column(name = "descricao_carga", columnDefinition = "text")
    private String descricaoCarga;

    @Column(name = "peso_kg", precision = 10, scale = 2)
    private BigDecimal pesoKg;

    @Column(name = "volume_m3", precision = 8, scale = 2)
    private BigDecimal volumeM3;

    @Column(name = "origem_endereco")
    private String origemEndereco;

    @JdbcTypeCode(SqlTypes.GEOGRAPHY)
    @Column(name = "origem_localizacao", columnDefinition = "geography(Point,4326)")
    private Point origemLocalizacao;

    @Column(name = "destino_endereco")
    private String destinoEndereco;

    @JdbcTypeCode(SqlTypes.GEOGRAPHY)
    @Column(name = "destino_localizacao", columnDefinition = "geography(Point,4326)")
    private Point destinoLocalizacao;

    @Column(name = "data_agendada")
    private OffsetDateTime dataAgendada;

    @Column(name = "precisa_ajudante", nullable = false)
    private boolean precisaAjudante;

    @Column(name = "valor_acordado", precision = 10, scale = 2)
    private BigDecimal valorAcordado;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusServico status = StatusServico.SOLICITADO;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @UpdateTimestamp
    @Column(name = "atualizado_em", nullable = false)
    private OffsetDateTime atualizadoEm;

    protected Servico() {
    }

    /** O motorista é sempre o dono do veículo escolhido. */
    public Servico(Usuario demandante, Veiculo veiculo) {
        this.demandante = demandante;
        this.veiculo = veiculo;
        this.motorista = veiculo.getProprietario();
    }

    public Long getId() { return id; }
    public Usuario getDemandante() { return demandante; }
    public Usuario getMotorista() { return motorista; }
    public Veiculo getVeiculo() { return veiculo; }
    public String getTipoCarga() { return tipoCarga; }
    public String getDescricaoCarga() { return descricaoCarga; }
    public BigDecimal getPesoKg() { return pesoKg; }
    public BigDecimal getVolumeM3() { return volumeM3; }
    public String getOrigemEndereco() { return origemEndereco; }
    public Point getOrigemLocalizacao() { return origemLocalizacao; }
    public String getDestinoEndereco() { return destinoEndereco; }
    public Point getDestinoLocalizacao() { return destinoLocalizacao; }
    public OffsetDateTime getDataAgendada() { return dataAgendada; }
    public boolean isPrecisaAjudante() { return precisaAjudante; }
    public BigDecimal getValorAcordado() { return valorAcordado; }
    public StatusServico getStatus() { return status; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
    public OffsetDateTime getAtualizadoEm() { return atualizadoEm; }

    public void setTipoCarga(String tipoCarga) { this.tipoCarga = tipoCarga; }
    public void setDescricaoCarga(String descricaoCarga) { this.descricaoCarga = descricaoCarga; }
    public void setPesoKg(BigDecimal pesoKg) { this.pesoKg = pesoKg; }
    public void setVolumeM3(BigDecimal volumeM3) { this.volumeM3 = volumeM3; }
    public void setOrigemEndereco(String origemEndereco) { this.origemEndereco = origemEndereco; }
    public void setOrigemLocalizacao(Point origemLocalizacao) { this.origemLocalizacao = origemLocalizacao; }
    public void setDestinoEndereco(String destinoEndereco) { this.destinoEndereco = destinoEndereco; }
    public void setDestinoLocalizacao(Point destinoLocalizacao) { this.destinoLocalizacao = destinoLocalizacao; }
    public void setDataAgendada(OffsetDateTime dataAgendada) { this.dataAgendada = dataAgendada; }
    public void setPrecisaAjudante(boolean precisaAjudante) { this.precisaAjudante = precisaAjudante; }
    public void setValorAcordado(BigDecimal valorAcordado) { this.valorAcordado = valorAcordado; }
}
