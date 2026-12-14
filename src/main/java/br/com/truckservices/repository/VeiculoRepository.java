package br.com.truckservices.repository;

import br.com.truckservices.model.Veiculo;
import br.com.truckservices.model.enums.TipoVeiculo;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VeiculoRepository extends JpaRepository<Veiculo, Long> {

    boolean existsByPlaca(String placa);

    /** Usado na edição: a placa pode repetir apenas o próprio veículo. */
    boolean existsByPlacaAndIdNot(String placa, Long id);

    /** Carrega os veículos de uma busca já com o proprietário, em uma só consulta. */
    @EntityGraph(attributePaths = "proprietario")
    List<Veiculo> findByIdIn(Collection<Long> ids);

    List<Veiculo> findByProprietarioIdOrderByCriadoEmDesc(Long proprietarioId);

    /** Usado para garantir que só o dono edita o veículo. */
    Optional<Veiculo> findByIdAndProprietarioId(Long id, Long proprietarioId);

    /** Busca sem localização. Para "qualquer tipo", passe todos os valores do enum. */
    @Query("""
            select v from Veiculo v
            join fetch v.proprietario p
            join PerfilMotorista pm on pm.usuarioId = p.id
            where v.ativo = true and p.ativo = true and pm.disponivel = true
              and v.tipo in :tipos
              and coalesce(v.capacidadeKg, 0) >= :capacidadeMin
            order by v.id
            """)
    List<Veiculo> pesquisar(@Param("tipos") Collection<TipoVeiculo> tipos,
                            @Param("capacidadeMin") BigDecimal capacidadeMin);

    /**
     * Busca por proximidade (PostGIS), do mais perto para o mais longe.
     * Os tipos são texto porque a consulta é SQL nativo.
     */
    @Query(value = """
            SELECT v.id AS "veiculoId",
                   ST_Distance(pm.localizacao_atual,
                       CAST(ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326) AS geography))
                       AS "distanciaMetros"
              FROM veiculo v
              JOIN usuario u ON u.id = v.proprietario_id
              JOIN perfil_motorista pm ON pm.usuario_id = v.proprietario_id
             WHERE v.ativo AND u.ativo AND pm.disponivel
               AND v.tipo IN (:tipos)
               AND COALESCE(v.capacidade_kg, 0) >= :capacidadeMin
               AND ST_DWithin(pm.localizacao_atual,
                       CAST(ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326) AS geography),
                       :raioMetros)
             ORDER BY 2, 1
            """, nativeQuery = true)
    List<VeiculoProximo> pesquisarProximos(@Param("latitude") double latitude,
                                           @Param("longitude") double longitude,
                                           @Param("raioMetros") double raioMetros,
                                           @Param("tipos") Collection<String> tipos,
                                           @Param("capacidadeMin") BigDecimal capacidadeMin);

    interface VeiculoProximo {
        Long getVeiculoId();

        Double getDistanciaMetros();
    }
}
