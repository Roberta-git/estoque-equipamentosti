package br.edu.unifan.estoqueti.exception;

/**
 * Lançada quando dados obrigatórios ou formatos informados pelo usuário são inválidos.
 */
public class ValidacaoException extends RegraNegocioException {

    public ValidacaoException(String message) {
        super(message);
    }
}
