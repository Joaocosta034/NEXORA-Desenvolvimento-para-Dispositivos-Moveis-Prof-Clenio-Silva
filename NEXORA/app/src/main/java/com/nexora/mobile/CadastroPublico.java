package com.nexora.mobile;

import android.text.InputType;
import android.util.Patterns;
import android.widget.Button;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONException;
import org.json.JSONObject;

final class CadastroPublico {
    private final MainActivity activity;
    private final MainActivity.Result<String> voltarAoLogin;
    private String email;
    private boolean acaoEmCurso;

    private enum Perfil {
        INQUILINO("Inquilino", "CPF"),
        PRESTADOR("Prestador de serviços", "CNPJ");

        final String label;
        final String documento;

        Perfil(String label, String documento) {
            this.label = label;
            this.documento = documento;
        }
    }

    CadastroPublico(MainActivity activity, MainActivity.Result<String> voltarAoLogin) {
        this.activity = activity;
        this.voltarAoLogin = voltarAoLogin;
    }

    boolean emAndamento() { return email != null; }

    void abrir() {
        if (emAndamento()) {
            confirmacao("Abra o link enviado ao seu e-mail.");
            return;
        }
        activity.detail("Criar minha conta", () -> voltarAoLogin.accept(""));
        activity.title("Escolha seu perfil");
        for (Perfil perfil : Perfil.values()) {
            activity.ui.addButton(activity.content, perfil.label, false, () -> formulario(perfil));
        }
    }

    private void formulario(Perfil perfil) {
        activity.detail(perfil.label, () -> { if (!acaoEmCurso) abrir(); });
        activity.title("Seus dados");
        Ui ui = activity.ui;
        LinearLayout form = activity.content;
        EditText nome = ui.campoNome(form, "Nome completo");
        EditText endereco = campoEmail();
        EditText telefone = ui.field(form, "Telefone com DDD", InputType.TYPE_CLASS_PHONE);
        EditText documento = ui.field(form, perfil.documento, InputType.TYPE_CLASS_NUMBER);
        EditText senha = ui.passwordField(form, "Senha");
        activity.showPasswordRequirements(senha);
        EditText imovel = perfil == Perfil.INQUILINO
            ? ui.field(form, "ID do imóvel", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS) : null;
        if (imovel != null) imovel.setHint("Ex.: NX-AB3CD-EF4GH");
        SelecaoCategorias categorias = new SelecaoCategorias();
        if (perfil == Perfil.PRESTADOR) {
            ui.addText(form, "Categorias de serviço", 15, true);
            LinearLayout lista = ui.column();
            form.addView(lista);
            carregarCategorias(lista, categorias);
        }
        TextView feedback = activity.feedback(form);
        feedback.setText("");
        Button enviar = ui.button("Criar conta", true);
        form.addView(enviar);
        enviar.setOnClickListener(view -> {
            if (!enviar.isEnabled()) return;
            String address = texto(endereco);
            String telefoneLimpo = texto(telefone).replaceAll("[ ()-]", "");
            String numero = texto(documento);
            String segredo = senha.getText().toString();
            String codigo = imovel == null ? "" : texto(imovel).toUpperCase(java.util.Locale.ROOT);
            nome.setError(texto(nome).isEmpty() ? "Informe o nome completo." : null);
            endereco.setError(!Patterns.EMAIL_ADDRESS.matcher(address).matches() ? "Informe um e-mail válido." : null);
            telefone.setError(!telefoneLimpo.matches("[0-9]{10,11}") ? "Informe um telefone com DDD." : null);
            boolean documentoValido = perfil == Perfil.INQUILINO ? cpfValido(numero) : numero.matches("[0-9]{14}");
            documento.setError(documentoValido ? null : perfil == Perfil.INQUILINO
                ? "CPF inválido. Confira os 11 dígitos." : "Informe os 14 dígitos do CNPJ.");
            if (imovel != null) imovel.setError(codigo.matches("NX-[A-Z0-9]{5}-[A-Z0-9]{5}") ? null
                : "Informe o código do imóvel no formato NX-XXXXX-XXXXX.");
            senha.setError(null);
            for (boolean requisito : MainActivity.passwordRequirements(segredo)) {
                if (!requisito) {
                    senha.setError("Confira os requisitos da senha.");
                    break;
                }
            }
            java.util.List<String> correcoes = new java.util.ArrayList<>();
            for (EditText campo : new EditText[]{nome, endereco, telefone, documento, senha, imovel}) {
                if (campo != null && campo.getError() != null) correcoes.add(campo.getError().toString());
            }
            if (!correcoes.isEmpty()) {
                feedback.setText(android.text.TextUtils.join("\n", correcoes));
                return;
            }
            JSONObject dados = new JSONObject();
            try {
                dados.put("nome", texto(nome)).put("email", address).put("telefone", telefoneLimpo)
                    .put(perfil == Perfil.PRESTADOR ? "cnpj" : "cpf", numero).put("senha", segredo).put("perfil", perfil.name());
                if (imovel != null) dados.put("idImovel", codigo);
                if (perfil == Perfil.PRESTADOR) dados.put("categorias", categorias.paraApi());
            } catch (IllegalArgumentException erro) {
                feedback.setText(erro.getMessage());
                return;
            } catch (JSONException erro) {
                feedback.setText("Não foi possível preparar o cadastro.");
                return;
            }
            acaoEmCurso = true;
            enviar.setEnabled(false);
            feedback.setText("Enviando cadastro…");
            activity.request(ignorado -> activity.api.solicitarCadastro(dados), resposta -> {
                acaoEmCurso = false;
                senha.setText("");
                email = address;
                confirmacao("Abra o link de confirmação que chegar por e-mail.");
            }, feedback, enviar, erro -> {
                acaoEmCurso = false;
                if (!(erro instanceof NexoraApi.HttpError)) return;
                String mensagem = ((NexoraApi.HttpError) erro).mensagem;
                if (imovel != null && "ID do imóvel inválido".equals(mensagem)) {
                    informarErro(imovel, feedback, "ID do imóvel não encontrado. Confira o código informado pela imobiliária.");
                } else if ("CPF inválido".equals(mensagem) || "CNPJ inválido".equals(mensagem)) {
                    informarErro(documento, feedback, mensagem + ".");
                } else if (mensagem.startsWith("Domínio de e-mail não autorizado")) {
                    informarErro(endereco, feedback, "O domínio desse e-mail não é aceito no cadastro.");
                }
            });
        });
    }

    private static void informarErro(EditText campo, TextView feedback, String mensagem) {
        campo.setError(mensagem);
        feedback.setText(mensagem);
    }

    private static boolean cpfValido(String cpf) {
        if (!cpf.matches("[0-9]{11}") || cpf.matches("([0-9])\\1{10}")) return false;
        for (int digito = 9; digito <= 10; digito++) {
            int soma = 0;
            for (int posicao = 0; posicao < digito; posicao++) {
                soma += (cpf.charAt(posicao) - '0') * (digito + 1 - posicao);
            }
            int resto = soma % 11;
            if (cpf.charAt(digito) - '0' != (resto < 2 ? 0 : 11 - resto)) return false;
        }
        return true;
    }

    private void carregarCategorias(LinearLayout lista, SelecaoCategorias selecionadas) {
        lista.removeAllViews();
        TextView feedback = activity.feedback(lista);
        feedback.setText("Consultando categorias…");
        Button tentar = activity.ui.button("Tentar novamente", false);
        tentar.setVisibility(View.GONE);
        lista.addView(tentar);
        tentar.setOnClickListener(view -> carregarCategorias(lista, selecionadas));
        activity.request(ignorado -> activity.api.categoriasCadastro(), categorias ->
            selecionadas.mostrar(activity, lista, categorias, null), feedback, null, () -> tentar.setVisibility(View.VISIBLE));
    }

    private void confirmacao(String aviso) {
        activity.detail("Confirmação de e-mail", () -> { if (!acaoEmCurso) voltarAoLogin.accept(""); });
        activity.title("Confirme seu e-mail");
        activity.ui.addText(activity.content, email, 15, false);
        TextView feedback = activity.feedback(activity.content);
        feedback.setText(aviso);
        activity.ui.addButton(activity.content, "Já confirmei, ir para o login", true, () -> {
            if (!acaoEmCurso) voltarAoLogin.accept("");
        });
        activity.ui.addButton(activity.content, "Reenviar confirmação", false, () -> reenviar(email, feedback));
        activity.ui.addButton(activity.content, "Corrigir e-mail", false, this::corrigir);
    }

    void reenviar(String endereco, TextView feedback) {
        email = endereco;
        try {
            executar("reenviar-confirmacao", new JSONObject().put("email", endereco), null, feedback);
        } catch (JSONException erro) {
            feedback.setText("Não foi possível preparar o reenvio.");
        }
    }

    void corrigir(String endereco) {
        email = endereco;
        corrigir();
    }

    private void corrigir() {
        if (acaoEmCurso) return;
        activity.detail("Corrigir e-mail", () -> { if (!acaoEmCurso) confirmacao(""); });
        EditText endereco = campoEmail();
        EditText senha = activity.ui.passwordField(activity.content, "Senha da conta");
        TextView feedback = activity.feedback(activity.content);
        feedback.setText("");
        activity.ui.addButton(activity.content, "Salvar e reenviar link", true, () -> {
            String novo = texto(endereco);
            String segredo = senha.getText().toString();
            if (!Patterns.EMAIL_ADDRESS.matcher(novo).matches() || novo.equalsIgnoreCase(email) || segredo.isEmpty()) {
                feedback.setText("Informe um novo e-mail válido e a senha da conta.");
                return;
            }
            try {
                JSONObject dados = new JSONObject().put("email", email).put("novoEmail", novo).put("senha", segredo);
                executar("corrigir-email", dados, novo, feedback);
            } catch (JSONException erro) {
                feedback.setText("Não foi possível preparar a correção.");
            }
        });
    }

    private void executar(String acao, JSONObject dados, String novoEmail, TextView feedback) {
        if (acaoEmCurso) return;
        acaoEmCurso = true;
        feedback.setText("Enviando solicitação…");
        activity.request(ignorado -> activity.api.cadastroAcao(acao, dados), resposta -> {
            acaoEmCurso = false;
            if (novoEmail != null) email = novoEmail;
            confirmacao(resposta.optString("mensagem", "Solicitação recebida."));
        }, feedback, null, () -> acaoEmCurso = false);
    }

    private EditText campoEmail() {
        return activity.ui.field(activity.content, "E-mail", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
    }

    private static String texto(EditText campo) { return campo.getText().toString().trim(); }
}
