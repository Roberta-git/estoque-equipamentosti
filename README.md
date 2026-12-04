# EstoqueTI — Gestão de Estoque de TI (VB Alimentos)

Sistema desktop desenvolvido em **Java 21**, **JavaFX 21**, **JPA / Hibernate 6** e **H2 Database embarcado** para o Projeto de Extensão da disciplina **Programação Orientada a Objetos II (UNIFAN)**.

## Arquitetura
- **Padrão:** MVC em camadas (`model` → `dao` → `service` → `controller` + `fxml`), com estilização visual aplicada 100% em Java via `TemaJavaUtil`.
- **POO:** Encapsulamento, herança (`ItemEstoque` → `EquipamentoTI`, `PerifericoConsumivel` e `LicencaSoftware`), interfaces polimórficas (`Rastreavel`, `ExportadorRelatorio`) e exceções de domínio (`RegraNegocioException`, `EstoqueInsuficienteException`, `ValidacaoException`, `EntidadeNaoEncontradaException`).
- **JPA:** 9 entidades mapeadas (`Categoria`, `Fornecedor`, `Responsavel`, `Tag`, `ItemEstoque`, `EquipamentoTI`, `PerifericoConsumivel`, `LicencaSoftware`, `Movimentacao`), herança `JOINED`, relacionamentos `1:N` e `N:N` (`item_tag`), pool HikariCP, índices e 5 consultas JPQL.
- **Recursos Principais:** Importação inteligente de qualquer arquivo Excel (`.xlsx`, `.xls`, `.xlsm`) e texto (`.txt`, `.csv`) via palavras-chave (Apache POI), sincronização automática entre status de manutenção e movimentações, ações rápidas por duplo clique (Editar, Copiar para próxima linha, Apagar), Dashboard 2D e geração de Termo de Responsabilidade.
- **Scene Builder:** todos os 6 arquivos `.fxml` em `src/main/resources/fxml` abrem diretamente no Scene Builder para edição visual.
- **Banco de Dados:** H2 embarcado em arquivo local (`./data/estoque_ti`), sem servidor externo e com rotina de Backup/Restauração na interface.

## Como Executar no IntelliJ IDEA
1. Abra a pasta do projeto no **IntelliJ IDEA**.
2. Em *File → Project Structure → Project SDK*, selecione **JDK 21** (ex.: `ms-21`).
3. Aguarde o Maven sincronizar o `pom.xml`.
4. Abra `src/main/java/br/edu/unifan/estoqueti/Launcher.java` e clique no botão **▶ Run**.

## Como Executar os Testes (JUnit 5)
- Pelo IntelliJ: abra a aba **Maven → Lifecycle → test** (ou clique direito em `src/test/java` → *Run All Tests*).

## Como Acessar o Banco H2 Local
1. **Dentro do próprio app:** acesse **Relatórios e Backup** → **Abrir Console H2**.
2. **Pelo IntelliJ (1 clique):** execute `src/main/java/br/edu/unifan/estoqueti/ConsoleH2Launcher.java` no botão **▶ Run**.
3. **Aba Database do IntelliJ Ultimate:** já configurada em `.idea/dataSources.xml` (`EstoqueTI (H2 Local)`, usuário `sa`, senha vazia).

## Como Gerar o Executável `.exe` (Windows)
1. Gere o Fat JAR pelo Maven (`package`):
   `mvn clean package`
2. Gere o aplicativo nativo com o `jpackage` do JDK 21:
   `jpackage --type app-image --name EstoqueTI --input target --main-jar estoque-ti-1.0.0-shaded.jar --main-class br.edu.unifan.estoqueti.Launcher --dest dist`
3. O executável estará pronto em `dist/EstoqueTI/EstoqueTI.exe` (pasta portátil que roda sem Java instalado na máquina).
