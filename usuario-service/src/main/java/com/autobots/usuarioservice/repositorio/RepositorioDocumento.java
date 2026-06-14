package com.autobots.usuarioservice.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.autobots.usuarioservice.entidade.Documento;
import com.autobots.usuarioservice.enumeracao.TipoDocumento;

public interface RepositorioDocumento extends JpaRepository<Documento, Long> {

    boolean existsByTipoAndNumero(TipoDocumento tipo, String numero);

    boolean existsByTipoAndNumeroAndIdNot(TipoDocumento tipo, String numero, Long id);

    @Query("SELECT COUNT(u) FROM Usuario u JOIN u.documentos d WHERE d.id = :documentoId")
    long countUsuariosComDocumento(@Param("documentoId") Long documentoId);

    @Query("SELECT COUNT(u) > 0 FROM Usuario u JOIN u.documentos d WHERE d.id = :documentoId AND u.id <> :usuarioId")
    boolean existeAssociadoAOutroUsuario(@Param("documentoId") Long documentoId, @Param("usuarioId") Long usuarioId);
}
