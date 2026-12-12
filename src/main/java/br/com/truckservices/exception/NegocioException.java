package br.com.truckservices.exception;

import org.springframework.http.HttpStatus;

/** Regra de negócio não atendida. A mensagem é mostrada ao usuário. */
public class NegocioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final HttpStatus status;

    private NegocioException(HttpStatus status, String mensagem) {
        super(mensagem);
        this.status = status;
    }

    public static NegocioException invalido(String mensagem) {
        return new NegocioException(HttpStatus.BAD_REQUEST, mensagem);
    }

    public static NegocioException naoAutenticado(String mensagem) {
        return new NegocioException(HttpStatus.UNAUTHORIZED, mensagem);
    }

    public static NegocioException proibido(String mensagem) {
        return new NegocioException(HttpStatus.FORBIDDEN, mensagem);
    }

    public static NegocioException naoEncontrado(String mensagem) {
        return new NegocioException(HttpStatus.NOT_FOUND, mensagem);
    }

    public static NegocioException conflito(String mensagem) {
        return new NegocioException(HttpStatus.CONFLICT, mensagem);
    }

    public HttpStatus getStatus() {
        return status;
    }
}
