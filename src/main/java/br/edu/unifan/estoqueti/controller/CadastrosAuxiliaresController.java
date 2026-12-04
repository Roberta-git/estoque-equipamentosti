package br.edu.unifan.estoqueti.controller;

import br.edu.unifan.estoqueti.exception.RegraNegocioException;
import br.edu.unifan.estoqueti.model.Categoria;
import br.edu.unifan.estoqueti.model.Fornecedor;
import br.edu.unifan.estoqueti.model.Responsavel;
import br.edu.unifan.estoqueti.model.Tag;
import br.edu.unifan.estoqueti.service.CadastroAuxiliarService;
import br.edu.unifan.estoqueti.util.AlertUtil;
import br.edu.unifan.estoqueti.util.CatalogoInicialUtil;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Controla as 4 abas de cadastros auxiliares (Categorias, Fornecedores, Responsáveis e Tags).
 */
public class CadastrosAuxiliaresController {

    private final CadastroAuxiliarService service = new CadastroAuxiliarService();

    // Categorias
    @FXML private TextField txtCatNome;
    @FXML private TextField txtCatDesc;
    @FXML private TableView<Categoria> tblCategorias;
    @FXML private TableColumn<Categoria, Number> colCatId;
    @FXML private TableColumn<Categoria, String> colCatNome;
    @FXML private TableColumn<Categoria, String> colCatDesc;
    private Categoria catEmEdicao;

    // Fornecedores
    @FXML private TextField txtFornNome;
    @FXML private TextField txtFornCnpj;
    @FXML private TextField txtFornContato;
    @FXML private TableView<Fornecedor> tblFornecedores;
    @FXML private TableColumn<Fornecedor, Number> colFornId;
    @FXML private TableColumn<Fornecedor, String> colFornNome;
    @FXML private TableColumn<Fornecedor, String> colFornCnpj;
    @FXML private TableColumn<Fornecedor, String> colFornContato;
    private Fornecedor fornEmEdicao;

    // Responsáveis
    @FXML private TextField txtRespNome;
    @FXML private ComboBox<String> cbRespSetor;
    @FXML private TextField txtRespContato;
    @FXML private TableView<Responsavel> tblResponsaveis;
    @FXML private TableColumn<Responsavel, Number> colRespId;
    @FXML private TableColumn<Responsavel, String> colRespNome;
    @FXML private TableColumn<Responsavel, String> colRespSetor;
    @FXML private TableColumn<Responsavel, String> colRespContato;
    private Responsavel respEmEdicao;

    // Tags
    @FXML private TextField txtTagNome;
    @FXML private TableView<Tag> tblTags;
    @FXML private TableColumn<Tag, Number> colTagId;
    @FXML private TableColumn<Tag, String> colTagNome;
    private Tag tagEmEdicao;

    @FXML
    public void initialize() {
        configurarCategorias();
        configurarFornecedores();
        configurarResponsaveis();
        configurarTags();
        recarregarTudo();
    }

    private void configurarCategorias() {
        colCatId.setCellValueFactory(d -> new SimpleLongProperty(d.getValue().getId()));
        colCatNome.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNome()));
        colCatDesc.setCellValueFactory(d -> new SimpleStringProperty(str(d.getValue().getDescricao())));
        tblCategorias.getSelectionModel().selectedItemProperty().addListener((o, a, sel) -> {
            if (sel != null) {
                catEmEdicao = sel;
                txtCatNome.setText(sel.getNome());
                txtCatDesc.setText(sel.getDescricao());
            }
        });
    }

    private void configurarFornecedores() {
        colFornId.setCellValueFactory(d -> new SimpleLongProperty(d.getValue().getId()));
        colFornNome.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNome()));
        colFornCnpj.setCellValueFactory(d -> new SimpleStringProperty(str(d.getValue().getCnpj())));
        colFornContato.setCellValueFactory(d -> new SimpleStringProperty(str(d.getValue().getContato())));
        tblFornecedores.getSelectionModel().selectedItemProperty().addListener((o, a, sel) -> {
            if (sel != null) {
                fornEmEdicao = sel;
                txtFornNome.setText(sel.getNome());
                txtFornCnpj.setText(sel.getCnpj());
                txtFornContato.setText(sel.getContato());
            }
        });
    }

    private void configurarResponsaveis() {
        cbRespSetor.setItems(FXCollections.observableArrayList(CatalogoInicialUtil.SETORES_PADRAO));
        colRespId.setCellValueFactory(d -> new SimpleLongProperty(d.getValue().getId()));
        colRespNome.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNome()));
        colRespSetor.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSetor()));
        colRespContato.setCellValueFactory(d -> new SimpleStringProperty(str(d.getValue().getContato())));
        tblResponsaveis.getSelectionModel().selectedItemProperty().addListener((o, a, sel) -> {
            if (sel != null) {
                respEmEdicao = sel;
                txtRespNome.setText(sel.getNome());
                cbRespSetor.setValue(sel.getSetor());
                cbRespSetor.getEditor().setText(str(sel.getSetor()));
                txtRespContato.setText(sel.getContato());
            }
        });
    }

    private void configurarTags() {
        colTagId.setCellValueFactory(d -> new SimpleLongProperty(d.getValue().getId()));
        colTagNome.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNome()));
        tblTags.getSelectionModel().selectedItemProperty().addListener((o, a, sel) -> {
            if (sel != null) {
                tagEmEdicao = sel;
                txtTagNome.setText(sel.getNome());
            }
        });
    }

    private void recarregarTudo() {
        tblCategorias.setItems(FXCollections.observableArrayList(service.listarCategorias()));
        tblFornecedores.setItems(FXCollections.observableArrayList(service.listarFornecedores()));
        tblResponsaveis.setItems(FXCollections.observableArrayList(service.listarResponsaveis()));
        tblTags.setItems(FXCollections.observableArrayList(service.listarTags()));
    }

    // --- Ações Categoria ---

    @FXML
    public void novaCategoria() {
        catEmEdicao = null;
        txtCatNome.clear();
        txtCatDesc.clear();
        tblCategorias.getSelectionModel().clearSelection();
    }

    @FXML
    public void salvarCategoria() {
        try {
            Categoria cat = catEmEdicao != null ? catEmEdicao : new Categoria();
            cat.setNome(txtCatNome.getText());
            cat.setDescricao(txtCatDesc.getText());
            service.salvarCategoria(cat);
            recarregarTudo();
            novaCategoria();
        } catch (RegraNegocioException ex) {
            AlertUtil.aviso("Validação", ex.getMessage());
        }
    }

    @FXML
    public void excluirCategoria() {
        if (catEmEdicao == null) {
            AlertUtil.aviso("Seleção", "Selecione uma categoria para excluir.");
            return;
        }
        try {
            service.excluirCategoria(catEmEdicao.getId());
            recarregarTudo();
            novaCategoria();
        } catch (RegraNegocioException ex) {
            AlertUtil.aviso("Bloqueado", ex.getMessage());
        }
    }

    // --- Ações Fornecedor ---

    @FXML
    public void novoFornecedor() {
        fornEmEdicao = null;
        txtFornNome.clear();
        txtFornCnpj.clear();
        txtFornContato.clear();
        tblFornecedores.getSelectionModel().clearSelection();
    }

    @FXML
    public void salvarFornecedor() {
        try {
            Fornecedor f = fornEmEdicao != null ? fornEmEdicao : new Fornecedor();
            f.setNome(txtFornNome.getText());
            f.setCnpj(txtFornCnpj.getText());
            f.setContato(txtFornContato.getText());
            service.salvarFornecedor(f);
            recarregarTudo();
            novoFornecedor();
        } catch (RegraNegocioException ex) {
            AlertUtil.aviso("Validação", ex.getMessage());
        }
    }

    @FXML
    public void excluirFornecedor() {
        if (fornEmEdicao == null) {
            AlertUtil.aviso("Seleção", "Selecione um fornecedor para excluir.");
            return;
        }
        try {
            service.excluirFornecedor(fornEmEdicao.getId());
            recarregarTudo();
            novoFornecedor();
        } catch (RegraNegocioException ex) {
            AlertUtil.aviso("Bloqueado", ex.getMessage());
        }
    }

    // --- Ações Responsável ---

    @FXML
    public void novoResponsavel() {
        respEmEdicao = null;
        txtRespNome.clear();
        cbRespSetor.setValue(null);
        cbRespSetor.getEditor().clear();
        txtRespContato.clear();
        tblResponsaveis.getSelectionModel().clearSelection();
    }

    @FXML
    public void salvarResponsavel() {
        try {
            Responsavel r = respEmEdicao != null ? respEmEdicao : new Responsavel();
            r.setNome(txtRespNome.getText());
            String setor = cbRespSetor.getEditor().getText();
            if ((setor == null || setor.isBlank()) && cbRespSetor.getValue() != null) {
                setor = cbRespSetor.getValue();
            }
            r.setSetor(setor);
            r.setContato(txtRespContato.getText());
            service.salvarResponsavel(r);
            recarregarTudo();
            novoResponsavel();
        } catch (RegraNegocioException ex) {
            AlertUtil.aviso("Validação", ex.getMessage());
        }
    }

    @FXML
    public void excluirResponsavel() {
        if (respEmEdicao == null) {
            AlertUtil.aviso("Seleção", "Selecione um responsável para excluir.");
            return;
        }
        try {
            service.excluirResponsavel(respEmEdicao.getId());
            recarregarTudo();
            novoResponsavel();
        } catch (RegraNegocioException ex) {
            AlertUtil.aviso("Bloqueado", ex.getMessage());
        }
    }

    // --- Ações Tag ---

    @FXML
    public void novaTag() {
        tagEmEdicao = null;
        txtTagNome.clear();
        tblTags.getSelectionModel().clearSelection();
    }

    @FXML
    public void salvarTag() {
        try {
            Tag t = tagEmEdicao != null ? tagEmEdicao : new Tag();
            t.setNome(txtTagNome.getText());
            service.salvarTag(t);
            recarregarTudo();
            novaTag();
        } catch (RegraNegocioException ex) {
            AlertUtil.aviso("Validação", ex.getMessage());
        }
    }

    @FXML
    public void excluirTag() {
        if (tagEmEdicao == null) {
            AlertUtil.aviso("Seleção", "Selecione uma tag para excluir.");
            return;
        }
        service.excluirTag(tagEmEdicao.getId());
        recarregarTudo();
        novaTag();
    }

    private String str(String valor) {
        return valor != null ? valor : "";
    }
}
