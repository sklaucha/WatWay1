package com.example.demo.Model.Services;

import com.example.demo.Model.DTO.UsuarioMatchDTO;
import com.example.demo.Model.Entities.MatchEntity;
import com.example.demo.Model.Entities.UsuarioEntity;
import com.example.demo.Model.Exceptions.SinCandidatosException;
import com.example.demo.Model.Excepciones.UsuarioNotFoundException;
import com.example.demo.Model.Excepciones.UsuarioYaEvaluadoException;
import com.example.demo.Model.Mappers.UsuarioMapper;
import com.example.demo.Model.Repository.MatchRepository;
import com.example.demo.Model.Repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final UsuarioRepository usuarioRepository;
    private final MatchRepository matchRepository;
    private final UsuarioMapper usuarioMapper;
    private final UsuarioActualProvider usuarioActual;

    public List<UsuarioMatchDTO> getCandidatos() {
        UsuarioEntity actual = usuarioActual.getUsuario();
        List<Long> yaEvaluados = matchRepository.findUsuariosEvaluadosByOrigen(actual);
        yaEvaluados.add(actual.getId());
        return usuarioRepository.findByCiudadDestinoIgnoreCaseAndIdNotInAndActivoTrue(
                        actual.getCiudadDestino(), yaEvaluados)
                .stream()
                .map(usuarioMapper::toMatchDTO)
                .collect(Collectors.toList());
    }

    public UsuarioMatchDTO getCandidato() {
        UsuarioEntity actual = usuarioActual.getUsuario();
        List<Long> yaEvaluados = matchRepository.findUsuariosEvaluadosByOrigen(actual);
        yaEvaluados.add(actual.getId());
        List<UsuarioEntity> candidatos = new ArrayList<>(usuarioRepository
                .findByCiudadDestinoIgnoreCaseAndIdNotInAndActivoTrue(actual.getCiudadDestino(), yaEvaluados));
        if (candidatos.isEmpty())
            throw new SinCandidatosException("No hay más candidatos disponibles.");
        Collections.shuffle(candidatos);
        return usuarioMapper.toMatchDTO(candidatos.get(0));
    }

    // Bloqueo + READ_COMMITTED: si llegan dos likes juntos (doble click), el segundo
    // espera al primero y después ve su fila -> "Ya evaluaste a este usuario".
    // READ_COMMITTED hace que cada consulta vea lo último confirmado en la base
    // (con el modo por defecto de MySQL, REPEATABLE READ, seguiría viendo la foto vieja).
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public String like(Long usuarioDestinoId) {
        UsuarioEntity origen = bloquearUsuarioActual();

        if (origen.getId().equals(usuarioDestinoId))
            throw new IllegalArgumentException("No podés darte like a vos mismo.");

        UsuarioEntity destino = usuarioRepository.findById(usuarioDestinoId)
                .orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado"));
        if (matchRepository.existsByUsuarioOrigenAndUsuarioDestino(origen, destino))
            throw new UsuarioYaEvaluadoException("Ya evaluaste a este usuario anteriormente.");
        MatchEntity match = MatchEntity.builder()
                .usuarioOrigen(origen).usuarioDestino(destino).liked(true).matched(false).build();
        matchRepository.save(match);
        List<MatchEntity> likeRecíproco = matchRepository.findByUsuarioOrigenAndUsuarioDestino(destino, origen);
        if (!likeRecíproco.isEmpty() && likeRecíproco.get(0).isLiked()) {
            match.setMatched(true);
            likeRecíproco.get(0).setMatched(true);
            // Quien da este like ve "¡Es un match!" en la respuesta: ya está avisado.
            // El otro dio su like antes y no se enteró: queda pendiente de aviso.
            match.setAvisado(true);
            likeRecíproco.get(0).setAvisado(false);
            matchRepository.save(match);
            matchRepository.save(likeRecíproco.get(0));
            return "¡Es un match!";
        }
        return "Like enviado";
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public String dislike(Long usuarioDestinoId) {
        UsuarioEntity origen = bloquearUsuarioActual();

        if (origen.getId().equals(usuarioDestinoId))
            throw new IllegalArgumentException("No podés darte dislike a vos mismo.");

        UsuarioEntity destino = usuarioRepository.findById(usuarioDestinoId)
                .orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado"));
        if (matchRepository.existsByUsuarioOrigenAndUsuarioDestino(origen, destino))
            throw new UsuarioYaEvaluadoException("Ya evaluaste a este usuario anteriormente.");
        matchRepository.save(MatchEntity.builder()
                .usuarioOrigen(origen).usuarioDestino(destino).liked(false).matched(false).build());
        return "Dislike registrado";
    }

    // Bloquea la fila del usuario logueado hasta que termine la transacción
    private UsuarioEntity bloquearUsuarioActual() {
        Long id = usuarioActual.getUsuario().getId();
        return usuarioRepository.bloquear(id)
                .orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado"));
    }

    public List<UsuarioMatchDTO> getMatches() {
        UsuarioEntity actual = usuarioActual.getUsuario();
        List<UsuarioEntity> matchesComoOrigen = matchRepository
                .findByUsuarioOrigenAndMatched(actual, true).stream()
                .map(MatchEntity::getUsuarioDestino).collect(Collectors.toList());
        List<UsuarioEntity> matchesComoDestino = matchRepository
                .findByUsuarioDestinoAndMatched(actual, true).stream()
                .map(MatchEntity::getUsuarioOrigen).collect(Collectors.toList());
        // Los usuarios desactivados no se muestran
        return Stream.concat(matchesComoOrigen.stream(), matchesComoDestino.stream())
                .filter(UsuarioEntity::isActivo)
                .distinct().map(usuarioMapper::toMatchDTO).collect(Collectors.toList());
    }

    // Matches que se formaron con el like del otro y que el usuario logueado todavía no vio.
    // El front los consulta cada tanto para mostrar "¡Tenés un match con ...!".
    public List<UsuarioMatchDTO> getMatchesNuevos() {
        UsuarioEntity actual = usuarioActual.getUsuario();
        return matchRepository.findByUsuarioOrigenAndMatchedTrueAndAvisadoFalse(actual).stream()
                .map(MatchEntity::getUsuarioDestino)
                .filter(UsuarioEntity::isActivo)
                .map(usuarioMapper::toMatchDTO)
                .collect(Collectors.toList());
    }

    // El usuario logueado ya vio el aviso del match con otroUsuarioId.
    // Si no había nada pendiente no hace nada (llamarlo dos veces no es un error).
    @Transactional
    public void marcarMatchVisto(Long otroUsuarioId) {
        UsuarioEntity actual = usuarioActual.getUsuario();
        UsuarioEntity otro = usuarioRepository.findById(otroUsuarioId)
                .orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado"));
        List<MatchEntity> mios = matchRepository.findByUsuarioOrigenAndUsuarioDestino(actual, otro);
        mios.forEach(m -> m.setAvisado(true));
        matchRepository.saveAll(mios);
    }

    // Oculta un perfil para "origen" (se usa al denunciarlo), como un bloqueo:
    //  - si no lo había evaluado, se registra como dislike -> no le aparece más de candidato
    //  - si tenían match, se deshace igual que en eliminarMatch -> sale de la lista y el chat se cierra
    @Transactional
    public void ocultarPerfil(UsuarioEntity origen, UsuarioEntity otro) {
        List<MatchEntity> mios = matchRepository.findByUsuarioOrigenAndUsuarioDestino(origen, otro);
        List<MatchEntity> suyos = matchRepository.findByUsuarioOrigenAndUsuarioDestino(otro, origen);

        if (mios.isEmpty()) {
            matchRepository.save(MatchEntity.builder()
                    .usuarioOrigen(origen).usuarioDestino(otro).liked(false).matched(false).build());
        } else {
            mios.forEach(m -> {
                m.setLiked(false);
                m.setMatched(false);
            });
            matchRepository.saveAll(mios);
        }
        suyos.forEach(m -> m.setMatched(false));
        matchRepository.saveAll(suyos);
    }

    // Deshacer un match: no se borran las filas, se marcan como "no match".
    // - Mi registro pasa a dislike: así no me vuelve a aparecer como candidato.
    // - El registro del otro queda sin match: tampoco le aparezco a él
    //   (ya me evaluó) y el chat se bloquea porque exige matched = true.
    // Los mensajes viejos se conservan.
    @Transactional
    public String eliminarMatch(Long otroUsuarioId) {
        UsuarioEntity actual = usuarioActual.getUsuario();
        UsuarioEntity otro = usuarioRepository.findById(otroUsuarioId)
                .orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado"));

        List<MatchEntity> mios = matchRepository.findByUsuarioOrigenAndUsuarioDestino(actual, otro);
        List<MatchEntity> suyos = matchRepository.findByUsuarioOrigenAndUsuarioDestino(otro, actual);

        boolean hayMatch = Stream.concat(mios.stream(), suyos.stream()).anyMatch(MatchEntity::isMatched);
        if (!hayMatch)
            throw new EntityNotFoundException("No tenés un match con este usuario.");

        mios.forEach(m -> {
            m.setMatched(false);
            m.setLiked(false);
        });
        suyos.forEach(m -> m.setMatched(false));

        matchRepository.saveAll(mios);
        matchRepository.saveAll(suyos);
        return "Match eliminado";
    }
}