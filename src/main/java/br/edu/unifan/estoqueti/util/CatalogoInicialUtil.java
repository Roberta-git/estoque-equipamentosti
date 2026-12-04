package br.edu.unifan.estoqueti.util;

import br.edu.unifan.estoqueti.dao.CategoriaDAO;
import br.edu.unifan.estoqueti.dao.FornecedorDAO;
import br.edu.unifan.estoqueti.dao.ResponsavelDAO;
import br.edu.unifan.estoqueti.dao.TagDAO;
import br.edu.unifan.estoqueti.model.Categoria;
import br.edu.unifan.estoqueti.model.Fornecedor;
import br.edu.unifan.estoqueti.model.Responsavel;
import br.edu.unifan.estoqueti.model.Tag;

import java.util.List;

/**
 * Popula incrementalmente categorias, fornecedores de Goiânia-GO, setores e tags iniciais.
 */
public final class CatalogoInicialUtil {

    public static final List<String> SETORES_PADRAO = List.of(
            "Tecnologia da Informação (TI)",
            "Administrativo",
            "Financeiro",
            "Faturamento",
            "Contabilidade / Fiscal",
            "Recursos Humanos (RH)",
            "Comercial / Vendas",
            "Compras / Suprimentos",
            "Logística / Expedição",
            "Produção / Indústria",
            "Controle de Qualidade",
            "Almoxarifado Geral",
            "Manutenção Industrial",
            "Portaria / Segurança",
            "Marketing",
            "Diretoria"
    );

    private CatalogoInicialUtil() {
    }

    public static void garantirCatalogoPadrao() {
        popularCategoriasIncremental();
        popularFornecedoresIncremental();
        popularTagsIncremental();
        popularSetoresResponsaveisIncremental();
    }

    private static void popularCategoriasIncremental() {
        CategoriaDAO dao = new CategoriaDAO();
        List<Categoria> padrao = List.of(
                new Categoria("Notebooks", "Computadores portáteis corporativos"),
                new Categoria("Desktops e Workstations", "Estações de trabalho e gabinetes"),
                new Categoria("Monitores", "Telas corporativas e suportes"),
                new Categoria("Servidores e Storage", "Servidores de rack/torre, NAS e storages"),
                new Categoria("Redes e Conectividade", "Switches, roteadores, access points e firewalls"),
                new Categoria("Impressoras e Coletores", "Impressoras laser/térmicas, leitores e coletores"),
                new Categoria("Energia e Nobreaks", "Nobreaks, estabilizadores, baterias e réguas PDU"),
                new Categoria("Periféricos", "Mouses, teclados, headsets, webcams e docks"),
                new Categoria("Cabos e Conectores", "Cabos HDMI, DisplayPort, patch cords Cat6 e fontes"),
                new Categoria("Peças e Upgrades", "Memórias RAM, SSDs, HDs, placas de rede e coolers"),
                new Categoria("Suprimentos de Impressão", "Toners, cartuchos, cilindros, ribbons e etiquetas"),
                new Categoria("Licenças de Software", "Sistemas operacionais, suíte Office e antivírus"),
                new Categoria("CFTV e Segurança Eletrônica", "Câmeras IP/analógicas, DVRs, NVRs e sensores"),
                new Categoria("Telefonia IP e PABX", "Centrais PABX, telefones IP, gateways e ramais"),
                new Categoria("Racks e Cabeamento Estruturado", "Racks 19\", patch panels, keystones e canaletas"),
                new Categoria("Fibra Óptica e Telecom", "Cordões ópticos, DIOs, GBICs/SFP e conversores"),
                new Categoria("Smartphones e Tablets Corporativos", "Celulares corporativos, tablets e capas"),
                new Categoria("Áudio, Vídeo e Videoconferência", "Projetores, TVs corporativas e kits de reunião"),
                new Categoria("Controle de Acesso e Ponto", "Relógios de ponto, fechaduras e leitores biométricos"),
                new Categoria("Ferramentas e Manutenção TI", "Testadores de rede, multímetros, alicates e kits")
        );
        for (Categoria c : padrao) {
            if (dao.buscarPorNome(c.getNome()).isEmpty()) {
                dao.salvar(c);
            }
        }
    }

    private static void popularFornecedoresIncremental() {
        FornecedorDAO dao = new FornecedorDAO();
        List<Fornecedor> padrao = List.of(
                new Fornecedor("Genesys Distribuição", "24.971.044/0001-27",
                        "(62) 3413-2525 • Jardim América, Goiânia-GO (Hardware, Redes, Nobreaks)"),
                new Fornecedor("Primetek Informática", "07.851.862/0001-77",
                        "(62) 3095-6985 • Jardim Goiás, Goiânia-GO (Computadores, Periféricos)"),
                new Fornecedor("Nexdate Tecnologia (TKS)", "09.433.706/0001-11",
                        "(62) 3624-3184 • Goiânia-GO (Redes, Wireless, Fontes e Nobreaks)"),
                new Fornecedor("Fujioka Distribuidor", null,
                        "fujiokadistribuidor.com.br • Goiânia-GO (Notebooks, Desktops, Eletrônicos)"),
                new Fornecedor("Kalunga Goiânia", null,
                        "kalunga.com.br • Goiânia / Aparecida-GO (Suprimentos, Periféricos)"),
                new Fornecedor("NetSupri Informática", null,
                        "netsupri.com.br • Setor Oeste, Goiânia-GO (Toners, Cartuchos, Impressoras)"),
                new Fornecedor("Keter Tecnologia", null,
                        "ketertecnologia.com.br • Goiânia-GO (Servidores, Workstations, Segurança)"),
                new Fornecedor("Nexxus TI Infraestrutura", null,
                        "nexxusinfra.com.br • Goiânia-GO (Switches, Firewalls, Cabeamento)"),
                new Fornecedor("CompleTI Soluções em TI", null,
                        "solucoescompletas.com.br • Goiânia-GO (Servidores, VPN, Wi-Fi Corporativo)"),
                new Fornecedor("Leaders iT Tecnologia", null,
                        "leadersit.com.br • Goiânia-GO (Licenças Microsoft, Nuvem, Servidores)"),
                new Fornecedor("TSR Tecnologia", null,
                        "tsrtecnologia.com.br • Goiânia-GO (Desktops, Notebooks e Workstations PJ)"),
                new Fornecedor("Compuser Automação", null,
                        "compuser.com.br • Goiânia-GO (Coletores de Dados, Impressoras Térmicas)"),
                new Fornecedor("Microsum Tecnologia", null,
                        "microsum.com.br • Goiânia-GO (Automação Comercial, Leitores e Terminais)"),
                new Fornecedor("Office Total / Tecprint GO", null,
                        "officetotal.com.br • Goiânia-GO (Outsourcing de Impressão e Etiquetas)"),
                new Fornecedor("Home Seg Distribuidora", null,
                        "homesegdistribuidora.com.br • Setor Oeste, Goiânia-GO (CFTV, Redes, Racks)"),
                new Fornecedor("DIPS Distribuidora", null,
                        "dips.com.br • Goiânia-GO (Telefonia IP, PABX, CFTV, Redes)"),
                new Fornecedor("Conect Wireless", null,
                        "Nova Suíça, Goiânia-GO (Fibra Óptica, Cabeamento, Wireless)"),
                new Fornecedor("Tek Distribuidor", null,
                        "tekdistribuidor.com.br • Região Metrop. Goiânia-GO (Hikvision, Ubiquiti, TP-Link)"),
                new Fornecedor("A Casa do Nobreak", null,
                        "acasadonobreak.com.br • Setor Coimbra, Goiânia-GO (Nobreaks e Baterias)"),
                new Fornecedor("Megatec Energia", null,
                        "Setor Pedro Ludovico, Goiânia-GO (Nobreaks, Estabilizadores, Baterias)"),
                new Fornecedor("TekBreak Nobreaks", null,
                        "tekbreak.com.br • Res. Eli Forte, Goiânia-GO (Manutenção de Nobreaks)"),
                new Fornecedor("Dontec Assistência Técnica", null,
                        "dontec.com.br • Setor Central, Goiânia-GO (Nobreaks UPS, Retificadores)"),
                new Fornecedor("Tonfix Fibra Óptica", null,
                        "tonfixit.com • Goiânia-GO (Fusão e Manutenção de Fibra Óptica)"),
                new Fornecedor("Informática Goiás (ATN Tecnologia)", null,
                        "informaticagoias.com.br • Jardim América, Goiânia-GO (Reparo de Servidores)"),
                new Fornecedor("Zeus Tech Suporte Corporativo", null,
                        "lojazeustech.com.br • Goiânia-GO (Suporte Corporativo, Hardware e Estações)")
        );
        for (Fornecedor f : padrao) {
            if (dao.buscarPorNome(f.getNome()).isEmpty()) {
                dao.salvar(f);
            }
        }
    }

    private static void popularTagsIncremental() {
        TagDAO dao = new TagDAO();
        List<Tag> padrao = List.of(
                new Tag("Matriz Goiânia"),
                new Tag("Crítico"),
                new Tag("Garantia Ativa"),
                new Tag("Produção / Logística"),
                new Tag("Administrativo"),
                new Tag("Reserva TI"),
                new Tag("Uso Externo / Campo"),
                new Tag("Home Office"),
                new Tag("Alta Prioridade"),
                new Tag("Empréstimo Temporário"),
                new Tag("Patrimônio Novo"),
                new Tag("Recondicionado"),
                new Tag("Alugado / Comodato"),
                new Tag("Rede Crítica / Datacenter"),
                new Tag("Segurança / CFTV"),
                new Tag("Em Avaliação / Troca")
        );
        for (Tag t : padrao) {
            if (dao.buscarPorNome(t.getNome()).isEmpty()) {
                dao.salvar(t);
            }
        }
    }

    private static void popularSetoresResponsaveisIncremental() {
        ResponsavelDAO dao = new ResponsavelDAO();
        String nomePadrao = "Equipe / Coordenação";
        for (String setor : SETORES_PADRAO) {
            if (dao.buscarPorNomeESetor(nomePadrao, setor).isEmpty()) {
                dao.salvar(new Responsavel(nomePadrao, setor, "Contato interno - " + setor));
            }
        }
    }
}
