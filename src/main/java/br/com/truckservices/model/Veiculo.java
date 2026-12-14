package br.com.truckservices.model;

import br.com.truckservices.model.enums.TipoVeiculo;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "veiculo", schema = "public")
public class Veiculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proprietario_id", nullable = false, updatable = false)
    private Usuario proprietario;

    @Column(name = "placa", nullable = false, unique = true, length = 8)
    private String placa;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 30)
    private TipoVeiculo tipo;

    @Column(name = "marca", length = 60)
    private String marca;

    @Column(name = "modelo", length = 60)
    private String modelo;

    @Column(name = "ano")
    private Short ano;

    @Column(name = "capacidade_kg", precision = 10, scale = 2)
    private BigDecimal capacidadeKg;

    @Column(name = "capacidade_m3", precision = 8, scale = 2)
    private BigDecimal capacidadeM3;

    @Column(name = "descricao", columnDefinition = "text")
    private String descricao;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    protected Veiculo() {
    }

    public Veiculo(Usuario proprietario, String placa, TipoVeiculo tipo) {
        this.proprietario = proprietario;
        this.placa = placa;
        this.tipo = tipo;
    }

    public Long getId() { return id; }
    public Usuario getProprietario() { return proprietario; }
    public String getPlaca() { return placa; }
    public TipoVeiculo getTipo() { return tipo; }
    public String getMarca() { return marca; }
    public String getModelo() { return modelo; }
    public Short getAno() { return ano; }
    public BigDecimal getCapacidadeKg() { return capacidadeKg; }
    public BigDecimal getCapacidadeM3() { return capacidadeM3; }
    public String getDescricao() { return descricao; }
    public boolean isAtivo() { return ativo; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }

    public void setPlaca(String placa) { this.placa = placa; }
    public void setTipo(TipoVeiculo tipo) { this.tipo = tipo; }
    public void setMarca(String marca) { this.marca = marca; }
    public void setModelo(String modelo) { this.modelo = modelo; }
    public void setAno(Short ano) { this.ano = ano; }
    public void setCapacidadeKg(BigDecimal capacidadeKg) { this.capacidadeKg = capacidadeKg; }
    public void setCapacidadeM3(BigDecimal capacidadeM3) { this.capacidadeM3 = capacidadeM3; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
}
