package br.com.truckservices.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Point;

/** Dados de quem atua como motorista. Usa a mesma chave do usuário (1:1). */
@Entity
@Table(name = "perfil_motorista", schema = "public")
public class PerfilMotorista {

    @Id
    @Column(name = "usuario_id")
    private Long usuarioId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "cnh_numero", length = 20)
    private String cnhNumero;

    @Column(name = "cnh_categoria", length = 3)
    private String cnhCategoria;

    @Column(name = "cnh_validade")
    private LocalDate cnhValidade;

    @Column(name = "bio", columnDefinition = "text")
    private String bio;

    @Column(name = "disponivel", nullable = false)
    private boolean disponivel = true;

    @Column(name = "cidade", length = 80)
    private String cidade;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "estado", length = 2)
    private String estado;

    /** X = longitude, Y = latitude (SRID 4326). */
    @JdbcTypeCode(SqlTypes.GEOGRAPHY)
    @Column(name = "localizacao_atual", columnDefinition = "geography(Point,4326)")
    private Point localizacaoAtual;

    protected PerfilMotorista() {
    }

    public PerfilMotorista(Usuario usuario) {
        this.usuario = usuario;
    }

    public Long getUsuarioId() { return usuarioId; }
    public Usuario getUsuario() { return usuario; }
    public String getCnhNumero() { return cnhNumero; }
    public String getCnhCategoria() { return cnhCategoria; }
    public LocalDate getCnhValidade() { return cnhValidade; }
    public String getBio() { return bio; }
    public boolean isDisponivel() { return disponivel; }
    public String getCidade() { return cidade; }
    public String getEstado() { return estado; }
    public Point getLocalizacaoAtual() { return localizacaoAtual; }

    public void setCnhNumero(String cnhNumero) { this.cnhNumero = cnhNumero; }
    public void setCnhCategoria(String cnhCategoria) { this.cnhCategoria = cnhCategoria; }
    public void setCnhValidade(LocalDate cnhValidade) { this.cnhValidade = cnhValidade; }
    public void setBio(String bio) { this.bio = bio; }
    public void setDisponivel(boolean disponivel) { this.disponivel = disponivel; }
    public void setCidade(String cidade) { this.cidade = cidade; }
    public void setEstado(String estado) { this.estado = estado; }
    public void setLocalizacaoAtual(Point localizacaoAtual) { this.localizacaoAtual = localizacaoAtual; }
}
