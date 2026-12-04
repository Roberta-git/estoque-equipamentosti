package br.edu.unifan.estoqueti.exception;

/**
 * Lançada quando uma operação solicita quantidade superior ao saldo disponível.
 */
public class EstoqueInsuficienteException extends RegraNegocioException {

    public EstoqueInsuficienteException(String message) {
        super(message);
    }
}
