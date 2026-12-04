package br.edu.unifan.estoqueti.exception;

/**
 * Lançada quando um registro solicitado não existe na base de dados.
 */
public class EntidadeNaoEncontradaException extends RegraNegocioException {

    public EntidadeNaoEncontradaException(String message) {
        super(message);
    }
}
