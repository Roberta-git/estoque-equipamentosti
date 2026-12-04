package br.edu.unifan.estoqueti;

/**
 * Ponto de entrada principal compatível com execução direta no IntelliJ, Fat JAR e executável nativo.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        EstoqueTiApp.launchApp(args);
    }
}
