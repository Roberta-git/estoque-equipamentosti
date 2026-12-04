# Guia de Apoio — Relatório de Atividade de Extensão (UNIFAN)

Referência rápida para preencher o documento oficial com base no projeto entregue:

- **Parceiro / Organização:** VB Alimentos (setor de Tecnologia da Informação).
- **Tecnologias Aplicadas:** Java 21 LTS, JavaFX 21 (FXML + CSS), JPA / Hibernate 6, banco embarcado H2 e empacotamento executável nativo (`jpackage`).
- **Requisitos Técnicos Atendidos:**
  - **POO:** Encapsulamento, herança (`ItemEstoque` → `EquipamentoTI` e `PerifericoConsumivel`), interfaces polimórficas (`Rastreavel`, `ExportadorRelatorio`) e exceções customizadas.
  - **Arquitetura:** MVC + DAO + Service + camada de exceções e utilitários.
  - **JPA:** 8 entidades mapeadas, herança `JOINED`, relacionamentos `1:N` e `N:N` (`item_tag`), CRUD completo e 4 consultas JPQL.
  - **JavaFX:** Telas FXML, `TableView` responsiva com `SplitPane`, busca em tempo real e filtros combinados, ações rápidas por duplo clique (Editar, Copiar, Apagar), Dashboard 2D e destaque visual para estoque crítico.
  - **Importação e Automação:** Leitura inteligente de Excel (`.xlsx`, `.xls`, `.xlsm` via Apache POI) e `.txt`/`.csv` por palavras-chave, além de sincronização automática entre status de manutenção no Estoque e registros de Movimentação.
  - **Implantação e LGPD:** Banco embarcado H2 local, rotina de backup/restauração na interface, coleta mínima de dados em `Responsavel` (nome, setor e contato corporativo) e pasta `data/` ignorada no Git.
- **Evidências para Anexar:**
  - Link do repositório Git com commits de todos os integrantes;
  - Print do [Diagrama de Classes](DIAGRAMA_CLASSES.md);
  - [Manual do Usuário](MANUAL_USUARIO.md);
  - Fotos das reuniões/oficina de capacitação com termos de uso de imagem assinados e lista de presença.
