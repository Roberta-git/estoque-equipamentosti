# Diagrama de Classes — EstoqueTI

```mermaid
classDiagram
    class Rastreavel {
        <<interface>>
        +obterCodigoRastreio() String
        +obterResumoAuditoria() String
    }

    class ExportadorRelatorio {
        <<interface>>
        +getExtensao() String
        +getDescricaoFormato() String
        +exportar(Path, String, List, List) void
    }

    class ExportadorCsv
    class ExportadorTxt
    ExportadorRelatorio <|.. ExportadorCsv
    ExportadorRelatorio <|.. ExportadorTxt

    class ItemEstoque {
        <<abstract>>
        -Long id
        -String nome
        -String descricao
        -StatusItem status
        -BigDecimal valorUnitario
        -LocalDate dataCadastro
        -String localizacao
        +getTipoLabel()* String
        +getQuantidadeDisponivel()* int
        +isEstoqueCritico()* boolean
        +aplicarMovimentacao(TipoMovimentacao, int)* void
    }

    class EquipamentoTI {
        -String patrimonio
        -String numeroSerie
        -String marca
        -String modelo
        -LocalDate fimGarantia
    }

    class PerifericoConsumivel {
        -String codigoSku
        -int quantidadeAtual
        -int estoqueMinimo
        -String unidadeMedida
    }

    class LicencaSoftware {
        -String chaveLicenca
        -String fabricante
        -int totalAssentos
        -int assentosEmUso
        -LocalDate dataExpiracao
    }

    Rastreavel <|.. ItemEstoque
    ItemEstoque <|-- EquipamentoTI
    ItemEstoque <|-- PerifericoConsumivel
    ItemEstoque <|-- LicencaSoftware

    class Categoria {
        -Long id
        -String nome
        -String descricao
    }

    class Fornecedor {
        -Long id
        -String nome
        -String cnpj
        -String contato
    }

    class Tag {
        -Long id
        -String nome
    }

    class Responsavel {
        -Long id
        -String nome
        -String setor
        -String contato
    }

    class Movimentacao {
        -Long id
        -TipoMovimentacao tipo
        -int quantidade
        -LocalDateTime dataHora
        -String observacao
    }

    Categoria "1" --> "*" ItemEstoque
    Fornecedor "1" --> "*" ItemEstoque
    ItemEstoque "*" <--> "*" Tag : item_tag
    ItemEstoque "1" --> "*" Movimentacao
    Responsavel "1" --> "*" Movimentacao
```
