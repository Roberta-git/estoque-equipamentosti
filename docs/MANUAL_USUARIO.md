# Manual do Usuário — EstoqueTI (VB Alimentos)

## 1. Visão Geral
O **EstoqueTI** controla equipamentos patrimoniados (notebooks, desktops, monitores, coletores) e periféricos/consumíveis (mouses, cabos, toners, teclados), registrando movimentações por setor/colaborador e gerando alertas de estoque baixo.

## 2. Passo a Passo Inicial
1. Abra o sistema pelo arquivo **`EstoqueTI.exe`** (ou pelo IntelliJ em `Launcher.java`).
2. Acesse **Cadastros Auxiliares** no menu lateral e cadastre:
   - **Categorias** (ex.: Notebooks, Periféricos, Redes, Suprimentos);
   - **Fornecedores** (opcional);
   - **Responsáveis / Setores** (nome, setor e ramal/e-mail corporativo);
   - **Tags** (etiquetas opcionais, ex.: Matriz, Crítico).

## 3. Cadastrando Itens no Estoque
1. Acesse **Estoque TI**.
2. Escolha o **Tipo de Item**:
   - **Equipamento TI:** informe Patrimônio, Nº de Série, Marca, Modelo e Garantia.
   - **Periférico / Consumível:** informe Código SKU, Unidade (`UN`, `CX`), Quantidade Atual e Estoque Mínimo.
   - **Licença de Software:** informe Chave da Licença, Fabricante, Total de Assentos, Assentos em Uso e Expiração.
3. Preencha os campos obrigatórios (`*`) e clique em **Salvar**. Caso cadastre ou altere um item para o status **Em Manutenção** (ou **Em Uso**), o sistema cria automaticamente o registro correspondente na tela de **Movimentações**.
4. Use a barra superior para buscar por nome, patrimônio, SKU ou número de série e filtrar por tipo, categoria ou status. Linhas em vermelho indicam periféricos com estoque crítico.
5. **Duplo clique na linha:** clique duas vezes sobre qualquer item da tabela para **Editar**, **Copiar p/ próxima linha** ou **Apagar**.
6. **Importar Excel / TXT:** clique em **Importar Excel / TXT** e selecione qualquer planilha (`.xlsx`, `.xls`, `.xlsm`, `.csv`) ou arquivo `.txt`; o sistema reconhece colunas e palavras-chave e preenche automaticamente o Estoque e as Movimentações.

## 4. Registrando Movimentações
1. Acesse **Movimentações**.
2. Selecione o item, o tipo (**Entrada**, **Saída**, **Empréstimo**, **Devolução**, **Envio/Retorno de Manutenção**) e a quantidade.
3. Em **Empréstimo** ou **Devolução**, selecione obrigatoriamente o **Responsável / Setor** (ou clique em **+ Novo** para cadastro rápido).
4. Clique em **Registrar Movimentação**. O sistema atualiza o saldo e o status automaticamente e impede saídas sem saldo.
5. **Duplo clique na tabela de movimentações:** clique duas vezes para **Editar**, **Copiar p/ próxima linha** ou **Apagar** o registro. Também é possível importar arquivos pelo botão **Importar Excel / TXT**.
6. Para movimentações com responsável vinculado, selecione a linha na tabela e clique em **Gerar Termo (.txt)** para emitir o Termo de Responsabilidade para assinatura.

## 5. Relatórios e Cópia de Segurança (Backup)
1. Acesse **Relatórios e Backup**.
2. Selecione um dos 5 relatórios disponíveis (incluindo alertas de estoque crítico e garantias vencendo em 30 dias) e clique em **Gerar Relatório**.
3. Use **Exportar CSV** (para abrir no Excel) ou **Exportar TXT**.
4. Clique em **Fazer Backup Agora (.sql)** semanalmente (ou após grandes alterações) e salve o arquivo em local seguro (pendrive ou nuvem corporativa).
5. Caso precise recuperar dados antigos, use **Restaurar Backup (.sql)** e selecione o arquivo salvo.
