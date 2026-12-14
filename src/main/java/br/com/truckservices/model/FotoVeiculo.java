package br.com.truckservices.model;

import jakarta.persistence.*;

/** O banco permite apenas uma foto principal por veículo. */
@Entity
@Table(name = "foto_veiculo", schema = "public")
public class FotoVeiculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "veiculo_id", nullable = false, updatable = false)
    private Veiculo veiculo;

    @Column(name = "url", nullable = false)
    private String url;

    @Column(name = "principal", nullable = false)
    private boolean principal;

    protected FotoVeiculo() {
    }

    public FotoVeiculo(Veiculo veiculo, String url, boolean principal) {
        this.veiculo = veiculo;
        this.url = url;
        this.principal = principal;
    }

    public Long getId() { return id; }
    public Veiculo getVeiculo() { return veiculo; }
    public String getUrl() { return url; }
    public boolean isPrincipal() { return principal; }

    public void setPrincipal(boolean principal) { this.principal = principal; }
}
