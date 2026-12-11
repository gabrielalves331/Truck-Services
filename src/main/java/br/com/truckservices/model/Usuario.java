package br.com.truckservices.model;

import br.com.truckservices.model.enums.NomePapel;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "usuario", schema = "public")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "cpf", nullable = false, unique = true, length = 11)
    private String cpf;

    @Column(name = "telefone", length = 20)
    private String telefone;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    @Column(name = "foto_url")
    private String fotoUrl;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @ManyToMany
    @JoinTable(name = "usuario_papel", schema = "public",
            joinColumns = @JoinColumn(name = "usuario_id"),
            inverseJoinColumns = @JoinColumn(name = "papel_id"))
    private Set<Papel> papeis = new HashSet<>();

    protected Usuario() {
    }

    /** senhaHash deve ser o hash BCrypt, nunca a senha digitada. */
    public Usuario(String nome, String cpf, String email, String senhaHash) {
        this.nome = nome;
        this.cpf = cpf;
        this.email = email;
        this.senhaHash = senhaHash;
    }

    public void adicionarPapel(Papel papel) {
        papeis.add(papel);
    }

    public boolean temPapel(NomePapel nomePapel) {
        return papeis.stream().anyMatch(papel -> papel.getNome() == nomePapel);
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getCpf() { return cpf; }
    public String getTelefone() { return telefone; }
    public String getEmail() { return email; }
    public String getSenhaHash() { return senhaHash; }
    public LocalDate getDataNascimento() { return dataNascimento; }
    public String getFotoUrl() { return fotoUrl; }
    public boolean isAtivo() { return ativo; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }
    public Set<Papel> getPapeis() { return papeis; }

    public void setNome(String nome) { this.nome = nome; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public void setSenhaHash(String senhaHash) { this.senhaHash = senhaHash; }
    public void setDataNascimento(LocalDate dataNascimento) { this.dataNascimento = dataNascimento; }
    public void setFotoUrl(String fotoUrl) { this.fotoUrl = fotoUrl; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
}
