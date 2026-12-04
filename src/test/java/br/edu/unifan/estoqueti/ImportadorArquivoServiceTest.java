package br.edu.unifan.estoqueti;

import br.edu.unifan.estoqueti.model.dto.ResultadoImportacao;
import br.edu.unifan.estoqueti.model.enums.StatusItem;
import br.edu.unifan.estoqueti.service.EstoqueService;
import br.edu.unifan.estoqueti.service.ImportadorArquivoService;
import br.edu.unifan.estoqueti.service.MovimentacaoService;
import br.edu.unifan.estoqueti.util.CatalogoInicialUtil;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testa a importação automática de planilhas Excel (.xlsx e .xls) e arquivos .txt por palavras-chave.
 */
class ImportadorArquivoServiceTest extends BaseTestH2 {

    private ImportadorArquivoService importador;
    private EstoqueService estoqueService;
    private MovimentacaoService movimentacaoService;

    @BeforeAll
    static void setupClass() {
        inicializarBancoTeste();
    }

    @BeforeEach
    void setup() {
        limparBancoTeste();
        CatalogoInicialUtil.garantirCatalogoPadrao();
        importador = new ImportadorArquivoService();
        estoqueService = new EstoqueService();
        movimentacaoService = new MovimentacaoService();
    }

    @Test
    void deveImportarPlanilhaXlsxEXlsPreenchendoEstoqueEMovimentacoes(@TempDir Path tempDir) throws Exception {
        Path xlsx = tempDir.resolve("inventario.xlsx");
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Estoque");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Nome");
            header.createCell(1).setCellValue("Patrimônio");
            header.createCell(2).setCellValue("Série");
            header.createCell(3).setCellValue("Marca");
            header.createCell(4).setCellValue("Status");
            header.createCell(5).setCellValue("Valor");

            Row r1 = sheet.createRow(1);
            r1.createCell(0).setCellValue("Notebook Lenovo ThinkPad");
            r1.createCell(1).setCellValue("PAT-XLS-01");
            r1.createCell(2).setCellValue("SN-LNV-01");
            r1.createCell(3).setCellValue("Lenovo");
            r1.createCell(4).setCellValue("Manutenção");
            r1.createCell(5).setCellValue("4200,00");

            Row r2 = sheet.createRow(2);
            r2.createCell(0).setCellValue("Mouse Sem Fio Logitech");
            r2.createCell(1).setCellValue("SKU-XLS-02");
            r2.createCell(2).setCellValue("");
            r2.createCell(3).setCellValue("Logitech");
            r2.createCell(4).setCellValue("Disponível");
            r2.createCell(5).setCellValue("95,50");

            try (OutputStream os = Files.newOutputStream(xlsx)) {
                wb.write(os);
            }
        }

        ResultadoImportacao resXlsx = importador.importar(xlsx, false);
        assertEquals(2, resXlsx.itensCadastrados());
        assertEquals(1, resXlsx.movimentacoesCriadas());
        assertEquals(2, estoqueService.listarTodos().size());
        assertEquals(1, movimentacaoService.listarRecentes().size());
        assertTrue(estoqueService.listarTodos().stream()
                .anyMatch(i -> i.obterCodigoRastreio().equals("PAT-XLS-01") && i.getStatus() == StatusItem.MANUTENCAO));

        // Testa também formato legado .xls (Excel 97-2003)
        Path xls = tempDir.resolve("movs.xls");
        try (Workbook wb = new HSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Movs");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Item");
            header.createCell(1).setCellValue("SKU");
            header.createCell(2).setCellValue("Quantidade");
            header.createCell(3).setCellValue("Movimentação");

            Row r1 = sheet.createRow(1);
            r1.createCell(0).setCellValue("Mouse Sem Fio Logitech");
            r1.createCell(1).setCellValue("SKU-XLS-02");
            r1.createCell(2).setCellValue("4");
            r1.createCell(3).setCellValue("Entrada");

            try (OutputStream os = Files.newOutputStream(xls)) {
                wb.write(os);
            }
        }

        ResultadoImportacao resXls = importador.importar(xls, true);
        assertEquals(1, resXls.itensAtualizados());
        assertEquals(1, resXls.movimentacoesCriadas());
        assertEquals(2, movimentacaoService.listarRecentes().size());
    }

    @Test
    void deveImportarTxtPorPalavrasChaveEChaveValor(@TempDir Path tempDir) throws Exception {
        Path txt = tempDir.resolve("lista_ti.txt");
        String conteudo = """
                Nome: Cabo HDMI 2m | SKU: SKU-TXT-10 | Quantidade: 8 | Movimentação: Entrada | Categoria: Cabos e Conectores
                Monitor Dell 24 PAT-TXT-20 Manutenção
                """;
        Files.writeString(txt, conteudo, StandardCharsets.UTF_8);

        ResultadoImportacao res = importador.importar(txt, false);
        assertEquals(2, res.itensCadastrados());
        assertTrue(res.movimentacoesCriadas() >= 2);
        assertEquals(2, estoqueService.listarTodos().size());
        assertTrue(movimentacaoService.listarRecentes().size() >= 2);
    }
}
