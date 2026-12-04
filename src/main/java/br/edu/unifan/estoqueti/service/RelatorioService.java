package br.edu.unifan.estoqueti.service;

import br.edu.unifan.estoqueti.dao.ItemEstoqueDAO;
import br.edu.unifan.estoqueti.dao.MovimentacaoDAO;
import br.edu.unifan.estoqueti.model.EquipamentoTI;
import br.edu.unifan.estoqueti.model.Movimentacao;
import br.edu.unifan.estoqueti.model.PerifericoConsumivel;
import br.edu.unifan.estoqueti.model.contract.ExportadorRelatorio;
import br.edu.unifan.estoqueti.model.dto.ResumoCategoriaDTO;
import br.edu.unifan.estoqueti.model.enums.TipoMovimentacao;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Disponibiliza as 4 consultas JPQL de relatórios e exportação polimórfica (CSV/TXT).
 */
public class RelatorioService {

    private final ItemEstoqueDAO itemDAO = new ItemEstoqueDAO();
    private final MovimentacaoDAO movimentacaoDAO = new MovimentacaoDAO();

    public List<PerifericoConsumivel> gerarRelatorioEstoqueCritico() {
        return itemDAO.listarEstoqueCritico();
    }

    public List<ResumoCategoriaDTO> gerarResumoPorCategoria() {
        return itemDAO.consultarResumoPorCategoria();
    }

    public List<Movimentacao> gerarRelatorioEquipamentosEmUso() {
        return movimentacaoDAO.listarEquipamentosEmUsoPorResponsavel();
    }

    public List<Movimentacao> gerarHistoricoMovimentacoes(LocalDate inicio, LocalDate fim, TipoMovimentacao tipo) {
        LocalDate dataIni = inicio != null ? inicio : LocalDate.now().minusDays(30);
        LocalDate dataFim = fim != null ? fim : LocalDate.now();
        return movimentacaoDAO.listarPorPeriodoETipo(
                dataIni.atStartOfDay(),
                dataFim.atTime(LocalTime.MAX),
                tipo
        );
    }

    public List<EquipamentoTI> gerarRelatorioGarantiasVencendo(int diasAntecedencia) {
        return itemDAO.listarGarantiasVencendo(LocalDate.now().plusDays(Math.max(0, diasAntecedencia)));
    }

    public void exportar(ExportadorRelatorio exportador, Path destino, String titulo,
                         List<String> cabecalhos, List<List<String>> linhas) throws IOException {
        exportador.exportar(destino, titulo, cabecalhos, linhas);
    }
}
