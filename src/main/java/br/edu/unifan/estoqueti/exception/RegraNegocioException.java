package br.edu.unifan.estoqueti.exception;

/**
 * Exceção base para violações de regras de negócio do domínio.
 */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String message) {
        super(message);
    }

    public RegraNegocioException(String message, Throwable cause) {
        super(message, cause);
    }
}
